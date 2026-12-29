/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// The app's driver test (app/src/main/cpp/agvn/drivertest) with the PC's own Vulkan. "spoil" leaves out one square.
#include "draw-test.h"
#include <cstdio>
#include <windows.h>

int main(int argc, char **) {
    HMODULE vulkan = LoadLibraryA("vulkan-1.dll");
    if (!vulkan) return puts("no vulkan-1.dll"), 1;
    auto gipa = (PFN_vkGetInstanceProcAddr) (void *) GetProcAddress(vulkan, "vkGetInstanceProcAddr");
    fputs(agvn::drawTest(gipa, argc > 1).c_str(), stdout);
    fflush(stdout);
    TerminateProcess(GetCurrentProcess(), 0); // as on the phone: the process ends with everything it made
}
