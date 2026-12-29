/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// Does a Vulkan driver draw right? One large picture whose every pixel is known beforehand, drawn in one pass, in a pass
// cut in two, and again and again while a second, more urgent user of the GPU interrupts it, as Android's own screen
// does with a game. Turnip has had a fault that showed only then (Mesa 65dba12a: old tiles stayed in the picture).
// A picture that comes out right proves little: a game draws in far more ways. Used by AgvnDriverTest.java, off a phone
// by scripts/agvn/drivertest.
#pragma once
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
#include <cstdint>
#include <string>

namespace agvn {

constexpr uint32_t SIZE = 2048, CELLS = 32, LAYERS = 6; // larger than any phone's tile memory, so many tiles

#define AGVN_CALLS(X) X(GetDeviceQueue) X(CreateFence) X(DestroyFence) X(ResetFences) X(WaitForFences) X(QueueSubmit) \
    X(CreateImage) X(CreateBuffer) X(GetImageMemoryRequirements) X(GetBufferMemoryRequirements) X(AllocateMemory) \
    X(BindImageMemory) X(BindBufferMemory) X(MapMemory) X(InvalidateMappedMemoryRanges) X(CreateImageView) \
    X(CreateRenderPass) X(CreateFramebuffer) X(CreateShaderModule) X(CreatePipelineLayout) X(CreateGraphicsPipelines) \
    X(CreateCommandPool) X(AllocateCommandBuffers) X(BeginCommandBuffer) X(EndCommandBuffer) X(CmdBeginRenderPass) \
    X(CmdEndRenderPass) X(CmdBindPipeline) X(CmdPushConstants) X(CmdDraw) X(CmdPipelineBarrier) X(CmdFillBuffer) \
    X(CmdCopyImageToBuffer) X(DeviceWaitIdle)

/** Thrown with what the driver would not do; hung: it took the work and never finished it. */
struct Failure {
    std::string what;
    bool hung;
};

void check(VkResult result, const char *what);

/** One user of the GPU: a device with one queue, one command buffer and one fence. Freed with the process. */
struct Gpu {
#define X(name) PFN_vk##name name;
    AGVN_CALLS(X)
#undef X
    VkPhysicalDeviceMemoryProperties memory;
    VkDevice device;
    VkQueue queue;
    VkCommandBuffer commands;
    VkFence fence;

    /** urgent: before the other one's work, where the driver knows such an order (ordered). */
    Gpu(PFN_vkGetInstanceProcAddr gipa, VkInstance instance, VkPhysicalDevice phone, bool urgent, bool ordered);
    VkDeviceMemory allocate(const VkMemoryRequirements &needs, VkMemoryPropertyFlags wanted);
    VkBuffer buffer(VkDeviceSize size, VkBufferUsageFlags usage, VkMemoryPropertyFlags wanted, VkDeviceMemory *memory);
    void begin();
    void submit();
    void wait();
};

/** The name of the driver's extension for urgent and less urgent work, null for none. */
const char *orderExtension(PFN_vkGetInstanceProcAddr gipa, VkInstance instance, VkPhysicalDevice phone);

/** "key=value" lines: gpu, ms, rounds, interrupted, wrong-plain, wrong-cut, wrong-interrupted, else error or hung. */
std::string drawTest(PFN_vkGetInstanceProcAddr gipa, bool spoil);

} // namespace agvn
