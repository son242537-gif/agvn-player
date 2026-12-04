#!/usr/bin/env python3
# Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
"""Finds the notes in what Wine played (the raw capture run.sh makes: 48 kHz, stereo, 32-bit float).

    python3 notes.py capture.raw            every note: how loud, how long, its strongest pitch
    python3 notes.py capture.raw 0          dmscan from program 0: which programs are off pitch or level

dmscan plays key 54 + program % 12 on each program, so a program that made no sound shows as a shift. A bell, an
organ or a drum has its strongest pitch away from the note; a piano or a flute does not.
"""
import sys

import numpy as np

RATE, HOP = 48000, 480


def notes(path):
    data = open(path, 'rb').read()
    a = np.frombuffer(data[:len(data) // 8 * 8], dtype='<f4').reshape(-1, 2)
    mono = np.abs(a).max(axis=1)
    loud = mono[:len(mono) // HOP * HOP].reshape(-1, HOP).max(axis=1) > 0.002
    found, start, quiet = [], None, 0
    for i, on in enumerate(loud):
        if on:
            start, quiet = i if start is None else start, 0
        elif start is not None:
            quiet += 1
            if quiet >= 12:
                found.append((start, i - quiet + 1))
                start = None
    if start is not None:
        found.append((start, len(loud)))
    out = []
    for s, e in found:
        seg = a[s * HOP:e * HOP]
        w = (seg[:, 0] + seg[:, 1])[:RATE // 2]
        spec = np.abs(np.fft.rfft(w * np.hanning(len(w)), 1 << 16))
        out.append((float(np.abs(seg).max()), (e - s) * 10, (np.argmax(spec[40:]) + 40) * RATE / (1 << 16)))
    return out


def main():
    heard = notes(sys.argv[1])
    print('notes heard:', len(heard))
    if len(sys.argv) < 3:
        for peak, ms, pitch in heard:
            print('  peak %.3f, %d ms, strongest %d Hz' % (peak, ms, pitch))
        return
    program, off = int(sys.argv[2]), []
    melodic = heard[:max(0, 128 - program)]
    for peak, ms, pitch in melodic:
        want = 440 * 2 ** ((54 + program % 12 - 69) / 12)
        miss = min(abs(pitch / want / k - 1) for k in (0.5, 1, 2, 3, 4, 5, 6, 8))
        if miss >= 0.03 or peak < 0.01 or peak > 0.6:
            off.append('program %d: peak %.3f, %.0f Hz, wanted %.0f (x%.2f)'
                       % (program, peak, pitch, want, pitch / want))
        program += 1
    for peak, ms, pitch in heard[len(melodic):]:
        print('  drum: peak %.3f, %d ms, strongest %d Hz' % (peak, ms, pitch))
    peaks = sorted(p[0] for p in melodic)
    if peaks:
        print('loudness: lowest %.3f, median %.3f, highest %.3f' % (peaks[0], peaks[len(peaks) // 2], peaks[-1]))
    print('off pitch or level: %d' % len(off))
    print('\n'.join('  ' + line for line in off))


if __name__ == '__main__':
    main()
