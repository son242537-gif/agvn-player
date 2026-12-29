// Copyright (c) 2026 agvn.io - MIT License (see LICENSE).
// Two Direct3D 11 devices of one program: the first writes a picture into a shared texture with a keyed mutex, a new
// texture for each picture, the second reads it at once, as Unreal's Electra Player does with a movie. Counts the
// pictures the second one read wrong. For Windows, beside the d3d11.dll and dxgi.dll of DXVK (shared-texture-test.py).
//   shared-texture-test.exe [pictures] [copies of a large texture that keep the first device busy before each one]
#include <windows.h>
#include <winioctl.h>
#include <d3d11.h>
#include <dxgi1_2.h>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <vector>

static const UINT WIDTH = 1280, HEIGHT = 720, KEPT = 4;

static void check(HRESULT result, const char* what) {
    if (SUCCEEDED(result)) return;
    printf("%s failed: 0x%08lx\n", what, result);
    exit(2);
}
#define CHECK(call) check(call, #call)

// Under Wine a driver keeps the description of a shared texture beside it (sharedgpures.sys). Windows has none, so
// this answers DXVK in its place: all textures shared here have the same description.
static std::vector<char> description;

static HANDLE WINAPI openFile(LPCSTR name, DWORD access, DWORD share, LPSECURITY_ATTRIBUTES security, DWORD how,
        DWORD flags, HANDLE like) {
    if (name && strstr(name, "SharedGpuResource")) return CreateEventA(nullptr, FALSE, FALSE, nullptr);
    return CreateFileA(name, access, share, security, how, flags, like);
}

static BOOL WINAPI ask(HANDLE file, DWORD code, LPVOID in, DWORD inSize, LPVOID out, DWORD outSize, LPDWORD got,
        LPOVERLAPPED overlapped) {
    if (code == CTL_CODE(FILE_DEVICE_VIDEO, 1, METHOD_BUFFERED, FILE_WRITE_ACCESS)) return TRUE; // open by handle
    if (code == CTL_CODE(FILE_DEVICE_VIDEO, 4, METHOD_BUFFERED, FILE_WRITE_ACCESS)) { // keep the description
        description.assign((char*)in, (char*)in + inSize);
        return TRUE;
    }
    if (code == CTL_CODE(FILE_DEVICE_VIDEO, 5, METHOD_BUFFERED, FILE_READ_ACCESS)) { // give it back
        memcpy(out, description.data(), description.size() < outSize ? description.size() : outSize);
        return TRUE;
    }
    return DeviceIoControl(file, code, in, inSize, out, outSize, got, overlapped);
}

// Has the loaded dll call `with` where it imports `name`.
static void replaceImport(HMODULE dll, const char* name, void* with) {
    char* base = (char*)dll;
    auto headers = (IMAGE_NT_HEADERS*)(base + ((IMAGE_DOS_HEADER*)base)->e_lfanew);
    DWORD table = headers->OptionalHeader.DataDirectory[IMAGE_DIRECTORY_ENTRY_IMPORT].VirtualAddress;
    for (auto from = (IMAGE_IMPORT_DESCRIPTOR*)(base + table); from->Name; from++) {
        auto names = (IMAGE_THUNK_DATA*)(base + from->OriginalFirstThunk);
        auto calls = (IMAGE_THUNK_DATA*)(base + from->FirstThunk);
        for (; names->u1.AddressOfData; names++, calls++) {
            if (IMAGE_SNAP_BY_ORDINAL(names->u1.Ordinal)) continue;
            if (strcmp(((IMAGE_IMPORT_BY_NAME*)(base + names->u1.AddressOfData))->Name, name)) continue;
            DWORD was;
            VirtualProtect(&calls->u1.Function, sizeof(void*), PAGE_READWRITE, &was);
            calls->u1.Function = (ULONG_PTR)with;
            VirtualProtect(&calls->u1.Function, sizeof(void*), was, &was);
        }
    }
}

struct Device {
    ID3D11Device* device;
    ID3D11DeviceContext* context;
};

static Device create(HMODULE d3d11) {
    Device made;
    D3D_FEATURE_LEVEL level = D3D_FEATURE_LEVEL_11_0;
    auto function = (PFN_D3D11_CREATE_DEVICE)GetProcAddress(d3d11, "D3D11CreateDevice");
    CHECK(function(nullptr, D3D_DRIVER_TYPE_HARDWARE, nullptr, 0, &level, 1, D3D11_SDK_VERSION, &made.device, nullptr,
            &made.context));
    return made;
}

