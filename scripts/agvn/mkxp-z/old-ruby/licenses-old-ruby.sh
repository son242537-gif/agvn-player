#!/usr/bin/env bash
# AGVN Player - the license of the Ruby inside libmkxp-z-19.so or libmkxp-z-18.so, as a text file for the app's "Giấy
# phép mã nguồn mở" screen. Everything else in those libraries is what libmkxp-z.so has (mkxp-z-license.txt).
# Usage: licenses-old-ruby.sh <1.9|1.8> <Ruby source dir> <output file>
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail
V="$1"; SRC="$2"; OUT="$3"
case "$V" in
    1.9) NAME="Ruby 1.9.3-p551"; FILES="COPYING BSDL LEGAL"
        TERMS="Ruby License or BSD-2-Clause; third-party parts in LEGAL" ;;
    1.8) NAME="Ruby 1.8.7-p374"; FILES="COPYING LEGAL LGPL"
        TERMS="Ruby License (the conditions in COPYING); regex.c under LGPL-2.1; other parts in LEGAL" ;;
    *) echo "[AGVN mkxp-z] LỖI: licenses-old-ruby.sh 1.9|1.8 <nguồn Ruby> <tệp ra>" >&2; exit 1 ;;
esac
{
    echo "RPG Maker XP/VX/VX Ace (\"Chạy nhẹ\") with $NAME: libmkxp-z-${V/./}.so"
    echo "This library is mkxp-z and the libraries of libmkxp-z.so (see their licenses there), with $NAME as the Ruby"
    echo "that runs the game's scripts. The Ruby is the official release from cache.ruby-lang.org with AGVN's changes:"
    echo "scripts/agvn/mkxp-z/old-ruby in the AGVN Player repository, at the tag of this release."
    echo
    echo "------------------------------------------------------------------------"
    echo "$NAME - the Ruby that runs the game's scripts"
    echo "License: $TERMS"
    for f in $FILES; do
        [ -f "$SRC/$f" ] || { echo "[AGVN mkxp-z] LỖI: thiếu $SRC/$f" >&2; exit 1; }
        echo
        cat "$SRC/$f"
    done
} > "$OUT"
echo "[AGVN mkxp-z] $(basename "$OUT"): giấy phép của $NAME"
