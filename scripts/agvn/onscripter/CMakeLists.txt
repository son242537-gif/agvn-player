# AGVN Player - OnscripterYuri as one library for the app (build-onsyuri.sh). Copyright (c) 2026 agvn.io - MIT License.
# The sources, definitions and libraries are the ones of config_android in OnscripterYuri's own CMakeLists.txt, from which
# build-onsyuri.sh reads the list of sources (ONS_CODE); Lua and bzip2, which have no CMake of their own, are built here
# too. SRC: the build's source folder; PREFIX: where its libraries are.
cmake_minimum_required(VERSION 3.22)
project(onsyuri C CXX)
set(CMAKE_CXX_STANDARD 11)

file(GLOB LUA_CODE "${SRC}/lua/l*.c")
list(FILTER LUA_CODE EXCLUDE REGEX "/(lua|ltests)\\.c$")
add_library(lua STATIC ${LUA_CODE})
target_compile_definitions(lua PRIVATE LUA_COMPAT_5_3)
add_library(bz2 STATIC "${SRC}/bzip2/blocksort.c" "${SRC}/bzip2/huffman.c" "${SRC}/bzip2/crctable.c"
    "${SRC}/bzip2/randtable.c" "${SRC}/bzip2/compress.c" "${SRC}/bzip2/decompress.c" "${SRC}/bzip2/bzlib.c")

list(TRANSFORM ONS_CODE PREPEND "${SRC}/onsyuri/")
add_library(onsyuri SHARED ${ONS_CODE} agvn_jni.c)
target_include_directories(onsyuri PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/include" "${SRC}/lua" "${SRC}/bzip2"
    "${PREFIX}/include" "${PREFIX}/include/SDL2")
target_compile_definitions(onsyuri PRIVATE USE_LUA USE_BUILTIN_LAYER_EFFECTS ENABLE_1BYTE_CHAR ANDROID USE_PARALLEL
    USE_GLES USE_FILELOG UTF8_FILESYSTEM SDL_JAVA_PACKAGE_PATH=com_winlator_cmod_agvn)
set_source_files_properties("${SRC}/onsyuri/src/onsyuri/onscripter_main.cpp" PROPERTIES COMPILE_DEFINITIONS
    "JNI_OnLoad=AGVN_ONS_OnLoad;JNI_OnUnload=AGVN_ONS_OnUnload")
target_compile_options(onsyuri PRIVATE $<$<COMPILE_LANGUAGE:CXX>:-Wno-invalid-source-encoding>)
target_link_directories(onsyuri PRIVATE "${PREFIX}/lib")
target_link_options(onsyuri PRIVATE -Wl,--build-id=none -Wl,--no-undefined -Wl,-z,max-page-size=16384)
target_link_libraries(onsyuri PRIVATE lua bz2 SDL2_mixer SDL2_image SDL2_ttf freetype jpeg SDL2
    z GLESv1_CM GLESv2 OpenSLES android log dl m)
