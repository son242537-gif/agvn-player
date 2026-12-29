#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the package (.zip) the app installs a downloaded graphics driver from (agvn/AgvnDriverParts.java).

  turnip <libvulkan_freedreno.so> <license.rst> [<opengl_freedreno.tzst>]     what build-turnip.sh made

The library is looked at, not run: a 64-bit ARM one that names its version and the chips the app offers it for.
Output: a .zip in app/agvn-downloads, the same bytes each time, with the size and the SHA-256 its entry of
agvn/AgvnParts.java needs. Upload it to the release "thanh-phan-1" before that entry is filled in.
"""
import hashlib
import json
import os
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OUT = os.path.join(ROOT, "app", "agvn-downloads")
# id: the driver's name in the app, and its folder's there; says: what the library must hold
BUILDS = {
    "turnip": {"id": "turnip26.3.4", "file": "turnip-26.3.4.zip", "library": "libvulkan_freedreno.so",
               "version": "Mesa 26.3.4 (AGVN)", "source": "https://gitlab.freedesktop.org/mesa/mesa (MIT)",
               "says": ("26.3.4", "FD710", "FD720", "Adreno (TM) 722", "FD740", "FD750", "Adreno (TM) 812", "Adreno (TM) 825",
                        "Adreno (TM) 830", "Adreno (TM) 831", "Adreno (TM) 840")},
}
OPENGL = "opengl_freedreno.tzst"


def check(library, build):
    if library[:5] != b"\x7fELF\x02" or library[18:20] != b"\xb7\x00":
        sys.exit("make-driver-part: %s không phải thư viện ARM 64-bit" % build["library"])
    lacks = [text for text in build["says"] if text.encode() not in library]
    if lacks:
        sys.exit("make-driver-part: thư viện không có %s" % ", ".join(lacks))


def meta(build):
    return json.dumps({
        "schemaVersion": 1, "name": build["id"], "description": build["source"], "author": "agvn.io",
        "driverVersion": build["version"], "minApi": 28, "libraryName": build["library"],
    }, indent=2).encode("utf-8")


def write(files, out):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name, data in files.items():
            info = zipfile.ZipInfo(name)  # its fixed date: the same package each time
            info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, data)


def read(path):
    with open(path, "rb") as f:
        return f.read()


def turnip(build, library, notice, opengl=None):
    files = {build["library"]: read(library), "NOTICE.txt": read(notice)}
    if opengl:
        files[OPENGL] = read(opengl)
    return files


def main(argv):
    if len(argv) < 4 or argv[1] not in BUILDS:
        sys.exit(__doc__)
    build = BUILDS[argv[1]]
    files = turnip(build, *argv[2:])
    check(files[build["library"]], build)
    os.makedirs(OUT, exist_ok=True)
    out = os.path.join(OUT, build["file"])
    write({"meta.json": meta(build), **files}, out)
    data = read(out)
    print("%s\n%d byte, SHA-256 %s" % (out, len(data), hashlib.sha256(data).hexdigest()))


if __name__ == "__main__":
    main(sys.argv)
