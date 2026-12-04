# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Two things Ren'Py 8.5.3 does on a phone that cost a player the game (GVNVH18 Player changes its Ren'Py for both:
# docs/agvn/hoc-tu-app-khac.md, A6). main.py puts install() on renpy.display.core as Ren'Py imports it.
#   1. At its first screen Ren'Py asks whether the app is in front (Interface.check_android_start). When it is not
#      (the player looked at another app during a long start, a dialog covers the game, the screen is off) it writes
#      "App not focused at interface start, shutting down early." and ends the process: the game "closed by itself".
#      Here it waits for the app to be in front again, as long as that takes.
#   2. Android tells the app when the phone is nearly out of memory (SDL's APP_LOWMEMORY). Ren'Py listens for the
#      event and does nothing with it. Here the image cache (up to 400 MB of pictures kept ready) is emptied, once
#      in 30 s at most; a picture still on screen is loaded again as it is drawn.
# Both are set on the Interface class, which Ren'Py's backup of its modules does not copy (main.py, LIVE2D_NAMES).

import time

# Seconds between two emptyings of the cache for low memory.
LOW_MEMORY_EVERY = 30.0
last_freed = [0.0]


def wait_for_focus(focused, write, sleep=time.sleep, step=0.25):
    """
    Waits until focused() is true, however long. Returns the seconds waited; write gets one line when the wait
    starts and one when it ends.
    """

    waited = 0.0

    while not focused():
        if not waited:
            write("AGVN: the app is not in front at the game's first screen: waiting, not closing.")

        sleep(step)
        waited += step

    if waited:
        write("AGVN: the app is in front again after {:.1f} s.".format(waited))

    return waited


def free_on_low_memory(event_type, low_memory, clear, now, write, last=last_freed):
    """
    Empties the image cache (clear) for a low-memory event, LOW_MEMORY_EVERY seconds after the last time at the
    soonest. True when it did.
    """

    if low_memory is None or event_type != low_memory or now - last[0] < LOW_MEMORY_EVERY:
        return False

    last[0] = now
    clear()
    write("AGVN: Android says the phone is short of memory: image cache emptied.")
    return True


def install(core):
    """
    core: renpy.display.core, just imported.
    """

    import renpy

    interface = core.Interface
    suspend = interface.check_suspend

    def write(text):
        renpy.display.log.write("%s", text)

    def check_android_start(self):
        from jnius import autoclass

        activity = autoclass("org.libsdl.app.SDLActivity")
        wait_for_focus(lambda: bool(activity.mHasFocus), write)

    def check_suspend(self, ev):
        try:
            low_memory = getattr(getattr(core, "pygame", None), "APP_LOWMEMORY", None)
            free_on_low_memory(ev.type, low_memory, renpy.display.im.cache.clear, time.time(), write)
        except Exception as e:
            print("AGVN: low memory:", e)

        return suspend(self, ev)

    interface.check_android_start = check_android_start
    interface.check_suspend = check_suspend
