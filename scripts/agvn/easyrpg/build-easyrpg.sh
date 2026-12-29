#!/usr/bin/env bash
# AGVN Player - EasyRPG Player for Android arm64: the RPG Maker 2000/2003 runner ("Chạy nhẹ", docs/agvn/engine-rieng.md).
# Output: app/src/main/jniLibs/arm64-v8a/libeasyrpg.so (stripped) and app/src/main/assets/agvn/easyrpg-license.txt (the
# licenses of everything inside the library).
# Inputs are pinned in scripts/agvn/easyrpg/sources.lock: git sources by commit, release files by SHA-256. AGVN's changes
# are scripts/agvn/easyrpg/patches. Linux x86_64 (the cloud container or WSL), or Windows in Git Bash. See
# scripts/agvn/easyrpg/README.md.
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/easyrpg"
LOCK="$HERE/sources.lock"
WORK="${AGVN_EASYRPG_WORK:-$ROOT/build/agvn-easyrpg}"
OUT_SO="$ROOT/app/src/main/jniLibs/arm64-v8a/libeasyrpg.so"
ASSETS="$ROOT/app/src/main/assets/agvn"
SRC="$WORK/src"; DL="$WORK/dl"; B="$WORK/b"; PREFIX="$WORK/prefix"; STAMPS="$WORK/stamps"
log() { echo "[AGVN easyrpg] $*"; }
fail() { echo "[AGVN easyrpg] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { print $2; exit }' "$LOCK"; }

NDK_VERSION=$(lock ndk); API=$(lock api); MESON_VERSION=$(lock meson)
NDK="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION"
HOST=linux-x86_64 EXE="" VENV_BIN=bin
case "$(uname -s)" in MINGW*|MSYS*) # Git Bash: the CMake and Ninja of the Android SDK, the make of the NDK
    HOST=windows-x86_64 EXE=.exe VENV_BIN=Scripts NDK=$(cygpath -m "$NDK")
    PATH="$(cygpath "$ANDROID_HOME")/cmake/3.22.1/bin:$PATH:$(cygpath "$NDK")/prebuilt/$HOST/bin";;
esac
TC="$NDK/toolchains/llvm/prebuilt/$HOST"
JOBS=$(nproc)
PYTHON="${PYTHON:-python3}"

# --- 0. tools ------------------------------------------------------------------------------------------------------
for t in git "$PYTHON" ninja cmake patch make curl sha256sum tar; do
    command -v "$t" > /dev/null || fail "thiếu $t. Cài: apt-get install -y git python3-venv ninja-build cmake patch make curl"
done
[ -x "$TC/bin/clang$EXE" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
mkdir -p "$SRC" "$DL" "$B" "$PREFIX" "$STAMPS"
MESON="$WORK/venv/$VENV_BIN/meson"
if [ "$("$MESON" --version 2> /dev/null | tr -d '\r')" != "$MESON_VERSION" ]; then
    "$PYTHON" -m venv "$WORK/venv" && "$WORK/venv/$VENV_BIN/pip" install -q "meson==$MESON_VERSION"
fi

# --- 1. sources at their pins --------------------------------------------------------------------------------------
while read -r kind name where pin _; do
    case "$kind" in
        git)
            [ -d "$SRC/$name/.git" ] || { git init -q "$SRC/$name" && git -C "$SRC/$name" remote add origin "$where"; }
            if [ "$(git -C "$SRC/$name" rev-parse -q --verify HEAD 2> /dev/null)" != "$pin" ]; then
                git -C "$SRC/$name" fetch -q --depth 1 origin "$pin"
                rm -f "$STAMPS/$name"
            fi
            git -C "$SRC/$name" config core.autocrlf input # on Windows too, the files as their authors have them
            git -C "$SRC/$name" checkout -q --force "$pin"
            git -C "$SRC/$name" clean -qfdx;;
        url)
            file="$DL/$(basename "$where")"
            [ -s "$file" ] || curl -sSfL --retry 3 -o "$file" "$where" || fail "không tải được $where"
            [ "$(sha256sum "$file" | cut -c1-64)" = "$pin" ] || fail "$(basename "$file") không khớp SHA-256 trong sources.lock"
            if [ ! -f "$STAMPS/unpacked-$name-$pin" ]; then
                rm -rf "$SRC/$name" && mkdir -p "$SRC/$name"
                # --force-local: "C:" is no other computer; without pixman's CI files: links, which Windows refuses
                tar --force-local --exclude=.gitlab-ci.d -xf "$file" -C "$SRC/$name" --strip-components=1
                rm -f "$STAMPS/$name" "$STAMPS"/unpacked-"$name"-* && touch "$STAMPS/unpacked-$name-$pin"
            fi;;
    esac
done < <(grep -E '^(git|url) ' "$LOCK")
SDL_TGZ="$ROOT/app/agvn-downloads/SDL2-2.28.1.tar.gz"
SDL_PIN=$(sed -n 's/^mkxpz_sdl2_sha256=//p' "$ROOT/scripts/agvn/pins.txt")
[ -s "$SDL_TGZ" ] || fail "thiếu $SDL_TGZ (chạy ./gradlew :app:downloadRgssSdl hoặc một lần dựng app)"
[ "$(sha256sum "$SDL_TGZ" | cut -c1-64)" = "$SDL_PIN" ] || fail "SDL2-2.28.1.tar.gz không khớp mkxpz_sdl2_sha256"
if [ ! -f "$STAMPS/unpacked-sdl2-$SDL_PIN" ]; then
    rm -rf "$SRC/sdl2" && mkdir -p "$SRC/sdl2" && tar --force-local -xf "$SDL_TGZ" -C "$SRC/sdl2" --strip-components=1
    patch -d "$SRC/sdl2" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$HERE/sdl2-java-package.patch" \
        || fail "không áp được sdl2-java-package.patch"
    rm -f "$STAMPS/sdl2" && touch "$STAMPS/unpacked-sdl2-$SDL_PIN"
