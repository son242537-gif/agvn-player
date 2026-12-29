# AGVN: libagvnbcn.so, a Vulkan layer the games' Vulkan loader is told of (AgvnBcnLayer.java): BCn textures on a GPU
# that cannot read them, for DXVK 2.x too (layer.h). Its shaders go into it as SPIR-V.
file(GLOB BCN_SHARED CONFIGURE_DEPENDS ${CMAKE_CURRENT_LIST_DIR}/*.glsl)
set(BCN_SHADERS "")
foreach(name bc123 bc45 bc6 bc7)
    add_custom_command(
        OUTPUT ${CMAKE_CURRENT_BINARY_DIR}/bcn_${name}.h
        COMMAND glslangValidator -V --vn bcn_${name}
                -x -o ${CMAKE_CURRENT_BINARY_DIR}/bcn_${name}.h
                ${CMAKE_CURRENT_LIST_DIR}/${name}.comp
        DEPENDS ${CMAKE_CURRENT_LIST_DIR}/${name}.comp ${BCN_SHARED}
        COMMENT "Compiling ${name}.comp -> bcn_${name}.h"
    )
    list(APPEND BCN_SHADERS ${CMAKE_CURRENT_BINARY_DIR}/bcn_${name}.h)
endforeach()

add_library(agvnbcn SHARED
        agvn/bcn/layer.cpp
        agvn/bcn/formats.cpp
        agvn/bcn/queries.cpp
        agvn/bcn/images.cpp
        agvn/bcn/commands.cpp
        agvn/bcn/copies.cpp
        agvn/bcn/strips.cpp
        agvn/bcn/decoder.cpp
        ${BCN_SHADERS}
)

target_include_directories(agvnbcn PRIVATE ${CMAKE_CURRENT_BINARY_DIR})
target_compile_features(agvnbcn PRIVATE cxx_std_17)
target_compile_options(agvnbcn PRIVATE -O2 -Wall -Wextra -fvisibility=hidden -fno-exceptions -fno-rtti)
target_link_options(agvnbcn PRIVATE -Wl,--exclude-libs,ALL)
