#!/usr/bin/env bash
# AGVN Player - the KiriKiri (krkr2, KAG) engine for Android arm64, from YuriSizuku/Kirikiroid2Yuri: the runner of
# visual novels made with KiriKiri 2 / KiriKiri Z ("Chạy nhẹ", docs/agvn/kirikiri.md).
# Output:
#   app/src/main/jniLibs/arm64-v8a/libkrkr2yuri.so   stripped; its SHA-256 goes into scripts/agvn/pins.txt by hand
#   app/src/main/assets/agvn/krkr2/                  the engine's own screens, pictures, texts and font
#   app/src/main/assets/agvn/krkr2-license.txt       the licenses of everything inside the library
# Inputs are pinned in scripts/agvn/kirikiri/sources.lock: git sources by commit, release files by SHA-256. AGVN's
# changes are scripts/agvn/kirikiri/patches. Linux x86_64 only (the cloud container or WSL); about 45 minutes and
# 3 GB the first time. See scripts/agvn/kirikiri/README.md.
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/kirikiri"
LOCK="$HERE/sources.lock"
WORK="${AGVN_KRKR2_WORK:-$ROOT/build/agvn-krkr2}"
SRC="$WORK/src"; DL="$WORK/dl"; B="$WORK/b"; PREFIX="$WORK/prefix"; STAMPS="$WORK/stamps"; OUT="$WORK/out"
log() { echo "[AGVN krkr2] $*"; }
fail() { echo "[AGVN krkr2] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { print $2; exit }' "$LOCK"; }

NDK_VERSION=$(lock ndk); API=$(lock api)
NDK="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64"
JOBS=$(nproc)

# --- 0. tools ------------------------------------------------------------------------------------------------------
for t in git python3 ninja cmake patch make curl sha256sum tar strings; do
    command -v "$t" > /dev/null \
        || fail "thiếu $t. Cài: apt-get install -y git python3 ninja-build cmake patch make curl binutils"
done
[ -x "$TC/bin/clang" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
mkdir -p "$SRC" "$DL" "$B" "$PREFIX/lib" "$PREFIX/include" "$STAMPS" "$OUT"

# --- 1. sources at their pins --------------------------------------------------------------------------------------
fetch() { # fetch <name> <repo> <commit> <git fetch options...>: the commit alone, checked out clean when it changed
    local name=$1 where=$2 pin=$3; shift 3
    [ -d "$SRC/$name/.git" ] || { git init -q "$SRC/$name" && git -C "$SRC/$name" remote add origin "$where"; }
    [ "$(git -C "$SRC/$name" rev-parse -q --verify HEAD 2> /dev/null)" = "$pin" ] && return 1
    log "lấy $name"
    git -C "$SRC/$name" fetch -q --depth 1 "$@" origin "$pin" || fail "không lấy được $name ($where)"
    rm -f "$STAMPS/$name"
    return 0
}
while read -r kind name a b c _; do
    case "$kind" in
        git)
            if fetch "$name" "$a" "$b"; then
                git -C "$SRC/$name" checkout -q --force "$b" && git -C "$SRC/$name" clean -qfdx
            fi;;
        part) # the files outside "prebuilt", and the Android arm64 libraries: 70 MB of a repository of over 1 GB
            if fetch "$name" "$a" "$b" --filter=blob:none; then
                git -C "$SRC/$name" ls-tree -r "$b" | awk -F'\t' '
                    $2 ~ /^(spidermonkey\/include|fbx-conv|win32-specific|win10-specific)\// { next }
                    $2 !~ /\/prebuilt\// || $2 ~ /\/prebuilt\/android\/arm64-v8a\// || $2 ~ /CMakeLists\.txt$/ {
                        split($1, f, " "); print f[3] "\t" $2 }' > "$WORK/part-$name.txt"
                # the files in one request; left to itself git would ask for them one by one
                cut -f1 "$WORK/part-$name.txt" | git -C "$SRC/$name" -c fetch.negotiationAlgorithm=noop fetch -q \
                    origin --no-tags --no-write-fetch-head --recurse-submodules=no --filter=blob:none --stdin \
                    || fail "không lấy được tệp của $name"
                cut -f2 "$WORK/part-$name.txt" > "$WORK/part-$name-paths.txt"
                git -C "$SRC/$name" update-ref HEAD "$b"
                git -C "$SRC/$name" checkout -q "$b" "--pathspec-from-file=$WORK/part-$name-paths.txt" \
                    || fail "không lấy được tệp của $name"
            fi;;
        url)
            file="$DL/$name/$a"
            mkdir -p "$DL/$name" # each download in a folder of its own; nothing downloaded is run
            [ -s "$file" ] || curl -sSfL --retry 3 -o "$file" "$b" || fail "không tải được $b"
            [ "$(sha256sum "$file" | cut -c1-64)" = "$c" ] || fail "$a không khớp SHA-256 trong sources.lock"
            if [ "$name" != apk ] && [ ! -f "$STAMPS/unpacked-$name-$c" ]; then
                rm -rf "$SRC/$name" && mkdir -p "$SRC/$name"
                tar -xf "$file" -C "$SRC/$name" --strip-components=1
                rm -f "$STAMPS/$name" "$STAMPS"/unpacked-"$name"-* && touch "$STAMPS/unpacked-$name-$c"
            fi;;
    esac
