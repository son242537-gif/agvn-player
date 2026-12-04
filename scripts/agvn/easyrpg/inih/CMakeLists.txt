# AGVN Player - inih (the .ini reader liblcf needs) as a static library: its own build is Meson, and it is one C file.
# Copyright (c) 2026 agvn.io - MIT License.
cmake_minimum_required(VERSION 3.16)
project(inih C)
if(NOT INIH_SOURCE)
    message(FATAL_ERROR "INIH_SOURCE: the inih source tree")
endif()
add_library(inih STATIC "${INIH_SOURCE}/ini.c")
install(TARGETS inih ARCHIVE DESTINATION lib)
install(FILES "${INIH_SOURCE}/ini.h" DESTINATION include)
