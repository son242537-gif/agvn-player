# AGVN: libagvnnonetwork.so, preloaded into Wine for a game whose network the player turned off (agvn/no-network.c,
# AgvnNoNetwork.java)
add_library(agvnnonetwork SHARED agvn/no-network.c)
target_compile_options(agvnnonetwork PRIVATE -Wall -Wextra -fvisibility=hidden)
target_link_libraries(agvnnonetwork dl)
