#!/usr/bin/env bash
# AGVN Player - the licenses of the KiriKiri engine and of every library linked into libkrkr2yuri.so, in one text file
# for the app's "Giấy phép mã nguồn mở" screen. Usage: licenses.sh <the build's source dir> <output file>
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail
SRC="$1"
OUT="$2"
CL=cocos2d-x/licenses

# name | what it is | license | files (relative to the source dir)
ENTRIES=(
"Kirikiroid2Yuri 1.4.0beta|KiriKiri 2 / KiriKiri Z engine for Android (https://github.com/YuriSizuku/Kirikiroid2Yuri, from zeas2/Kirikiroid2 and the Kirikiri Z project), with AGVN's patch|Kirikiri Z license (3-clause BSD style); its movie player comes from Kodi, GPL-2.0-or-later|krkr2/LICENSE"
"cocos2d-x 3.17.2|window, drawing and the engine's own menus|MIT|$CL/LICENSE_cocos2d-x.txt $CL/LICENSE_cocosdenshion.txt"
"Parts inside cocos2d-x|Chipmunk, poly2tri, edtaa3func, kazmath, the PacketVideo MP3 decoder, Tremolo, ConvertUTF, Recast|MIT, BSD, Apache-2.0, zlib and the Unicode license, each as printed below|$CL/LICENSE_chipmunk.txt $CL/LICENSE_Poly2Tri.txt $CL/LICENSE_AA-EDT.txt $CL/LICENSE_Kazmath.txt $CL/LICENSE_pvmp3dec.txt $CL/LICENSE_tremolo.txt $CL/LICENSE_unicode.txt"
"zlib, libpng, libtiff|libraries the cocos2d-x project builds and ships with it (cocos2d-x-3rd-party-libs-bin v3-deps-158)|zlib; libpng; libtiff|$CL/LICENSE_zlib.txt $CL/LICENSE_libpng.txt $CL/LICENSE_libtiff.txt"
"FreeType|fonts; shipped with cocos2d-x as above. Portions of this software are copyright (c) The FreeType Project (www.freetype.org). All rights reserved.|FreeType License (FTL)|"
"libwebp|WebP pictures; shipped with cocos2d-x as above. Copyright (c) 2010, Google Inc. All rights reserved.|BSD-3-Clause|"
"Bullet Physics|shipped with cocos2d-x as above. Copyright (c) 2003-2014 Erwin Coumans, http://bulletphysics.org|zlib|"
"FFmpeg 3.3 (zeas2/ffmpeg)|movies and sound in games; built without --enable-gpl and without --enable-nonfree|LGPL-2.1-or-later|ffmpeg/LICENSE.md ffmpeg/COPYING.LGPLv2.1"
"OpenCV 4.7.0|scaling, blurring and warping pictures (core and imgproc only)|Apache-2.0|opencv/LICENSE"
"SDL 2.0.14|sound output and threads|zlib|sdl2/COPYING.txt"
"oboe 1.7.0|sound output|Apache-2.0|oboe/LICENSE"
"OpenAL Soft 1.23.0|sound output|LGPL-2.0-or-later|openal/COPYING"
"libogg 1.3.5, libvorbis 1.3.7|Ogg Vorbis sound|BSD-3-Clause|ogg/COPYING vorbis/COPYING"
"opus 1.3.1, opusfile 0.12|Opus sound|BSD-3-Clause|opus/COPYING opusfile/COPYING"
"libjpeg-turbo 2.1.5.1|JPEG pictures|IJG, BSD-3-Clause and zlib|jpeg/LICENSE.md jpeg/README.ijg"
"libarchive 3.6.2|zip, tar and RAR archives|BSD-2-Clause|libarchive/COPYING"
"lz4 1.9.4|packing of picture caches|BSD-2-Clause|lz4/lib/LICENSE"
"p7zip 16.02 (7za)|7z archives. This build has no RAR code|LGPL-2.1-or-later; the 7z reader in C is public domain|p7zip/DOC/License.txt p7zip/DOC/copying.txt"
"Oniguruma (krkrz/oniguruma)|regular expressions of TJS scripts|BSD-2-Clause|oniguruma/COPYING"
"Droid Sans Fallback|the engine's font (assets/agvn/krkr2/DroidSansFallback.ttf), from the Android Open Source Project. Copyright (c) Google Inc.|Apache-2.0, printed above under OpenCV and oboe|"
)

{
    echo "KiriKiri (\"Chạy nhẹ\"): the Kirikiroid2 engine and the libraries in libkrkr2yuri.so"
    echo "Source code and build script: scripts/agvn/kirikiri in the AGVN Player repository, at the tag of this release."
    echo "AGVN's changes to the engine: scripts/agvn/kirikiri/patches. The Java classes it calls: app/src/krkr2."
    echo
    for entry in "${ENTRIES[@]}"; do
        IFS='|' read -r name what license files <<< "$entry"
        echo "------------------------------------------------------------------------"
        echo "$name - $what"
        echo "License: $license"
        for f in $files; do
            [ -f "$SRC/$f" ] || { echo "[AGVN krkr2] LỖI: thiếu $f" >&2; exit 1; }
            echo
            sed 's/\r$//' "$SRC/$f"
        done
        echo
    done
} > "$OUT"
echo "[AGVN krkr2] $(basename "$OUT"): ${#ENTRIES[@]} thành phần"
