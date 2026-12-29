#!/usr/bin/env bash
# AGVN Player - the licenses of EasyRPG Player and of every library linked into libeasyrpg.so, in one text file for
# the app's "Giấy phép mã nguồn mở" screen. Usage: licenses.sh <the build's source dir> <output file>
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail
SRC="$1"
OUT="$2"

# name | what it is | license | files (relative to the source dir)
ENTRIES=(
"EasyRPG Player 0.8.2|RPG Maker 2000/2003 engine (https://github.com/EasyRPG/Player), with AGVN's patch|GPL-3.0-or-later|player/COPYING"
"FMMidi (in EasyRPG Player)|YM2608 FM synthesizer, Copyright (c) 2003-2006 yuno (Yoshio Uno)|BSD-3-Clause|"
"dr_wav (in EasyRPG Player)|WAV reader, Copyright (c) David Reid|public domain or MIT-0|"
"Shinonome, Baekmuk, WenQuanYi and ttyp0 fonts (in EasyRPG Player)|the built-in fonts: Shinonome public domain; WenQuanYi GPL-2.0-or-later with the font exception; Baekmuk and ttyp0 below|see each|player/resources/shinonome/korean/COPYING player/resources/ttyp0/LICENSE"
"liblcf 0.8.2|reads RPG Maker 2000/2003 game data (https://github.com/EasyRPG/liblcf)|MIT|liblcf/COPYING"
"inih r62|.ini files|BSD-3-Clause|inih/LICENSE.txt"
"ICU 77.1|the code pages games were written in|Unicode License V3; third-party parts in the same file|icu/LICENSE"
"SDL 2.28.1|window, input, sound output, OpenGL ES|zlib|sdl2/LICENSE.txt"
"pixman 0.46.4|pixel operations|MIT|pixman/COPYING"
"libpng 1.6.50|PNG images|libpng License v2|libpng/LICENSE"
"FreeType 2.14.3|fonts of a game|FreeType License (FTL)|freetype/LICENSE.TXT freetype/docs/FTL.TXT"
"{fmt} 11.2.0|text formatting|MIT|fmt/LICENSE"
"libogg 1.3.6, libvorbis 1.3.7|Ogg Vorbis music|BSD-3-Clause|ogg/COPYING vorbis/COPYING"
"mpg123 1.33.3|MP3 music (libmpg123)|LGPL-2.1|mpg123/COPYING"
"FluidLite|MIDI music with a sound font|LGPL-2.1-or-later|fluidlite/LICENSE"
"speexdsp 1.2.1|its resampler|BSD-3-Clause|speexdsp/COPYING"
)

{
    echo "RPG Maker 2000/2003 (\"Chạy nhẹ\"): EasyRPG Player and the libraries in libeasyrpg.so"
    echo "Source code and build script: scripts/agvn/easyrpg in the AGVN Player repository, at the tag of this release."
    echo "EasyRPG Player's own list of the third-party software and resources in it:"
    echo
    sed -n '/^### 3rd party software/,/^\[liblcf\]/p' "$SRC/player/README.md" | sed '$d'
    for entry in "${ENTRIES[@]}"; do
        IFS='|' read -r name what license files <<< "$entry"
        echo "------------------------------------------------------------------------"
        echo "$name - $what"
        echo "License: $license"
        for f in $files; do
            [ -f "$SRC/$f" ] || { echo "[AGVN easyrpg] LỖI: thiếu $f" >&2; exit 1; }
            echo
            cat "$SRC/$f"
        done
        echo
    done
} > "$OUT"
echo "[AGVN easyrpg] $(basename "$OUT"): ${#ENTRIES[@]} thành phần"