fi
for p in "$HERE"/patches/*.patch; do
    [ -e "$p" ] || continue
    patch -d "$SRC/player" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$p" || fail "không áp được $(basename "$p")"
done

# --- 2. the libraries, static, into $PREFIX ------------------------------------------------------------------------
# no word in the library of the folder or the computer that built it: the same inputs give the same file
SAME="-ffile-prefix-map=$WORK=/agvn-easyrpg -fno-ident"
CM=(-G Ninja "-DCMAKE_C_FLAGS=$SAME" "-DCMAKE_CXX_FLAGS=$SAME"
    "-DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a
    "-DANDROID_PLATFORM=android-$API" -DCMAKE_BUILD_TYPE=Release "-DCMAKE_INSTALL_PREFIX=$PREFIX"
    "-DCMAKE_PREFIX_PATH=$PREFIX" "-DCMAKE_FIND_ROOT_PATH=$PREFIX" -DBUILD_SHARED_LIBS=OFF
    -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DCMAKE_INSTALL_LIBDIR=lib)
lib() { # lib <name> <source dir> <cmake options...>: configures, builds and installs once per pin
    local name=$1 dir=$2; shift 2
    [ -f "$STAMPS/$name" ] && return 0
    log "dựng $name"
    rm -rf "$B/$name"
    cmake -S "$dir" -B "$B/$name" "${CM[@]}" "$@" > "$B/$name.log" 2>&1 || fail "cmake $name (xem $B/$name.log)"
    cmake --build "$B/$name" -j "$JOBS" >> "$B/$name.log" 2>&1 || fail "dựng $name (xem $B/$name.log)"
    cmake --install "$B/$name" >> "$B/$name.log" 2>&1 || fail "cài $name (xem $B/$name.log)"
    touch "$STAMPS/$name"
}
lib fmt "$SRC/fmt" -DFMT_DOC=OFF -DFMT_TEST=OFF
lib libpng "$SRC/libpng" -DPNG_SHARED=OFF -DPNG_TOOLS=OFF -DPNG_TESTS=OFF
lib freetype "$SRC/freetype" -DFT_DISABLE_BZIP2=ON -DFT_DISABLE_BROTLI=ON -DFT_DISABLE_HARFBUZZ=ON -DFT_DISABLE_PNG=ON \
    -DFT_REQUIRE_ZLIB=ON
lib ogg "$SRC/ogg" -DBUILD_TESTING=OFF -DINSTALL_DOCS=OFF
lib vorbis "$SRC/vorbis" -DBUILD_TESTING=OFF
lib fluidlite "$SRC/fluidlite" -DFLUIDLITE_BUILD_STATIC=ON -DFLUIDLITE_BUILD_SHARED=OFF
lib mpg123 "$SRC/mpg123/ports/cmake" -DBUILD_PROGRAMS=OFF -DBUILD_LIBOUT123=OFF -DFIFO=OFF -DNETWORK=OFF
lib speexdsp "$HERE/speexdsp" "-DSPEEXDSP_SOURCE=$SRC/speexdsp"
lib inih "$HERE/inih" "-DINIH_SOURCE=$SRC/inih"
lib sdl2 "$SRC/sdl2" -DSDL_SHARED=OFF -DSDL_STATIC=ON -DSDL_TEST=OFF -DSDL_HIDAPI=OFF -DSDL_SENSOR=OFF \
    -DSDL_STATIC_PIC=ON # no sensors: SDL 2.28 polls them with a call NDK 29 has taken out; the games use none

if [ ! -f "$STAMPS/pixman" ]; then
    log "dựng pixman"
    cat > "$WORK/android-aarch64.ini" << EOF
[binaries]
c = ['$TC/bin/clang$EXE', '--target=aarch64-linux-android$API']
cpp = ['$TC/bin/clang++$EXE', '--target=aarch64-linux-android$API']
ar = '$TC/bin/llvm-ar$EXE'
nm = '$TC/bin/llvm-nm$EXE'
ranlib = '$TC/bin/llvm-ranlib$EXE'
strip = '$TC/bin/llvm-strip$EXE'

[built-in options]
c_args = ['-ffile-prefix-map=$WORK=/agvn-easyrpg', '-fno-ident']

[properties]
sys_root = '$TC/sysroot'
pkg_config_libdir = []

[host_machine]
system = 'android'
cpu_family = 'aarch64'
cpu = 'aarch64'
endian = 'little'
EOF
    rm -rf "$B/pixman"
    "$MESON" setup "$B/pixman" "$SRC/pixman" --cross-file "$WORK/android-aarch64.ini" --buildtype release \
        --prefix "$PREFIX" --libdir lib --default-library static -Db_staticpic=true \
        -Dtests=disabled -Ddemos=disabled -Dlibpng=disabled -Dgtk=disabled -Dopenmp=disabled > "$B/pixman.log" 2>&1 \
        || fail "meson pixman (xem $B/pixman.log)"
    ninja -C "$B/pixman" install >> "$B/pixman.log" 2>&1 || fail "dựng pixman (xem $B/pixman.log)"
    touch "$STAMPS/pixman"
fi

# shellcheck source=/dev/null
. "$HERE/icu.sh" # builds ICU with only the data liblcf needs: the code pages of games, and NFKC

[ "${AGVN_EASYRPG_ONLY:-}" = deps ] && { log "xong phần thư viện"; exit 0; }

# --- 3. liblcf and the Player ---------------------------------------------------------------------------------------
# shellcheck source=/dev/null
. "$HERE/player.sh"
