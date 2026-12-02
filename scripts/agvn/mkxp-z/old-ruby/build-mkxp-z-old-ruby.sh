#!/usr/bin/env bash
# AGVN Player - mkxp-z with Ruby 1.9.3 or 1.8.7 for Android arm64: the runner for RPG Maker games whose scripts do not
# run on Ruby 3.1 (scripts/agvn/mkxp-z/old-ruby/README.md). Usage:
#   build-mkxp-z-old-ruby.sh 1.9|1.8
# Output: app/src/main/jniLibs/arm64-v8a/libmkxp-z-19.so or libmkxp-z-18.so (stripped), its SHA-256 in
# scripts/agvn/pins.txt (mkxpz19_so_sha256, mkxpz18_so_sha256), and the Ruby's license in
# app/src/main/assets/agvn/mkxp-z-ruby-<version>-license.txt.
# The same mkxp-z commit, patches and libraries as ../build-mkxp-z.sh, which this script does not touch: libmkxp-z.so
# (Ruby 3.1) stays the library every game starts with. Ruby comes from build-old-ruby.sh, run here when its output is
# missing. Linux x86_64 only. Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
MAIN="$ROOT/scripts/agvn/mkxp-z"
HERE="$MAIN/old-ruby"
LOCK="$MAIN/sources.lock"
WORK="${AGVN_MKXPZ_WORK:-$ROOT/build/agvn-mkxp-z}"
ASSETS="$ROOT/app/src/main/assets/agvn"
V="${1:-}"
log() { echo "[AGVN mkxp-z $V] $*"; }
fail() { echo "[AGVN mkxp-z $V] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { $1 = ""; sub(/^ /, ""); print; exit }' "$LOCK"; }
# what the library must hold of its Ruby: 1.9 keeps its whole description, 1.8 its version and release date apart
case "$V" in 1.9) MARKS=("ruby 1.9.3p551 (2014-11-13 revision 48407) [aarch64-linux-android]") ;;
    1.8) MARKS=(1.8.7 2013-06-27) ;; *) fail "cách dùng: build-mkxp-z-old-ruby.sh 1.9|1.8" ;; esac
TAG=${V/./} # 19 or 18
OUT_SO="$ROOT/app/src/main/jniLibs/arm64-v8a/libmkxp-z-$TAG.so"

read -r MKXPZ_URL MKXPZ_COMMIT <<< "$(lock mkxp-z)"
NDK_VERSION=$(lock ndk); API=$(lock api); MESON_VERSION=$(lock meson)
TC="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/linux-x86_64"
for t in git python3 ninja cmake pkg-config patch gzip ruby bison make strings; do
    command -v "$t" > /dev/null || fail "thiếu $t (xem ../build-mkxp-z.sh)"
