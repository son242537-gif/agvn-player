#!/usr/bin/env bash
# AGVN Player - OnscripterYuri for Android arm64: the NScripter runner ("Chạy nhẹ", docs/agvn/engine-rieng.md), a part the
# app downloads. Output: app/agvn-downloads/onsyuri-0.7.7beta-arm64.zip with libonsyuri.so (stripped) and LICENSE.txt, and
# the size and SHA-256 that AgvnOnsGame.PART needs. Inputs are pinned in sources.lock: git sources by commit, release files
# by SHA-256. Linux x86_64 (the cloud container or WSL), or Windows in Git Bash. See README.md.
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/onscripter"
LOCK="$HERE/sources.lock"
WORK="${AGVN_ONS_WORK:-$ROOT/build/agvn-onscripter}"
OUT="$ROOT/app/agvn-downloads/onsyuri-0.7.7beta-arm64.zip"
log() { echo "[AGVN onscripter] $*"; }
fail() { echo "[AGVN onscripter] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { print $2; exit }' "$LOCK"; }

NDK_VERSION=$(lock ndk); API=$(lock api)
NDK="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION"
HOST=linux-x86_64 EXE=""
case "$(uname -s)" in MINGW*|MSYS*) # Git Bash: the CMake and Ninja of the Android SDK
    HOST=windows-x86_64 EXE=.exe NDK=$(cygpath -m "$NDK") WORK=$(cygpath -m "$WORK")
    PATH="$(cygpath "$ANDROID_HOME")/cmake/3.22.1/bin:$PATH";;
esac
SRC="$WORK/src"; DL="$WORK/dl"; B="$WORK/b"; PREFIX="$WORK/prefix"; STAMPS="$WORK/stamps"
TC="$NDK/toolchains/llvm/prebuilt/$HOST"
JOBS=$(nproc)
PYTHON="${PYTHON:-python3}"
for t in git "$PYTHON" ninja cmake patch curl sha256sum tar; do
    command -v "$t" > /dev/null || fail "thiếu $t. Cài: apt-get install -y git python3 ninja-build cmake patch curl"
done
[ -x "$TC/bin/clang$EXE" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
mkdir -p "$SRC" "$DL" "$B" "$PREFIX" "$STAMPS"

# --- 1. sources at their pins --------------------------------------------------------------------------------------
# A stamp says which pin a library was built from: another pin builds it again, in folders named after the pin.
while read -r kind name where pin _; do
    case "$kind" in
        git)
            [ -d "$SRC/$name/.git" ] || { git init -q "$SRC/$name" && git -C "$SRC/$name" remote add origin "$where"; }
            git -C "$SRC/$name" config core.autocrlf input # on Windows too, the files as their authors have them
            [ "$(git -C "$SRC/$name" rev-parse -q --verify HEAD 2> /dev/null)" = "$pin" ] \
                || git -C "$SRC/$name" fetch -q --depth 1 origin "$pin"
            git -C "$SRC/$name" checkout -q --force "$pin"
            git -C "$SRC/$name" clean -qfdx;;
        url)
            file="$DL/$(basename "$where")"
            [ -s "$file" ] || curl -sSfL --retry 3 -o "$file" "$where" || fail "không tải được $where"
            [ "$(sha256sum "$file" | cut -c1-64)" = "$pin" ] || fail "$(basename "$file") không khớp SHA-256 trong sources.lock"
            [ -d "$SRC/$name" ] || { mkdir -p "$SRC/$name" && tar --force-local -xf "$file" -C "$SRC/$name" --strip-components=1; };;
    esac
