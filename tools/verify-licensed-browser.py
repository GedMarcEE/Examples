"""Exercise locally provisioned vendor assets. Install Playwright for Python and Chromium first."""
import argparse
import hashlib
import json
from pathlib import Path
import re
import sys
from urllib.parse import urlsplit

from playwright.sync_api import sync_playwright


class CheckFailed(Exception):
    """A message safe to include in a public receipt."""


def require(value, message):
    if not value:
        raise CheckFailed(message)


def script(page, relative_path):
    page.add_script_tag(path=options.node_modules / relative_path)


def check_grid(page, key):
    script(page, "ag-grid-enterprise/dist/ag-grid-enterprise.min.js")
    result = page.evaluate("""key => {
        const {LicenseManager, createGrid} = agGrid;
        LicenseManager.setLicenseKey(key);
        const d = LicenseManager.getLicenseDetails(key);
        window.grid = createGrid(document.querySelector('main'), {
          columnDefs: [{field:'team', rowGroup:true, hide:true}, {field:'name'}],
          rowData: [{team:'Blue',name:'Sampler'}], groupDefaultExpanded:1
        });
        return d.valid && !d.expired && !d.trialExpired && !d.incorrectLicenseType;
    }""", key)
    page.get_by_text("Sampler", exact=True).wait_for(timeout=8000)
    require(page.evaluate("grid.getDisplayedRowAtIndex(0).group === true"), "row grouping failed")
    page.evaluate("grid.destroy()")
    require(result, "vendor rejected the license for this package version")


def check_charts(page, key):
    script(page, "ag-charts-enterprise/dist/umd/ag-charts-enterprise.min.js")
    result = page.evaluate("""async key => {
        const {AgCharts, LicenseManager} = agCharts;
        LicenseManager.setLicenseKey(key);
        const d = AgCharts.getLicenseDetails(key);
        const chart = AgCharts.create({
            container:document.querySelector('main'),
            data:[{x:'A',y:'B',heat:3},{x:'C',y:'D',heat:8}],
            series:[{type:'heatmap', xKey:'x', yKey:'y', colorKey:'heat'}],
            animation:{enabled:false}
        });
        await chart.waitForUpdate();
        const png = await chart.getImageDataURL();
        const rendered = png.startsWith('data:image/png;base64,') && png.length > 1000 &&
            chart.getOptions().series[0].type === 'heatmap';
        chart.destroy();
        return [rendered, !!d && d.valid && !d.expired && !d.trialExpired && !d.incorrectLicenseType];
    }""", key)
    require(result[0], "heatmap did not render")
    require(result[1], "vendor rejected the license for this package version")


def check_calendar(page, key):
    for name in ["core", "premium-common", "resource", "scrollgrid", "timeline", "resource-timeline"]:
        script(page, f"@fullcalendar/{name}/index.global.min.js")
    page.evaluate("""key => {
        window.calendar = new FullCalendar.Calendar(document.querySelector('main'), {
            initialView:'resourceTimelineDay', initialDate:'2026-12-03', schedulerLicenseKey:key,
            resources:[{id:'r',title:'Fixture room'}],
            events:[{id:'e',resourceId:'r',title:'Delivery',start:'2026-12-03T10:00:00'}]
        });
        calendar.render();
    }""", key)
    page.get_by_text("Delivery", exact=True).wait_for(timeout=8000)
    page.get_by_text("Fixture room", exact=True).wait_for(timeout=8000)
    message = page.locator(".fc-license-message").count()
    page.evaluate("calendar.destroy()")
    require(not message, "vendor displayed a license warning for this package version")


def kit_digest(responses, host):
    payload = next(response for response in responses
                   if urlsplit(response.url).hostname == host and response.ok)
    return hashlib.sha256(payload.body()).hexdigest()


