# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
#
# Two things Ren'Py 8.5.3 does on a phone that cost a player the game, and how fast it draws. Ren'Py 7 (agvn7.py) has
# this file too, so it is written in what Python 2.7 reads. (GVNVH18 Player changes its Ren'Py for the first two:
# docs/agvn/hoc-tu-app-khac.md, A6). main.py puts install() on renpy.display.core as Ren'Py imports it.
#   1. At its first screen Ren'Py asks whether the app is in front (Interface.check_android_start). When it is not
#      (the player looked at another app during a long start, a dialog covers the game, the screen is off) it writes
#      "App not focused at interface start, shutting down early." and ends the process: the game "closed by itself".
#      Here it waits for the app to be in front again, as long as that takes.
#   2. Android tells the app when the phone is nearly out of memory (SDL's APP_LOWMEMORY). Ren'Py listens for the
#      event and does nothing with it. Here the image cache (up to 400 MB of pictures kept ready) is emptied, once
#      in 30 s at most; a picture still on screen is loaded again as it is drawn.
#   3. The app's slow-game check needs the frames a second, but Ren'Py draws only when something moves (Motion).
# All are set on the Interface class, which Ren'Py's backup of its modules does not copy (main.py, LIVE2D_NAMES).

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


class Motion(object):
    """
    The frames a second Ren'Py reaches while something moves. A frame counts when it belongs to the same screen as the
    one before (root) and drawing it took most of the time since then: Ren'Py was then drawing as fast as the phone
    lets it. After a picture that waited, a clock's tick or a movie's frame, most of that time was spent waiting; the
    first frame of a new line of the script also has its pictures to load, and text skipped has only such frames.
    """

    EVERY = 2.0  # seconds between two figures
    ENOUGH = 0.5  # seconds of counted frames a figure needs
    FEWEST = 3

    def __init__(self, say):
        self.say = say
        self.root = self.end = None
        self.begin(0.0)

    def begin(self, now):
        self.since, self.frames, self.moving = now, 0, 0.0

    def drew(self, root, start, end):
        same, last = root == self.root and self.end is not None, self.end
        self.root, self.end = root, end

        if last is None or end - last > self.EVERY:  # a picture stood still: what came before it is old
            self.begin(end)
            return

        if same and (end - start) * 2 >= end - last:
            self.frames += 1
            self.moving += end - last

        if end - self.since < self.EVERY:
            return

        if self.moving >= self.ENOUGH and self.frames >= self.FEWEST:
            self.say(int(round(self.frames / self.moving)))

        self.begin(end)


def tell_fps(fps):
    from jnius import autoclass
    autoclass("com.winlator.cmod.agvn.AgvnRenpyFps").said(fps)


def measure(interface, say=tell_fps, clock=time.time):
    """Puts Motion around Interface.draw_screen. A failure ends the measuring, never the game."""

    draw_screen = getattr(interface, "draw_screen", None)

    if draw_screen is None:
        return

    motion = [Motion(say)]

    def measured(self, root_widget, fullscreen_video, draw):
        start = clock()
        rv = draw_screen(self, root_widget, fullscreen_video, draw)

        if motion:
            try:
                motion[0].drew(id(root_widget), start, clock())
            except Exception as e:
                print("AGVN: frames a second: %s" % (e,))
                del motion[:]

        return rv

    interface.draw_screen = measured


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

    measure(interface)
    interface.check_android_start = check_android_start
    interface.check_suspend = check_suspend