done < <(grep -E '^(git|url) ' "$LOCK")
SDL_TGZ="$ROOT/app/agvn-downloads/SDL2-2.28.1.tar.gz"
SDL_PIN=$(sed -n 's/^mkxpz_sdl2_sha256=//p' "$ROOT/scripts/agvn/pins.txt")
[ -s "$SDL_TGZ" ] || fail "thiếu $SDL_TGZ (chạy ./gradlew :app:downloadRgssSdl hoặc một lần dựng app)"
[ "$(sha256sum "$SDL_TGZ" | cut -c1-64)" = "$SDL_PIN" ] || fail "SDL2-2.28.1.tar.gz không khớp mkxpz_sdl2_sha256"
if [ ! -f "$STAMPS/unpacked-sdl2" ]; then
    mkdir -p "$SRC/sdl2" && tar --force-local -xf "$SDL_TGZ" -C "$SRC/sdl2" --strip-components=1
    patch -d "$SRC/sdl2" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$ROOT/scripts/agvn/easyrpg/sdl2-java-package.patch" \
        || fail "không áp được sdl2-java-package.patch"
    touch "$STAMPS/unpacked-sdl2"
fi

# --- 2. the libraries, static, into $PREFIX ------------------------------------------------------------------------
# no word in the library of the folder or the computer that built it: the same inputs give the same file
SAME="-ffile-prefix-map=$WORK=/agvn-onscripter -fno-ident"
CM=(-G Ninja "-DCMAKE_CXX_FLAGS=$SAME" "-DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake"
    -DANDROID_ABI=arm64-v8a "-DANDROID_PLATFORM=android-$API" -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release
    "-DCMAKE_INSTALL_PREFIX=$PREFIX" "-DCMAKE_PREFIX_PATH=$PREFIX" "-DCMAKE_FIND_ROOT_PATH=$PREFIX"
    -DBUILD_SHARED_LIBS=OFF -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DCMAKE_INSTALL_LIBDIR=lib)
lib() { # lib <name> <c flags> <cmake options...>: configures, builds and installs once per pin
    local name=$1 flags=$2 pin; shift 2
    pin=$(awk -v n="$name" '$2 == n { print substr($4, 1, 12) }' "$LOCK")
    [ -f "$STAMPS/$name-$pin" ] && return 0
    log "dựng $name"
    cmake -S "$SRC/$name" -B "$B/$name-$pin" "${CM[@]}" "-DCMAKE_C_FLAGS=$SAME $flags" "$@" > "$B/$name.log" 2>&1 \
        || fail "cmake $name (xem $B/$name.log)"
    cmake --build "$B/$name-$pin" -j "$JOBS" >> "$B/$name.log" 2>&1 || fail "dựng $name (xem $B/$name.log)"
    cmake --install "$B/$name-$pin" >> "$B/$name.log" 2>&1 || fail "cài $name (xem $B/$name.log)"
    touch "$STAMPS/$name-$pin"
}
# SDL as for EasyRPG Player; its JNI_OnLoad is called by agvn_jni.c. Pictures by stb_image, MP3, Ogg and WAV by the readers
# in SDL_mixer: no other library. No MIDI (it needs a set of instruments in files), no tracker music.
lib sdl2 "-DJNI_OnLoad=AGVN_SDL_OnLoad" -DSDL_SHARED=OFF -DSDL_STATIC=ON -DSDL_TEST=OFF -DSDL_HIDAPI=OFF -DSDL_SENSOR=OFF \
    -DSDL_STATIC_PIC=ON
lib freetype "" -DFT_DISABLE_BZIP2=ON -DFT_DISABLE_BROTLI=ON -DFT_DISABLE_HARFBUZZ=ON -DFT_DISABLE_PNG=ON -DFT_REQUIRE_ZLIB=ON
lib jpeg "" -DENABLE_SHARED=OFF -DENABLE_STATIC=ON -DWITH_TURBOJPEG=OFF -DWITH_SIMD=OFF
lib sdl2_image "" -DSDL2IMAGE_SAMPLES=OFF -DSDL2IMAGE_BACKEND_STB=ON -DSDL2IMAGE_DEPS_SHARED=OFF
lib sdl2_ttf "" -DSDL2TTF_SAMPLES=OFF -DSDL2TTF_VENDORED=OFF -DSDL2TTF_HARFBUZZ=OFF
lib sdl2_mixer "" -DSDL2MIXER_SAMPLES=OFF -DSDL2MIXER_CMD=OFF -DSDL2MIXER_DEPS_SHARED=OFF -DSDL2MIXER_FLAC=OFF \
    -DSDL2MIXER_MOD=OFF -DSDL2MIXER_MIDI=OFF -DSDL2MIXER_OPUS=OFF -DSDL2MIXER_MP3=ON -DSDL2MIXER_MP3_DRMP3=ON \
    -DSDL2MIXER_VORBIS=STB -DSDL2MIXER_WAVE=ON

