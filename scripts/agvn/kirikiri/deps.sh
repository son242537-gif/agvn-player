# AGVN Player - sourced by build-krkr2.sh: the libraries the KiriKiri engine links, static, into $PREFIX.
# Uses SRC, B, PREFIX, STAMPS, TC, NDK, API, JOBS, log, fail from build-krkr2.sh.
# Copyright (c) 2026 agvn.io - MIT License.
CM=(-G Ninja "-DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI=arm64-v8a
    "-DANDROID_PLATFORM=android-$API" -DCMAKE_BUILD_TYPE=MinSizeRel "-DCMAKE_INSTALL_PREFIX=$PREFIX"
    "-DCMAKE_PREFIX_PATH=$PREFIX" "-DCMAKE_FIND_ROOT_PATH=$PREFIX" -DBUILD_SHARED_LIBS=OFF
    -DCMAKE_POSITION_INDEPENDENT_CODE=ON) # no CMAKE_INSTALL_LIBDIR: libjpeg-turbo would install where it is run
lib() { # lib <name> <source dir> <cmake options...>: configures, builds and installs once per pin
    local name=$1 dir=$2; shift 2
    [ -f "$STAMPS/$name" ] && return 0
    log "dựng $name"
    rm -rf "$B/$name"
    cmake -S "$dir" -B "$B/$name" "${CM[@]}" "$@" > "$B/$name.log" 2>&1 || fail "cmake $name (xem $B/$name.log)"
    cmake --build "$B/$name" -j "$JOBS" >> "$B/$name.log" 2>&1 || fail "dựng $name (xem $B/$name.log)"
    [ "${NO_INSTALL:-}" = 1 ] || cmake --install "$B/$name" >> "$B/$name.log" 2>&1 \
        || fail "cài $name (xem $B/$name.log)"
    touch "$STAMPS/$name"
}

