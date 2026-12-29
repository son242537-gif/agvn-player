# AGVN: libagvnwinelinks.so, preloaded into Wine for an environment that links to Wine's own DLLs instead of holding
# copies of them (agvn/wine-links.c, AgvnWineLinks.java)
add_library(agvnwinelinks SHARED agvn/wine-links.c)
target_compile_options(agvnwinelinks PRIVATE -Wall -Wextra -fvisibility=hidden -U_FORTIFY_SOURCE -D_FORTIFY_SOURCE=0)
target_link_libraries(agvnwinelinks dl)
