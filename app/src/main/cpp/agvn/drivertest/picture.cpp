/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#include "picture.h"
#include "drivertest_vert.h"
#include "drivertest_frag.h"
#include <cstdlib>
#include <cstring>
#include <unordered_set>

namespace agvn {
constexpr VkFormat FORMAT = VK_FORMAT_R8G8B8A8_UNORM;

Picture::Picture(Gpu &gpu) : gpu(gpu), right(CELLS * CELLS * 4) {
    makeTarget();
    makePipeline();
    copy = gpu.buffer(SIZE * SIZE * 4, VK_BUFFER_USAGE_TRANSFER_DST_BIT, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT, &copyMemory);
    void *mapped;
    check(gpu.MapMemory(gpu.device, copyMemory, 0, VK_WHOLE_SIZE, 0, &mapped), "map");
    pixels = (const uint8_t *) mapped;
    for (uint32_t cell = 0; cell < CELLS * CELLS; cell++)
        for (uint32_t layer = 0; layer < LAYERS; layer++) { // as picture.frag
            uint32_t h = (cell * 8 + layer) * 2654435761u;
            const uint32_t add[4] = {(h >> 8) % 41, (h >> 16) % 41, (h >> 24) % 41, 40};
            for (int i = 0; i < 4; i++) right[cell * 4 + i] += (uint8_t) add[i];
        }
}

VkRenderPass Picture::pass(VkAttachmentLoadOp first, VkImageLayout before) {
    VkAttachmentDescription color{0, FORMAT, VK_SAMPLE_COUNT_1_BIT, first, VK_ATTACHMENT_STORE_OP_STORE,
            VK_ATTACHMENT_LOAD_OP_DONT_CARE, VK_ATTACHMENT_STORE_OP_DONT_CARE, before, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL};
    VkAttachmentReference use{0, VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL};
    VkSubpassDescription subpass{};
    subpass.colorAttachmentCount = 1;
    subpass.pColorAttachments = &use;
    // whatever touched the image before, and whatever comes after, waits
    const VkAccessFlags all = VK_ACCESS_MEMORY_READ_BIT | VK_ACCESS_MEMORY_WRITE_BIT;
    const VkPipelineStageFlags any = VK_PIPELINE_STAGE_ALL_COMMANDS_BIT;
    const VkSubpassDependency waits[2] = {{VK_SUBPASS_EXTERNAL, 0, any, any, all, all, 0},
                                          {0, VK_SUBPASS_EXTERNAL, any, any, all, all, 0}};
    VkRenderPassCreateInfo info{VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO, nullptr, 0, 1, &color, 1, &subpass, 2, waits};
    VkRenderPass made;
    check(gpu.CreateRenderPass(gpu.device, &info, nullptr, &made), "render pass");
    return made;
}

void Picture::makeTarget() {
    VkImageCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO;
    info.imageType = VK_IMAGE_TYPE_2D;
    info.format = FORMAT;
    info.extent = {SIZE, SIZE, 1};
    info.mipLevels = info.arrayLayers = 1;
    info.samples = VK_SAMPLE_COUNT_1_BIT;
    info.usage = VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT;
    check(gpu.CreateImage(gpu.device, &info, nullptr, &image), "image");
    VkMemoryRequirements needs;
    gpu.GetImageMemoryRequirements(gpu.device, image, &needs);
    VkDeviceMemory memory = gpu.allocate(needs, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
    if (!memory) throw Failure{"no memory for the picture", false};
    check(gpu.BindImageMemory(gpu.device, image, memory, 0), "bind image");
    VkImageViewCreateInfo view{VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO, nullptr, 0, image, VK_IMAGE_VIEW_TYPE_2D, FORMAT,
            {}, {VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1}};
    VkImageView seen;
    check(gpu.CreateImageView(gpu.device, &view, nullptr, &seen), "view");
    clear = pass(VK_ATTACHMENT_LOAD_OP_CLEAR, VK_IMAGE_LAYOUT_UNDEFINED);
    load = pass(VK_ATTACHMENT_LOAD_OP_LOAD, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
    VkFramebufferCreateInfo frame{VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO, nullptr, 0, clear, 1, &seen, SIZE, SIZE, 1};
    check(gpu.CreateFramebuffer(gpu.device, &frame, nullptr, &target), "framebuffer");
}

void Picture::makePipeline() {
    VkShaderModuleCreateInfo code[2] = {
        {VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO, nullptr, 0, sizeof(drivertest_vert), drivertest_vert},
        {VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO, nullptr, 0, sizeof(drivertest_frag), drivertest_frag}};
    VkPipelineShaderStageCreateInfo stages[2]{};
    for (int i = 0; i < 2; i++) {
        stages[i].sType = VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;
        stages[i].stage = i ? VK_SHADER_STAGE_FRAGMENT_BIT : VK_SHADER_STAGE_VERTEX_BIT;
        stages[i].pName = "main";
        check(gpu.CreateShaderModule(gpu.device, &code[i], nullptr, &stages[i].module), "shader");
    }
    VkPushConstantRange range{VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0, sizeof(Push)};
    VkPipelineLayoutCreateInfo layoutInfo{VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO, nullptr, 0, 0, nullptr, 1, &range};
    check(gpu.CreatePipelineLayout(gpu.device, &layoutInfo, nullptr, &layout), "layout");

    VkPipelineVertexInputStateCreateInfo vertices{};
    vertices.sType = VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO;
    VkPipelineInputAssemblyStateCreateInfo assembly{VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO, nullptr, 0,
            VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST, VK_FALSE};
    VkViewport viewport{0, 0, (float) SIZE, (float) SIZE, 0, 1};
    VkRect2D scissor{{0, 0}, {SIZE, SIZE}};
    VkPipelineViewportStateCreateInfo view{VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO, nullptr, 0, 1, &viewport,
            1, &scissor};
    VkPipelineRasterizationStateCreateInfo raster{};
    raster.sType = VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO;
    raster.lineWidth = 1;
    VkPipelineMultisampleStateCreateInfo samples{};
    samples.sType = VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO;
    samples.rasterizationSamples = VK_SAMPLE_COUNT_1_BIT;
    VkPipelineColorBlendAttachmentState add{VK_TRUE, VK_BLEND_FACTOR_ONE, VK_BLEND_FACTOR_ONE, VK_BLEND_OP_ADD,
            VK_BLEND_FACTOR_ONE, VK_BLEND_FACTOR_ONE, VK_BLEND_OP_ADD, 15};
    VkPipelineColorBlendStateCreateInfo blend{};
    blend.sType = VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO;
    blend.attachmentCount = 1;
    blend.pAttachments = &add;
    VkGraphicsPipelineCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO;
    info.stageCount = 2;
    info.pStages = stages;
    info.pVertexInputState = &vertices;
    info.pInputAssemblyState = &assembly;
    info.pViewportState = &view;
    info.pRasterizationState = &raster;
    info.pMultisampleState = &samples;
    info.pColorBlendState = &blend;
    info.layout = layout;
    info.renderPass = clear;
    check(gpu.CreateGraphicsPipelines(gpu.device, VK_NULL_HANDLE, 1, &info, nullptr, &pipeline), "pipeline");
}

/** A number the shader's loop does not come to for any square of any layer. */
static uint32_t neverReached(uint32_t work) {
    std::unordered_set<uint32_t> reached;
    for (uint32_t seed = 0; seed < CELLS * CELLS * 8; seed++) {
        uint32_t x = seed * 2 + 1;
        for (uint32_t i = 0; i < work; i++) x = x * 1664525u + 1013904223u;
        reached.insert(x);
    }
    uint32_t never = 1;
    while (reached.count(never)) never++;
    return never;
}

void Picture::layers(uint32_t from, uint32_t to, uint32_t squares) {
    gpu.CmdBindPipeline(gpu.commands, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
    for (push.layer = from; push.layer < to; push.layer++) {
        gpu.CmdPushConstants(gpu.commands, layout, VK_SHADER_STAGE_VERTEX_BIT | VK_SHADER_STAGE_FRAGMENT_BIT, 0,
                             sizeof(push), &push);
        gpu.CmdDraw(gpu.commands, 6, squares, 0, 0);
    }
}

void Picture::draw(uint32_t work, bool cut, bool spoil) {
    if (work != push.work) push = {0, work, neverReached(work)};
    const uint32_t squares = CELLS * CELLS - (spoil ? 1 : 0);
    VkClearValue black{};
    VkRenderPassBeginInfo info{VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO, nullptr, clear, target, {{0, 0}, {SIZE, SIZE}}, 1,
            &black};
    gpu.begin();
    gpu.CmdBeginRenderPass(gpu.commands, &info, VK_SUBPASS_CONTENTS_INLINE);
    layers(0, cut ? LAYERS / 2 : LAYERS, squares);
    gpu.CmdEndRenderPass(gpu.commands);
    if (cut) {
        info.renderPass = load;
        gpu.CmdBeginRenderPass(gpu.commands, &info, VK_SUBPASS_CONTENTS_INLINE);
        layers(LAYERS / 2, LAYERS, squares);
        gpu.CmdEndRenderPass(gpu.commands);
    }
    VkBufferImageCopy whole{0, 0, 0, {VK_IMAGE_ASPECT_COLOR_BIT, 0, 0, 1}, {0, 0, 0}, {SIZE, SIZE, 1}};
    gpu.CmdCopyImageToBuffer(gpu.commands, image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, copy, 1, &whole);
    VkMemoryBarrier read{VK_STRUCTURE_TYPE_MEMORY_BARRIER, nullptr, VK_ACCESS_TRANSFER_WRITE_BIT, VK_ACCESS_HOST_READ_BIT};
    gpu.CmdPipelineBarrier(gpu.commands, VK_PIPELINE_STAGE_TRANSFER_BIT, VK_PIPELINE_STAGE_HOST_BIT, 0, 1, &read, 0,
                           nullptr, 0, nullptr);
    began = std::chrono::steady_clock::now();
    gpu.submit();
    gpu.wait();
    ended = std::chrono::steady_clock::now();
}

uint32_t Picture::wrong() {
    VkMappedMemoryRange range{VK_STRUCTURE_TYPE_MAPPED_MEMORY_RANGE, nullptr, copyMemory, 0, VK_WHOLE_SIZE};
    check(gpu.InvalidateMappedMemoryRanges(gpu.device, 1, &range), "read");
    std::vector<uint8_t> row(SIZE * 4);
    uint32_t count = 0;
    for (uint32_t y = 0; y < SIZE; y++) {
        memcpy(row.data(), pixels + y * SIZE * 4, row.size());
        for (uint32_t x = 0; x < SIZE; x++) {
            const uint8_t *want = &right[(y * CELLS / SIZE * CELLS + x * CELLS / SIZE) * 4];
            for (int i = 0; i < 4; i++)
                if (abs(row[x * 4 + i] - want[i]) > 2) { // two of 255: a GPU may round where it adds
                    count++;
                    break;
                }
        }
    }
    return count;
}

} // namespace agvn
