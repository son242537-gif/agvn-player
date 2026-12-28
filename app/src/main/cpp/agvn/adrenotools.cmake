# AGVN: libadrenotools (a git submodule, not our repository) with the public fix for Android 17, made in copies of two of
# its files in the build folder: the submodule itself stays as prepare-native-deps.sh fetched it.
# Its linkernsbypass looked for the phone's internal dlopen while the library was being loaded, at every start of the
# app, and took the CPU's guard against stray jumps (BTI) off the page of a variable instead of the function's. On
# Android 17 QPR3 the two functions are on different pages and the app ended at once (SIGILL in libdl.so). Now it looks
# at the first use, and the guard goes from the page it jumps to.
# From github.com/bylaws/liblinkernsbypass pull request 6 (commit 6b345182) and github.com/hrydgard/libadrenotools commit
# 8e71ddf1, by Henrik Rydgård, BSD-2-Clause like the files. That it gives up where the guard stays on is ours, after
# GameNative's pull request 2520. Remove this file once the commits in scripts/agvn/pins.txt have the fix.
# The games load copies of their own, from the wrapper package: scripts/agvn/adrenotools.

set(AGVN_ADRENOTOOLS ${CMAKE_CURRENT_LIST_DIR}/../adrenotools)
set(AGVN_BYPASS ${AGVN_ADRENOTOOLS}/lib/linkernsbypass/android_linker_ns.cpp)
set(AGVN_HOOK ${AGVN_ADRENOTOOLS}/src/hook/hook_impl.cpp)
set(AGVN_FIXED ${CMAKE_BINARY_DIR}/agvn-adrenotools)
set_property(DIRECTORY APPEND PROPERTY CMAKE_CONFIGURE_DEPENDS ${AGVN_BYPASS} ${AGVN_HOOK})

function(agvn_change text old new)
    string(FIND "${${text}}" "${old}" at)
    if(at EQUAL -1)
        message(FATAL_ERROR "adrenotools changed, agvn/adrenotools.cmake no longer fits it. Not found:\n${old}")
    endif()
    string(REPLACE "${old}" "${new}" changed "${${text}}")
    set(${text} "${changed}" PARENT_SCOPE)
endfunction()

file(READ ${AGVN_BYPASS} BYPASS_TEXT)
string(REPLACE "\r\n" "\n" BYPASS_TEXT "${BYPASS_TEXT}")
agvn_change(BYPASS_TEXT "#include <sys/mman.h>\n" "#include <sys/mman.h>\n#include <sys/auxv.h>\n#include <asm/hwcap.h>\n")
agvn_change(BYPASS_TEXT "static bool lib_loaded;\n" "static bool lib_loaded;\nstatic void resolve_linker_symbols();\n")
agvn_change(BYPASS_TEXT "    return lib_loaded;\n" [=[
    // Resolved on first use rather than from a constructor: an app that never loads a driver never comes here
    static const bool resolved{(resolve_linker_symbols(), true)};
    (void)resolved;
    return lib_loaded;
]=])
agvn_change(BYPASS_TEXT "__attribute__((constructor)) static void resolve_linker_symbols() {\n" [=[
// The instructions an indirect call may land on in a guarded page: bti c, bti jc, paciasp, pacibsp
static bool is_landing_pad(uint32_t instr) {
    return instr == 0xd503245f || instr == 0xd50324df || instr == 0xd503233f || instr == 0xd503237f;
}

static void resolve_linker_symbols() {
]=])
agvn_change(BYPASS_TEXT "mprotect(align_ptr(reinterpret_cast<void *>(&dlopen)), getpagesize(), PROT_WRITE | PROT_READ | PROT_EXEC);"
                        "mprotect(align_ptr(reinterpret_cast<void *>(&dlopen)), getpagesize(), PROT_READ | PROT_EXEC);")
agvn_change(BYPASS_TEXT "        while (!blInstr->Verify())\n            blInstr++;\n" [=[
        // Give up rather than run off the end if the wrapper doesn't look like that any more
        for (int left{32}; !blInstr->Verify(); blInstr++)
            if (left-- == 0)
                return static_cast<loader_dlopen_t>(nullptr);
]=])
agvn_change(BYPASS_TEXT "    }()};\n\n    // Protect the loader_dlopen function" [=[
    }()};
    if (!loader_dlopen)
        return;

    // Protect the loader_dlopen function]=])
# PROT_WRITE had been added upstream because the old address was on the stack, which must stay writable
agvn_change(BYPASS_TEXT "    mprotect(align_ptr(reinterpret_cast<void *>(&loader_dlopen)), getpagesize(), PROT_WRITE | PROT_READ | PROT_EXEC);\n" [=[
    // Its page can differ from dlopen's. Where the phone refuses, the call below would end the app, so it is not made
    if (mprotect(align_ptr(reinterpret_cast<void *>(loader_dlopen)), getpagesize(), PROT_READ | PROT_EXEC) != 0
            && (getauxval(AT_HWCAP2) & HWCAP2_BTI) && !is_landing_pad(*reinterpret_cast<uint32_t *>(loader_dlopen)))
        return;
]=])
file(WRITE ${AGVN_FIXED}/android_linker_ns.cpp "${BYPASS_TEXT}")

file(READ ${AGVN_HOOK} HOOK_TEXT)
string(REPLACE "\r\n" "\n" HOOK_TEXT "${HOOK_TEXT}")
agvn_change(HOOK_TEXT "    // customDriverDir will be empty if" [=[
    // This library has its own copy of linkernsbypass, which resolves its symbols on first use
    if (!linkernsbypass_load_status()) {
        LOGI("hook_android_dlopen_ext: hook failed: linkernsbypass failed to load!");
        return fallback();
    }

    // customDriverDir will be empty if]=])
agvn_change(HOOK_TEXT "    // https://android.googlesource.com/platform/system/core/+/master/libvndksupport/linker.cpp\n" [=[
    if (!linkernsbypass_load_status())
        return nullptr;

    // https://android.googlesource.com/platform/system/core/+/master/libvndksupport/linker.cpp
]=])
file(WRITE ${AGVN_FIXED}/hook_impl.cpp "${HOOK_TEXT}")

add_subdirectory(${AGVN_ADRENOTOOLS} ${CMAKE_CURRENT_BINARY_DIR}/adrenotools)
set_property(TARGET linkernsbypass PROPERTY SOURCES ${AGVN_FIXED}/android_linker_ns.cpp
        ${AGVN_ADRENOTOOLS}/lib/linkernsbypass/elf_soname_patcher.cpp)
set_property(TARGET hook_impl PROPERTY SOURCES ${AGVN_FIXED}/hook_impl.cpp)
target_include_directories(hook_impl PRIVATE ${AGVN_ADRENOTOOLS}/src/hook)
