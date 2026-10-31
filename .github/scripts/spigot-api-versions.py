"""Prints, as a JSON list, every release of the Spigot API from a given version to the latest one.

The releases are read from Spigot's Maven repository, in the maven-metadata.xml of spigot-api (the list Maven itself
reads): versions published as "<version>-R<revision>-SNAPSHOT", so pre-releases, release candidates and experimental
builds are left out. When Spigot publishes a new revision of an API (1.21.11 has R0.1 and R0.2), the latest is taken.

Each entry is {"minecraft": <Minecraft version>, "artifact": <Maven version of spigot-api>}.

Usage: python3 spigot-api-versions.py <oldest supported version, e.g. 1.18>
"""

import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ElementTree

METADATA = "https://hub.spigotmc.org/nexus/content/repositories/snapshots/org/spigotmc/spigot-api/maven-metadata.xml"
RELEASE = re.compile(r"(\d+(?:\.\d+)+)-R(\d+)\.(\d+)-SNAPSHOT")


def parse(version: str) -> tuple:
    return tuple(int(part) for part in version.split("."))


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2

    oldest = parse(sys.argv[1])
    with urllib.request.urlopen(METADATA, timeout=30) as response:
        root = ElementTree.parse(response).getroot()

    releases = {}  # Minecraft version -> (revision, Maven version): the latest revision wins
    for element in root.iter("version"):
        text = element.text or ""
        match = RELEASE.fullmatch(text)
        if match:
            revision = (int(match.group(2)), int(match.group(3)))
            if match.group(1) not in releases or revision > releases[match.group(1)][0]:
                releases[match.group(1)] = (revision, text)

    selected = [{"minecraft": version, "artifact": releases[version][1]}
                for version in sorted(releases, key=parse) if parse(version) >= oldest]
    if not selected:
        print(f"No Spigot API release from {sys.argv[1]} on", file=sys.stderr)
        return 1

    print(json.dumps(selected))
    return 0


if __name__ == "__main__":
    sys.exit(main())
