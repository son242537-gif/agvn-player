/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The Vulkan loader's side of the layer: instances and devices (layer.h). */
#include "layer.h"

#include <cstring>
#include <mutex>
#include <unordered_map>

namespace movie {

struct Instance {
    VkInstance handle;
    PFN_vkGetInstanceProcAddr find;
};

static std::mutex lock;
static std::unordered_map<void *, Instance> instances;
static std::unordered_map<void *, Calls> devices;

/** What the loader puts first in an instance or a device, and in the objects that come from it. */
static void *keyOf(void *handle) {
    return *static_cast<void **>(handle);
}

Calls callsOf(void *handle) {
    std::lock_guard<std::mutex> hold(lock);
    return devices.at(keyOf(handle));
}

/** The loader's link to the next layer or the driver, which every layer takes and passes on moved by one. */
template <class Info> static Info *linkOf(const void *chain, VkStructureType type) {
    for (auto *s = static_cast<const VkBaseInStructure *>(chain); s; s = s->pNext) {
        auto *info = reinterpret_cast<const Info *>(s);
        if (s->sType == type && info->function == VK_LAYER_LINK_INFO) return const_cast<Info *>(info);
    }
    return nullptr;
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateInstance(const VkInstanceCreateInfo *info, const VkAllocationCallbacks *alloc,
                                              VkInstance *out) {
    auto *link = linkOf<VkLayerInstanceCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_LOADER_INSTANCE_CREATE_INFO);
    if (!link || !link->u.pLayerInfo) return VK_ERROR_INITIALIZATION_FAILED;
    PFN_vkGetInstanceProcAddr find = link->u.pLayerInfo->pfnNextGetInstanceProcAddr;
    link->u.pLayerInfo = link->u.pLayerInfo->pNext;
    VkResult result = reinterpret_cast<PFN_vkCreateInstance>(find(nullptr, "vkCreateInstance"))(info, alloc, out);
    if (result != VK_SUCCESS) return result;
    std::lock_guard<std::mutex> hold(lock);
    instances[keyOf(*out)] = {*out, find};
    return VK_SUCCESS;
}

static VKAPI_ATTR void VKAPI_CALL DestroyInstance(VkInstance instance, const VkAllocationCallbacks *alloc) {
    if (!instance) return;
    PFN_vkGetInstanceProcAddr find;
    {
        std::lock_guard<std::mutex> hold(lock);
        auto at = instances.find(keyOf(instance));
        if (at == instances.end()) return;
        find = at->second.find;
        instances.erase(at);
    }
    reinterpret_cast<PFN_vkDestroyInstance>(find(instance, "vkDestroyInstance"))(instance, alloc);
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateDevice(VkPhysicalDevice gpu, const VkDeviceCreateInfo *info,
                                            const VkAllocationCallbacks *alloc, VkDevice *out) {
    auto *link = linkOf<VkLayerDeviceCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_LOADER_DEVICE_CREATE_INFO);
    if (!link || !link->u.pLayerInfo) return VK_ERROR_INITIALIZATION_FAILED;
    VkInstance instance;
    {
        std::lock_guard<std::mutex> hold(lock);
        auto at = instances.find(keyOf(gpu));
        if (at == instances.end()) return VK_ERROR_INITIALIZATION_FAILED;
        instance = at->second.handle;
    }
    auto create = reinterpret_cast<PFN_vkCreateDevice>(
            link->u.pLayerInfo->pfnNextGetInstanceProcAddr(instance, "vkCreateDevice"));
    PFN_vkGetDeviceProcAddr find = link->u.pLayerInfo->pfnNextGetDeviceProcAddr;
    link->u.pLayerInfo = link->u.pLayerInfo->pNext;
    VkResult result = create(gpu, info, alloc, out);
    if (result != VK_SUCCESS) return result;

    Calls d{};
    d.find = find;
    d.destroy = reinterpret_cast<PFN_vkDestroyDevice>(find(*out, "vkDestroyDevice"));
    d.createImage = reinterpret_cast<PFN_vkCreateImage>(find(*out, "vkCreateImage"));
    d.destroyImage = reinterpret_cast<PFN_vkDestroyImage>(find(*out, "vkDestroyImage"));
    d.copy = reinterpret_cast<PFN_vkCmdCopyBufferToImage>(find(*out, "vkCmdCopyBufferToImage"));
    d.copy2 = reinterpret_cast<PFN_vkCmdCopyBufferToImage2>(find(*out, "vkCmdCopyBufferToImage2"));
    if (!d.copy2) d.copy2 = reinterpret_cast<PFN_vkCmdCopyBufferToImage2>(find(*out, "vkCmdCopyBufferToImage2KHR"));
    std::lock_guard<std::mutex> hold(lock);
    devices[keyOf(*out)] = d;
    return VK_SUCCESS;
}

static VKAPI_ATTR void VKAPI_CALL DestroyDevice(VkDevice device, const VkAllocationCallbacks *alloc) {
    if (!device) return;
    PFN_vkDestroyDevice destroy;
    {
        std::lock_guard<std::mutex> hold(lock);
        auto at = devices.find(keyOf(device));
        if (at == devices.end()) return;
        destroy = at->second.destroy;
        devices.erase(at);
    }
    destroy(device, alloc);
}

static VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL GetDeviceProcAddr(VkDevice device, const char *name) {
    MOVIE_HOOK(GetDeviceProcAddr)
    MOVIE_HOOK(DestroyDevice)
    PFN_vkVoidFunction theirs = callsOf(device).find(device, name), hook = theirs ? findHook(name) : nullptr;
    return hook ? hook : theirs;
}

static VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL GetInstanceProcAddr(VkInstance instance, const char *name) {
    MOVIE_HOOK(GetInstanceProcAddr)
    MOVIE_HOOK(CreateInstance)
    if (!instance) return nullptr;
    MOVIE_HOOK(DestroyInstance)
    MOVIE_HOOK(CreateDevice)
    MOVIE_HOOK(GetDeviceProcAddr)
    MOVIE_HOOK(DestroyDevice)
    PFN_vkGetInstanceProcAddr find = nullptr;
    {
        std::lock_guard<std::mutex> hold(lock);
        auto at = instances.find(keyOf(instance));
        if (at != instances.end()) find = at->second.find;
    }
    PFN_vkVoidFunction theirs = find ? find(instance, name) : nullptr, hook = theirs ? findHook(name) : nullptr;
    return hook ? hook : theirs;
}

} // namespace movie

extern "C" __attribute__((visibility("default"))) VKAPI_ATTR VkResult VKAPI_CALL
vkNegotiateLoaderLayerInterfaceVersion(VkNegotiateLayerInterface *version) {
    if (version->loaderLayerInterfaceVersion > 2) version->loaderLayerInterfaceVersion = 2;
    version->pfnGetInstanceProcAddr = movie::GetInstanceProcAddr;
    version->pfnGetDeviceProcAddr = movie::GetDeviceProcAddr;
    version->pfnGetPhysicalDeviceProcAddr = nullptr;
    return VK_SUCCESS;
}