int main(int argc, char** argv) {
    int pictures = argc > 1 ? atoi(argv[1]) : 500, busy = argc > 2 ? atoi(argv[2]) : 0;
    HMODULE d3d11 = LoadLibraryA("d3d11.dll");
    replaceImport(d3d11, "CreateFileA", (void*)openFile);
    replaceImport(d3d11, "DeviceIoControl", (void*)ask);
    Device decoder = create(d3d11), drawer = create(d3d11);

    D3D11_TEXTURE2D_DESC shared = {};
    shared.Width = WIDTH;
    shared.Height = HEIGHT;
    shared.MipLevels = shared.ArraySize = shared.SampleDesc.Count = 1;
    shared.Format = DXGI_FORMAT_NV12;
    shared.BindFlags = D3D11_BIND_SHADER_RESOURCE;
    shared.MiscFlags = D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX;
    D3D11_TEXTURE2D_DESC readable = shared, large = shared;
    readable.Usage = D3D11_USAGE_STAGING;
    readable.CPUAccessFlags = D3D11_CPU_ACCESS_READ;
    readable.BindFlags = readable.MiscFlags = large.MiscFlags = 0;
    large.Width = large.Height = 4096;
    large.Format = DXGI_FORMAT_R8G8B8A8_UNORM;
    ID3D11Texture2D *back, *work[2];
    CHECK(drawer.device->CreateTexture2D(&readable, nullptr, &back));
    for (auto& texture : work) CHECK(decoder.device->CreateTexture2D(&large, nullptr, &texture));

    const UINT rows = HEIGHT * 3 / 2;
    std::vector<unsigned char> frame(WIDTH * rows);
    std::vector<ID3D11Texture2D*> kept;
    int wrong = 0;
    double released = 0;
    LARGE_INTEGER frequency, before, after;
    QueryPerformanceFrequency(&frequency);
    for (int i = 0; i < pictures; i++) {
        unsigned char colour = (unsigned char)(16 + i * 37 % 200);
        memset(frame.data(), colour, frame.size());
        ID3D11Texture2D *texture, *opened;
        IDXGIKeyedMutex *lock, *openedLock;
        IDXGIResource* resource;
        HANDLE handle;
        CHECK(decoder.device->CreateTexture2D(&shared, nullptr, &texture));
        CHECK(texture->QueryInterface(__uuidof(IDXGIKeyedMutex), (void**)&lock));
        CHECK(texture->QueryInterface(__uuidof(IDXGIResource), (void**)&resource));
        CHECK(lock->AcquireSync(0, 1000));
        for (int b = 0; b < busy; b++) decoder.context->CopyResource(work[b % 2], work[1 - b % 2]);
        decoder.context->UpdateSubresource(texture, 0, nullptr, frame.data(), WIDTH, 0);
        QueryPerformanceCounter(&before);
        CHECK(lock->ReleaseSync(1));
        QueryPerformanceCounter(&after);
        released += (after.QuadPart - before.QuadPart) * 1000.0 / frequency.QuadPart;
        decoder.context->Flush();

        CHECK(resource->GetSharedHandle(&handle));
        CHECK(drawer.device->OpenSharedResource(handle, __uuidof(ID3D11Texture2D), (void**)&opened));
        CHECK(opened->QueryInterface(__uuidof(IDXGIKeyedMutex), (void**)&openedLock));
        CHECK(openedLock->AcquireSync(1, 1000));
        drawer.context->CopyResource(back, opened);
        CHECK(openedLock->ReleaseSync(0));
        D3D11_MAPPED_SUBRESOURCE map;
        CHECK(drawer.context->Map(back, 0, D3D11_MAP_READ, 0, &map));
        bool same = true;
        for (UINT y = 0; y < rows && same; y++) {
            same = !memcmp((char*)map.pData + y * map.RowPitch, frame.data(), WIDTH);
        }
        drawer.context->Unmap(back, 0);
        wrong += !same;

        lock->Release();
        openedLock->Release();
        resource->Release();
        opened->Release();
        kept.push_back(texture); // the last few live on, as in a player's queue
        if (kept.size() > KEPT) {
            kept.front()->Release();
            kept.erase(kept.begin());
        }
    }
    printf("RESULT %d of %d pictures read wrong, %.2f ms in ReleaseSync\n", wrong, pictures, released / pictures);
    fflush(stdout);
    TerminateProcess(GetCurrentProcess(), 0); // the two devices are not taken down: this asks only about the pictures
}
