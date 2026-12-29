# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
# libadrenotools.so and libhook_impl.so as a game's processes load them: not the APK's, but the ones that
# assets/graphics_driver/wrapper.tzst puts into the system's usr/lib. The same fixed sources as the APK's, linked like
# the two they replace: against that system's libc++_shared.so, with only libadrenotools' own functions to be seen.
# build-wrapper-libs.py runs this.
cmake_minimum_required(VERSION 3.22.1)
project(agvn_wrapper_libs LANGUAGES C CXX)

set(BUILD_SHARED_LIBS ON)
include(${CMAKE_CURRENT_LIST_DIR}/../../../app/src/main/cpp/agvn/adrenotools.cmake)
target_link_libraries(adrenotools log)
foreach(lib adrenotools hook_impl)
    target_link_options(${lib} PRIVATE -Wl,-s,--as-needed,--exclude-libs,ALL)
endforeach()
