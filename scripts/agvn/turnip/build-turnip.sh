#!/usr/bin/env bash
# AGVN Player - Turnip (Mesa's Vulkan driver for Adreno) for Android, as the driver a player may download
# (agvn/AgvnDriverParts.java, TURNIP). Output: app/agvn-downloads/turnip-<version>.zip, with the size and the SHA-256 its
# entry of agvn/AgvnParts.java needs. Inputs are pinned in sources.lock. Nothing goes into the APK: its own Turnip stays.
# Linux x86_64 only (the cloud container or WSL).
# Usage: build-turnip.sh [<opengl_freedreno.tzst>]   the OpenGL driver built from the same Mesa, packed with it
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
HERE="$ROOT/scripts/agvn/turnip"
LOCK="$HERE/sources.lock"
WORK="${AGVN_TURNIP_WORK:-$ROOT/build/agvn-turnip}"
log() { echo "[AGVN Turnip] $*"; }
fail() { echo "[AGVN Turnip] LỖI: $*" >&2; exit 1; }
lock() { awk -v k="$1" '$1 == k { $1 = ""; sub(/^ /, ""); print; exit }' "$LOCK"; }

read -r MESA_TAG MESA_TAG_OBJ MESA_COMMIT MESA_URL <<< "$(lock mesa)"
NDK_VERSION=$(lock ndk)
API=$(lock api)
TC="${ANDROID_HOME:-/opt/android-sdk}/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/linux-x86_64"

# --- 0. tools -----------------------------------------------------------------------------------------------------
for t in git meson ninja python3 bison flex readelf; do
    command -v "$t" > /dev/null || fail "thiếu $t. Cài: apt-get install -y meson ninja-build bison flex binutils python3-mako python3-yaml python3-packaging"
done
python3 -c 'import mako, yaml, packaging' 2> /dev/null || fail "thiếu python3-mako / python3-yaml / python3-packaging"
if [ "$MESA_TAG_OBJ" = - ] || [ "$MESA_COMMIT" = - ]; then
    found=$(git ls-remote "$MESA_URL" "refs/tags/$MESA_TAG" "refs/tags/$MESA_TAG^{}")
    [ -n "$found" ] || fail "Mesa chưa có thẻ $MESA_TAG"
    fail "sources.lock chưa ghim $MESA_TAG. Thẻ, rồi commit (dòng ^{}), để ghi vào sau khi so với gitlab.freedesktop.org:
$found"
fi
[ -x "$TC/bin/clang" ] || fail "không thấy NDK $NDK_VERSION (chạy scripts/agvn/cloud-setup.sh)"
mkdir -p "$WORK"

# --- 1. Mesa at the pinned tag, the pinned commits it lacks, and one change of ours -----------------------------------
SRC="$WORK/mesa"
[ -d "$SRC/.git" ] || { git init -q "$SRC" && git -C "$SRC" remote add origin "$MESA_URL"; }
git -C "$SRC" fetch -q --depth 1 origin "+refs/tags/$MESA_TAG:refs/tags/$MESA_TAG"
[ "$(git -C "$SRC" rev-parse "refs/tags/$MESA_TAG")" = "$MESA_TAG_OBJ" ] || fail "thẻ $MESA_TAG khác bản đã ghim"
[ "$(git -C "$SRC" rev-parse "refs/tags/$MESA_TAG^{commit}")" = "$MESA_COMMIT" ] || fail "commit $MESA_TAG khác bản đã ghim"
git -C "$SRC" checkout -q --force "$MESA_COMMIT" && git -C "$SRC" clean -qfdx
grep '^pick ' "$LOCK" | while read -r _ commit subject; do
    git -C "$SRC" fetch -q --depth 2 origin "$commit" || fail "không lấy được commit $commit"
    git -C "$SRC" diff --binary "$commit^" "$commit" > "$WORK/pick.patch"
    if git -C "$SRC" apply --reverse --check "$WORK/pick.patch" 2> /dev/null; then
        log "đã có sẵn: $subject"
    else
        git -C "$SRC" apply "$WORK/pick.patch" || fail "không áp được vào $MESA_TAG: $subject"
        log "thêm: $subject"
    fi
done
# Whether a shared picture is compressed (UBWC) is a bit Mesa reads only beside the marker "gmsm", which the allocator of
# newer Snapdragons no longer writes: the picture would show scrambled. The app's own Turnip reads the bit in each handle.
# Merge request 44464, the same in Mesa itself, is still open.
GRALLOC="$SRC/src/util/u_gralloc/u_gralloc_fallback.c"
MARKER='if (hnd->handle->numInts >= 2 && hnd->handle->data\[hnd->handle->numFds\] == gmsm) {'
[ "$(grep -c "$MARKER" "$GRALLOC")" = 1 ] || fail "u_gralloc_fallback.c khác bản 26.3: xem lại chỗ đọc UBWC"
sed -i "s/$MARKER/(void)gmsm; if (hnd->handle->numInts >= 2) {/" "$GRALLOC"

# --- 2. configure and build (docs.mesa3d.org/android.html) -------------------------------------------------------------
mkdir -p "$WORK/no-pkgconfig" # none of this PC's own libraries
CROSS="$WORK/android-aarch64.ini"
cat > "$CROSS" << EOF
[binaries]
c = '$TC/bin/aarch64-linux-android$API-clang'
cpp = ['$TC/bin/aarch64-linux-android$API-clang++', '-fno-exceptions', '-fno-unwind-tables', '-fno-asynchronous-unwind-tables', '-static-libstdc++']
ar = '$TC/bin/llvm-ar'
strip = '$TC/bin/llvm-strip'
pkg-config = ['env', 'PKG_CONFIG_LIBDIR=$WORK/no-pkgconfig', 'pkg-config']

[host_machine]
system = 'android'
cpu_family = 'aarch64'
cpu = 'armv8'
endian = 'little'
EOF
BUILD="$WORK/build"
rm -rf "$BUILD"
meson setup "$BUILD" "$SRC" --cross-file "$CROSS" \
    -Dbuildtype=release -Db_ndebug=true -Dstrip=true \
    -Dplatforms=android -Dplatform-sdk-version=34 -Dandroid-stub=true -Dandroid-libbacktrace=disabled \
    -Dvulkan-drivers=freedreno -Dfreedreno-kmds=kgsl -Dgallium-drivers= -Degl=disabled -Dgbm=disabled -Dglx=disabled \
    -Dvideo-codecs= -Dzstd=disabled -Dallow-fallback-for=libdrm
ninja -C "$BUILD" src/freedreno/vulkan/libvulkan_freedreno.so

# --- 3. check it, then pack it ----------------------------------------------------------------------------------------
LIB="$WORK/libvulkan_freedreno.so"
"$TC/bin/llvm-strip" --strip-unneeded -o "$LIB" "$BUILD/src/freedreno/vulkan/libvulkan_freedreno.so"
readelf -d "$LIB" | grep -qE 'RUNPATH|RPATH' && fail "thư viện còn RUNPATH"
for need in $(readelf -d "$LIB" | sed -n 's/.*Shared library: \[\(.*\)\]/\1/p'); do
    case "$need" in libc.so|libm.so|libdl.so|liblog.so|libz.so|libsync.so|libhardware.so|libcutils.so|libnativewindow.so) ;;
        *) fail "thư viện cần $need, Android không cho app dùng";; esac
done
python3 "$HERE/make-driver-part.py" turnip "$LIB" "$SRC/docs/license.rst" "$@"
