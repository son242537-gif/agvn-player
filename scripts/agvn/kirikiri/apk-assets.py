#!/usr/bin/env python3
# AGVN Player - takes the engine's own files (assets/) out of the fork's released APK: the screens of its menus
# (ui/*.csb, made from project/ui in the fork's repository with Cocos Studio, which only runs on a PC), pictures,
# texts and the font. Run with python3 -I; the APK is read as a ZIP archive, nothing in it is run.
# Usage: apk-assets.py <apk> <output folder>
# Copyright (c) 2026 agvn.io - MIT License.
import os
import sys
import zipfile

# every name under assets/ must be one of these kinds of file: data, never code
KINDS = (".csb", ".png", ".jpg", ".xml", ".plist", ".ttf", ".cur", ".json", ".txt", ".tjs", ".fnt")
LIMIT = 16 << 20  # no file of the engine is near this size


def main(apk, out):
    count = 0
    with zipfile.ZipFile(apk) as z:
        for info in z.infolist():
            name = info.filename
            if not name.startswith("assets/") or name.endswith("/"):
                continue
            rel = name[len("assets/"):]
            parts = rel.split("/")
            if not rel or any(p in ("", ".", "..") for p in parts) or "\\" in rel or rel.startswith("/"):
                sys.exit("apk-assets: tên tệp lạ trong APK: %r" % name)
            if not rel.lower().endswith(KINDS):
                sys.exit("apk-assets: loại tệp không mong đợi trong assets: %r" % name)
            if info.file_size > LIMIT:
                sys.exit("apk-assets: tệp quá lớn: %r" % name)
            target = os.path.join(out, *parts)
            os.makedirs(os.path.dirname(target), exist_ok=True)
            with z.open(info) as src, open(target, "wb") as dst:
                dst.write(src.read(LIMIT + 1))
            count += 1
    if count < 50:
        sys.exit("apk-assets: chỉ thấy %d tệp trong assets" % count)
    print("apk-assets: %d tệp" % count)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        sys.exit(__doc__ or "usage: apk-assets.py <apk> <output folder>")
    main(sys.argv[1], sys.argv[2])
