# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""
Runs the arm64 code of libraries that hold linkernsbypass (app/src/main/cpp/agvn/adrenotools.cmake) on a PC against a
model of the phone's libdl.so: python3 test-android17.py <libhook_impl.so> [more libraries]. Needs the module unicorn and
ANDROID_HOME with the NDK (llvm-readelf). The model has what ends the app on Android 17 QPR3: pages the CPU guards (BTI,
an indirect call into one must land on an instruction made for it) and the internal function on another page than
dlopen. For each library:
  - loading it (its constructors) must not touch libdl.so;
  - the first use must find the functions, in the layout of Android 17 and in the one before it;
  - where the phone refuses to take the guard off, or dlopen looks different, it must say "not loaded", not crash;
  - where the phone refuses but the function is one an indirect call may land on, it must still work, as it does now.
Without agvn/adrenotools.cmake the first library fails at "loading": SIGILL.
"""
import os, re, struct, subprocess, sys

from unicorn import UC_ARCH_ARM64, UC_HOOK_CODE, UC_HOOK_MEM_INVALID, UC_MODE_ARM, UC_PROT_ALL, Uc, UcError
from unicorn.arm64_const import (UC_ARM64_REG_LR, UC_ARM64_REG_PC, UC_ARM64_REG_SP, UC_ARM64_REG_TPIDR_EL0,
                                 UC_ARM64_REG_X0, UC_ARM64_REG_X1, UC_ARM64_REG_X2)

NDK = os.path.join(os.environ.get('ANDROID_HOME', '/opt/android-sdk'), 'ndk', '29.0.14206865')
HOST = 'windows-x86_64' if os.name == 'nt' else 'linux-x86_64'
READELF = os.path.join(NDK, 'toolchains', 'llvm', 'prebuilt', HOST, 'bin', 'llvm-readelf')
LIB, LIBDL, STUBS, HEAP, STACK, END = 0x10000000, 0x20000000, 0x30000000, 0x40000000, 0x50000000, 0x60000000
PAGE = 0x1000
NOP, RET, BTI_C = 0xd503201f, 0xd65f03c0, 0xd503245f
LANDS = {0xd503245f, 0xd50324df, 0xd503233f, 0xd503237f}  # bti c, bti jc, paciasp, pacibsp
SDK = 37


class Crash(Exception): pass


class Phone:
    """{far}: the internal function is on the page after dlopen's; {refuses}: mprotect fails; {lands}: the internal
    function starts with bti c; {odd}: dlopen calls nothing."""

    def __init__(self, path, far=True, refuses=False, lands=False, odd=False):
        self.refuses, self.calls, self.names, self.before = refuses, [], {}, 0
        self.uc = uc = Uc(UC_ARCH_ARM64, UC_MODE_ARM)
        for at, size in ((LIB, 0x200000), (LIBDL, 0x4000), (STUBS, 0x10000), (HEAP, 0x100000), (STACK, 0x20000), (END, PAGE)):
            uc.mem_map(at, size, UC_PROT_ALL)
        self.dlopen = LIBDL + 0xda0  # as in the crash report of the public fix
        self.inner = LIBDL + (0x1058 if far else 0xf00)
        code = [BTI_C, NOP, NOP, NOP if odd else 0x94000000 | (self.inner - self.dlopen - 12) // 4, RET]
        uc.mem_write(self.dlopen, struct.pack('<5I', *code) + struct.pack('<I', NOP) * 60)
        uc.mem_write(self.inner, struct.pack('<2I', BTI_C if lands else NOP, RET))
        self.guarded = {LIBDL, LIBDL + PAGE}
        uc.reg_write(UC_ARM64_REG_TPIDR_EL0, HEAP + 0x80000)
        self.load(path)
        uc.hook_add(UC_HOOK_CODE, self.step)
        uc.hook_add(UC_HOOK_MEM_INVALID, self.stray)

    def load(self, path):
        text = lambda *a: subprocess.run([READELF, *a, path], capture_output=True, text=True, check=True).stdout
        with open(path, 'rb') as f: data = f.read()
        for off, addr, size in re.findall(r'^\s+LOAD\s+(0x\w+)\s+(0x\w+)\s+0x\w+\s+(0x\w+)', text('-lW'), re.M):
            self.uc.mem_write(LIB + int(addr, 16), data[int(off, 16):int(off, 16) + int(size, 16)])
        self.symbols = {n.split('@')[0]: LIB + int(v, 16) for v, n in re.findall(
            r'^\s*\d+:\s+(\w+)\s+\S+\s+\S+\s+\S+\s+\S+\s+\d+\s+(\S+)', text('--dyn-syms', '-W'), re.M)}
        self.relocations(text('-rW'))
        array = dict(re.findall(r'\((INIT_ARRAY|INIT_ARRAYSZ)\)\s+(\w+)', text('-d')))
        self.start = [self.read(LIB + int(array['INIT_ARRAY'], 16) + i) for i in range(0, int(array['INIT_ARRAYSZ']), 8)
                      ] if array else []

    def relocations(self, listing):
        for line in listing.splitlines():
            relative = re.match(r'(?:\w{4}:  \w{16}|\s{24})\s?(\w{16})$', line)  # .relr.dyn: the address alone
            if relative: self.write(LIB + int(relative[1], 16), LIB + self.read(LIB + int(relative[1], 16)))
            entry = re.match(r'(\w{16})\s+\w{16}\s+(R_AARCH64_\w+)\s+(?:(\w{16})\s+(\S+) \+ )?(\w+)$', line)
            if not entry: continue
            own, name = int(entry[3] or '0', 16), (entry[4] or '').split('@')[0]
            base = LIB + own if own or not name else self.stub(name)
            self.write(LIB + int(entry[1], 16), base + int(entry[5], 16))

    def stub(self, name):
        if name == 'dlopen': return self.dlopen
        for at, there in self.names.items():
            if there == name: return at
        at = STUBS + 8 * len(self.names)
        self.names[at] = name
        self.uc.mem_write(at, struct.pack('<2I', RET, RET))
        return at

    def read(self, at): return struct.unpack('<Q', self.uc.mem_read(at, 8))[0]

    def write(self, at, value): self.uc.mem_write(at, struct.pack('<Q', value & (1 << 64) - 1))

    def string(self, at): return bytes(self.uc.mem_read(at, 200)).split(b'\0')[0].decode() if at else ''

    def stray(self, uc, access, at, size, value, _): raise Crash('SIGSEGV at 0x%x' % at)

    def step(self, uc, at, size, _):
        word = struct.unpack('<I', uc.mem_read(at, 4))[0]
        jumped = self.before & 0xfffffc1f == 0xd63f0000  # blr
        self.before = word
        if jumped and at & -PAGE in self.guarded and word not in LANDS: raise Crash('SIGILL at libdl.so+0x%x' % (at - LIBDL))
        if at == self.inner: self.calls.append('open ' + self.string(uc.reg_read(UC_ARM64_REG_X0))); uc.reg_write(UC_ARM64_REG_X0, 0x77)
        if at in self.names: self.answer(self.names[at], *(uc.reg_read(r) for r in (UC_ARM64_REG_X0, UC_ARM64_REG_X1, UC_ARM64_REG_X2)))

    def answer(self, name, a, b, c):
        result = 0
        if name == 'mprotect':
            if self.refuses: result = -1
            elif not c & 0x10: self.guarded -= set(range(a & -PAGE, a + b, PAGE))
            self.calls.append('mprotect 0x%x %d' % (a, c))
        elif name == 'getpagesize': result = PAGE
        elif name == 'getauxval': result = 1 << 17  # HWCAP2_BTI
        elif name in ('__system_property_get', 'android_get_device_api_level', 'atoi'):
            if name == '__system_property_get': self.uc.mem_write(b, b'%d\0' % SDK)
            result = 2 if name == '__system_property_get' else SDK
        elif name == 'dlsym':
            self.calls.append('dlsym ' + self.string(b))
            result = self.stub(self.string(b))
        elif name == '__cxa_guard_acquire': result = 1 if not self.uc.mem_read(a, 1)[0] else 0
        elif name == '__cxa_guard_release': self.uc.mem_write(a, b'\1')
        elif name.startswith('__loader_'): self.calls.append('use ' + name)
        elif name == '__stack_chk_fail': raise Crash('stack')
        self.uc.reg_write(UC_ARM64_REG_X0, result & (1 << 64) - 1)

    def run(self, at, *args):
        for register, value in zip((UC_ARM64_REG_X0, UC_ARM64_REG_X1, UC_ARM64_REG_X2), args): self.uc.reg_write(register, value)
        self.uc.reg_write(UC_ARM64_REG_SP, STACK + 0x10000)
        self.uc.reg_write(UC_ARM64_REG_LR, END)
        self.before = 0
        try: self.uc.emu_start(at, END, count=100000)
        except UcError as e: raise Crash('%s at 0x%x' % (e, self.uc.reg_read(UC_ARM64_REG_PC)))
        return self.uc.reg_read(UC_ARM64_REG_X0)

    def loaded(self):
        """The library is loaded, then used for the first time. True when it found the phone's functions."""
        for constructor in self.start: self.run(constructor)
        if self.calls: raise Crash('looked for the functions while being loaded')
        if 'linkernsbypass_load_status' in self.symbols: return self.run(self.symbols['linkernsbypass_load_status']) & 1 == 1
        self.uc.mem_write(HEAP, b'vulkan.test.so\0')  # the wrapper's libraries show only their own functions
        if 'hook_android_load_sphal_library' in self.symbols: self.run(self.symbols['hook_android_load_sphal_library'], HEAP, 2)
        else: self.run(self.symbols['adrenotools_open_libvulkan'], 2, 0, 0)
        return any(c.startswith('use __loader_') for c in self.calls)


failed = 0
for library in sys.argv[1:]:
    for name, phone, want in (('Android 17', {}, True), ('Android 16', {'far': False}, True),
                              ('mprotect refused', {'refuses': True}, False),
                              ('mprotect refused, a function made for it', {'refuses': True, 'lands': True}, True),
                              ('another dlopen', {'odd': True}, False)):
        try: got = Phone(library, **phone).loaded()
        except Crash as e: got = e
        ok = got is want
        failed += not ok
        print('%s %s, %s: %s' % ('ok  ' if ok else 'FAIL', os.path.basename(library), name,
                                 got if isinstance(got, Crash) else 'works' if got else 'not loaded'))
sys.exit(failed > 0)
