/* AGVN Player: SDL and OnscripterYuri are one library here, and each brings a JNI_OnLoad. The build gives them names of
 * their own; Android calls this one, which calls both. Copyright (c) 2026 agvn.io - MIT License. */
#include <jni.h>

jint AGVN_SDL_OnLoad(JavaVM *vm, void *reserved);
jint AGVN_ONS_OnLoad(JavaVM *vm, void *reserved);

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved)
{
    AGVN_ONS_OnLoad(vm, reserved);
    return AGVN_SDL_OnLoad(vm, reserved);
}
