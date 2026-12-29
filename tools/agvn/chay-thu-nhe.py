#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""Chạy mọi bài thử nhẹ của kho: game web và trạm nhận nhật ký (node), Ren'Py, bộ công cụ, bản dịch (Python).

Dùng: python tools/agvn/chay-thu-nhe.py
Mỗi tệp một dòng ĐẠT hoặc HỎNG, bài hỏng kèm đoạn cuối nó in ra. Có bài hỏng, hoặc thiếu node, thì mã trả về là 1.
dang-ban-cap-nhat.ps1 chạy nó trước khi dựng một bản phát hành, GitHub chạy nó mỗi lần đẩy mã
(.github/workflows/tests.yml). Bài thử Java là việc của Gradle: gradlew testReleaseUnitTest.
"""
import concurrent.futures
import glob
import os
import shutil
import subprocess
import sys
import time

TOOLS = os.path.dirname(os.path.abspath(__file__))
TESTS = os.path.join(TOOLS, "tests")
NODE_NOT_ON_PATH = "C:/_gamesafe_work/tools/node-*/node.exe"  # the maintainer's PC
LIMIT = 300  # seconds for one file; a web game's test takes about 60


def without_node(env):
    """test_toolkit.py runs most of the web games' tests itself where it finds node; here each has a turn of its own."""
    folders = [f for f in env.get("PATH", "").split(os.pathsep) if not shutil.which("node", path=f)]
    return dict(env, PATH=os.pathsep.join(folders))


def run(command, env):
    began = time.time()
    idle = getattr(subprocess, "BELOW_NORMAL_PRIORITY_CLASS", 0)  # Windows: the PC stays usable meanwhile
    try:
        done = subprocess.run(command, env=env, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                              stderr=subprocess.STDOUT, timeout=LIMIT, creationflags=idle)
        passed, output = done.returncode == 0, done.stdout
    except subprocess.TimeoutExpired as e:
        passed, output = False, (e.stdout or b"") + ("\nquá %d giây" % LIMIT).encode()
    return passed, output.decode("utf-8", "replace"), time.time() - began


def main():
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    web = sorted(glob.glob(os.path.join(TESTS, "*_sim.*js")))
    python = sorted(glob.glob(os.path.join(TESTS, "test_*.py"))) + [os.path.join(TOOLS, "check_translations.py")]
    node = shutil.which("node") or max(glob.glob(NODE_NOT_ON_PATH), default=None)
    if web and not node:
        print("HỎNG: máy này không có node, bài thử game web cần nó: winget install OpenJS.NodeJS.LTS")
        return 1
    env = dict(os.environ, PYTHONIOENCODING="utf-8")
    jobs = [([node, path], env) for path in web]
    jobs += [([sys.executable, "-X", "utf8", path], without_node(env)) for path in python]
    broken = 0
    with concurrent.futures.ThreadPoolExecutor(min(8, os.cpu_count() or 2)) as pool:
        running = {pool.submit(run, command, its_env): os.path.basename(command[-1]) for command, its_env in jobs}
        for job in concurrent.futures.as_completed(running):
            passed, output, seconds = job.result()
            print("%s  %s (%d giây)" % ("ĐẠT " if passed else "HỎNG", running[job], seconds), flush=True)
            if not passed:
                broken += 1
                print("\n".join("      " + line for line in output.splitlines()[-25:]), flush=True)
    print("Bài thử nhẹ: %d đạt, %d hỏng" % (len(jobs) - broken, broken))
    return 1 if broken else 0


if __name__ == "__main__":
    sys.exit(main())
