// AGVN Player (agvn.io) - MIT License (see LICENSE).
// run-test.sh: random blocks of every BCn format, loaded with this PC's Vulkan driver alone and through libagvnbcn.so.
// What a shader reads of them must be the same.
#include "gpu.h"

#include <algorithm>
#include <cmath>
#include <cstring>
#include <vector>

static const VkExtent3D IMAGE{253, 122, 1};
static const uint32_t MIPS = 5, LAYERS = 2;
static const VkImageLayout FILL = VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, TAKE = VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
static const VkPipelineStageFlags COPY = VK_PIPELINE_STAGE_TRANSFER_BIT, SHADER = VK_PIPELINE_STAGE_COMPUTE_SHADER_BIT;

static uint32_t mipOf(uint32_t size, uint32_t mip) { return std::max(size >> mip, 1u); }

/** Random blocks; those of BC6H and BC7 in every one of their layouts, which random bits seldom name. */
static std::vector<uint8_t> randomBlocks(VkFormat format, size_t count, uint32_t bytes) {
    static const uint32_t BC6_LAYOUTS[] = {0, 1, 2, 6, 10, 14, 18, 22, 26, 30, 3, 7, 11, 15};
    std::vector<uint8_t> blocks(count * bytes);
    srand(format);
    for (uint8_t &b : blocks) b = uint8_t(rand() >> 4);
    for (size_t i = 0; i < count; i++) {
        uint8_t &first = blocks[i * bytes];
        uint32_t layout = BC6_LAYOUTS[i % 14], others = layout < 2 ? ~3u : ~31u;
        if (format >= VK_FORMAT_BC7_UNORM_BLOCK) first = uint8_t((first | 1) << i % 8);
        else if (format >= VK_FORMAT_BC6H_UFLOAT_BLOCK) first = uint8_t((first & others) | layout);
    }
    return blocks;
}

static void turn(Gpu &g, VkImage image, VkImageLayout from, VkImageLayout to) {
    VkImageMemoryBarrier b{VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER, nullptr, VK_ACCESS_TRANSFER_WRITE_BIT,
        VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT | VK_ACCESS_SHADER_READ_BIT, from, to,
        VK_QUEUE_FAMILY_IGNORED, VK_QUEUE_FAMILY_IGNORED, image, {VK_IMAGE_ASPECT_COLOR_BIT, 0, MIPS, 0, LAYERS}};
    g.CmdPipelineBarrier(g.cb, COPY, COPY | SHADER, 0, 0, nullptr, 0, nullptr, 1, &b);
}

