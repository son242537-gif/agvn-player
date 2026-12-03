#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Makes the recipe the app unpacks the official RTP of RPG Maker 2000 or 2003 with (agvn/AgvnRtpUnpack.java).

These two RTPs are NSIS installers that are not "solid": after the installer's own header, every file is a block of
its own, a 4-byte length (top bit set: packed with LZMA, else stored as it is) and the data. The app does not read
the installer's tables: for the one file the maker publishes, checked by SHA-256 before it is used, this script
writes down where each file's block lies. It finds the blocks by walking them, and their names by unpacking the
installer with 7-Zip and matching every block's content, so each line of a recipe has been checked byte for byte.
The license the installer shows on its first page is written out too: the app shows it before any download.

Usage: make-nsis-recipe.py <id> <RTP folder name> <download> [<file inside the download>] <out.txt> <license.txt>
  id and folder name: 2000 or 2003; the download: the file from https://assets.rpgmakerweb.com/ as it is; the file
  inside: for a .zip, the installer in it.
Needs 7z (p7zip-full). Nothing of the download is run.
"""
import hashlib
import lzma
import os
import struct
import subprocess
import sys
import tempfile
import zipfile
import zlib

MARK = b"\xef\xbe\xad\xdeNullsoftInst"
# What the app has no use for: the installer's own pages and plug-ins, its icon and its uninstaller
SKIP_DIRS = ("$PLUGINSDIR",)
SKIP_ENDS = (".dll", ".exe", ".ico", ".ini")


def unpack(block):
    """A packed block: one byte of LZMA properties, the dictionary size, then the stream with its end mark."""
    props, dict_size = block[0], struct.unpack_from("<I", block, 1)[0]
    filters = [{"id": lzma.FILTER_LZMA1, "lc": props % 9, "lp": props // 9 % 5, "pb": props // 45,
                "dict_size": dict_size}]
    decoder = lzma.LZMADecompressor(lzma.FORMAT_RAW, filters=filters)
    out = decoder.decompress(block[5:])
    if not decoder.eof or decoder.unused_data:
        sys.exit("a block does not end with its LZMA end mark")
    return out, props, dict_size


def main(argv):
    rtp_id, name, download = argv[1], argv[2], argv[3]
    inside = argv[4] if len(argv) > 6 else ""
    out, license_out = argv[-2], argv[-1]
    raw = open(download, "rb").read()
    work = tempfile.mkdtemp(prefix="agvn-rtp-")
    if inside:
        with zipfile.ZipFile(download) as z:
            data = z.read(inside)
        setup = os.path.join(work, "setup.bin")  # not named .exe: it is only ever read
        open(setup, "wb").write(data)
    else:
        data, setup = raw, download

    # the installer's own header follows its program part, on a 512-byte boundary (the uninstaller packed inside
    # has such a mark of its own, further on)
    at = data.find(MARK) - 4
    if at < 0 or at % 512:
        sys.exit("no NSIS header where one is expected")
    header_size, following = struct.unpack_from("<ii", data, at + 20)
    word = struct.unpack_from("<I", data, at + 28)[0]
    if not word & 0x80000000:
        sys.exit("the installer's header is not packed: another kind of NSIS installer")
    header, props, dict_size = unpack(data[at + 32:at + 32 + (word & 0x7fffffff)])
    if len(header) != header_size:
        sys.exit("the header is %d bytes, not %d" % (len(header), header_size))
    text = header.decode("latin-1")
    i = text.find("End User License Agreement")
    if i < 0:
        sys.exit("no license in the installer")
    license_text = text[text.rfind("\0", 0, i) + 1:text.find("\0", i)].replace("\r\n", "\n")
    # the installer's own mark before the text (what kind of text it is) is no part of the license
    license_text = "".join(c for c in license_text if c >= " " or c in "\n\t").strip()

    ref = os.path.join(work, "ref")
    subprocess.check_call(["7z", "x", "-y", "-bso0", "-bsp0", "-o" + ref, setup])
    names = {}  # content -> the paths that have it (NSIS keeps equal files once)
    for root, _, files in os.walk(ref):
        for f in sorted(files):
            path = os.path.relpath(os.path.join(root, f), ref).replace(os.sep, "/")
            if path.split("/")[0] in SKIP_DIRS or path.lower().endswith(SKIP_ENDS):
                continue
            names.setdefault(hashlib.sha256(open(os.path.join(root, f), "rb").read()).digest(), []).append(path)

    items, pos, end = [], at + 32 + (word & 0x7fffffff), at + following
    while pos + 4 <= end:
        word = struct.unpack_from("<I", data, pos)[0]
        stored = word & 0x7fffffff
        block = data[pos + 4:pos + 4 + stored]
        if len(block) != stored:
            break  # the checksum the installer ends with
        if word & 0x80000000:
            content, block_props, block_dict = unpack(block)
            if (block_props, block_dict) != (props, dict_size):
                sys.exit("a block with other LZMA properties at %d" % pos)
        else:
            content = block
        paths = names.pop(hashlib.sha256(content).digest(), [])
        if len(paths) > 1:
            # the app reads a block once, into one file (AgvnRtpBlocks, AgvnRtpRecipe refuses an offset twice)
            sys.exit("one block is several files, which the app cannot unpack: %s" % paths)
        for path in paths:
            items.append((pos, len(content), zlib.crc32(content), path))
        pos += 4 + stored
    if names:
        sys.exit("7-Zip unpacked files no block holds: %s" % sorted(sum(names.values(), []))[:5])
    if not items:
        sys.exit("no files found")

    with open(out, "w", encoding="utf-8", newline="\n") as f:
        f.write("# AGVN Player: where the files of an official RPG Maker RTP lie in its installer (NSIS, one block a\n")
        f.write("# file). Made by scripts/agvn/rtp/make-nsis-recipe.py; every line checked against 7-Zip's output.\n")
        f.write("id=%s\nname=%s\nkind=nsis\nfile=%s\nsize=%d\nsha256=%s\nentry=%s\n" % (
            rtp_id, name, os.path.basename(download), len(raw), hashlib.sha256(raw).hexdigest(), inside))
        f.write("props=%d\ndict=%d\nstream=%d\nbytes=%d\ncount=%d\n" % (
            props, dict_size, len(data), sum(i[1] for i in items), len(items)))
        for offset, size, crc, path in items:
            f.write("%d\t%d\t%08x\t%s\n" % (offset, size, crc, path))
    with open(license_out, "w", encoding="utf-8", newline="\n") as f:
        f.write("Source: the license page of the maker's installer %s (https://assets.rpgmakerweb.com/)\n\n%s\n" % (
            os.path.basename(download), license_text))
    print("%s: %d files, %d bytes, from blocks of %s" % (out, len(items), sum(i[1] for i in items),
                                                         os.path.basename(download)))


if __name__ == "__main__":
    if len(sys.argv) not in (6, 7):
        sys.exit(__doc__)
    main(sys.argv)
