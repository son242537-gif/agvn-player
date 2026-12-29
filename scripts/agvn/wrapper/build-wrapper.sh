#!/usr/bin/env bash
# AGVN Player - a newer Vulkan wrapper, to stand beside the one in app/src/main/assets/graphics_driver/wrapper.tzst,
# which this script does not touch: Pipetto-crypto/mesa of 17/12/2026. For a 32-bit game on a Mali phone it can ask ION
# for memory (the one in use knows Qualcomm's heap only), maps the file of an AHardwareBuffer that really holds the
# memory (the one in use maps the first), and drops a hint next to imported memory that made some drivers crash.
# NOT BUILT YET, and no phone of the team shows the fault: it is to be one more choice for Mali, not the default.
# Output: build/agvn-wrapper/wrapper-dec2026.tzst = usr/lib/libvulkan_wrapper_dec2026.so and an ICD file that names it.
# A game gets it when VK_ICD_FILENAMES names that ICD file (XServerDisplayActivity.extractGraphicsDriverFiles).
# Linux x86_64 only (the cloud container or WSL). Needs what scripts/agvn/zink/build-zink.sh needs, and that script's
# pinned headers, NDK and <sys/shm.h>. The rest is set as in the library in use, read from it: API 24, libandroid-shmem,
# libc++_shared; the compiler flags are those of the public builds of this wrapper (GameNative/mesa, .github/scripts).
# Movies that stay black on Mali are another matter: GameNative/mesa pull request 87 (28/12/2026, merge d0b2fa4d2ad7)
# splits their NV12 pictures, on top of 240 commits of its own; its own .github/scripts build that wrapper.
# Copyright (c) 2026 agvn.io - MIT License.
set -euo pipefail

ROOT=$(git -C "$(dirname "$0")" rev-parse --show-toplevel)
ZINK="$ROOT/scripts/agvn/zink"
ASSETS="$ROOT/app/src/main/assets"
WORK="${AGVN_WRAPPER_WORK:-$ROOT/build/agvn-wrapper}"
NAME=dec2026
URL=https://github.com/Pipetto-crypto/mesa
COMMIT=4d3d52096406027a325cb2cdac32277e3772e409
API=24
log() { echo "[AGVN Wrapper] $*"; }
fail() { echo "[AGVN Wrapper] LỖI: $*" >&2; exit 1; }
sha_of() { sha256sum "$1" | cut -c1-64; }
TC="${ANDROID_HOME:-/opt/android-sdk}/ndk/$(awk '$1 == "ndk" { print $2 }' "$ZINK/sources.lock")/toolchains/llvm/prebuilt/linux-x86_64"

# --- 0. tools -----------------------------------------------------------------------------------------------------
for t in git curl meson ninja pkg-config python3 zstd tar dpkg-deb sha256sum; do
    command -v "$t" > /dev/null || fail "thiếu $t (cách cài: scripts/agvn/zink/README.md)"
done
python3 -c 'import mako, yaml, packaging' 2> /dev/null || fail "thiếu python3-mako / python3-yaml / python3-packaging"
[ -x "$TC/bin/clang" ] || fail "không thấy NDK ở $TC (chạy scripts/agvn/cloud-setup.sh)"
ADRENO="$ROOT/app/src/main/cpp/adrenotools/include"
[ -f "$ADRENO/adrenotools/driver.h" ] || fail "chưa có adrenotools (chạy scripts/agvn/prepare-native-deps.sh)"
mkdir -p "$WORK/debs"

# --- 1. the libraries it will load on the phone: the imagefs' and, for libadrenotools.so, wrapper.tzst's -----------
want=$(grep '^imagefs_sha256=' "$ROOT/scripts/agvn/pins.txt" | cut -d= -f2)
[ -f "$ASSETS/imagefs.tar.zst" ] || fail "chưa có imagefs.tar.zst (chạy ./gradlew :app:downloadImageFS)"
[ "$(sha_of "$ASSETS/imagefs.tar.zst")" = "$want" ] || fail "imagefs.tar.zst sai SHA-256"
rm -rf "$WORK/phone" && mkdir -p "$WORK/phone"
zstd -dcq "$ASSETS/imagefs.tar.zst" | tar -x -C "$WORK/phone" --wildcards \
    'usr/lib/libX11*' 'usr/lib/libxcb*' 'usr/lib/libXau*' 'usr/lib/libXdmcp*' 'usr/lib/libxshmfence*' \
    'usr/lib/libdrm.so*' 'usr/lib/libandroid-shmem*' 'usr/lib/libc++_shared*'
zstd -dcq "$ASSETS/graphics_driver/wrapper.tzst" | tar -x -C "$WORK/phone"
LIB="$WORK/phone/usr/lib"
USED="$LIB/libvulkan_wrapper.so"

# --- 2. headers and .pc files: zink's pinned Ubuntu packages (dpkg-deb -x runs no package code) --------------------
DEV="$WORK/dev" PC="$WORK/pkgconfig"
rm -rf "$DEV" "$PC" && mkdir -p "$DEV" "$PC"
grep '^deb ' "$ZINK/sources.lock" | while read -r _ pkg ver sha path; do
    f="$WORK/debs/$(basename "$path")"
    [ -f "$f" ] && [ "$(sha_of "$f")" = "$sha" ] || curl -fsSL -o "$f" "http://archive.ubuntu.com/ubuntu/$path"
    [ "$(sha_of "$f")" = "$sha" ] || fail "$pkg $ver sai SHA-256"
    dpkg-deb -x "$f" "$DEV"