def check_icons(page, kit):
    require(re.fullmatch(r"[a-zA-Z0-9]+", kit), "unexpected kit format")
    page.locator("main").evaluate("""m => m.innerHTML='<i class="fa-light fa-house"></i>'""")
    responses = []
    page.on("response", lambda response: responses.append(response)
            if urlsplit(response.url).hostname == "kit.fontawesome.com" else None)
    try:
        page.add_script_tag(url="https://kit.fontawesome.com/" + kit + ".js")
        page.wait_for_function("""async () => {
            if (document.querySelector('svg[data-prefix="fal"][data-icon="house"] path')) return true;
            const i = document.querySelector('i');
            if (!i) return false;
            const style = getComputedStyle(i,'::before');
            if (!style.fontFamily.includes('Pro') || style.fontWeight !== '300' ||
                !style.content.includes(String.fromCharCode(0xf015))) return false;
            const faces = await document.fonts.load('300 24px ' + style.fontFamily, String.fromCharCode(0xf015));
            return faces.some(face => face.status === 'loaded');
        }""", timeout=15000)
    except Exception:
        status = ", ".join(str(response.status) for response in responses) or "no response"
        raise CheckFailed("Pro light house did not render (kit HTTP " + status + ")") from None
    return kit_digest(responses, "kit.fontawesome.com")


def check_webawesome(page, kit):
    require(re.fullmatch(r"[a-zA-Z0-9_-]+", kit), "unexpected Web Awesome kit format")
    page.locator("main").evaluate("""m => m.innerHTML='<wa-date-picker value="2026-12-03"></wa-date-picker>'""")
    responses = []
    page.on("response", lambda response: responses.append(response)
            if urlsplit(response.url).hostname == "kit.webawesome.com" else None)
    try:
        page.add_script_tag(url="https://kit.webawesome.com/" + kit + ".js")
        page.wait_for_function("""() => {
            const picker = document.querySelector('wa-date-picker');
            return !!customElements.get('wa-date-picker') && picker.value === '2026-12-03' &&
                !!picker.shadowRoot?.querySelector('button, input, [role="grid"], wa-calendar');
        }""", timeout=20000)
    except Exception:
        status = ", ".join(str(response.status) for response in responses) or "no response"
        raise CheckFailed("Pro date picker did not render (kit HTTP " + status + ")") from None
    return kit_digest(responses, "kit.webawesome.com")


CASES = [
    ("ag-grid-enterprise", "AG_GRID_LICENSE_KEY", check_grid),
    ("ag-charts-enterprise", "AG_CHARTS_LICENSE_KEY", check_charts),
    ("@fullcalendar/resource-timeline", "FULLCALENDAR_SCHEDULER_LICENSE_KEY", check_calendar),
    ("Font Awesome Pro", "FONT_AWESOME_PRO_KIT", check_icons),
    ("Web Awesome Pro", "WEB_AWESOME_PRO_KIT", check_webawesome),
]


def run():
    credentials = dict(line.split("=", 1) for line in options.env_file.read_text(encoding="utf-8-sig").splitlines()
                       if line.strip() and not line.startswith("#"))
    for variable, value in credentials.items():
        if len(value) >= 2 and value[0] == value[-1] and value[0] in ("'", '"'):
            credentials[variable] = value[1:-1]
    results = []
    with sync_playwright() as playwright:
        browser = playwright.chromium.launch()
        for name, variable, check in CASES:
            record = {"package":name, "chromium":browser.version}
            with browser.new_context() as context:
                # Use a fresh loopback origin and a fresh JS global per vendor.
                context.route("http://localhost/fixture", lambda route: route.fulfill(
                    content_type="text/html", body='<main style="width:800px;height:480px"></main>'))
                installed_package = check not in (check_icons, check_webawesome)
                if installed_package:
                    context.route("https://**/*", lambda route: route.abort())
                page = context.new_page()
                page.goto("http://localhost/fixture")
                try:
                    require(variable in credentials and credentials[variable], "missing " + variable)
                    if installed_package:
                        manifest = options.node_modules / name / "package.json"
                        record["version"] = json.loads(manifest.read_text())["version"]
                    digest = check(page, credentials[variable])
                    if digest:
                        record["kitLoaderSha256"] = digest
                    record["result"] = "passed"
                except CheckFailed as exc:
                    record.update(result="failed", reason=str(exc))
                except Exception as exc:
                    # Playwright diagnostics may include a kit URL or a license argument.
                    record.update(result="failed", reason=type(exc).__name__)
                results.append(record)
        browser.close()
    print(json.dumps(results, indent=2))
    return all(row["result"] == "passed" for row in results)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--node-modules", type=Path, required=True)
    parser.add_argument("--env-file", type=Path, required=True)
    options = parser.parse_args()
    sys.exit(0 if run() else 1)
