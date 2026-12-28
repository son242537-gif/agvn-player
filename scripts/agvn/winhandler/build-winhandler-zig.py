# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""
Builds app/src/main/assets/agvn/agvn-winhandler.exe on a PC without mingw-w64 (build-winhandler.sh), Windows too, with
zig 0.13.0 alone: python3 build-winhandler-zig.py <zig> [out.exe]. No timestamp in the exe: the same zig gives the same
file. AGVN 7's exe was built with it.

zig's copy of the mingw-w64 runtime is for ucrtbase.dll; the exe has always run on msvcrt.dll, which every Wine has. So
its start-up and printf are that copy's, compiled for msvcrt.dll, zig-msvcrt.c adds the few functions the copy leaves
out, and the import libraries hold IMPORTS and no more, what the exe of build-winhandler.sh imports: code that needs
another function does not link, instead of not starting under some Wine.
"""
import hashlib, os, subprocess, sys, tempfile

IMPORTS = {
    'KERNEL32.dll': '''
        CloseHandle CreateProcessW CreateThread CreateToolhelp32Snapshot DeleteCriticalSection
        EnterCriticalSection ExitProcess FlushInstructionCache GetCommandLineW GetCurrentProcessId
        GetExitCodeProcess GetLastError GetProcessAffinityMask GetStartupInfoA GetTickCount
        InitializeCriticalSection IsDBCSLeadByteEx IsWow64Process K32GetProcessMemoryInfo LeaveCriticalSection
        MultiByteToWideChar OpenProcess Process32First Process32Next QueryFullProcessImageNameA
        ReadProcessMemory ResumeThread SetProcessAffinityMask SetUnhandledExceptionFilter Sleep TerminateProcess
        TlsGetValue VirtualAllocEx VirtualFreeEx VirtualProtect VirtualProtectEx VirtualQuery
        WaitForSingleObject WideCharToMultiByte WriteProcessMemory lstrcmpW''',
    'msvcrt.dll': '''
        __C_specific_handler ___lc_codepage_func ___mb_cur_max_func __getmainargs __initenv __iob_func
        __set_app_type __setusermatherr _acmdln _amsg_exit _cexit _commode _errno _fmode _initterm _ismbblead
        _lock _onexit _snwprintf _stricmp _strnicmp _unlock _wcsicmp abort calloc exit fprintf fputc free fwrite
        localeconv malloc memcpy memset signal strcmp strerror strlen strncmp strncpy vfprintf wcschr wcscmp
        wcscpy wcslen wcstol''',
    'ntdll.dll': '''
        NtQueryInformationProcess''',
    'SHELL32.dll': '''
        CommandLineToArgvW ShellExecuteA ShellExecuteExW''',
    'USER32.dll': '''
        EnumThreadWindows EnumWindows GetClassNameW GetClipCursor GetCursorInfo GetCursorPos GetForegroundWindow
        GetGUIThreadInfo GetSystemMetrics GetWindow GetWindowLongW GetWindowThreadProcessId IsIconic IsWindow
        IsWindowVisible SendInput SetForegroundWindow ShowWindow SystemParametersInfoW keybd_event mouse_event''',
    'WS2_32.dll': '''
        WSACleanup WSAStartup bind closesocket htons inet_addr recvfrom sendto socket''',
}
DATA = {'_commode', '_fmode', '_acmdln', '__initenv'}  # variables, not functions
RUNTIME = '''crt/crtexe crt/crtexewin crt/gccmain crt/natstart crt/merr crt/usermatherr crt/CRT_fp10 crt/_newmode
    crt/wildcard crt/xncommod crt/xtxtmode crt/cinitexe crt/dllargv crt/pesect crt/pseudo-reloc crt/pseudo-reloc-list
    crt/tlssup crt/tlsmcrt crt/tlsthrd crt/crt_handler crt/mingw_helpers crt/xthdloc stdio/mingw_vfprintf
    stdio/mingw_pformat gdtoa/g__fmt gdtoa/gdtoa gdtoa/gmisc gdtoa/misc gdtoa/dmisc misc/strnlen misc/wcsnlen'''.split()

here = os.path.dirname(os.path.abspath(__file__))
repo = os.path.normpath(os.path.join(here, '..', '..', '..'))
cpp = os.path.join(repo, 'app', 'src', 'main', 'cpp')
zig = os.path.abspath(sys.argv[1])
out = os.path.abspath(sys.argv[2]) if len(sys.argv) > 2 else os.path.join(
    repo, 'app', 'src', 'main', 'assets', 'agvn', 'agvn-winhandler.exe')
mingw = os.path.join(os.path.dirname(os.path.realpath(zig)), 'lib', 'libc', 'mingw')


def run(*command):
    done = subprocess.run([zig, *command], capture_output=True, text=True, encoding='utf-8', errors='replace')
    if done.returncode: sys.exit(done.stdout + done.stderr)
    return done.stdout


def compile(source, name, *flags):
    made = os.path.join(work, name + '.o')
    run('cc', '-target', 'x86_64-windows-gnu', '-mcpu=x86_64', '-O2', '-g0', '-fno-sanitize=undefined',
        '-fno-stack-protector', '-fno-strict-aliasing', '-U__MSVCRT_VERSION__', '-D__MSVCRT_VERSION__=0x700', *flags,
        '-c', source, '-o', made)
    return made


def heap_pad_stub():
    """/heappad's 32-bit code, as bytes for heap-pad.c. clang reads one line of it only as bytes: sub ebx, 2b - page"""
    with open(os.path.join(cpp, 'agvn', 'heap-pad-stub.s'), encoding='utf-8') as f: code = f.read()
    line = 'sub ebx, offset 2b - page'
    if line not in code: sys.exit('heap-pad-stub.s changed: ' + line)
    stub = os.path.join(work, 'stub.s')
    with open(stub, 'w', encoding='utf-8') as f: f.write(code.replace(line, '.byte 0x81, 0xEB\n        .long 2b - page'))
    run('cc', '-target', 'x86-windows-gnu', '-c', stub, '-o', os.path.join(work, 'stub.o'))
    with open(os.path.join(work, 'stub.o'), 'rb') as f: coff = f.read()
    number = lambda at, size: int.from_bytes(coff[at:at + size], 'little')
    section = next(at for at in range(20 + number(16, 2), len(coff), 40) if coff[at:at + 8].rstrip(b'\0') == b'.text')
    code = coff[number(section + 20, 4):][:number(section + 16, 4)]
    code += b'\x90' * (-len(code) % 16)
    with open(os.path.join(work, 'heap-pad-stub.h'), 'w') as f:
        f.write('static const unsigned char heap_pad_stub_bin[] = {%s};\n' % ', '.join('0x%02x' % b for b in code))


