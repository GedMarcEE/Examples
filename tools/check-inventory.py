#!/usr/bin/env python3
"""Check catalog coverage and source pins against a DevelopmentSuite revision."""

from argparse import ArgumentParser
from collections import Counter
from pathlib import Path
import re
from subprocess import check_output
from xml.etree import ElementTree


MATRIX = Path(__file__).resolve().parents[1] / "docs" / "inventory.md"
ROW = re.compile(
    r"^\| \[(JWebMP/[^\]]+)\]\(([^)]+)\) \| `([^`]+)` \|",
    re.MULTILINE,
)


def git(directory, *args):
    return check_output(["git", "-C", directory, *args], text=True).strip()


def project_paths(pom, profile_ids):
    for profile in pom.findall("{*}profiles/{*}profile"):
        profile_id = profile.findtext("{*}id")
        if profile_id in profile_ids:
            yield from (
                node.text.strip()
                for node in profile.findall("{*}subprojects/{*}subproject")
            )


def coordinate(pom):
    def get(name):
        return pom.findtext(f"{{*}}{name}") or pom.findtext(f"{{*}}parent/{{*}}{name}")

    return ":".join(get(name) for name in ("groupId", "artifactId", "version"))


def read_source(suite, revision, path):
    entry = git(suite, "ls-tree", revision, "--", path)
    mode, _, object_id = entry.split("\t", 1)[0].split()
    if mode != "160000":
        url = f"https://github.com/GuicedEE/DevelopmentSuite/tree/{revision}/{path}"
        return url, git(suite, "show", f"{revision}:{path}/pom.xml")

    url = git(
        suite, "config", "--blob", f"{revision}:.gitmodules",
        "--get", f"submodule.{path}.url",
    )
    return f"{url.removesuffix('.git')}/tree/{object_id}", git(
        suite / path, "show", f"{object_id}:pom.xml",
    )


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("devsuite", type=Path, help="DevelopmentSuite checkout with pinned submodules")
    parser.add_argument("revision", help="DevelopmentSuite commit to compare")
    args = parser.parse_args()
    suite = args.devsuite.resolve()
    revision = git(suite, "rev-parse", "--verify", f"{args.revision}^{{commit}}")
    root_pom = ElementTree.fromstring(git(suite, "show", f"{revision}:pom.xml"))
    expected = set(project_paths(root_pom, {"jwebmp", "jwebmp-boms"}))

    rows = ROW.findall(MATRIX.read_text(encoding="utf-8"))
    paths = Counter(path for path, _, _ in rows)
    errors = [f"Missing matrix row: {path}" for path in sorted(expected - paths.keys())]
    errors.extend(f"Unexpected matrix row: {path}" for path in sorted(paths.keys() - expected))
    errors.extend(f"Repeated matrix row: {path}" for path, count in paths.items() if count > 1)

    artifacts = set()
    for path, listed_url, listed_coordinate in rows:
        if path not in expected:
            continue
        url, pom = read_source(suite, revision, path)
        model = ElementTree.fromstring(pom)
        gav = coordinate(model)
        if path not in {"JWebMP/bom", "JWebMP/parent"}:
            artifacts.add(gav.rsplit(":", 1)[0])
        if (listed_url, listed_coordinate) != (url, gav):
            errors.append(f"Source mismatch: {path} expects {url} and {gav}")

    _, bom = read_source(suite, revision, "JWebMP/bom")
    managed = {
        f"{dependency.findtext('{*}groupId')}:{dependency.findtext('{*}artifactId')}"
        for dependency in ElementTree.fromstring(bom).findall(
            "{*}dependencyManagement/{*}dependencies/{*}dependency"
        )
        if dependency.findtext("{*}groupId", "").startswith("com.jwebmp")
    }
    errors.extend(f"Missing managed artifact: {artifact}" for artifact in sorted(managed - artifacts))
    errors.extend(f"Unmanaged catalog artifact: {artifact}" for artifact in sorted(artifacts - managed))

    if errors:
        raise SystemExit("\n".join(errors))
    print(f"DevelopmentSuite {revision}")
    print(f"Verified {len(rows)} unique Maven coordinates and source pins across jwebmp and jwebmp-boms")
    print(f"Verified {len(managed)} JWebMP artifacts managed by the pinned BOM")


if __name__ == "__main__":
    main()
