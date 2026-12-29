/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The Vulkan loader's side of the layer: instances, devices, and which of their functions it takes (layer.h). */
#include "layer.h"

#include <atomic>
#include <cstdio>
#include <memory>
#include <set>
#include <string>

namespace bcn {

static std::mutex registry;
static std::unordered_map<void *, std::unique_ptr<Instance>> instances;
static std::unordered_map<void *, Device *> devices;
static std::atomic<Device *> latest{nullptr};

/** What the loader puts first in an instance or a device, and in the objects that come from it. */
static void *keyOf(void *handle) {
    return *static_cast<void **>(handle);
}

Instance *instanceOf(void *handle) {
    std::lock_guard<std::mutex> hold(registry);
    auto at = instances.find(keyOf(handle));
    return at == instances.end() ? nullptr : at->second.get();
}

/** Asked at every draw, and a game has one device: the last one is looked at without the lock. */
Device *deviceOf(void *handle) {
    void *key = keyOf(handle);
    Device *d = latest.load(std::memory_order_acquire);
    if (d && d->key == key) return d;
    std::lock_guard<std::mutex> hold(registry);
    d = devices.at(key);
    latest.store(d, std::memory_order_release);
    return d;
}

void note(const char *text) {
    static std::mutex lock;
    static std::set<std::string> said;
    std::lock_guard<std::mutex> hold(lock);
    if (said.insert(text).second) fprintf(stderr, "AGVN BCn: %s\n", text);
}

/** The loader's link to the next layer or the driver, which every layer takes and passes on moved by one. */
template <class Info> static Info *linkOf(const void *chain, VkStructureType type) {
    for (auto *s = static_cast<const VkBaseInStructure *>(chain); s; s = s->pNext) {
        auto *info = reinterpret_cast<const Info *>(s);
        if (s->sType == type && info->function == VK_LAYER_LINK_INFO) return const_cast<Info *>(info);
    }
    return nullptr;
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateInstance(const VkInstanceCreateInfo *info,
                                                     const VkAllocationCallbacks *alloc, VkInstance *out) {
    auto *link = linkOf<VkLayerInstanceCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_LOADER_INSTANCE_CREATE_INFO);
    if (!link || !link->u.pLayerInfo) return VK_ERROR_INITIALIZATION_FAILED;
    PFN_vkGetInstanceProcAddr find = link->u.pLayerInfo->pfnNextGetInstanceProcAddr;
    link->u.pLayerInfo = link->u.pLayerInfo->pNext;
    auto create = reinterpret_cast<PFN_vkCreateInstance>(find(VK_NULL_HANDLE, "vkCreateInstance"));
    VkResult result = create(info, alloc, out);
    if (result != VK_SUCCESS) return result;

    auto next = std::make_unique<Instance>();
    next->handle = *out;
    next->find = find;
#define BCN_FIND(name) next->name = reinterpret_cast<PFN_vk##name>(find(*out, "vk" #name)); \
    if (!next->name) next->name = reinterpret_cast<PFN_vk##name>(find(*out, "vk" #name "KHR"));
    BCN_INSTANCE_CALLS(BCN_FIND)
#undef BCN_FIND
    std::lock_guard<std::mutex> hold(registry);
    instances[keyOf(*out)] = std::move(next);
    return VK_SUCCESS;
}

static VKAPI_ATTR void VKAPI_CALL DestroyInstance(VkInstance instance, const VkAllocationCallbacks *alloc) {
    if (!instance) return;
    std::unique_ptr<Instance> next;
    {
        std::lock_guard<std::mutex> hold(registry);
        auto at = instances.find(keyOf(instance));
        if (at == instances.end()) return;
        next = std::move(at->second);
        instances.erase(at);
    }
    next->DestroyInstance(instance, alloc);
}

/** The features a game asks for in the chain of extensions, or nullptr. */
static VkPhysicalDeviceFeatures *chainedFeatures(const void *chain) {
    for (auto *s = static_cast<const VkBaseInStructure *>(chain); s; s = s->pNext)
        if (s->sType == VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2)
            return &const_cast<VkPhysicalDeviceFeatures2 *>(
                    reinterpret_cast<const VkPhysicalDeviceFeatures2 *>(s))->features;
    return nullptr;
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateDevice(VkPhysicalDevice gpu, const VkDeviceCreateInfo *info,
                                                   const VkAllocationCallbacks *alloc, VkDevice *out) {
    auto *link = linkOf<VkLayerDeviceCreateInfo>(info->pNext, VK_STRUCTURE_TYPE_LOADER_DEVICE_CREATE_INFO);
    Instance *next = instanceOf(gpu);
    if (!link || !link->u.pLayerInfo || !next) return VK_ERROR_INITIALIZATION_FAILED;
    auto create = reinterpret_cast<PFN_vkCreateDevice>(
            link->u.pLayerInfo->pfnNextGetInstanceProcAddr(next->handle, "vkCreateDevice"));
    PFN_vkGetDeviceProcAddr find = link->u.pLayerInfo->pfnNextGetDeviceProcAddr;
    link->u.pLayerInfo = link->u.pLayerInfo->pNext;

    auto d = std::make_unique<Device>();
    d->kept = keptOn(*next, gpu);
    // The game may ask for the feature the layer promised: the driver gets only what it has, and ASTC where it is used
    VkPhysicalDeviceFeatures real{}, asked{}, *chained = chainedFeatures(info->pNext);
    next->GetPhysicalDeviceFeatures(gpu, &real);
    if (chained) asked = *chained;
    else if (info->pEnabledFeatures) asked = *info->pEnabledFeatures;
    VkPhysicalDeviceFeatures before = asked;
    if (!real.textureCompressionBC) asked.textureCompressionBC = VK_FALSE;
    if (d->kept.astc) asked.textureCompressionASTC_LDR = VK_TRUE;
    VkDeviceCreateInfo with = *info;
    if (chained) *chained = asked;
    else with.pEnabledFeatures = &asked;
    VkResult result = create(gpu, &with, alloc, out);
    if (chained) *chained = before;
    if (result != VK_SUCCESS) return result;

    d->key = keyOf(*out);
    d->handle = *out;
    d->find = find;
#define BCN_FIND(name) d->name = reinterpret_cast<PFN_vk##name>(find(*out, "vk" #name)); \
    if (!d->name) d->name = reinterpret_cast<PFN_vk##name>(find(*out, "vk" #name "KHR"));
    BCN_DEVICE_CALLS(BCN_FIND)
#undef BCN_FIND
    next->GetPhysicalDeviceMemoryProperties(gpu, &d->memory);
    char line[96];
    snprintf(line, sizeof line, "formats 0x%x are unpacked on the GPU, colours kept as %s", d->kept.formats,
             d->kept.astc ? "ASTC" : "RGBA8");
    note(line);
    std::lock_guard<std::mutex> hold(registry);
    latest = devices[d->key] = d.get();
    d.release();
    return VK_SUCCESS;
}

static VKAPI_ATTR void VKAPI_CALL DestroyDevice(VkDevice device, const VkAllocationCallbacks *alloc) {
    if (!device) return;
    Device *d = deviceOf(device);
    closeDecoder(*d);
    {
        std::lock_guard<std::mutex> hold(registry);
        devices.erase(d->key);
        latest = nullptr;
        d->key = nullptr; // the rest stays: another thread may be looking whether its device is this one (deviceOf)
    }
    d->DestroyDevice(device, alloc);
}

static PFN_vkVoidFunction findDeviceHook(const char *name) {
    PFN_vkVoidFunction hook = findImageHook(name);
    if (!hook) hook = findCommandHook(name);
    return hook ? hook : findCopyHook(name);
}

static VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL GetDeviceProcAddr(VkDevice device, const char *name) {
    BCN_HOOK(GetDeviceProcAddr)
    BCN_HOOK(DestroyDevice)
    Device *d = deviceOf(device);
    PFN_vkVoidFunction theirs = d->find(device, name);
    PFN_vkVoidFunction hook = theirs && d->kept.formats ? findDeviceHook(name) : nullptr;
    return hook ? hook : theirs;
}

static VKAPI_ATTR PFN_vkVoidFunction VKAPI_CALL GetInstanceProcAddr(VkInstance instance, const char *name) {
    BCN_HOOK(GetInstanceProcAddr)
    BCN_HOOK(CreateInstance)
    if (!instance) return nullptr;
    BCN_HOOK(DestroyInstance)
    BCN_HOOK(CreateDevice)
    BCN_HOOK(GetDeviceProcAddr)
    BCN_HOOK(DestroyDevice)
    Instance *next = instanceOf(instance);
    PFN_vkVoidFunction theirs = next ? next->find(instance, name) : nullptr;
    PFN_vkVoidFunction hook = theirs ? findQuery(name) : nullptr;
    if (theirs && !hook) hook = findDeviceHook(name);
    return hook ? hook : theirs;
}

} // namespace bcn

extern "C" __attribute__((visibility("default"))) VKAPI_ATTR VkResult VKAPI_CALL
vkNegotiateLoaderLayerInterfaceVersion(VkNegotiateLayerInterface *version) {
    if (version->loaderLayerInterfaceVersion > 2) version->loaderLayerInterfaceVersion = 2;
    version->pfnGetInstanceProcAddr = bcn::GetInstanceProcAddr;
    version->pfnGetDeviceProcAddr = bcn::GetDeviceProcAddr;
    version->pfnGetPhysicalDeviceProcAddr = nullptr;
    return VK_SUCCESS;
}
