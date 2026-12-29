/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The driver's answers about the BCn formats, given for the format kept in their place (layer.h). */
#include "layer.h"

namespace bcn {

/** Of the kept format's uses, the ones a BCn format has. */
static const VkFormatFeatureFlags USES = VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT | VK_FORMAT_FEATURE_BLIT_SRC_BIT
        | VK_FORMAT_FEATURE_SAMPLED_IMAGE_FILTER_LINEAR_BIT | VK_FORMAT_FEATURE_TRANSFER_SRC_BIT
        | VK_FORMAT_FEATURE_TRANSFER_DST_BIT;

static VkFormat ask(Instance &next, VkPhysicalDevice gpu, VkFormat format, VkImageType type) {
    return formatOf(format) ? keptFor(keptOn(next, gpu), format, type) : VK_FORMAT_UNDEFINED;
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceFeatures(VkPhysicalDevice gpu, VkPhysicalDeviceFeatures *out) {
    instanceOf(gpu)->GetPhysicalDeviceFeatures(gpu, out);
    out->textureCompressionBC = VK_TRUE;
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceFeatures2(VkPhysicalDevice gpu, VkPhysicalDeviceFeatures2 *out) {
    instanceOf(gpu)->GetPhysicalDeviceFeatures2(gpu, out);
    out->features.textureCompressionBC = VK_TRUE;
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceFormatProperties(VkPhysicalDevice gpu, VkFormat format,
                                                                    VkFormatProperties *out) {
    Instance &next = *instanceOf(gpu);
    VkFormat kept = ask(next, gpu, format, VK_IMAGE_TYPE_2D);
    next.GetPhysicalDeviceFormatProperties(gpu, kept ? kept : format, out);
    if (kept) *out = {0, out->optimalTilingFeatures & USES, 0};
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceFormatProperties2(VkPhysicalDevice gpu, VkFormat format,
                                                                     VkFormatProperties2 *out) {
    Instance &next = *instanceOf(gpu);
    VkFormat kept = ask(next, gpu, format, VK_IMAGE_TYPE_2D);
    next.GetPhysicalDeviceFormatProperties2(gpu, kept ? kept : format, out);
    if (!kept) return;
    out->formatProperties = {0, out->formatProperties.optimalTilingFeatures & USES, 0};
    for (auto *s = static_cast<VkBaseOutStructure *>(out->pNext); s; s = s->pNext) {
        if (s->sType != VK_STRUCTURE_TYPE_FORMAT_PROPERTIES_3) continue; // the one DXVK 2.x reads
        auto *p = reinterpret_cast<VkFormatProperties3 *>(s);
        p->linearTilingFeatures = p->bufferFeatures = 0;
        p->optimalTilingFeatures &= USES;
    }
}

static VKAPI_ATTR VkResult VKAPI_CALL GetPhysicalDeviceImageFormatProperties(
        VkPhysicalDevice gpu, VkFormat format, VkImageType type, VkImageTiling tiling, VkImageUsageFlags usage,
        VkImageCreateFlags flags, VkImageFormatProperties *out) {
    Instance &next = *instanceOf(gpu);
    VkFormat kept = tiling == VK_IMAGE_TILING_OPTIMAL ? ask(next, gpu, format, type) : VK_FORMAT_UNDEFINED;
    if (kept) flags &= ~VK_IMAGE_CREATE_BLOCK_TEXEL_VIEW_COMPATIBLE_BIT;
    return next.GetPhysicalDeviceImageFormatProperties(gpu, kept ? kept : format, type, tiling, usage, flags, out);
}

static VKAPI_ATTR VkResult VKAPI_CALL GetPhysicalDeviceImageFormatProperties2(
        VkPhysicalDevice gpu, const VkPhysicalDeviceImageFormatInfo2 *info, VkImageFormatProperties2 *out) {
    Instance &next = *instanceOf(gpu);
    VkPhysicalDeviceImageFormatInfo2 i = *info;
    VkFormat kept = i.tiling == VK_IMAGE_TILING_OPTIMAL ? ask(next, gpu, i.format, i.type) : VK_FORMAT_UNDEFINED;
    if (kept) {
        i.format = kept;
        i.flags &= ~VK_IMAGE_CREATE_BLOCK_TEXEL_VIEW_COMPATIBLE_BIT;
    }
    ViewFormats views(i.pNext, kept);
    return next.GetPhysicalDeviceImageFormatProperties2(gpu, &i, out);
}

/** An image kept in another format is not bound in pieces: its pages are not those of its blocks. */
static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceSparseImageFormatProperties(
        VkPhysicalDevice gpu, VkFormat format, VkImageType type, VkSampleCountFlagBits samples,
        VkImageUsageFlags usage, VkImageTiling tiling, uint32_t *count, VkSparseImageFormatProperties *out) {
    Instance &next = *instanceOf(gpu);
    if (ask(next, gpu, format, type)) *count = 0;
    else next.GetPhysicalDeviceSparseImageFormatProperties(gpu, format, type, samples, usage, tiling, count, out);
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceSparseImageFormatProperties2(
        VkPhysicalDevice gpu, const VkPhysicalDeviceSparseImageFormatInfo2 *info, uint32_t *count,
        VkSparseImageFormatProperties2 *out) {
    Instance &next = *instanceOf(gpu);
    if (ask(next, gpu, info->format, info->type)) *count = 0;
    else next.GetPhysicalDeviceSparseImageFormatProperties2(gpu, info, count, out);
}

/** A queue that only copies cannot unpack: the game is not to load its textures there. */
static void onlyWithCompute(Instance &next, VkPhysicalDevice gpu, VkQueueFlags &flags) {
    if (!(flags & (VK_QUEUE_GRAPHICS_BIT | VK_QUEUE_COMPUTE_BIT)) && keptOn(next, gpu).formats)
        flags &= ~VK_QUEUE_TRANSFER_BIT;
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceQueueFamilyProperties(VkPhysicalDevice gpu, uint32_t *count,
                                                                         VkQueueFamilyProperties *out) {
    Instance &next = *instanceOf(gpu);
    next.GetPhysicalDeviceQueueFamilyProperties(gpu, count, out);
    for (uint32_t i = 0; out && i < *count; i++) onlyWithCompute(next, gpu, out[i].queueFlags);
}

static VKAPI_ATTR void VKAPI_CALL GetPhysicalDeviceQueueFamilyProperties2(VkPhysicalDevice gpu, uint32_t *count,
                                                                          VkQueueFamilyProperties2 *out) {
    Instance &next = *instanceOf(gpu);
    next.GetPhysicalDeviceQueueFamilyProperties2(gpu, count, out);
    for (uint32_t i = 0; out && i < *count; i++)
        onlyWithCompute(next, gpu, out[i].queueFamilyProperties.queueFlags);
}

PFN_vkVoidFunction findQuery(const char *name) {
    BCN_HOOK(GetPhysicalDeviceFeatures)
    BCN_HOOK_KHR(GetPhysicalDeviceFeatures2)
    BCN_HOOK(GetPhysicalDeviceFormatProperties)
    BCN_HOOK_KHR(GetPhysicalDeviceFormatProperties2)
    BCN_HOOK(GetPhysicalDeviceImageFormatProperties)
    BCN_HOOK_KHR(GetPhysicalDeviceImageFormatProperties2)
    BCN_HOOK(GetPhysicalDeviceSparseImageFormatProperties)
    BCN_HOOK_KHR(GetPhysicalDeviceSparseImageFormatProperties2)
    BCN_HOOK(GetPhysicalDeviceQueueFamilyProperties)
    BCN_HOOK_KHR(GetPhysicalDeviceQueueFamilyProperties2)
    return nullptr;
}

} // namespace bcn