done
[ -x "$TC/bin/clang" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
mkdir -p "$WORK"
if [ "$("$WORK/venv/bin/meson" --version 2> /dev/null)" != "$MESON_VERSION" ]; then
    python3 -m venv "$WORK/venv" && "$WORK/venv/bin/pip" install -q "meson==$MESON_VERSION"
fi
export PATH="$WORK/venv/bin:$PATH"

# --- 1. the Ruby: checked under qemu by build-old-ruby.sh ------------------------------------------------------------
RUBY="$WORK/ruby-$V"
[ -f "$RUBY/lib/libruby-static.a" ] && [ -f "$RUBY/lib/pkgconfig/ruby-$V.pc" ] || bash "$HERE/build-old-ruby.sh" "$V"

# --- 2. mkxp-z at the pinned commit, AGVN's patches, then the two for old Ruby; the libraries' sources ---------------
SRC="$WORK/mkxp-z"
[ -d "$SRC/.git" ] || { git init -q "$SRC" && git -C "$SRC" remote add origin "$MKXPZ_URL"; }
git -C "$SRC" fetch -q --depth 1 origin "$MKXPZ_COMMIT"
git -C "$SRC" checkout -q --force "$MKXPZ_COMMIT"
git -C "$SRC" clean -qfdx -e subprojects/packagecache
for p in "$MAIN"/patches/*.patch "$HERE"/000*.patch; do
    patch -d "$SRC" -p1 --forward --fuzz=0 --no-backup-if-mismatch -s < "$p" || fail "không áp được $(basename "$p")"
done
python3 "$MAIN/fetch-subprojects.py" "$LOCK" "$SRC"
export GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0="url.https://github.com/google/skcms.insteadOf"
export GIT_CONFIG_VALUE_0="https://skia.googlesource.com/skcms"

# --- 3. configure and build: as ../build-mkxp-z.sh, with Ruby from $RUBY ---------------------------------------------
# Meson puts the NDK's sysroot before every path pkg-config answers with; Ruby's are not in the sysroot
PKG="$WORK/pkg-config-plain.sh"
printf '#!/bin/sh\nunset PKG_CONFIG_SYSROOT_DIR\nexec pkg-config "$@"\n' > "$PKG" && chmod +x "$PKG"
CROSS="$WORK/android-aarch64-$TAG.ini"
cat > "$CROSS" << EOF
[binaries]
c = '$TC/bin/aarch64-linux-android$API-clang'
cpp = '$TC/bin/aarch64-linux-android$API-clang++'
ar = '$TC/bin/llvm-ar'
nm = '$TC/bin/llvm-nm'
ranlib = '$TC/bin/llvm-ranlib'
strip = '$TC/bin/llvm-strip'
objcopy = '$TC/bin/llvm-objcopy'
cmake = 'cmake'
pkg-config = '$PKG'

[properties]
sys_root = '$TC/sysroot'
pkg_config_libdir = ['$RUBY/lib/pkgconfig']
cmake_toolchain_file = '${TC%/toolchains/*}/build/cmake/android.toolchain.cmake'

[cmake]
ANDROID_ABI = 'arm64-v8a'
ANDROID_PLATFORM = 'android-$API'
ANDROID_NDK = '${TC%/toolchains/*}'

[host_machine]
system = 'android'
subsystem = 'android'
kernel = 'linux'
cpu_family = 'aarch64'
cpu = 'aarch64'
endian = 'little'
EOF
BUILD="$WORK/build-$TAG"
rm -rf "$BUILD"
meson setup "$BUILD" "$SRC" --cross-file "$CROSS" --buildtype release -Db_ndebug=true \
    -Dgfx_backend=gles -Dangle=disabled -Dopenssl=disabled -Diconv_system=enabled -Dcjk_fallback_font=true \
    "-Dmri_version=$V" -Druby_system=enabled
ninja -C "$BUILD"

# --- 4. check the library: the checks of ../build-mkxp-z.sh, and that the old Ruby and its zlib are inside -----------
LIB="$BUILD/libmkxp-z.so"
[ -f "$LIB" ] || fail "không thấy $LIB"
dynamic=$("$TC/bin/llvm-readelf" -d "$LIB")
exports=$("$TC/bin/llvm-nm" -D --defined-only "$LIB" | awk '{print $3}')
texts=$(strings -n 5 "$LIB") # 5: "1.8.7"
for need in $(sed -n 's/.*Shared library: \[\(.*\)\]/\1/p' <<< "$dynamic"); do
    case "$need" in libc.so | libm.so | libdl.so | liblog.so | libandroid.so | libGLESv2.so) ;;
        *) fail "thư viện cần $need, không phải thư viện có sẵn trên Android" ;; esac
done
! grep -qE 'RUNPATH|RPATH' <<< "$dynamic" || fail "thư viện còn RUNPATH"
for sym in SDL_main JNI_OnLoad Java_com_winlator_cmod_agvn_sdl_SDLActivity_nativeRunMain; do
    grep -qx "$sym" <<< "$exports" || fail "thư viện thiếu $sym"
done
! grep -q '^Java_org_libsdl' <<< "$exports" || fail "SDL còn gói Java org.libsdl.app (bản vá 0002)"
! grep -q 'org/libsdl/app/' <<< "$texts" || fail "JNI_OnLoad của SDL còn đăng ký lớp org/libsdl/app (bản vá 0002)"
grep -qx 'libOpenSLES.so' <<< "$texts" || fail "OpenAL không có OpenSL ES: game sẽ không có tiếng (bản vá 0001)"
for mark in "${MARKS[@]}"; do grep -qxF "$mark" <<< "$texts" || fail "thư viện không mang Ruby $V ($mark)"; done
! grep -q 'ruby 3\.' <<< "$texts" || fail "thư viện còn mang Ruby 3"
grep -q 'stream is not ready' <<< "$texts" || fail "Ruby trong thư viện không có zlib (ext.sh)"
[ "$V" = 1.8 ] || grep -qx 'Windows-31J' <<< "$texts" || fail "Ruby 1.9 trong thư viện không có bảng mã (ext.sh)"

# --- 5. install into the app -----------------------------------------------------------------------------------------
"$TC/bin/llvm-strip" --strip-unneeded -o "$OUT_SO" "$LIB"
"$HERE/licenses-old-ruby.sh" "$V" "$WORK/ruby-src-$V" "$ASSETS/mkxp-z-ruby-$V-license.txt"
SO_SHA=$(sha256sum "$OUT_SO" | cut -c1-64)
PINS="$ROOT/scripts/agvn/pins.txt"
grep -q "^mkxpz${TAG}_so_sha256=" "$PINS" || fail "scripts/agvn/pins.txt thiếu dòng mkxpz${TAG}_so_sha256="
sed -i "s/^mkxpz${TAG}_so_sha256=.*/mkxpz${TAG}_so_sha256=$SO_SHA/" "$PINS" # app/agvn-rgss.gradle checks it
log "xong: $OUT_SO ($(du -h "$OUT_SO" | cut -f1), sha256 $SO_SHA, đã ghi vào scripts/agvn/pins.txt)"
