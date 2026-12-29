/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// AgvnDriverTestService: loads a driver as the app does for its own questions (winlator/vulkan.c) and has it draw.
#include "draw-test.h"
#include <adrenotools/driver.h>
#include <dlfcn.h>
#include <jni.h>

static std::string text(JNIEnv *env, jstring s) {
    if (!s) return "";
    const char *chars = env->GetStringUTFChars(s, nullptr);
    std::string out(chars);
    env->ReleaseStringUTFChars(s, chars);
    return out;
}

extern "C" JNIEXPORT jstring JNICALL Java_com_winlator_cmod_agvn_AgvnDriverTestService_run(
        JNIEnv *env, jclass, jstring temp, jstring appLibraries, jstring driverDir, jstring library) {
    // a driver of the phone's maker packed for the app needs these beside it, as in vulkan.c
    if (library) for (const char *name : {"/system/lib64/libjpeg.so", "libcrypto.so"}) dlopen(name, RTLD_GLOBAL | RTLD_NOW);
    void *vulkan = library
            ? adrenotools_open_libvulkan(RTLD_LOCAL | RTLD_NOW, ADRENOTOOLS_DRIVER_CUSTOM, text(env, temp).c_str(),
                                         text(env, appLibraries).c_str(), text(env, driverDir).c_str(),
                                         text(env, library).c_str(), nullptr, nullptr)
            : dlopen("libvulkan.so", RTLD_LOCAL | RTLD_NOW);
    auto gipa = vulkan ? (PFN_vkGetInstanceProcAddr) dlsym(vulkan, "vkGetInstanceProcAddr") : nullptr;
    return env->NewStringUTF(gipa ? agvn::drawTest(gipa, false).c_str() : "error=no driver\n");
}
