#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Usage: pack-part.py <out.zip> <file>...     the files at the top of a zip, the same zip each time; says its size and SHA-256."""
import hashlib
import os
import sys
import zipfile


def pack(out, files):
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for path in files:
            with open(path, "rb") as f:
                z.writestr(zipfile.ZipInfo(os.path.basename(path)), f.read(), zipfile.ZIP_DEFLATED)  # no time
    with open(out, "rb") as f:
        data = f.read()
    print("%s\n%d byte, SHA-256 %s" % (out, len(data), hashlib.sha256(data).hexdigest()))


if __name__ == "__main__":
    pack(sys.argv[1], sys.argv[2:])
