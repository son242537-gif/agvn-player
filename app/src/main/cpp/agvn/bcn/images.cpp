/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* Images in a BCn format the driver has not, made in the format kept in its place, and their views (layer.h). */
#include "layer.h"

namespace bcn {

bool findImage(Device &d, VkImage image, Image *out) {
    std::lock_guard<std::mutex> hold(d.lock);
    auto at = d.images.find(image);
    if (at == d.images.end()) return false;
    *out = at->second;
    return true;
}

/** Puts the format kept into an image's description. False for an image that stays as it is. */
static bool reshape(const Device &d, VkImageCreateInfo &i) {
    VkFormat kept = i.tiling == VK_IMAGE_TILING_OPTIMAL ? keptFor(d.kept, i.format, i.imageType) : VK_FORMAT_UNDEFINED;
    if (!kept) return false;
    if (kept == formatOf(i.format)->packed) i.usage &= ~VK_IMAGE_USAGE_STORAGE_BIT; // asked for views of the blocks
    i.format = kept;
    i.flags &= ~VK_IMAGE_CREATE_BLOCK_TEXEL_VIEW_COMPATIBLE_BIT;
    return true;
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateImage(VkDevice device, const VkImageCreateInfo *info,
                                                  const VkAllocationCallbacks *alloc, VkImage *out) {
    Device &d = *deviceOf(device);
    VkImageCreateInfo i = *info;
    bool ours = reshape(d, i);
    ViewFormats views(i.pNext, ours ? i.format : VK_FORMAT_UNDEFINED);
    VkResult result = d.CreateImage(device, &i, alloc, out);
    if (!ours || result != VK_SUCCESS) return result;
    std::lock_guard<std::mutex> hold(d.lock);
    d.images[*out] = {formatOf(info->format), i.format, i.extent, i.arrayLayers};
    return result;
}

static VKAPI_ATTR void VKAPI_CALL DestroyImage(VkDevice device, VkImage image, const VkAllocationCallbacks *alloc) {
    Device &d = *deviceOf(device);
    {
        std::lock_guard<std::mutex> hold(d.lock);
        d.images.erase(image);
    }
    d.DestroyImage(device, image, alloc);
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateImageView(VkDevice device, const VkImageViewCreateInfo *info,
                                                      const VkAllocationCallbacks *alloc, VkImageView *out) {
    Device &d = *deviceOf(device);
    VkImageViewCreateInfo v = *info;
    Image image;
    if (findImage(d, v.image, &image)) v.format = viewFormat(v.format, image.kept);
    return d.CreateImageView(device, &v, alloc, out);
}

/** The room of an image not made yet. */
static VKAPI_ATTR void VKAPI_CALL GetDeviceImageMemoryRequirements(
        VkDevice device, const VkDeviceImageMemoryRequirements *info, VkMemoryRequirements2 *out) {
    Device &d = *deviceOf(device);
    VkDeviceImageMemoryRequirements asked = *info;
    VkImageCreateInfo i = *info->pCreateInfo;
    bool ours = reshape(d, i);
    ViewFormats views(i.pNext, ours ? i.format : VK_FORMAT_UNDEFINED);
    asked.pCreateInfo = &i;
    d.GetDeviceImageMemoryRequirements(device, &asked, out);
}

PFN_vkVoidFunction findImageHook(const char *name) {
    BCN_HOOK(CreateImage)
    BCN_HOOK(DestroyImage)
    BCN_HOOK(CreateImageView)
    BCN_HOOK_KHR(GetDeviceImageMemoryRequirements)
    return nullptr;
}

} // namespace bcn
