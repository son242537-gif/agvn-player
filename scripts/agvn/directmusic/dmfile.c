/* Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
 *
 * Plays a small MIDI file through DirectMusic's default port and says what each step answered. */
#define COBJMACROS
#define INITGUID
#include <windows.h>
#include <stdio.h>
#include <dmusici.h>

static void write_midi(const char *path)
{
    static const unsigned char smf[] = {
        'M','T','h','d', 0,0,0,6, 0,0, 0,1, 0x01,0xE0,
        'M','T','r','k', 0,0,0,45,
        0x00, 0xFF,0x51,0x03, 0x07,0xA1,0x20,
        0x00, 0xC0,0x00,
        0x00, 0x90,0x3C,0x64,
        0x00, 0x99,0x24,0x64,
        0x83,0x60, 0x80,0x3C,0x40,
        0x00, 0x90,0x40,0x64,
        0x00, 0x99,0x26,0x64,
        0x83,0x60, 0x80,0x40,0x40,
        0x00, 0x90,0x43,0x64,
        0x87,0x40, 0x80,0x43,0x40,
        0x00, 0xFF,0x2F,0x00,
    };
    FILE *f = fopen(path, "wb");
    fwrite(smf, 1, sizeof smf, f);
    fclose(f);
}

int main(void)
{
    HRESULT hr;
    IDirectMusicLoader8 *loader = NULL;
    IDirectMusicCollection *coll = NULL;
    IDirectMusicPerformance8 *perf = NULL;
    IDirectMusicSegment8 *seg = NULL;
    DMUS_OBJECTDESC desc;
    WCHAR name[64], full[MAX_PATH];
    DWORD patch;
    int n = 0;

    CoInitialize(NULL);
    hr = CoCreateInstance(&CLSID_DirectMusicLoader, NULL, CLSCTX_INPROC_SERVER, &IID_IDirectMusicLoader8,
            (void **)&loader);
    printf("loader %08lx\n", (unsigned long)hr);
    memset(&desc, 0, sizeof desc);
    desc.dwSize = sizeof desc;
    desc.dwValidData = DMUS_OBJ_CLASS | DMUS_OBJ_OBJECT;
    desc.guidClass = CLSID_DirectMusicCollection;
    desc.guidObject = GUID_DefaultGMCollection;
    hr = IDirectMusicLoader8_GetObject(loader, &desc, &IID_IDirectMusicCollection, (void **)&coll);
    printf("default GM collection %08lx\n", (unsigned long)hr);
    if (coll) {
        while (IDirectMusicCollection_EnumInstrument(coll, n, &patch, name, 64) == S_OK) {
            if (n < 4) printf("  instrument %d patch %08lx %ls\n", n, (unsigned long)patch, name);
            n++;
        }
        printf("instruments %d\n", n);
    }
    hr = CoCreateInstance(&CLSID_DirectMusicPerformance, NULL, CLSCTX_INPROC_SERVER, &IID_IDirectMusicPerformance8,
            (void **)&perf);
    printf("performance %08lx\n", (unsigned long)hr);
    hr = IDirectMusicPerformance8_InitAudio(perf, NULL, NULL, NULL, DMUS_APATH_SHARED_STEREOPLUSREVERB, 64,
            DMUS_AUDIOF_ALL, NULL);
    printf("InitAudio %08lx\n", (unsigned long)hr);
    write_midi("test.mid");
    GetFullPathNameW(L"test.mid", MAX_PATH, full, NULL);
    hr = IDirectMusicLoader8_LoadObjectFromFile(loader, &CLSID_DirectMusicSegment, &IID_IDirectMusicSegment8, full,
            (void **)&seg);
    printf("load midi %08lx\n", (unsigned long)hr);
    if (!seg) return 1;
    hr = IDirectMusicSegment8_SetParam(seg, &GUID_StandardMIDIFile, 0xFFFFFFFF, 0, 0, NULL);
    printf("StandardMIDIFile %08lx\n", (unsigned long)hr);
    hr = IDirectMusicSegment8_Download(seg, (IUnknown *)perf);
    printf("download %08lx\n", (unsigned long)hr);
    hr = IDirectMusicPerformance8_PlaySegmentEx(perf, (IUnknown *)seg, NULL, NULL, 0, 0, NULL, NULL, NULL);
    printf("play %08lx\n", (unsigned long)hr);
    fflush(stdout);
    Sleep(3500);
    IDirectMusicPerformance8_Stop(perf, NULL, NULL, 0, 0);
    IDirectMusicPerformance8_CloseDown(perf);
    printf("done\n");
    return 0;
}
