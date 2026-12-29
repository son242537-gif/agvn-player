#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the packages (.wcp) the app installs another DXVK from, out of the archives their projects publish.

  2.7.1   DXVK 2.7.1 (github.com/doitsujin/dxvk). Prepared only: no game gets it before it is measured on phones, and
          the app does not offer it by itself (docs/agvn/hieu-nang-moi-may.md, "DXVK 2.7.1 và bản arm64ec").
  sarek   DXVK-Sarek 1.15.0 (github.com/pythonlover02/DXVK-Sarek), for a GPU without Vulkan 1.3. "Tự sửa lỗi" offers it
          once its size and SHA-256 are in agvn/AgvnParts.java (the same document, "DXVK-Sarek cho máy Mali").
  dxvk3   DXVK 3.2.1 and
  vkd3d3  VKD3D-Proton 3.2 (github.com/HansKristian-Work/vkd3d-proton), for a game on Proton 11 whose driver has Vulkan
          1.4 (agvn/AgvnDxvk3.java; docs/agvn/proton-11.md). Its archive is a .tar.zst: "pip install zstandard" first,
          or a zstd program on the PATH.

An archive is used only when its SHA-256 is the one in scripts/agvn/pins.txt; its DLLs are packed as they are, x86-64
and 32-bit, and nothing of it is run.

Usage: make-dxvk-part.py [2.7.1|sarek|dxvk3|vkd3d3] [<archive>]     without a file, it is fetched from GitHub (6-19 MB)
Output: a .wcp in app/agvn-downloads, with the size and the SHA-256 its entry of agvn/AgvnParts.java needs.
"""
import hashlib
import io
import json
import os
import shutil
import subprocess
import sys
import tarfile
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OUT = os.path.join(ROOT, "app", "agvn-downloads")
URL = "https://github.com/%s/releases/download/v%s/%s"
# version: what the app calls it by; name: its archive, that archive's top folder and the package
BUILDS = {
    "2.7.1": {"version": "2.7.1", "pin": "dxvk271_tar_sha256", "project": "doitsujin/dxvk", "tag": "2.7.1",
              "name": "dxvk-2.7.1", "folder": "%s"},
    "sarek": {"version": "1.15.0-sarek", "pin": "dxvk_sarek_tar_sha256", "project": "pythonlover02/DXVK-Sarek",
              "tag": "1.15.0", "name": "dxvk-sarek-1.15.0", "folder": "build/%s"},
    "dxvk3": {"version": "3.2.1-proton11", "pin": "dxvk3_tar_sha256", "project": "doitsujin/dxvk", "tag": "3.2.1",
              "name": "dxvk-3.2.1", "folder": "%s"},
    "vkd3d3": {"version": "3.2-proton11", "pin": "vkd3d3_tar_sha256", "project": "HansKristian-Work/vkd3d-proton",
               "tag": "3.2", "name": "vkd3d-proton-3.2", "folder": "%s", "type": "VKD3D", "end": ".tar.zst",
               "license": "LGPL-2.1", "dlls": ("d3d12", "d3d12core"), "folders": {"x64": "system32", "x86": "syswow64"}},
}
DLLS = ("d3d8", "d3d9", "d3d10core", "d3d11", "dxgi")  # not Sarek's ddraw: the game's "DDraw Wrapper" says which
FOLDERS = {"x64": "system32", "x32": "syswow64"}  # the archive's folder: where the app puts its DLLs


def pin(build):
    with open(os.path.join(ROOT, "scripts", "agvn", "pins.txt"), encoding="utf-8") as f:
        pins = dict(line.strip().split("=", 1) for line in f if "=" in line)
    return pins[build["pin"]]


def unpacked(archive):
    """The tar inside a .tar.zst, or `archive` itself."""
    if archive[:4] != b"\x28\xb5\x2f\xfd":
        return archive
    if shutil.which("zstd"):
        return subprocess.run(["zstd", "-dcq"], input=archive, stdout=subprocess.PIPE, check=True).stdout
    try:
        import zstandard
    except ImportError:
        sys.exit("make-dxvk-part: cần zstd để mở tệp .tar.zst (pip install zstandard)")
    return zstandard.ZstdDecompressor().stream_reader(io.BytesIO(archive)).read()


def package(archive, build):
    """The files of the package, {name: bytes}: profile.json and the DLLs, as contents/ContentsManager.java reads it."""
    dlls = {}
    with tarfile.open(fileobj=io.BytesIO(unpacked(archive)), mode="r:*") as tar:
        for folder, to in build.get("folders", FOLDERS).items():
            for dll in build.get("dlls", DLLS):
                name = "%s/%s/%s.dll" % (build["name"], build["folder"] % folder, dll)
                dlls["%s/%s.dll" % (to, dll)] = tar.extractfile(name).read()
    profile = {
        "type": build.get("type", "DXVK"), "versionName": build["version"], "versionCode": 1,
        "description": "%s %s (github.com/%s, %s)" % (
            build.get("type", "DXVK"), build["version"], build["project"], build.get("license", "zlib")),
        "files": [{"source": name, "target": "${%s}/%s" % tuple(name.split("/"))} for name in dlls],
    }
    return {"profile.json": json.dumps(profile, indent=2).encode("utf-8"), **dlls}


def write(files, out):
    with tarfile.open(out, "w:xz") as tar:
        for name in FOLDERS.values():  # the app makes no folder that has no entry (core/TarCompressorUtils.java)
            info = tarfile.TarInfo(name)
            info.type, info.mode = tarfile.DIRTYPE, 0o755
            tar.addfile(info)
        for name, data in files.items():
            info = tarfile.TarInfo(name)  # no time and no owner: the same package each time
            info.size = len(data)
            tar.addfile(info, io.BytesIO(data))


def main(argv):
    args = argv[1:]
    build = BUILDS[args.pop(0) if args and args[0] in BUILDS else "2.7.1"]
    if args:
        with open(args[0], "rb") as f:
            archive = f.read()
    else:
        with urllib.request.urlopen(URL % (build["project"], build["tag"], build["name"] + build.get("end", ".tar.gz"))) as answer:
            archive = answer.read()
    got = hashlib.sha256(archive).hexdigest()
    if got != pin(build):
        sys.exit("make-dxvk-part: tệp DXVK sai SHA-256: %s, pins.txt ghi %s" % (got, pin(build)))
    os.makedirs(OUT, exist_ok=True)
    out = os.path.join(OUT, build["name"] + ".wcp")
    write(package(archive, build), out)
    with open(out, "rb") as f:
        data = f.read()
    print("%s\n%d byte, SHA-256 %s" % (out, len(data), hashlib.sha256(data).hexdigest()))


if __name__ == "__main__":
    main(sys.argv)
