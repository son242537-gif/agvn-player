#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the recipe the app unpacks an official RPG Maker run-time package (RTP) with (agvn/AgvnRtpUnpack.java).

The RTPs of RPG Maker XP, VX and VX Ace are Inno Setup installers, of three versions of its format. Each keeps all
its files in one LZMA stream. The app does not read the installer's own tables: for the one file the maker
publishes, checked by SHA-256 before it is used, this script writes down where each of its files lies in that
stream. It finds that out by unpacking the installer with innoextract and looking each file up in the stream, so
every line of a recipe has been checked against innoextract's output, byte for byte.

Usage: make-recipe.py <id> <RTP folder name> <download> [<file inside the download>] <out.txt>
  id: xp, vx or ace; the download: the file from https://assets.rpgmakerweb.com/ as it is; the file inside: for a
  .zip, the entry that holds the data ("RPGVX_RTP/Setup.exe", "RTP100/Setup-1.bin") and, after a comma, the
  installer to give innoextract when that is another entry ("RTP100/Setup.exe").
Needs innoextract. Nothing of the download is run.
"""
import hashlib
import lzma
import os
import subprocess
import sys
import tempfile
import zipfile
import zlib

MAGIC = b"zlb\x1a"
# What the app has no use for: the Windows libraries of RPG Maker's own player, and the installer's icon
SKIP = (".dll", ".exe", ".ico")


def main(argv):
    rtp_id, name, download = argv[1], argv[2], argv[3]
    inside = argv[4] if len(argv) > 5 else ""
    out = argv[-1]
    data_entry, _, setup_entry = inside.partition(",")
    raw = open(download, "rb").read()
    work = tempfile.mkdtemp(prefix="agvn-rtp-")

    if download.lower().endswith(".zip"):
        with zipfile.ZipFile(download) as z:
            z.extractall(work)
        data = open(os.path.join(work, data_entry), "rb").read()
        setup = os.path.join(work, setup_entry or data_entry)
    else:
        data, setup = raw, download

    chunks = [i for i in range(len(data)) if data.startswith(MAGIC, i)] if len(data) < (1 << 26) else None
    at = data.find(MAGIC)
    if at < 0 or data.find(MAGIC, at + 4) >= 0 and chunks is not None and len(chunks) != 1:
        sys.exit("expected one data chunk, found %s" % (chunks,))

    props, dict_size = data[at + 4], int.from_bytes(data[at + 5:at + 9], "little")
    filters = [{"id": lzma.FILTER_LZMA1, "lc": props % 9, "lp": props // 9 % 5, "pb": props // 45,
                "dict_size": dict_size}]
    stream = lzma.LZMADecompressor(lzma.FORMAT_RAW, filters=filters).decompress(data[at + 9:])

    ref = os.path.join(work, "ref")
    subprocess.check_call(["innoextract", "-s", "-d", ref, setup])
    files = []
    for root, _, names in os.walk(os.path.join(ref, "app")):
        for n in names:
            path = os.path.join(root, n)
            rel = os.path.relpath(path, os.path.join(ref, "app")).replace(os.sep, "/")
            if not rel.lower().endswith(SKIP):
                files.append((rel, open(path, "rb").read()))

    lines, end = [], 0
    for rel, content in sorted(files):
        offset = stream.find(content, end) if content else end
        if offset < 0:
            offset = stream.find(content)  # the installer keeps its files in an order of its own
        if offset < 0:
            sys.exit("not found in the stream: " + rel)
        end = offset + len(content)
        lines.append((offset, len(content), zlib.crc32(content) & 0xffffffff, rel))

    lines.sort()
    need = max(o + s for o, s, _, _ in lines)
    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# AGVN Player: where the files of an official RPG Maker RTP lie in its installer's data stream.\n")
        f.write("# Made by scripts/agvn/rtp/make-recipe.py; every line checked against innoextract's output.\n")
        f.write("id=%s\nname=%s\n" % (rtp_id, name))
        f.write("file=%s\nsize=%d\nsha256=%s\n" % (os.path.basename(download), len(raw), hashlib.sha256(raw).hexdigest()))
        f.write("entry=%s\nchunk=%d\nprops=%d\ndict=%d\n" % (data_entry, at, props, dict_size))
        f.write("stream=%d\nfiles=%d\nbytes=%d\n" % (need, len(lines), sum(s for _, s, _, _ in lines)))
        for offset, size, crc, rel in lines:
            f.write("%d\t%d\t%08x\t%s\n" % (offset, size, crc, rel))
    print("%s: %d files, %d MB, stream read to %d MB of %d MB" % (
        out, len(lines), sum(s for _, s, _, _ in lines) >> 20, need >> 20, len(stream) >> 20))


if __name__ == "__main__":
    main(sys.argv)