/** What a shader reads of {@code blocks} after a copy into one image and from there into another. */
static std::vector<float> read(Gpu &g, VkFormat format, const std::vector<uint8_t> &blocks,
                               const std::vector<VkBufferImageCopy> &parts, bool newCommand) {
    void *mapped;
    VkBuffer from = g.buffer(blocks.size(), VK_BUFFER_USAGE_TRANSFER_SRC_BIT, &mapped);
    memcpy(mapped, blocks.data(), blocks.size());
    size_t texels = 0;
    for (uint32_t m = 0; m < MIPS; m++) texels += size_t(mipOf(IMAGE.width, m)) * mipOf(IMAGE.height, m) * LAYERS;
    VkBuffer out = g.buffer(texels * 16, VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, &mapped);
    VkImage first = g.image(format, IMAGE, MIPS, LAYERS), second = g.image(format, IMAGE, MIPS, LAYERS);
    VkImageViewCreateInfo v{VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO, nullptr, 0, second, VK_IMAGE_VIEW_TYPE_2D_ARRAY,
                            format, {}, {VK_IMAGE_ASPECT_COLOR_BIT, 0, MIPS, 0, LAYERS}};
    VkImageView view;
    CHECK(g.CreateImageView(g.device, &v, nullptr, &view));
    CHECK(g.ResetDescriptorPool(g.device, g.sets, 0));
    VkDescriptorSetAllocateInfo a{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO, nullptr, g.sets, 1, &g.set};
    VkDescriptorSet set;
    CHECK(g.AllocateDescriptorSets(g.device, &a, &set));
    VkDescriptorImageInfo seen{g.sampler, view, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL};
    VkDescriptorBufferInfo written{out, 0, VK_WHOLE_SIZE};
    VkWriteDescriptorSet w[2] = {{VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, set, 0, 0, 1,
                                  VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, &seen, nullptr, nullptr},
                                 {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, set, 1, 0, 1,
                                  VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, nullptr, &written, nullptr}};
    g.UpdateDescriptorSets(g.device, 2, w, 0, nullptr);

    CHECK(g.ResetCommandPool(g.device, g.commands, 0));
    VkCommandBufferBeginInfo begin{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO, nullptr, 0, nullptr};
    CHECK(g.BeginCommandBuffer(g.cb, &begin));
    // Bound before the copy and used after it, as a game does: the layer's own work must leave them as they were.
    // Mesa's lavapipe forgets push constants at a copy, without the layer too.
    bool forgets = g.about.deviceType == VK_PHYSICAL_DEVICE_TYPE_CPU;
    uint32_t mip[5] = {IMAGE.width, IMAGE.height, LAYERS, 0, 0};
    g.CmdBindPipeline(g.cb, VK_PIPELINE_BIND_POINT_COMPUTE, g.reader);
    g.CmdBindDescriptorSets(g.cb, VK_PIPELINE_BIND_POINT_COMPUTE, g.layout, 0, 1, &set, 0, nullptr);
    g.CmdPushConstants(g.cb, g.layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, sizeof mip, mip);
    turn(g, first, VK_IMAGE_LAYOUT_UNDEFINED, FILL);
    turn(g, second, VK_IMAGE_LAYOUT_UNDEFINED, FILL);
    if (newCommand) {
        std::vector<VkBufferImageCopy2> p2;
        for (auto &p : parts) p2.push_back({VK_STRUCTURE_TYPE_BUFFER_IMAGE_COPY_2, nullptr, p.bufferOffset,
            p.bufferRowLength, p.bufferImageHeight, p.imageSubresource, p.imageOffset, p.imageExtent});
        VkCopyBufferToImageInfo2 all{VK_STRUCTURE_TYPE_COPY_BUFFER_TO_IMAGE_INFO_2, nullptr, from, first, FILL,
                                     uint32_t(p2.size()), p2.data()};
        g.CmdCopyBufferToImage2(g.cb, &all);
    } else {
        g.CmdCopyBufferToImage(g.cb, from, first, FILL, uint32_t(parts.size()), parts.data());
    }
    turn(g, first, FILL, TAKE);
    std::vector<VkImageCopy> across;
    for (auto &p : parts) across.push_back({p.imageSubresource, {}, p.imageSubresource, {}, p.imageExtent});
    g.CmdCopyImage(g.cb, first, TAKE, second, FILL, uint32_t(across.size()), across.data());
    turn(g, second, FILL, VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
    for (; mip[3] < MIPS; mip[3]++) {
        mip[0] = mipOf(IMAGE.width, mip[3]), mip[1] = mipOf(IMAGE.height, mip[3]);
        if (mip[3] || forgets) g.CmdPushConstants(g.cb, g.layout, VK_SHADER_STAGE_COMPUTE_BIT, 0, sizeof mip, mip);
        g.CmdDispatch(g.cb, (mip[0] + 7) / 8, (mip[1] + 7) / 8, LAYERS);
        mip[4] += mip[0] * mip[1] * LAYERS;
    }
    VkMemoryBarrier b{VK_STRUCTURE_TYPE_MEMORY_BARRIER, nullptr, VK_ACCESS_SHADER_WRITE_BIT, VK_ACCESS_HOST_READ_BIT};
    g.CmdPipelineBarrier(g.cb, SHADER, VK_PIPELINE_STAGE_HOST_BIT, 0, 1, &b, 0, nullptr, 0, nullptr);
    CHECK(g.EndCommandBuffer(g.cb));
    VkSubmitInfo submit{VK_STRUCTURE_TYPE_SUBMIT_INFO, nullptr, 0, nullptr, nullptr, 1, &g.cb, 0, nullptr};
    CHECK(g.QueueSubmit(g.queue, 1, &submit, VK_NULL_HANDLE));
    CHECK(g.QueueWaitIdle(g.queue));
    auto *texel = static_cast<float *>(mapped);
    return std::vector<float>(texel, texel + texels * 4);
}

int main(int count, char **arguments) {
    uint32_t number = count > 1 ? uint32_t(atoi(arguments[1])) : 0;
    Gpu alone(number, nullptr), through(number, "VK_LAYER_AGVN_bcn");
    int failed = 0;
    for (int f = VK_FORMAT_BC1_RGB_UNORM_BLOCK; f <= VK_FORMAT_BC7_SRGB_BLOCK; f++) {
        VkFormat format = VkFormat(f);
        bool half = f < VK_FORMAT_BC2_UNORM_BLOCK || f == VK_FORMAT_BC4_UNORM_BLOCK || f == VK_FORMAT_BC4_SNORM_BLOCK;
        uint32_t bytes = half ? 8 : 16;
        // Every mip of both layers in one copy, with room between the rows and between the layers
        std::vector<VkBufferImageCopy> parts;
        size_t blocks = 3;
        for (uint32_t m = 0; m < MIPS; m++) {
            uint32_t w = mipOf(IMAGE.width, m), h = mipOf(IMAGE.height, m);
            uint32_t row = (w + 3) / 4 + 2, rows = (h + 3) / 4 + 1;
            VkImageSubresourceLayers both{VK_IMAGE_ASPECT_COLOR_BIT, m, 0, LAYERS};
            parts.push_back({blocks * bytes, row * 4, rows * 4, both, {}, {w, h, 1}});
            blocks += size_t(row) * rows * LAYERS;
        }
        std::vector<uint8_t> data = randomBlocks(format, blocks, bytes);
        std::vector<float> right = read(alone, format, data, parts, false);
        // BC6H and BC7 are exact; drivers round BC1 to BC5 in their own ways, NVIDIA's the most
        double allowed = f >= VK_FORMAT_BC6H_UFLOAT_BLOCK ? 0.002 : alone.about.vendorID == 0x10DE ? 0.06 : 0.02;
        for (bool newCommand : {false, true}) {
            if (newCommand && !through.CmdCopyBufferToImage2) continue; // a driver with Vulkan 1.2
            std::vector<float> got = read(through, format, data, parts, newCommand);
            double worst = 0;
            for (size_t i = 0; i < got.size(); i++) worst = std::max(worst, std::fabs(double(got[i]) - right[i]));
            printf("format %d, %s command: at most %.4f off\n", f, newCommand ? "new" : "old", worst);
            if (!(worst <= allowed)) failed++;
        }
    }
    printf(failed ? "FAIL: %d loads were read otherwise\n" : "every texture was read as the driver reads it\n", failed);
    return failed != 0;
}