# --- 3. the engine --------------------------------------------------------------------------------------------------
log "dựng OnscripterYuri"
CODE=$(grep -oE 'src/onsyuri/[A-Za-z0-9_/]+\.cpp' "$SRC/onsyuri/CMakeLists.txt" | sort -u)
[ "$(wc -l <<< "$CODE")" -eq 34 ] || fail "danh sách tệp nguồn của OnscripterYuri đã đổi (34 tệp ở v0.7.7beta)"
cmake -S "$HERE" -B "$B/onsyuri" "${CM[@]}" "-DCMAKE_C_FLAGS=$SAME" "-DSRC=$SRC" "-DPREFIX=$PREFIX" "-DONS_CODE=$(paste -sd ';' - <<< "$CODE")" \
    > "$B/onsyuri.log" 2>&1 || fail "cmake OnscripterYuri (xem $B/onsyuri.log)"
cmake --build "$B/onsyuri" -j "$JOBS" >> "$B/onsyuri.log" 2>&1 || fail "dựng OnscripterYuri (xem $B/onsyuri.log)"

# --- 4. check the library ------------------------------------------------------------------------------------------
LIB="$B/onsyuri/libonsyuri.so"
[ -f "$LIB" ] || fail "không thấy $LIB"
# outputs go to variables first: with pipefail, "cmd | grep -q" fails when grep stops reading early
dynamic=$("$TC/bin/llvm-readelf" -d "$LIB")
exports=$("$TC/bin/llvm-nm" -D --defined-only "$LIB" | awk '{print $3}')
for need in $(sed -n 's/.*Shared library: \[\(.*\)\]/\1/p' <<< "$dynamic"); do
    case "$need" in libc.so|libm.so|libdl.so|liblog.so|libandroid.so|libz.so|libGLESv1_CM.so|libGLESv2.so|libOpenSLES.so) ;;
        *) fail "libonsyuri.so cần $need, không phải thư viện có sẵn trên Android";; esac
done
! grep -qE 'RUNPATH|RPATH' <<< "$dynamic" || fail "libonsyuri.so còn RUNPATH"
for sym in SDL_main JNI_OnLoad Java_com_winlator_cmod_agvn_sdl_SDLActivity_nativeRunMain \
        Java_com_winlator_cmod_agvn_ONScripter_nativeInitJavaCallbacks; do
    grep -qx "$sym" <<< "$exports" || fail "libonsyuri.so thiếu $sym"
done
! grep -qE '^Java_(org|com_yuri)_' <<< "$exports" || fail "còn hàm JNI của gói Java khác"

# --- 5. the part ----------------------------------------------------------------------------------------------------
mkdir -p "$WORK/part" "$(dirname "$OUT")"
"$TC/bin/llvm-strip" --strip-unneeded -o "$WORK/part/libonsyuri.so" "$LIB"
bash "$HERE/licenses.sh" "$SRC" "$WORK/part/LICENSE.txt"
"$PYTHON" "$ROOT/scripts/agvn/pack-part.py" "$OUT" "$WORK/part/libonsyuri.so" "$WORK/part/LICENSE.txt"
log "xong. Điền hai số trên vào AgvnOnsGame.PART (docs/agvn/thanh-phan-tai-khi-can.md)"
