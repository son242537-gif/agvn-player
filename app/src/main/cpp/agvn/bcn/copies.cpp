/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The copies into and out of the images the layer keeps in another format (layer.h). */
#include "layer.h"

#include <algorithm>

namespace bcn {

/** The part of a copy that is inside the image: a small mip's last block is cut off at its edge. */
VkExtent3D within(const Image &image, uint32_t mip, VkOffset3D at, VkExtent3D extent) {
    auto fit = [mip](uint32_t whole, int32_t from, uint32_t want) {
        uint32_t size = std::max(whole >> mip, 1u);
        return uint32_t(from) >= size ? 0u : std::min(want, size - from);
    };
    return {fit(image.extent.width, at.x, extent.width), fit(image.extent.height, at.y, extent.height),
            fit(image.extent.depth, at.z, extent.depth)};
}

/** Region: VkBufferImageCopy or VkBufferImageCopy2. False when the image is the driver's own business. */
template <class Region> static bool fill(Device &d, VkCommandBuffer cmd, VkBuffer buffer, VkImage image,
                                         VkImageLayout layout, uint32_t count, const Region *regions) {
    Image to;
    if (!findImage(d, image, &to)) return false;
    for (uint32_t i = 0; i < count; i++) {
        const Region &r = regions[i];
        Source s{};
        s.buffer = buffer;
        s.offset = r.bufferOffset;
        s.rowBlocks = ((r.bufferRowLength ? r.bufferRowLength : r.imageExtent.width) + 3) / 4;
        s.sliceRows = ((r.bufferImageHeight ? r.bufferImageHeight : r.imageExtent.height) + 3) / 4;
        decode(d, cmd, to, s, {image, layout, r.imageSubresource, r.imageOffset, r.imageExtent});
    }
    return true;
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyBufferToImage(VkCommandBuffer cmd, VkBuffer buffer, VkImage image,
                                                       VkImageLayout layout, uint32_t count,
                                                       const VkBufferImageCopy *regions) {
    Device &d = *deviceOf(cmd);
    if (!fill(d, cmd, buffer, image, layout, count, regions))
        d.CmdCopyBufferToImage(cmd, buffer, image, layout, count, regions);
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyBufferToImage2(VkCommandBuffer cmd, const VkCopyBufferToImageInfo2 *info) {
    Device &d = *deviceOf(cmd);
    if (!fill(d, cmd, info->srcBuffer, info->dstImage, info->dstImageLayout, info->regionCount, info->pRegions))
        d.CmdCopyBufferToImage2(cmd, info);
}

/** Region: VkImageCopy or VkImageCopy2. */
template <class Region> static bool move(Device &d, VkCommandBuffer cmd, VkImage src, VkImageLayout srcLayout,
                                         VkImage dst, VkImageLayout dstLayout, uint32_t count, const Region *regions) {
    Image from, to;
    bool fromOurs = findImage(d, src, &from), toOurs = findImage(d, dst, &to);
    if (!fromOurs && !toOurs) return false;
    if (fromOurs && (!toOurs || from.bcn->texelBytes != to.bcn->texelBytes
            || (from.kept == from.bcn->packed) != (to.kept == to.bcn->packed))) {
        note("a copy from a BCn image into one of another kind is left out");
        return true;
    }
    for (uint32_t i = 0; i < count; i++) {
        const Region &r = regions[i];
        if (fromOurs) { // texels as they are kept
            VkImageCopy c{r.srcSubresource, r.srcOffset, r.dstSubresource, r.dstOffset, r.extent};
            c.extent = within(from, c.srcSubresource.mipLevel, c.srcOffset, c.extent);
            c.extent = within(to, c.dstSubresource.mipLevel, c.dstOffset, c.extent);
            if (c.extent.width && c.extent.height && c.extent.depth)
                d.CmdCopyImage(cmd, src, srcLayout, dst, dstLayout, 1, &c);
            continue;
        }
        Source s{}; // blocks a game's own shader wrote, each as one big texel
        s.image = src;
        s.layout = srcLayout;
        s.layers = r.srcSubresource;
        s.at = r.srcOffset;
        VkExtent3D texels{r.extent.width * 4, r.extent.height * 4, r.extent.depth};
        decode(d, cmd, to, s, {dst, dstLayout, r.dstSubresource, r.dstOffset, texels});
    }
    return true;
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyImage(VkCommandBuffer cmd, VkImage src, VkImageLayout srcLayout, VkImage dst,
                                               VkImageLayout dstLayout, uint32_t count, const VkImageCopy *regions) {
    Device &d = *deviceOf(cmd);
    if (!move(d, cmd, src, srcLayout, dst, dstLayout, count, regions))
        d.CmdCopyImage(cmd, src, srcLayout, dst, dstLayout, count, regions);
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyImage2(VkCommandBuffer cmd, const VkCopyImageInfo2 *info) {
    Device &d = *deviceOf(cmd);
    if (!move(d, cmd, info->srcImage, info->srcImageLayout, info->dstImage, info->dstImageLayout, info->regionCount,
              info->pRegions))
        d.CmdCopyImage2(cmd, info);
}

/** The buffer has room for the blocks, not for the texels kept in their place: such a copy would write past its end. */
static bool readBack(Device &d, VkImage image) {
    Image from;
    if (!findImage(d, image, &from)) return false;
    note("a copy of a BCn image into a buffer is left out");
    return true;
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyImageToBuffer(VkCommandBuffer cmd, VkImage image, VkImageLayout layout,
                                                       VkBuffer buffer, uint32_t count,
                                                       const VkBufferImageCopy *regions) {
    Device &d = *deviceOf(cmd);
    if (!readBack(d, image)) d.CmdCopyImageToBuffer(cmd, image, layout, buffer, count, regions);
}

static VKAPI_ATTR void VKAPI_CALL CmdCopyImageToBuffer2(VkCommandBuffer cmd, const VkCopyImageToBufferInfo2 *info) {
    Device &d = *deviceOf(cmd);
    if (!readBack(d, info->srcImage)) d.CmdCopyImageToBuffer2(cmd, info);
}

PFN_vkVoidFunction findCopyHook(const char *name) {
    BCN_HOOK(CmdCopyBufferToImage)
    BCN_HOOK_KHR(CmdCopyBufferToImage2)
    BCN_HOOK(CmdCopyImage)
    BCN_HOOK_KHR(CmdCopyImage2)
    BCN_HOOK(CmdCopyImageToBuffer)
    BCN_HOOK_KHR(CmdCopyImageToBuffer2)
    return nullptr;
}

} // namespace bcn