done
for f in "$DEV"/usr/lib/x86_64-linux-gnu/pkgconfig/*.pc "$DEV"/usr/share/pkgconfig/*.pc; do
    sed -e "s|^prefix=.*|prefix=$DEV/usr|" -e "s|^libdir=.*|libdir=$LIB|" "$f" > "$PC/$(basename "$f")"
done
printf '%s\n' 'Name: adrenotools' 'Description: opens a custom driver' 'Version: 1' \
    "Cflags: -I$ADRENO" "Libs: -L$LIB -ladrenotools" > "$PC/adrenotools.pc"
export PKG_CONFIG_LIBDIR="$PC" PKG_CONFIG_PATH=""

# --- 3. the source at its commit (git checks what it fetches against that id) --------------------------------------
SRC="$WORK/mesa"
[ -d "$SRC/.git" ] || { git init -q "$SRC" && git -C "$SRC" remote add origin "$URL"; }
git -C "$SRC" fetch -q --depth 1 origin "$COMMIT"
git -C "$SRC" checkout -q --force "$COMMIT" && git -C "$SRC" clean -qfdx

# --- 4. configure and build the one library -------------------------------------------------------------------------
FLAGS="'-D__ANDROID_UNAVAILABLE_SYMBOLS_ARE_WEAK__', '-D__TERMUX__', '-D__USE_GNU', '-U__ANDROID__', '-I$ZINK/shim', '-include', 'fcntl.h', '-include', 'unistd.h'"
cat > "$WORK/android-aarch64.ini" << EOF_INI
[binaries]
c = '$TC/bin/aarch64-linux-android$API-clang'
cpp = '$TC/bin/aarch64-linux-android$API-clang++'
ar = '$TC/bin/llvm-ar'
nm = '$TC/bin/llvm-nm'
strip = '$TC/bin/llvm-strip'
pkg-config = '$(command -v pkg-config)'

[built-in options]
c_args = [$FLAGS]
cpp_args = [$FLAGS]
c_link_args = ['-L$LIB', '-landroid-shmem']
cpp_link_args = ['-L$LIB', '-landroid-shmem']

[host_machine]
system = 'android'
cpu_family = 'aarch64'
cpu = 'armv8-a'
endian = 'little'
EOF_INI
rm -rf "$WORK/build"
meson setup "$WORK/build" "$SRC" --cross-file "$WORK/android-aarch64.ini" --prefix=/usr --libdir=lib \
    --wrap-mode=nofallback -Dbuildtype=release -Dcpp_rtti=false \
    -Dplatforms=x11 -Dvulkan-drivers=wrapper -Dgallium-drivers= -Dopengl=false -Dglx=disabled -Degl=disabled \
    -Dgbm=disabled -Dglvnd=disabled -Dllvm=disabled -Dxmlconfig=disabled -Dexpat=disabled -Dzstd=disabled
ninja -C "$WORK/build" src/vulkan/wrapper/libvulkan_wrapper.so

# --- 5. it must fit where the one in use stands: the same libraries, and every WRAPPER_ setting the app gives it ----
STAGE="$WORK/stage" NEW="$WORK/stage/usr/lib/libvulkan_wrapper_$NAME.so"
rm -rf "$STAGE" && mkdir -p "$STAGE/usr/lib" "$STAGE/usr/share/vulkan/icd.d"
"$TC/bin/llvm-strip" --strip-unneeded -o "$NEW" "$WORK/build/src/vulkan/wrapper/libvulkan_wrapper.so"
needs() { "$TC/bin/llvm-readelf" -d "$1" | sed -n 's/.*Shared library: \[\(.*\)\].*/\1/p' | sort; }
settings() { grep -aoE 'WRAPPER_[A-Z0-9_]+' "$1" | sort -u; }
more=$(comm -13 <(needs "$USED") <(needs "$NEW"))
[ -z "$more" ] || fail "cần thêm thư viện mà bản đang dùng không cần:" $more
gone=$(comm -23 <(settings "$USED") <(settings "$NEW"))
[ -z "$gone" ] || fail "không còn đọc cài đặt của app:" $gone
[[ $("$TC/bin/llvm-readelf" -d "$NEW") != *"(RUNPATH)"* ]] || fail "còn RUNPATH"
[[ $("$TC/bin/llvm-nm" -D --defined-only "$NEW") == *" vk_icdGetInstanceProcAddr"* ]] || fail "không phải driver Vulkan"

# --- 6. pack --------------------------------------------------------------------------------------------------------
sed "s/libvulkan_wrapper\.so/libvulkan_wrapper_$NAME.so/" "$WORK/phone/usr/share/vulkan/icd.d/wrapper_icd.aarch64.json" \
    > "$STAGE/usr/share/vulkan/icd.d/wrapper_${NAME}_icd.aarch64.json"
OUT="$WORK/wrapper-$NAME.tzst"
tar --sort=name --owner=0 --group=0 --numeric-owner --mtime='2026-01-01 00:00Z' --format=gnu -C "$STAGE" -cf - usr |
    zstd -19 -q -f -o "$OUT"
log "xong: $OUT ($(du -h "$OUT" | cut -f1), sha256 $(sha_of "$OUT"))"
