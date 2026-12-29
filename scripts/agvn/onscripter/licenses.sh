#!/usr/bin/env bash
# AGVN Player - the licenses of OnscripterYuri and of every library linked into libonsyuri.so, in one text file that goes
# with it. Usage: licenses.sh <the build's source dir> <output file>
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail
SRC="$1"
OUT="$2"

# name | what it is | license | files (relative to the source dir)
ENTRIES=(
"OnscripterYuri 0.7.7beta|NScripter engine (https://github.com/YuriSizuku/OnscripterYuri), by Ogapee, jh10001 and yurisizuku|GPL-2.0-or-later|onsyuri/LICENSE"
"SDL 2.28.1|window, input, sound output, OpenGL ES|zlib|sdl2/LICENSE.txt"
"SDL_image 2.6.3|pictures (stb_image, public domain or MIT)|zlib|sdl2_image/LICENSE.txt"
"SDL_ttf 2.20.2|letters|zlib|sdl2_ttf/LICENSE.txt"
"SDL_mixer 2.6.3|music and voices (dr_mp3, stb_vorbis: public domain or MIT)|zlib|sdl2_mixer/LICENSE.txt"
"FreeType 2.14.3|fonts|FreeType License (FTL)|freetype/LICENSE.TXT freetype/docs/FTL.TXT"
"libjpeg-turbo 3.1.2|JPEG pictures; this software is based in part on the work of the Independent JPEG Group|IJG and BSD-3-Clause|jpeg/LICENSE.md jpeg/README.ijg"
"bzip2 1.0.8|packed files of a game|bzip2 license|bzip2/LICENSE"
"Lua 5.4.8|scripts of a game|MIT|lua/lua.h"
)
{
    echo "NScripter (\"Chạy nhẹ\"): OnscripterYuri and the libraries in libonsyuri.so"
    echo "Source code and build script: scripts/agvn/onscripter in the AGVN Player repository, at the tag of this release."
    for entry in "${ENTRIES[@]}"; do
        IFS='|' read -r name what license files <<< "$entry"
        echo "------------------------------------------------------------------------"
        echo "$name - $what"
        echo "License: $license"
        for f in $files; do
            [ -f "$SRC/$f" ] || { echo "[AGVN onscripter] LỖI: thiếu $f" >&2; exit 1; }
            echo
            case "$f" in */lua.h) sed -n '/^\* Copyright (C)/,/^\*\*\*/p' "$SRC/$f";; *) cat "$SRC/$f";; esac
        done
        echo
    done
} > "$OUT"
echo "[AGVN onscripter] $(basename "$OUT"): ${#ENTRIES[@]} thành phần"
