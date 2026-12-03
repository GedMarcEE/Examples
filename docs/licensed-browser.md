# Licensed browser fixtures

The release maintainer approved a local Windows runner with the licensed Grid, Charts and Calendar packages installed by the UWE project. Both icon and component kits come from the GuicedEE website. Supply their values in the Examples checkout's ignored `.env.licensed-examples.local`. The runner opens a fresh Chromium browser context per product. The three installed packages run locally. The two kits load on the `http://localhost` origin from their respective vendor CDNs.

| Variable | Approved source | Browser assertion |
| --- | --- | --- |
| `AG_GRID_LICENSE_KEY` | UWE combined Enterprise license | Expand the grouped data and verify the leaf and group rows. |
| `AG_CHARTS_LICENSE_KEY` | UWE combined Enterprise license | Render an Enterprise heatmap and export a PNG. |
| `FULLCALENDAR_SCHEDULER_LICENSE_KEY` | UWE scheduling calendar | Render a named resource and event in the premium timeline. |
| `FONT_AWESOME_PRO_KIT` | GuicedEE website Font Awesome kit | Load the light-style house icon. |
| `WEB_AWESOME_PRO_KIT` | GuicedEE website Web Awesome kit | Upgrade a Pro date picker, render its controls and read its selected date. |

The grid and chart probes inspect the vendor license verdict, and the calendar probe checks for a license warning. Set up Playwright for Python and its matching Chromium, then run from the Examples checkout with the existing entitled package installation:

```powershell
git check-ignore -v .env.licensed-examples.local
python tools/verify-licensed-browser.py --node-modules "$env:ENTITLED_NODE_MODULES" --env-file .env.licensed-examples.local
```

The JSON receipt records package versions, Chromium, CDN loader digests and the result of each assertion. Any failure yields a nonzero process exit. The browser closes its contexts and exits after the checks.
