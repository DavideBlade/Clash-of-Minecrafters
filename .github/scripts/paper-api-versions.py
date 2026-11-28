"""Prints, as a JSON list, every release of the Paper API from a given Minecraft version to the latest one.

The releases are read from PaperMC's Maven repository, in the maven-metadata.xml of paper-api (the list Maven itself
reads). Up to 1.21.11 a release is published as "<version>-R0.1-SNAPSHOT"; from 26.1 as "<version>.build.<n>-<channel>",
of which the latest stable build is taken (the latest beta, or alpha, when a version has no stable build yet).
Pre-releases, release candidates and the releases in UNRESOLVABLE are left out.

Each entry is {"minecraft": <Minecraft version>, "artifact": <Maven version of paper-api>}.

Usage: python3 paper-api-versions.py <oldest supported version, e.g. 1.18>
"""

import json
import re
import sys
import urllib.request
import xml.etree.ElementTree as ElementTree

METADATA = "https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/maven-metadata.xml"
SNAPSHOT = re.compile(r"(\d+(?:\.\d+)+)-R0\.1-SNAPSHOT")
BUILD = re.compile(r"(\d+(?:\.\d+)+)\.build\.(\d+)-(alpha|beta|stable)")
CHANNELS = {"alpha": 0, "beta": 1, "stable": 2}

# Releases whose published pom Maven cannot resolve, with the reason: compiling against them always fails
UNRESOLVABLE = {
    "1.20.5": "its pom imports net.kyori:adventure-bom:4.17.0-SNAPSHOT, which no repository serves any more "
              "(1.20.6 has the same API)",
}


def parse(version: str) -> tuple:
    return tuple(int(part) for part in version.split("."))


def main() -> int:
    if len(sys.argv) != 2:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2

    oldest = parse(sys.argv[1])
    with urllib.request.urlopen(METADATA, timeout=30) as response:
        root = ElementTree.parse(response).getroot()

    releases = {}  # Minecraft version -> (rank, Maven version): the highest rank wins
    for element in root.iter("version"):
        text = element.text or ""
        snapshot = SNAPSHOT.fullmatch(text)
        build = BUILD.fullmatch(text)
        if snapshot:
            minecraft, rank = snapshot.group(1), (3, 0)
        elif build:
            minecraft, rank = build.group(1), (CHANNELS[build.group(3)], int(build.group(2)))
        else:
            continue
        if minecraft not in releases or rank > releases[minecraft][0]:
            releases[minecraft] = (rank, text)

    selected = [{"minecraft": minecraft, "artifact": releases[minecraft][1]}
                for minecraft in sorted(releases, key=parse)
                if parse(minecraft) >= oldest and minecraft not in UNRESOLVABLE]
    for minecraft, reason in UNRESOLVABLE.items():
        print(f"Paper API {minecraft} left out: {reason}", file=sys.stderr)
    if not selected:
        print(f"No Paper API release from {sys.argv[1]} on", file=sys.stderr)
        return 1

    print(json.dumps(selected))
    return 0


if __name__ == "__main__":
    sys.exit(main())