if run('version').strip() != '0.13.0': print('warning: AGVN 7 was built with zig 0.13.0')
with tempfile.TemporaryDirectory() as work:
    heap_pad_stub()
    ours = ['-DPSAPI_VERSION=2', '-include', 'winsock2.h', '-include', 'windows.h', '-I' + work]
    parts = [compile(os.path.join(cpp, 'winlator', 'winhandler.c'), 'winhandler', *ours),
             compile(os.path.join(cpp, 'agvn', 'heap-pad.c'), 'heap-pad', *ours)]
    theirs = ['-std=gnu11', '-D_CRTBLD', '-D_SYSCRT=1', '-DCRTDLL=1', '-D__USE_MINGW_ANSI_STDIO=0', '-U_WIN32_WINNT',
              '-D_WIN32_WINNT=0x0f00', '-I' + os.path.join(mingw, 'include')]
    for name in RUNTIME: parts.append(compile(os.path.join(mingw, *(name + '.c').split('/')), name.replace('/', '_'), *theirs))
    parts.append(compile(os.path.join(here, 'zig-msvcrt.c'), 'zig-msvcrt', *theirs))
    for dll, names in IMPORTS.items():
        library = os.path.join(work, dll.split('.')[0])
        with open(library + '.def', 'w') as f:
            f.write('LIBRARY "%s"\nEXPORTS\n' % dll)
            for name in names.split(): f.write(name + (' DATA' if name in DATA else '') + '\n')
        run('dlltool', '-m', 'i386:x86-64', '-d', library + '.def', '-l', library + '.a')
        parts.append(library + '.a')
    run('lld-link', '-lldmingw', '-machine:x64', '-subsystem:windows,5.2', '-osversion:4.0', '-entry:WinMainCRTStartup',
        '-out:' + out, '-debug:none', '-timestamp:0', '-tsaware:no', '-stack:0x200000,0x1000', '-opt:ref', '-opt:noicf',
        *parts)
with open(out, 'rb') as f: print(hashlib.sha256(f.read()).hexdigest(), out)
