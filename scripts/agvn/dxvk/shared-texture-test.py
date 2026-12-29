#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Shows on a Windows PC why an Unreal game's movies had stripes, and that agvn/AgvnDxvkKeyedMutex.java mends it.

A game that plays movies with Electra Player gets the app's DXVK 2.3.1 without the lock of a shared texture. This runs
shared-texture-test.cpp with that d3d11.dll twice, without and with the wait the app puts back (WAIT in the Java file,
read from there), and counts the pictures the second device read before they were written.

Usage: shared-texture-test.py <C++ compiler, such as "zig c++ -target x86_64-windows-gnu">
Needs: Windows 10 or 11, a graphics card whose Vulkan driver shares memory between devices (NVIDIA's does).
"""
import os
import re
import shlex
import subprocess
import sys
import tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(HERE)))
JAVA = os.path.join(ROOT, "app", "src", "main", "java", "com", "winlator", "cmod", "agvn", "AgvnDxvkKeyedMutex.java")
NAME = (b"VK_KHR_win32_keyed_mutex\0", b"VK_KHR_win32_keyed_muteX\0")
# the app's 64-bit builds of DXVK 2.3.1, in the order of WAIT: the package in assets/dxwrapper and its folder's name
BUILDS = (("dxvk-2.3.1", "./system32/"), ("dxvk-2.3.1-arm64ec-gplasync", "system32/"))


def places():
    """WAIT of the Java file: for each build its places, each (as DXVK has it, as changed)."""
    with open(JAVA, encoding="utf-8") as f:
        table = f.read().split("WAIT = {", 1)[1].split("}}};", 1)[0]
    pairs = [tuple(bytes.fromhex(half) for half in pair)
             for pair in re.findall(r'\{"([0-9a-f ]+)", "([0-9a-f ]+)"\}', table + "}")]
    return [pairs[i:i + 2] for i in range(0, len(pairs), 2)]


def dll(build, name):
    """A file of the app's package {build}, by Windows' own tar, or GNU tar and zstd."""
    package, folder = build
    archive = os.path.join(ROOT, "app", "src", "main", "assets", "dxwrapper", package + ".tzst")
    tar = [os.path.join(os.environ["SystemRoot"], "System32", "tar.exe")] if os.name == "nt" else ["tar", "--zstd"]
    return subprocess.run(tar + ["-xOf", archive, folder + name], check=True, stdout=subprocess.PIPE).stdout


def changed(data, pairs):
    for made, new in pairs:
        if data.count(made) != 1 or len(made) != len(new):
            raise ValueError("not there exactly once: " + made.hex())
        data = data.replace(made, new)
    return data


def main(argv):
    if len(argv) != 2 or os.name != "nt":
        sys.exit(__doc__)
    d3d11, dxgi = dll(BUILDS[0], "d3d11.dll"), dll(BUILDS[0], "dxgi.dll")
    lockless = changed(d3d11, [NAME])
    with tempfile.TemporaryDirectory() as work:
        exe = os.path.join(work, "shared-texture-test.exe")
        subprocess.run(shlex.split(argv[1], posix=False) + ["-O2", "-o", exe,
                       os.path.join(HERE, "shared-texture-test.cpp"), "-ldxguid", "-luuid"], check=True)
        with open(os.path.join(work, "dxgi.dll"), "wb") as f:
            f.write(dxgi)
        for said, data in ("without the wait", lockless), ("with the wait", changed(lockless, places()[0])):
            with open(os.path.join(work, "d3d11.dll"), "wb") as f:
                f.write(data)
            for busy in 0, 8:
                out = subprocess.run([exe, "500", str(busy)], cwd=work, stdout=subprocess.PIPE,
                                     stderr=subprocess.DEVNULL, env={**os.environ, "DXVK_LOG_PATH": "none"}).stdout
                result = re.search(r"RESULT .*", out.decode("utf-8", "replace"))
                print("%s, GPU %s: %s" % (said, "busy" if busy else "idle", result.group() if result else out))


if __name__ == "__main__":
    main(sys.argv)