# --- sound ---------------------------------------------------------------------------------------------------------
lib ogg "$SRC/ogg" -DBUILD_TESTING=OFF -DINSTALL_DOCS=OFF
lib vorbis "$SRC/vorbis" -DBUILD_TESTING=OFF
lib opus "$SRC/opus" -DOPUS_BUILD_PROGRAMS=OFF -DOPUS_BUILD_TESTING=OFF -DBUILD_TESTING=OFF
if [ ! -f "$STAMPS/opusfile" ]; then # opusfile 0.12 has no CMake file: its four sources, without the HTTP reader
    log "dựng opusfile"
    rm -rf "$B/opusfile" && mkdir -p "$B/opusfile"
    for f in info internal opusfile stream; do
        "$TC/bin/aarch64-linux-android$API-clang" -Os -fPIC "-I$SRC/opusfile/include" "-I$PREFIX/include" \
            "-I$PREFIX/include/opus" -c "$SRC/opusfile/src/$f.c" -o "$B/opusfile/$f.o" 2>> "$B/opusfile.log" \
            || fail "dựng opusfile (xem $B/opusfile.log)"
    done
    "$TC/bin/llvm-ar" rcs "$PREFIX/lib/libopusfile.a" "$B/opusfile"/*.o
    # the fork's copy of the header includes opus_multistream.h from its own folder
    sed 's/\r$//' "$SRC/krkr2/thirdparty/patch/opus/opusfile.h" > "$PREFIX/include/opus/opusfile.h"
    touch "$STAMPS/opusfile"
fi
lib oboe "$SRC/oboe"
[ -f "$PREFIX/lib/liboboe.a" ] || cp "$PREFIX/lib/arm64-v8a/liboboe.a" "$PREFIX/lib/"
lib openal "$SRC/openal" -DLIBTYPE=STATIC -DALSOFT_UTILS=OFF -DALSOFT_EXAMPLES=OFF -DALSOFT_INSTALL_EXAMPLES=OFF \
    -DALSOFT_INSTALL_UTILS=OFF -DALSOFT_BACKEND_OBOE=OFF

# --- pictures and movies -------------------------------------------------------------------------------------------
lib jpeg "$SRC/jpeg" -DENABLE_SHARED=OFF -DWITH_TURBOJPEG=ON
OPENCV=()
for m in video videoio features2d flann highgui ml dnn gapi photo python python3 java shape stitching superres ts \
    videostab calib3d objdetect imgcodecs apps; do OPENCV+=("-DBUILD_opencv_$m=OFF"); done
for w in CUDA MATLAB ITT OPENCL IPP TBB PROTOBUF QUIRC ADE JPEG PNG TIFF WEBP OPENJPEG JASPER OPENEXR; do
    OPENCV+=("-DWITH_$w=OFF")
done
# only core and imgproc are built: the engine scales, blurs and warps pictures with them
lib opencv "$SRC/opencv" "${OPENCV[@]}" -DBUILD_ANDROID_EXAMPLES=OFF -DBUILD_ANDROID_PROJECTS=OFF -DBUILD_DOCS=OFF \
    -DBUILD_PERF_TESTS=OFF -DBUILD_TESTS=OFF -DBUILD_JAVA=OFF -DBUILD_FAT_JAVA_LIB=OFF -DBUILD_ZLIB=OFF \
    -DOPENCV_GENERATE_PKGCONFIG=OFF
cp -f "$PREFIX"/sdk/native/staticlibs/arm64-v8a/*.a "$PREFIX"/sdk/native/3rdparty/libs/arm64-v8a/*.a "$PREFIX/lib/"
if [ ! -f "$STAMPS/ffmpeg" ]; then
    # LGPL build (no --enable-gpl, no --enable-nonfree), no network protocols, no programs. FFmpeg 3.3 is code of 2017:
    # the two -Wno flags give it the leniency compilers had then (its arm64 routines are declared with int strides).
    log "dựng ffmpeg"
    rm -rf "$B/ffmpeg" && mkdir -p "$B/ffmpeg"
    (cd "$B/ffmpeg" && "$SRC/ffmpeg/configure" --enable-cross-compile --target-os=android --arch=aarch64 \
        "--cc=$TC/bin/aarch64-linux-android$API-clang" "--cxx=$TC/bin/aarch64-linux-android$API-clang++" \
        "--ar=$TC/bin/llvm-ar" "--ranlib=$TC/bin/llvm-ranlib" "--nm=$TC/bin/llvm-nm" "--strip=$TC/bin/llvm-strip" \
        "--prefix=$PREFIX" --enable-pic --enable-static --disable-shared --enable-small --disable-programs \
        --disable-doc --disable-avdevice --disable-network --disable-debug \
        --extra-cflags="-Wno-incompatible-function-pointer-types -Wno-int-conversion" \
        && make -j "$JOBS" && make install) > "$B/ffmpeg.log" 2>&1 || fail "dựng ffmpeg (xem $B/ffmpeg.log)"
    grep -q '^License: LGPL version 2.1 or later' "$B/ffmpeg.log" || fail "FFmpeg không còn là bản LGPL"
    touch "$STAMPS/ffmpeg"
fi

# --- archives and text ---------------------------------------------------------------------------------------------
lib lz4 "$SRC/lz4/build/cmake" -DLZ4_BUILD_CLI=OFF -DLZ4_BUILD_LEGACY_LZ4C=OFF -DBUILD_STATIC_LIBS=ON
mkdir -p "$PREFIX/include/lz4" && cp -f "$SRC"/lz4/lib/*.h "$PREFIX/include/lz4/"
ARCHIVE=()
for o in OPENSSL TEST TAR CPIO CAT LZMA ZSTD BZip2 LIBXML2 EXPAT LZ4 LIBB2 ICONV ACL XATTR MBEDTLS NETTLE PCREPOSIX \
    CNG LZO; do ARCHIVE+=("-DENABLE_$o=OFF"); done
lib libarchive "$SRC/libarchive" "${ARCHIVE[@]}" # zip, tar and RAR (its own reader, BSD) with zlib alone
rm -f "$PREFIX/lib/libarchive.so"
if [ -f "$PREFIX/include/archive.h" ]; then
    mkdir -p "$PREFIX/include/libarchive"
    mv -f "$PREFIX/include/archive.h" "$PREFIX/include/archive_entry.h" "$PREFIX/include/libarchive/"
fi
if [ ! -f "$STAMPS/p7zip" ]; then # 7za: 7z, zip, tar, gzip, bzip2, cab. It has no RAR code.
    for f in "$SRC"/krkr2/thirdparty/patch/p7zip/7z*; do sed 's/\r$//' "$f" > "$SRC/p7zip/C/$(basename "$f")"; done
    cp "$SRC/krkr2/thirdparty/patch/p7zip/android_p7zip.cmake" "$SRC/p7zip/CPP/ANDROID/7za/jni/CMakeLists.txt"
fi
NO_INSTALL=1 lib p7zip "$SRC/p7zip/CPP/ANDROID/7za/jni"
mkdir -p "$PREFIX/include/p7zip/C" && cp -f "$B/p7zip/lib7za.a" "$PREFIX/lib/" \
    && cp -f "$SRC"/p7zip/C/*.h "$PREFIX/include/p7zip/C/"
[ -f "$STAMPS/oniguruma" ] \
    || cp -f "$SRC/krkr2/thirdparty/patch/oniguruma/oniguruma.cmake" "$SRC/oniguruma/CMakeLists.txt"
lib oniguruma "$SRC/oniguruma"

# --- SDL and cocos2d-x ---------------------------------------------------------------------------------------------
# SDL without its own JNI_OnLoad (the fork's change: cocos2d-x owns the Java side) and without sensors (SDL 2.0.14
# polls them with a call NDK 29 has taken out)
[ -f "$STAMPS/sdl2" ] || sed 's/\r$//' "$SRC/krkr2/thirdparty/patch/sdl2/android_SDL_android.c" \
    > "$SRC/sdl2/src/core/android/SDL_android.c"
lib sdl2 "$SRC/sdl2" -DSDL_SHARED=OFF -DSDL_STATIC=ON -DHIDAPI=OFF -DSDL_SENSOR=OFF -DSDL_STATIC_PIC=ON \
    -DHAVE_GCC_WDECLARATION_AFTER_STATEMENT=OFF
if [ ! -f "$STAMPS/cocos2d-x" ]; then
    COCOS="$SRC/cocos2d-x"; FORK="$SRC/krkr2/thirdparty/patch/cocos2d-x"
    cp -a "$SRC/cocos-deps/." "$COCOS/external/" && rm -rf "$COCOS/external/.git"
    sed 's/\r$//' "$FORK/android_cocos2dx.cmake" > "$COCOS/CMakeLists.txt"
    for f in CCFileUtils-android.h CCFileUtils-android.cpp; do
        sed 's/\r$//' "$FORK/android_$f" > "$COCOS/cocos/platform/android/$f"
    done
    for f in Java_org_cocos2dx_lib_Cocos2dxHelper.h Java_org_cocos2dx_lib_Cocos2dxHelper.cpp; do
        sed 's/\r$//' "$FORK/android_$f" > "$COCOS/cocos/platform/android/jni/$f"
    done
    # rapidjson of 2015: an assignment to a const member that new clang rejects; rapidjson itself took the body out
    sed -i 's|\(operator=(const GenericStringRef& rhs)\) { s = rhs.s; length = rhs.length; }|\1; // AGVN|' \
        "$COCOS/external/json/document.h"
    grep -q 'rhs); // AGVN' "$COCOS/external/json/document.h" || fail "không sửa được external/json/document.h"
fi
NO_INSTALL=1 lib cocos2d-x "$SRC/cocos2d-x" -DBUILD_TESTS=OFF -DBUILD_LUA_LIBS=OFF -DBUILD_JS_LIBS=OFF
cp -f "$B"/cocos2d-x/lib/libcocos2d.a "$B"/cocos2d-x/lib/libext_*.a \
    "$B/cocos2d-x/engine/cocos/android/libcpp_android_spec.a" "$PREFIX/lib/"
for d in zlib png tiff webp freetype2 chipmunk bullet; do
    cp -f "$SRC/cocos2d-x/external/$d/prebuilt/android/arm64-v8a"/*.a "$PREFIX/lib/"
done
