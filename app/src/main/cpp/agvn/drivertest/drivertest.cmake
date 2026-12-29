# AGVN: libagvndrivertest.so, test pictures for a graphics driver (AgvnDriverTestService.java, draw-test.h).
set(DRIVERTEST_SHADERS "")
foreach(stage vert frag)
    add_custom_command(
        OUTPUT ${CMAKE_CURRENT_BINARY_DIR}/drivertest_${stage}.h
        COMMAND glslangValidator -V --vn drivertest_${stage}
                -o ${CMAKE_CURRENT_BINARY_DIR}/drivertest_${stage}.h
                ${CMAKE_CURRENT_LIST_DIR}/picture.${stage}
        DEPENDS ${CMAKE_CURRENT_LIST_DIR}/picture.${stage}
        COMMENT "Compiling picture.${stage} -> drivertest_${stage}.h"
    )
    list(APPEND DRIVERTEST_SHADERS ${CMAKE_CURRENT_BINARY_DIR}/drivertest_${stage}.h)
endforeach()

add_library(agvndrivertest SHARED
        agvn/drivertest/drivertest_jni.cpp
        agvn/drivertest/draw-test.cpp
        agvn/drivertest/gpu.cpp
        agvn/drivertest/picture.cpp
        ${DRIVERTEST_SHADERS}
)

target_include_directories(agvndrivertest PRIVATE ${CMAKE_CURRENT_BINARY_DIR})
target_compile_features(agvndrivertest PRIVATE cxx_std_17)
target_compile_options(agvndrivertest PRIVATE -O2 -Wall -Wextra -Wno-missing-field-initializers -fvisibility=hidden)
target_link_options(agvndrivertest PRIVATE -Wl,--exclude-libs,ALL)
target_link_libraries(agvndrivertest adrenotools log dl)
