/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* One copy into an image kept in another format, recorded strip by strip (layer.h, decoder.cpp). */
#include "layer.h"

#include <algorithm>

namespace bcn {

static void wait(Device &d, VkCommandBuffer cmd, VkPipelineStageFlags from, VkAccessFlags written,
                 VkPipelineStageFlags to, VkAccessFlags used) {
    VkMemoryBarrier b{VK_STRUCTURE_TYPE_MEMORY_BARRIER, nullptr, written, used};
    d.CmdPipelineBarrier(cmd, from, to, 0, 1, &b, 0, nullptr, 0, nullptr);
}

/** `count` rows of `wide` blocks, from `row` of `slice` on, close together to `at` in the layer's buffer. */
static void load(Device &d, VkCommandBuffer cmd, const Source &s, uint32_t blockBytes, uint32_t wide, uint32_t slice,
                 uint32_t row, uint32_t count, VkBuffer into, VkDeviceSize at) {
    if (s.image) {
        bool layered = s.layers.layerCount > 1;
        VkBufferImageCopy c{at, 0, 0, s.layers, s.at, {wide, count, 1}};
        c.imageSubresource.layerCount = 1;
        c.imageSubresource.baseArrayLayer += layered ? slice : 0;
        c.imageOffset.y += int32_t(row);
        c.imageOffset.z += int32_t(layered ? 0 : slice);
        d.CmdCopyImageToBuffer(cmd, s.image, s.layout, into, 1, &c);
        return;
    }
    VkDeviceSize pitch = VkDeviceSize(s.rowBlocks) * blockBytes, line = VkDeviceSize(wide) * blockBytes;
    VkDeviceSize from = s.offset + (VkDeviceSize(s.sliceRows) * slice + row) * pitch;
    std::vector<VkBufferCopy> c;
    if (pitch == line) c.push_back({from, at, line * count});
    else for (uint32_t i = 0; i < count; i++) c.push_back({from + i * pitch, at + i * line, line});
    d.CmdCopyBuffer(cmd, s.buffer, into, uint32_t(c.size()), c.data());
}

void decode(Device &d, VkCommandBuffer cmd, const Image &image, const Source &s, const Target &t) {
    const Format &f = *image.bcn;
    bool astc = image.kept == f.packed;
    VkExtent3D e = within(image, t.layers.mipLevel, t.at, t.extent);
    uint32_t wide = (e.width + 3) / 4, rows = (e.height + 3) / 4;
    if (!wide || !rows || !e.depth) return;
    uint32_t layers = std::min(t.layers.layerCount, image.layers - t.layers.baseArrayLayer);
    uint32_t slices = e.depth > 1 ? e.depth : layers;
    VkDeviceSize in = VkDeviceSize(wide) * f.blockBytes, out = VkDeviceSize(wide) * 16 * (astc ? 1 : f.texelBytes);
    Commands *c = commandsOf(d, cmd);
    VkPipeline pipeline;
    if (!c || in + out + 3 * STEP > SIZE || !prepare(d, *c, f, astc, &pipeline)) {
        note("no room or no shader to unpack an image with");
        return;
    }
    Scratch &own = *c->scratch;
    const VkPipelineStageFlags copy = VK_PIPELINE_STAGE_TRANSFER_BIT, compute = VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT;
    const VkAccessFlags read = VK_ACCESS_SHADER_READ_BIT | VK_ACCESS_UNIFORM_READ_BIT;
    const VkAccessFlags write = VK_ACCESS_SHADER_WRITE_BIT;
    d.CmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, pipeline);
    for (uint32_t slice = 0; slice < slices; slice++) {
        for (uint32_t row = 0, count; row < rows; row += count) {
            VkDeviceSize taken = own.used + 3 * STEP;
            count = taken < SIZE ? uint32_t(std::min<VkDeviceSize>((SIZE - taken) / (in + out), rows - row)) : 0;
            if (!count) { // full: from its start again, once the GPU is done with what is there
                wait(d, cmd, copy | compute, write | VK_ACCESS_TRANSFER_WRITE_BIT, copy | compute,
                     read | write | VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT);
                own.used = 0;
                continue;
            }
            uint32_t strip = uint32_t(own.used);
            VkDeviceSize from = strip + STEP, to = align(from + in * count);
            own.used = align(to + out * count);

            const uint32_t values[4] = {wide, count, uint32_t(from / 4), uint32_t(to / 4)};
            d.CmdUpdateBuffer(cmd, own.buffer, strip, sizeof values, values);
            load(d, cmd, s, f.blockBytes, wide, slice, row, count, own.buffer, from);
            wait(d, cmd, copy, VK_ACCESS_TRANSFER_WRITE_BIT, compute, read | write);
            d.CmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, d.layout, 0, 1, &own.set, 1, &strip);
            d.CmdDispatch(cmd, (wide + 7) / 8, (count + 7) / 8, 1);
            wait(d, cmd, compute, write, copy, VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT);

            VkExtent3D part{e.width, std::min(count * 4, e.height - row * 4), 1};
            VkBufferImageCopy r{to, wide * 4, 0, t.layers, t.at, part};
            r.imageSubresource.layerCount = 1;
            r.imageOffset.y += int32_t(row * 4);
            if (e.depth > 1) r.imageOffset.z += int32_t(slice);
            else r.imageSubresource.baseArrayLayer += slice;
            d.CmdCopyBufferToImage(cmd, own.buffer, t.image, t.layout, 1, &r);
        }
    }
    bindAgain(d, cmd, *c);
}

} // namespace bcn