done < <(grep -E '^(git|part|url) ' "$LOCK")

# AGVN's changes to the engine. One of the fork's build files has Windows line ends; the patches are made against it
# with Unix ones, because git would rewrite them inside a committed patch.
if [ ! -f "$STAMPS/krkr2" ]; then
    sed -i 's/\r$//' "$SRC/krkr2/src/core/CMakeLists.txt"
    for p in "$HERE"/patches/*.patch; do
        patch -d "$SRC/krkr2" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$p" \
            || fail "không áp được $(basename "$p")"
    done
    # thirdparty/port is where the engine's build looks for cocos2d-x
    mkdir -p "$SRC/krkr2/thirdparty" && ln -sfn "$SRC" "$SRC/krkr2/thirdparty/port"
    rm -rf "$B/krkr2" && touch "$STAMPS/krkr2"
fi

# --- 2. the libraries ----------------------------------------------------------------------------------------------
# shellcheck source=/dev/null
. "$HERE/deps.sh"
[ "${AGVN_KRKR2_ONLY:-}" = deps ] && { log "xong phần thư viện"; exit 0; }

# --- 3. the engine -------------------------------------------------------------------------------------------------
# -Bsymbolic: FFmpeg's arm64 routines name its own tables directly, which a library allows only for names bound
# inside it (FFmpeg links its own libraries this way).
log "dựng engine"
cmake -S "$SRC/krkr2" -B "$B/krkr2" -G Ninja "-DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI=arm64-v8a "-DANDROID_PLATFORM=android-$API" -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=MinSizeRel \
    "-DCMAKE_CXX_FLAGS=-frtti -fexceptions -fsigned-char" -DCMAKE_C_FLAGS=-fsigned-char \
    "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-Bsymbolic" "-DPORTBUILD_PATH=$PREFIX" > "$B/krkr2.log" 2>&1 \
    || fail "cmake engine (xem $B/krkr2.log)"
cmake --build "$B/krkr2" -j "$JOBS" >> "$B/krkr2.log" 2>&1 || fail "dựng engine (xem $B/krkr2.log)"

# --- 4. the outputs, checked ---------------------------------------------------------------------------------------
SO="$OUT/libkrkr2yuri.so"
"$TC/bin/llvm-strip" -o "$SO" "$B/krkr2/libkrkr2yuri.so"
# shellcheck source=/dev/null
. "$HERE/check.sh"
rm -rf "$OUT/assets" && mkdir -p "$OUT/assets"
python3 -I "$HERE/apk-assets.py" "$DL/apk/$(awk '$1 == "url" && $2 == "apk" { print $3 }' "$LOCK")" "$OUT/assets" \
    || fail "không lấy được assets của engine"
# AGVN's own files on top: the Vietnamese texts of the engine's menus (assets/locale/vi_vn.xml)
cp -a "$HERE/assets/." "$OUT/assets/"
# into the app; app/agvn-krkr2.gradle checks the library against the pin at every build
APP="$ROOT/app/src/main"
cp -f "$SO" "$APP/jniLibs/arm64-v8a/libkrkr2yuri.so"
rm -rf "$APP/assets/agvn/krkr2" && cp -a "$OUT/assets" "$APP/assets/agvn/krkr2"
bash "$HERE/licenses.sh" "$SRC" "$APP/assets/agvn/krkr2-license.txt"
SUM=$(sha256sum "$SO" | cut -c1-64)
log "xong: libkrkr2yuri.so ($(stat -c %s "$SO") byte), $(find "$OUT/assets" -type f | wc -l) tệp assets"
if grep -qx "krkr2_so_sha256=$SUM" "$ROOT/scripts/agvn/pins.txt"; then
    log "thư viện khớp krkr2_so_sha256 trong scripts/agvn/pins.txt"
else
    log "THƯ VIỆN ĐÃ ĐỔI: ghi krkr2_so_sha256=$SUM vào scripts/agvn/pins.txt rồi commit cùng thư viện"
fi
