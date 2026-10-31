"""Checks that every class in a jar runs on a given Java version.

The version of a class file (bytes 6-7 of its header) is the Java version + 44: 61 is Java 17, 65 is Java 21.
Classes of a multi-release jar under META-INF/versions/ are skipped: they are meant for newer Java versions.

Usage: python3 check-class-version.py <jar> <Java version of the oldest supported server>
"""

import sys
import zipfile

CLASS_MAGIC = b"\xca\xfe\xba\xbe"
JAVA_OFFSET = 44


def main() -> int:
    if len(sys.argv) != 3:
        print(__doc__.strip().splitlines()[-1], file=sys.stderr)
        return 2

    jar, java = sys.argv[1], int(sys.argv[2])
    too_new = []
    checked = 0
    highest = 0
    with zipfile.ZipFile(jar) as archive:
        for name in archive.namelist():
            if not name.endswith(".class") or name.startswith("META-INF/versions/"):
                continue
            with archive.open(name) as entry:
                header = entry.read(8)
            if header[:4] != CLASS_MAGIC:
                print(f"{name}: not a class file", file=sys.stderr)
                return 1
            class_java = int.from_bytes(header[6:8], "big") - JAVA_OFFSET
            checked += 1
            highest = max(highest, class_java)
            if class_java > java:
                too_new.append((name, class_java))

    for name, class_java in too_new:
        print(f"{name}: needs Java {class_java}", file=sys.stderr)
    if too_new:
        print(f"{len(too_new)} of {checked} classes need a Java newer than {java}", file=sys.stderr)
        return 1

    print(f"{checked} classes checked: the newest needs Java {highest}, the limit is Java {java}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
