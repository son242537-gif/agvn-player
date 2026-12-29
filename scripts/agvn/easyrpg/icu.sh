# AGVN Player - sourced by build-easyrpg.sh. ICU for liblcf: the code pages games were written in (ucnv), guessing which
# one a game uses (ucsdet) and NFKC. ICU's full data is 30 MB; the library gets a data file with only the converters,
# their alias table and nfkc.nrm, cut from ICU's own data with ICU's icupkg (built here for this computer first, as
# any cross build of ICU needs). Copyright (c) 2026 agvn.io - MIT License.
# The converters kept (ICU's names): what liblcf opens for a game's code page (reader_util.cpp: 932 Japanese, 949
# Korean, 936 and 950 Chinese, 874 Thai, 1250-1258 with Vietnamese), the tables those are built on, and what its
# guess of an unmarked game's code page can name besides (EUC-JP, KOI8-R, ISO-8859-9). icu-check.cpp, run below on
# this computer with the cut data alone, opens each and converts with it.
ICU_KEEP="
    ibm-943_P15A-2003 windows-949-2000 ibm-1363_P11B-1998 windows-936-2000 ibm-1386_P100-2001
    windows-950-2000 ibm-1373_P100-2002 windows-874-2000
    ibm-5346_P100-1998 ibm-5347_P100-1998 ibm-5348_P100-1997 ibm-5349_P100-1998 ibm-5350_P100-1998
    ibm-9447_P100-2002 ibm-9448_X100-2005 ibm-9449_P100-2002 ibm-5354_P100-1998
    euc-jp-2007 ibm-878_P100-1996 ibm-920_P100-1995"
ICU_ARGS=(--enable-static --disable-shared --enable-strict=no --disable-tests --disable-samples --disable-dyload
    --disable-extras --disable-icuio --disable-layoutex --with-data-packaging=static --enable-draft=no)
# for this computer: its compiler (nothing set: the one ICU's configure finds), and the names of ICU's libraries
HOST_CXX=(c++) HOST_ENV=() HOST_LIBS=(lib/libicui18n.a lib/libicuuc.a stubdata/libicudata.a -lpthread -ldl)
ICU_MAKE=(make -j "$JOBS") HOST_MAKE=()
if [ -n "$EXE" ]; then
    # Windows has no compiler of its own: Zig brings one. ICU's rules for it build static libraries (libsicu...) but
    # name the shared ones when they link the tools; make's own shell has a space in its path
    ZIG="${ZIG:-zig}"; command -v "$ZIG" > /dev/null || fail "thiếu Zig (đặt ZIG=<đường dẫn zig.exe>, xem README.md)"
    export ZIG_LOCAL_CACHE_DIR="$WORK/zig" ZIG_GLOBAL_CACHE_DIR="$WORK/zig"
    HOST_CXX=("$ZIG" c++) HOST_ENV=("CC=$ZIG cc" "CXX=$ZIG c++" "AR=$ZIG ar" "RANLIB=$ZIG ranlib")
    HOST_LIBS=(lib/libsicuin.a lib/libsicuuc.a stubdata/libsicudt.a)
    ICU_MAKE+=("SHELL=$(cygpath -ms /usr/bin/sh.exe)")
    HOST_MAKE=(ICULIBS_DT=-lsicudt ICULIBS_UC=-lsicuuc ICULIBS_I18N=-lsicuin ICULIBS_TOOLUTIL=-lsicutu)
fi
if [ ! -f "$STAMPS/icu" ]; then
    log "dựng ICU cho máy này (để có công cụ của nó)"
    rm -rf "$B/icu-host" "$B/icu" && mkdir -p "$B/icu-host" "$B/icu"
    (cd "$B/icu-host" && env -u CC -u CXX -u CFLAGS -u CXXFLAGS -u LDFLAGS "${HOST_ENV[@]}" \
        ../../src/icu/source/configure "${ICU_ARGS[@]}" > "$B/icu-host.log" 2>&1 \
        && "${ICU_MAKE[@]}" "${HOST_MAKE[@]}" >> "$B/icu-host.log" 2>&1) || fail "ICU cho máy này (xem $B/icu-host.log)"
    dat=$(ls "$SRC"/icu/source/data/in/icudt*l.dat)
    full="$WORK/icu-full/$(basename "$dat")" # icupkg takes the package's name from the file's
    [ -f "$full" ] || { mkdir -p "$WORK/icu-full" && cp "$dat" "$full"; }
    "$B/icu-host/bin/icupkg" -l "$full" | tr -d '\r' > "$B/icu-items.txt"
    grep -Ev "^(($(tr -s ' \n' '|' <<< "$ICU_KEEP" | sed 's/^|//; s/|$//'))\.cnv|cnvalias\.icu|nfkc\.nrm)$" \
        "$B/icu-items.txt" > "$B/icu-remove.txt"
    "$B/icu-host/bin/icupkg" -r "$B/icu-remove.txt" "$full" "$dat"
    log "dữ liệu ICU: $(du -h "$full" | cut -f1) còn $(du -h "$dat" | cut -f1), $(grep -c . "$B/icu-items.txt") mục còn $(
        "$B/icu-host/bin/icupkg" -l "$dat" | grep -c .)"
    (cd "$B/icu-host" && "${HOST_CXX[@]}" -std=c++17 -O1 -DU_STATIC_IMPLEMENTATION "-I$SRC/icu/source/common" \
        "-I$SRC/icu/source/i18n" "$HERE/icu-check.cpp" "${HOST_LIBS[@]}" -o "$B/icu-check$EXE") \
        || fail "không dựng được icu-check"
    "$B/icu-check" "$dat" || fail "dữ liệu ICU đã cắt thiếu thứ liblcf cần (icu-check.cpp)"
    log "dựng ICU cho Android"
    target="--target=aarch64-linux-android$API"
    (cd "$B/icu" && CC="$TC/bin/clang$EXE $target" CXX="$TC/bin/clang++$EXE $target" \
        AR="$TC/bin/llvm-ar$EXE" RANLIB="$TC/bin/llvm-ranlib$EXE" CFLAGS="-O2 -fPIC $SAME" CXXFLAGS="-O2 -fPIC $SAME" \
        ../../src/icu/source/configure "${ICU_ARGS[@]}" --host=aarch64-linux-android "--with-cross-build=$B/icu-host" \
        --disable-tools "--prefix=$PREFIX" > "$B/icu.log" 2>&1 && "${ICU_MAKE[@]}" >> "$B/icu.log" 2>&1 \
        && "${ICU_MAKE[@]}" install >> "$B/icu.log" 2>&1) || fail "ICU cho Android (xem $B/icu.log)"
    touch "$STAMPS/icu"
fi
