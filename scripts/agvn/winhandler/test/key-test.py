# Copyright (c) 2026 agvn.io — MIT License (see LICENSE).
"""
Tests agvn-winhandler.exe 7's /key as another app on the phone would try it, and as the app does. In Wine:
python3 -I key-test.py wine64 <agvn-winhandler.exe>; on Windows: python -I key-test.py <agvn-winhandler.exe> (a copy
that leaves the PC's own mouse settings alone). No mouse or key press is sent, no process but the helper is ended.
"""
import os, secrets, socket, struct, subprocess, sys, tempfile, time

LIST, PROCESS, EXIT = 4, 5, 0  # RC_LIST_PROCESSES, RC_GET_PROCESS, RC_EXIT (winhandler.c)
EXEC, KILL = 2, 3  # RC_EXEC, RC_KILL_PROCESS
command, exe = sys.argv[1:-1], os.path.abspath(sys.argv[-1])
if os.name == 'nt':
    with open(exe, 'rb') as f: code = f.read()
    asked = b'SystemParametersInfoW\0'
    exe = os.path.join(tempfile.mkdtemp(), 'agvn-winhandler-test.exe')
    with open(exe, 'wb') as f: f.write(code.replace(asked, b'GetSystemMetrics'.ljust(len(asked), b'\0')))

app = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
app.bind(('127.0.0.1', 7947))


def answers(request, tail=b'', wait=1.5):
    """How many packets the helper answers to a request of 64 bytes with this tail"""
    stranger.sendto(request.ljust(64, b'\0') + tail, ('127.0.0.1', 7946))
    got, end = 0, time.time() + wait
    while time.time() < end:
        app.settimeout(max(0.05, end - time.time()))
        try: got += app.recvfrom(128)[0][0] == PROCESS
        except (socket.timeout, ConnectionResetError): pass
    return got


def check(what, ok):
    print('ok  ' if ok else 'FAIL', what)
    if not ok: failed.append(what)


name = os.path.basename(exe).encode()
itself = struct.pack('<i', len(name)) + name  # RC_KILL_PROCESS's request: the program to end
failed = []
stranger = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)  # its port says nothing to the helper: the key does
for key in (secrets.token_bytes(8), None):
    helper = subprocess.Popen([*command, exe, *(['/key', key.hex()] if key else []), 'rundll32.exe'])
    try:
        app.settimeout(60)
        hello = app.recvfrom(64)[0]
        while hello[0] != 1: hello = app.recvfrom(64)[0]
        check('it is there, version %d' % hello[1], len(hello) == 2 and hello[1] >= 7)
        listing = bytes([LIST])
        if key:
            check('no key: no answer', answers(listing) == 0)
            check('a wrong key: no answer', answers(listing, secrets.token_bytes(8)) == 0)
            check('the key inside, not at the end: no answer', answers(listing + key) == 0)
            answers(bytes([EXIT]), wait=0.5)
            check('RC_EXIT without the key: it goes on', helper.poll() is None)
            check('the key: it answers', answers(listing, key) > 0)
            answers(bytes([EXEC]) + itself, key, wait=0.5)
            check('RC_EXEC ends no program', helper.poll() is None)
            answers(bytes([EXIT]), key, wait=0.1)
            check('RC_EXIT: it ends', helper.wait(10) == 0)
        else:
            check('started without /key: it answers, as before', answers(listing) > 0)
            answers(bytes([KILL]) + itself, wait=0.1)
            check('RC_KILL_PROCESS: the program it names ends', helper.wait(10) == 1)
    finally:
        if helper.poll() is None: helper.kill()
sys.exit(1 if failed else 0)
