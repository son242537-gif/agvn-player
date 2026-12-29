#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the zip the app downloads for WOLF RPG games on "Chạy nhẹ" (agvn/AgvnWolfWeb.java) out of wolf-web 0.9.5's own
archive (github.com/retrom-project/wolf-web, MPL 2.0): the app unpacks zips only. Every file goes in as it is, the source
and the licences too, but for the MIDI sound font (GPL 2.0) and its licence: the app has a sound font of its own. Nothing
of it is run.

Usage: make-wolf-part.py <wolf-web.tar.gz>     the file of release v0.9.5 (22.9 MB); its SHA-256 is in pins.txt
Output: app/agvn-downloads/wolf-web-0.9.5.zip, with the size and the SHA-256 AgvnWolfWeb.PART needs. The steps:
docs/agvn/thanh-phan-tai-khi-can.md, "wolf-web 0.9.5".
"""
import hashlib
import io
import os
import re
import sys
import tarfile
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
OUT = os.path.join(ROOT, "app", "agvn-downloads", "wolf-web-0.9.5.zip")
# what the page asks for (assets/agvn/wolf.html and the engine itself), and what has to go with it
NEEDED = ("wolf.mjs", "wolf-worker.mjs", "audio-worklet.mjs", "wolf_bg.wasm", "wolf-ogv.wasm", "font.ttf",
          "LICENSE", "FONT-OFL.txt", "THIRD-PARTY-NOTICES.md", "wolf-source.tar.gz")
LEFT_OUT = ("soundfont.sf2", "SOUNDFONT-GPL-2.0.txt")


def pin():
    with open(os.path.join(ROOT, "scripts", "agvn", "pins.txt"), encoding="utf-8") as f:
        return re.search(r"(?m)^wolf_web_tar_sha256=(\w+)", f.read()).group(1)


def room():
    """The room the app keeps for the unpacked files."""
    with open(os.path.join(ROOT, "app/src/main/java/com/winlator/cmod/agvn/AgvnWolfWeb.java"), encoding="utf-8") as f:
        return int(re.search(r"(\d+)L << 20", f.read()).group(1)) << 20


def package(archive):
    """The files of the archive, {name: bytes}."""
    with tarfile.open(fileobj=io.BytesIO(archive), mode="r:gz") as tar:
        files = {os.path.normpath(m.name).replace("\\", "/"): tar.extractfile(m).read() for m in tar.getmembers() if m.isfile()}
    files = {name: data for name, data in files.items() if name not in LEFT_OUT}
    missing = [name for name in NEEDED if name not in files]
    if missing:
        sys.exit("make-wolf-part: gói thiếu " + ", ".join(missing))
    if sum(map(len, files.values())) > room():
        sys.exit("make-wolf-part: giải nén ra lớn hơn chỗ ghi trong AgvnWolfWeb.WEB")
    return files


def write(files, out):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for name in sorted(files):
            z.writestr(zipfile.ZipInfo(name), files[name], zipfile.ZIP_DEFLATED)  # no time: the same zip each time


def main(argv):
    if len(argv) != 2:
        sys.exit(__doc__)
    with open(argv[1], "rb") as f:
        archive = f.read()
    got = hashlib.sha256(archive).hexdigest()
    if got != pin():
        sys.exit("make-wolf-part: tệp wolf-web sai SHA-256: %s, pins.txt ghi %s" % (got, pin()))
    files = package(archive)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    write(files, OUT)
    with open(OUT, "rb") as f:
        data = f.read()
    print("%s\n%d byte, SHA-256 %s" % (OUT, len(data), hashlib.sha256(data).hexdigest()))


if __name__ == "__main__":
    main(sys.argv)
