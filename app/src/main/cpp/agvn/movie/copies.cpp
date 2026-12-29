/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The NV12 images there are, and the copies into their first plane, a row at a time (layer.h). */
#include "layer.h"

#include <cstdio>
#include <cstring>
#include <mutex>
#include <unordered_set>

namespace movie {

static std::mutex lock;
static std::unordered_set<VkImage> frames;

static bool isFrame(VkImage image) {
    std::lock_guard<std::mutex> hold(lock);
    return frames.count(image) != 0;
}

static VKAPI_ATTR VkResult VKAPI_CALL CreateImage(VkDevice device, const VkImageCreateInfo *info,
                                                  const VkAllocationCallbacks *alloc, VkImage *out) {
    VkResult result = callsOf(device).createImage(device, info, alloc, out);
    if (result != VK_SUCCESS || info->format != VK_FORMAT_G8_B8R8_2PLANE_420_UNORM) return result;
    static bool said;
    std::lock_guard<std::mutex> hold(lock);
    frames.insert(*out);
    if (!said) fprintf(stderr, "AGVN movie: the brightness of NV12 frames is copied row by row\n");
    said = true;
    return result;
}

static VKAPI_ATTR void VKAPI_CALL DestroyImage(VkDevice device, VkImage image, const VkAllocationCallbacks *alloc) {
    {
        std::lock_guard<std::mutex> hold(lock); // before the driver may give the same name to another image
        frames.erase(image);
    }
    callsOf(device).destroyImage(device, image, alloc);
}

/** Has {@code give} copy {@code r}: row by row for the first plane, whose texels are one byte, else as it is. */
template <class Region, class Give> static void copyRegion(const Region &r, Give give) {
    if (r.imageSubresource.aspectMask != VK_IMAGE_ASPECT_PLANE_0_BIT || r.imageSubresource.layerCount != 1) {
        give(&r, 1);
        return;
    }
    Region rows[64];
    uint32_t height = r.imageExtent.height, length = r.bufferRowLength ? r.bufferRowLength : r.imageExtent.width;
    for (uint32_t y = 0; y < height;) {
        uint32_t n = 0;
        for (; n < 64 && y < height; n++, y++) {
            rows[n] = r;
            rows[n].bufferOffset += static_cast<VkDeviceSize>(y) * length;
            rows[n].imageOffset.y += static_cast<int32_t>(y);
            rows[n].imageExtent.height = 1;
            rows[n].bufferImageHeight = 0;
        }
        give(rows, n);
    }
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyBufferToImage(VkCommandBuffer cmd, VkBuffer from, VkImage to,
                                                       VkImageLayout layout, uint32_t count,
                                                       const VkBufferImageCopy *regions) {
    PFN_vkCmdCopyBufferToImage copy = callsOf(cmd).copy;
    if (!isFrame(to)) return copy(cmd, from, to, layout, count, regions);
    for (uint32_t i = 0; i < count; i++)
        copyRegion(regions[i], [&](const VkBufferImageCopy *r, uint32_t n) { copy(cmd, from, to, layout, n, r); });
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyBufferToImage2(VkCommandBuffer cmd, const VkCopyBufferToImageInfo2 *info) {
    PFN_vkCmdCopyBufferToImage2 copy = callsOf(cmd).copy2;
    if (!isFrame(info->dstImage)) return copy(cmd, info);
    VkCopyBufferToImageInfo2 part = *info;
    for (uint32_t i = 0; i < info->regionCount; i++)
        copyRegion(info->pRegions[i], [&](const VkBufferImageCopy2 *r, uint32_t n) {
            part.regionCount = n;
            part.pRegions = r;
            copy(cmd, &part);
        });
}

PFN_vkVoidFunction findHook(const char *name) {
    MOVIE_HOOK(CreateImage)
    MOVIE_HOOK(DestroyImage)
    MOVIE_HOOK(CmdCopyBufferToImage)
    MOVIE_HOOK(CmdCopyBufferToImage2)
    if (!strcmp(name, "vkCmdCopyBufferToImage2KHR")) return reinterpret_cast<PFN_vkVoidFunction>(CmdCopyBufferToImage2);
    return nullptr;
}

} // namespace movie
