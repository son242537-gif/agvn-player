# AGVN Player - the resampler of speexdsp alone, which is all EasyRPG Player uses of it (audio_resampler.cpp).
# speexdsp's own build is autotools; this builds libspeexdsp/resample.c the way its configure does for a
# floating-point target without NEON intrinsics, and installs the headers the Player includes.
# Copyright (c) 2026 agvn.io - MIT License.
cmake_minimum_required(VERSION 3.16)
project(speexdsp C)
if(NOT SPEEXDSP_SOURCE)
    message(FATAL_ERROR "SPEEXDSP_SOURCE: the speexdsp source tree")
endif()
set(TYPES "${CMAKE_CURRENT_BINARY_DIR}/include/speex/speexdsp_config_types.h")
file(WRITE "${TYPES}" "#ifndef __SPEEX_TYPES_H__\n#define __SPEEX_TYPES_H__\n#include <stdint.h>\n\
typedef int16_t spx_int16_t;\ntypedef uint16_t spx_uint16_t;\ntypedef int32_t spx_int32_t;\n\
typedef uint32_t spx_uint32_t;\n#endif\n")
add_library(speexdsp STATIC "${SPEEXDSP_SOURCE}/libspeexdsp/resample.c")
target_include_directories(speexdsp PRIVATE "${SPEEXDSP_SOURCE}/include" "${SPEEXDSP_SOURCE}/libspeexdsp"
    "${CMAKE_CURRENT_BINARY_DIR}/include" "${CMAKE_CURRENT_BINARY_DIR}/include/speex")
target_compile_definitions(speexdsp PRIVATE FLOATING_POINT EXPORT= VAR_ARRAYS)
install(TARGETS speexdsp ARCHIVE DESTINATION lib)
install(FILES "${SPEEXDSP_SOURCE}/include/speex/speex_resampler.h" "${SPEEXDSP_SOURCE}/include/speex/speexdsp_types.h"
    "${TYPES}" DESTINATION include/speex)
