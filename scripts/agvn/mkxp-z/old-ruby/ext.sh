# AGVN Player - sourced by build-old-ruby.sh once libruby-static.a is built. On the phone Ruby cannot load an extension
# from a file, so what a game's script may `require` or name is compiled into the library here:
#   zlib           RPG Maker's own Ruby has it built in; scripts compress saves with it
#   Ruby 1.9 only  every encoding and transcoder of enc/ (String#encode, force_encoding: Shift_JIS, GBK, UTF-16...)
# and Init_ext(), the list of them: Ruby's own start-up (ruby_options) calls it, and mkxp-z calls it after ruby_init().
# Uses V, SRC, AND, HOST, MINI, TC, API, ANDROID_CFLAGS, fail from build-old-ruby.sh.
# Copyright (c) 2026 agvn.io - MIT License.
EXT="$AND/agvn-ext"
rm -rf "$EXT" && mkdir -p "$EXT"
if [ "$V" = 1.9 ]; then EXT_INC=("-I$AND/.ext/include/aarch64-linux-android" "-I$SRC/include" "-I$SRC" "-I$AND")
else EXT_INC=("-I$SRC" "-I$AND"); fi
ext_cc() { # ext_cc <object name> <source> <more flags...>
    local out=$1 src=$2
    shift 2
    # shellcheck disable=SC2086 # ANDROID_CFLAGS is a list of flags
    "$TC/bin/aarch64-linux-android$API-clang" $ANDROID_CFLAGS "${EXT_INC[@]}" "$@" -c -o "$EXT/$out.o" "$src" \
        2> "$EXT/$out.log" || fail "không dựng được $out (xem $EXT/$out.log)"
}

INITS=() # "<the name `require` knows>:<its Init function>", in the order they must run
if [ "$V" = 1.9 ]; then
    # encdb.h lists every encoding, alias and copy (Windows-31J is a copy of Shift_JIS); the build's Ruby writes it
    (cd "$AND" && make "MINIRUBY=$MINI" "BASERUBY=$HOST/miniruby -I$SRC/lib" encdb.h > "$EXT/encdb.log" 2>&1) \
        || fail "không tạo được encdb.h (xem $EXT/encdb.log)"
    ext_cc enc-encdb "$SRC/enc/encdb.c"
    INITS+=("enc/encdb.so:Init_encdb")
    for src in "$SRC"/enc/*.c; do # in name order: gb2312 is defined from euc_kr, which comes before it
        name=$(basename "$src" .c)
        case "$name" in ascii | us_ascii | unicode | utf_8 | encdb) continue ;; esac # those four are in libruby already
        ext_cc "enc-$name" "$src" "-I$SRC/enc" -DONIG_ENC_REGISTER=rb_enc_register
        INITS+=("enc/$name.so:Init_$name")
    done
    for src in "$SRC"/enc/trans/*.c; do
        name=$(basename "$src" .c)
        # newline is in libruby already; transdb only tells Ruby which file to load, and here all are loaded
        case "$name" in newline | transdb) continue ;; esac
        # enc/big5.c and enc/trans/big5.c both define Init_big5: the transcoders get their own names
        ext_cc "trans-$name" "$src" "-I$SRC/enc/trans" "-DInit_$name=Init_trans_$name"
        INITS+=("enc/trans/$name.so:Init_trans_$name")
    done
fi
ext_cc zlib "$SRC/ext/zlib/zlib.c" -DOS_CODE=OS_UNIX -DHAVE_ZLIB_H -DHAVE_CRC32_COMBINE -DHAVE_ADLER32_COMBINE \
    -DHAVE_TYPE_Z_CRC_T
INITS+=("zlib.so:Init_zlib")

{
    echo "/* Made by scripts/agvn/mkxp-z/old-ruby/ext.sh: Ruby's ext/extinit.c of a build with static extensions. */"
    echo "void ruby_init_ext(const char *name, void (*init)(void));"
    for i in "${INITS[@]}"; do echo "void ${i#*:}(void);"; done
    echo "void Init_ext(void) {"
    for i in "${INITS[@]}"; do echo "    ruby_init_ext(\"${i%%:*}\", ${i#*:});"; done
    echo "}"
} > "$EXT/extinit.c"
ext_cc extinit "$EXT/extinit.c"
# Ruby's own library carries dmyext.o, an Init_ext() that lists nothing: ours takes its place
"$TC/bin/llvm-ar" d "$AND/libruby-static.a" dmyext.o 2> "$EXT/ar.log" || fail "không bỏ được dmyext.o"
"$TC/bin/llvm-ar" rs "$AND/libruby-static.a" "$EXT"/*.o 2>> "$EXT/ar.log" || fail "không thêm được vào libruby-static.a"
"$TC/bin/llvm-nm" "$AND/libruby-static.a" 2> /dev/null | grep -c ' T Init_ext$' | grep -qx 1 \
    || fail "libruby-static.a phải có đúng một Init_ext"
log "dựng sẵn trong thư viện: ${#INITS[@]} phần (zlib$([ "$V" = 1.9 ] && echo ", bảng mã và bộ chuyển mã"))"
