/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#pragma once
#include "draw-test.h"
#include <chrono>
#include <vector>

namespace agvn {

/** The test picture (picture.vert, picture.frag): drawn, copied to memory and compared with what it must be. */
class Picture {
public:
    explicit Picture(Gpu &gpu);

    /** cut: the pass ends after half of the layers and another goes on from what is there. spoil: one square is left out. */
    void draw(uint32_t work, bool cut, bool spoil);

    /** How many pixels of the last one are wrong. */
    uint32_t wrong();

    /** When the GPU was given the last one, and when it was done with it. */
    std::chrono::steady_clock::time_point began, ended;

private:
    struct Push { uint32_t layer, work, never; };

    Gpu &gpu;
    VkImage image;
    VkBuffer copy;
    VkDeviceMemory copyMemory;
    const uint8_t *pixels;
    VkRenderPass clear, load;
    VkFramebuffer target;
    VkPipelineLayout layout;
    VkPipeline pipeline;
    std::vector<uint8_t> right; // four bytes a square
    Push push{};

    VkRenderPass pass(VkAttachmentLoadOp first, VkImageLayout before);
    void makeTarget();
    void makePipeline();
    void layers(uint32_t from, uint32_t to, uint32_t squares);
};

} // namespace agvn
