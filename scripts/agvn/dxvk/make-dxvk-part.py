#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the package (.wcp) the app would install DXVK 2.7.1 from, out of the archive the DXVK project publishes.

Prepared only: no game gets this version before it is measured on phones, and the app does not offer it by itself
(docs/agvn/hieu-nang-moi-may.md, "DXVK 2.7.1 và bản arm64ec"). The archive is used only when its SHA-256 is the one in
scripts/agvn/pins.txt; its DLLs are packed as they are, x86-64 and 32-bit, and nothing of it is run.

Usage: make-dxvk-part.py [<dxvk-2.7.1.tar.gz>]     without a file, it is fetched from GitHub (10 MB)
Output: app/agvn-downloads/dxvk-2.7.1.wcp, with the size and the SHA-256 an entry of agvn/AgvnParts.java needs.
"""
import hashlib
import io
import json
import os
import sys
import tarfile
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OUT = os.path.join(ROOT, "app", "agvn-downloads")
VERSION = "2.7.1"
PIN = "dxvk271_tar_sha256"
URL = "https://github.com/doitsujin/dxvk/releases/download/v%s/dxvk-%s.tar.gz" % (VERSION, VERSION)
DLLS = ("d3d8", "d3d9", "d3d10core", "d3d11", "dxgi")
FOLDERS = {"x64": "system32", "x32": "syswow64"}  # the archive's folder: where the app puts its DLLs


def pin():
    with open(os.path.join(ROOT, "scripts", "agvn", "pins.txt"), encoding="utf-8") as f:
        pins = dict(line.strip().split("=", 1) for line in f if "=" in line)
    return pins[PIN]


def package(archive):
    """The files of the package, {name: bytes}: profile.json and the DLLs, as contents/ContentsManager.java reads it."""
    dlls = {}
    with tarfile.open(fileobj=io.BytesIO(archive), mode="r:gz") as tar:
        for folder, to in FOLDERS.items():
            for dll in DLLS:
                dlls["%s/%s.dll" % (to, dll)] = tar.extractfile("dxvk-%s/%s/%s.dll" % (VERSION, folder, dll)).read()
    profile = {
        "type": "DXVK", "versionName": VERSION, "versionCode": 1,
        "description": "DXVK %s (github.com/doitsujin/dxvk, zlib)" % VERSION,
        "files": [{"source": name, "target": "${%s}/%s" % tuple(name.split("/"))} for name in dlls],
    }
    return {"profile.json": json.dumps(profile, indent=2).encode("utf-8"), **dlls}


def write(files, out):
    with tarfile.open(out, "w:xz") as tar:
        for name, data in files.items():
            info = tarfile.TarInfo(name)  # no time and no owner: the same package each time
            info.size = len(data)
            tar.addfile(info, io.BytesIO(data))


def main(argv):
    if len(argv) > 1:
        with open(argv[1], "rb") as f:
            archive = f.read()
    else:
        with urllib.request.urlopen(URL) as answer:
            archive = answer.read()
    got = hashlib.sha256(archive).hexdigest()
    if got != pin():
        sys.exit("make-dxvk-part: tệp DXVK sai SHA-256: %s, pins.txt ghi %s" % (got, pin()))
    os.makedirs(OUT, exist_ok=True)
    out = os.path.join(OUT, "dxvk-%s.wcp" % VERSION)
    write(package(archive), out)
    with open(out, "rb") as f:
        data = f.read()
    print("%s\n%d byte, SHA-256 %s" % (out, len(data), hashlib.sha256(data).hexdigest()))


if __name__ == "__main__":
    main(sys.argv)
