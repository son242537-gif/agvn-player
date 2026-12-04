/* Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
 *
 * Plays one note on each of the 128 General MIDI programs, then four drums, through DirectMusic's default port with
 * the instruments of the default GM collection, the way a game with its own MIDI reader does. Program p plays key
 * 54 + p % 12, so the notes heard tell which programs made a sound. */
#define COBJMACROS
#define INITGUID
#include <windows.h>
#include <stdio.h>
#include <dsound.h>
#include <dmusici.h>

static IDirectMusicPort *port;
static IDirectMusicBuffer *buf;
static IReferenceClock *clock;

static void midi(DWORD message, int after_ms)
{
    REFERENCE_TIME now = 0;
    IReferenceClock_GetTime(clock, &now);
    IDirectMusicBuffer_Flush(buf);
    IDirectMusicBuffer_PackStructured(buf, now + after_ms * 10000, 1, message);
    IDirectMusicPort_PlayBuffer(port, buf);
}

static void note(int channel, int key)
{
    midi(0x640090 | channel | (key << 8), 20);
    Sleep(260);
    midi(0x000080 | channel | (key << 8), 0);
    Sleep(120);
    midi(0x0078B0 | channel, 0); /* all sound off */
    Sleep(320);
}

int main(int argc, char **argv)
{
    static const int drums[] = {36, 38, 42, 49};
    IDirectMusicLoader8 *loader = NULL;
    IDirectMusicCollection *coll = NULL;
    IDirectMusic8 *dm = NULL;
    IDirectSound8 *ds = NULL;
    IDirectMusicInstrument *instr;
    IDirectMusicDownloadedInstrument *down;
    DMUS_OBJECTDESC desc;
    DMUS_PORTPARAMS8 params;
    DMUS_BUFFERDESC bd;
    GUID guid;
    HRESULT hr;
    int p, failed = 0, first = argc > 1 ? atoi(argv[1]) : 0, last = argc > 2 ? atoi(argv[2]) : 127;

    CoInitialize(NULL);
    CoCreateInstance(&CLSID_DirectMusicLoader, NULL, CLSCTX_INPROC_SERVER, &IID_IDirectMusicLoader8, (void **)&loader);
    memset(&desc, 0, sizeof desc);
    desc.dwSize = sizeof desc;
    desc.dwValidData = DMUS_OBJ_CLASS | DMUS_OBJ_OBJECT;
    desc.guidClass = CLSID_DirectMusicCollection;
    desc.guidObject = GUID_DefaultGMCollection;
    hr = IDirectMusicLoader8_GetObject(loader, &desc, &IID_IDirectMusicCollection, (void **)&coll);
    printf("default GM collection %08lx\n", (unsigned long)hr);
    if (!coll) return 1;
    CoCreateInstance(&CLSID_DirectMusic, NULL, CLSCTX_INPROC_SERVER, &IID_IDirectMusic8, (void **)&dm);
    DirectSoundCreate8(NULL, &ds, NULL);
    IDirectSound8_SetCooperativeLevel(ds, GetDesktopWindow(), DSSCL_PRIORITY);
    IDirectMusic8_SetDirectSound(dm, (IDirectSound *)ds, NULL);
    IDirectMusic8_GetDefaultPort(dm, &guid);
    memset(&params, 0, sizeof params);
    params.dwSize = sizeof params;
    params.dwValidParams = DMUS_PORTPARAMS_CHANNELGROUPS | DMUS_PORTPARAMS_AUDIOCHANNELS;
    params.dwChannelGroups = 1;
    params.dwAudioChannels = 2;
    hr = IDirectMusic8_CreatePort(dm, &guid, (DMUS_PORTPARAMS *)&params, &port, NULL);
    if (!port) return 1;
    IDirectMusicPort_Activate(port, TRUE);
    memset(&bd, 0, sizeof bd);
    bd.dwSize = sizeof bd;
    bd.cbBuffer = 1024;
    IDirectMusic8_CreateMusicBuffer(dm, &bd, &buf, NULL);
    IDirectMusicPort_GetLatencyClock(port, &clock);
    Sleep(300);
    for (p = first; p <= last; p++) {
        instr = NULL;
        hr = IDirectMusicCollection_GetInstrument(coll, p, &instr);
        if (SUCCEEDED(hr)) hr = IDirectMusicPort_DownloadInstrument(port, instr, &down, NULL, 0);
        if (FAILED(hr)) { printf("program %d: %08lx\n", p, (unsigned long)hr); failed++; }
        midi(0x0000C0 | (p << 8), 0);
        Sleep(30);
        note(0, 54 + p % 12);
    }
    if (argc <= 1) {
        instr = NULL;
        hr = IDirectMusicCollection_GetInstrument(coll, 0x80000000, &instr);
        if (SUCCEEDED(hr)) hr = IDirectMusicPort_DownloadInstrument(port, instr, &down, NULL, 0);
        printf("drum kit %08lx\n", (unsigned long)hr);
        for (p = 0; p < 4; p++) note(9, drums[p]);
    }
    printf("played, %d failed\n", failed);
    fflush(stdout);
    Sleep(300);
    IDirectMusicPort_Activate(port, FALSE);
    return 0;
}
