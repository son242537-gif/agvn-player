/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The game's command buffers: what it has bound for compute in each, and the layer's own buffer (layer.h). */
#include "layer.h"

namespace bcn {

Commands *commandsOf(Device &d, VkCommandBuffer cmd) {
    std::lock_guard<std::mutex> hold(d.lock);
    auto at = d.commands.find(cmd);
    return at == d.commands.end() ? nullptr : at->second;
}

void bindAgain(Device &d, VkCommandBuffer cmd, const Commands &c) {
    if (c.pipeline) d.CmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, c.pipeline);
    for (const BoundSets &b : c.sets)
        d.CmdBindDescriptorSets(cmd, VK_PIPELINE_BIND_POINT_COMPUTE, b.layout, b.first, uint32_t(b.sets.size()),
                                b.sets.data(), uint32_t(b.offsets.size()), b.offsets.data());
}

/** A command buffer starts empty again; the GPU is done with it, so its buffer can serve another. */
static void empty(Device &d, VkCommandBuffer cmd) {
    std::lock_guard<std::mutex> hold(d.lock);
    auto at = d.commands.find(cmd);
    if (at != d.commands.end()) giveBack(d, *at->second);
}

static VKAPI_ATTR VkResult VKAPI_CALL AllocateCommandBuffers(VkDevice device, const VkCommandBufferAllocateInfo *info,
                                                             VkCommandBuffer *out) {
    Device &d = *deviceOf(device);
    VkResult result = d.AllocateCommandBuffers(device, info, out);
    if (result != VK_SUCCESS) return result;
    std::lock_guard<std::mutex> hold(d.lock);
    for (uint32_t i = 0; i < info->commandBufferCount; i++)
        d.commands[out[i]] = new Commands{info->commandPool, nullptr, VK_NULL_HANDLE, {}};
    return result;
}

static VKAPI_ATTR void VKAPI_CALL FreeCommandBuffers(VkDevice device, VkCommandPool pool, uint32_t count,
                                                     const VkCommandBuffer *buffers) {
    Device &d = *deviceOf(device);
    {
        std::lock_guard<std::mutex> hold(d.lock);
        for (uint32_t i = 0; i < count; i++) {
            auto at = d.commands.find(buffers[i]);
            if (at == d.commands.end()) continue;
            giveBack(d, *at->second);
            delete at->second;
            d.commands.erase(at);
        }
    }
    d.FreeCommandBuffers(device, pool, count, buffers);
}

static VKAPI_ATTR VkResult VKAPI_CALL BeginCommandBuffer(VkCommandBuffer cmd, const VkCommandBufferBeginInfo *info) {
    Device &d = *deviceOf(cmd);
    empty(d, cmd);
    return d.BeginCommandBuffer(cmd, info);
}

static VKAPI_ATTR VkResult VKAPI_CALL ResetCommandBuffer(VkCommandBuffer cmd, VkCommandBufferResetFlags flags) {
    Device &d = *deviceOf(cmd);
    empty(d, cmd);
    return d.ResetCommandBuffer(cmd, flags);
}

static VKAPI_ATTR VkResult VKAPI_CALL ResetCommandPool(VkDevice device, VkCommandPool pool,
                                                       VkCommandPoolResetFlags flags) {
    Device &d = *deviceOf(device);
    {
        std::lock_guard<std::mutex> hold(d.lock);
        for (auto &c : d.commands) if (c.second->pool == pool) giveBack(d, *c.second);
    }
    return d.ResetCommandPool(device, pool, flags);
}

static VKAPI_ATTR void VKAPI_CALL DestroyCommandPool(VkDevice device, VkCommandPool pool,
                                                     const VkAllocationCallbacks *alloc) {
    Device &d = *deviceOf(device);
    {
        std::lock_guard<std::mutex> hold(d.lock);
        for (auto at = d.commands.begin(); at != d.commands.end();) {
            if (at->second->pool != pool) {
                ++at;
                continue;
            }
            giveBack(d, *at->second);
            delete at->second;
            at = d.commands.erase(at);
        }
    }
    d.DestroyCommandPool(device, pool, alloc);
}

static VKAPI_ATTR void VKAPI_CALL CmdBindPipeline(VkCommandBuffer cmd, VkPipelineBindPoint point, VkPipeline pipeline) {
    Device &d = *deviceOf(cmd);
    if (point == VK_PIPELINE_BIND_POINT_COMPUTE)
        if (Commands *c = commandsOf(d, cmd)) c->pipeline = pipeline;
    d.CmdBindPipeline(cmd, point, pipeline);
}

static VKAPI_ATTR void VKAPI_CALL CmdBindDescriptorSets(
        VkCommandBuffer cmd, VkPipelineBindPoint point, VkPipelineLayout layout, uint32_t first, uint32_t count,
        const VkDescriptorSet *sets, uint32_t offsetCount, const uint32_t *offsets) {
    Device &d = *deviceOf(cmd);
    Commands *c = point == VK_PIPELINE_BIND_POINT_COMPUTE ? commandsOf(d, cmd) : nullptr;
    if (c) { // in the order bound, without those this one takes the place of
        BoundSets now;
        for (size_t i = c->sets.size(); i-- > 0;) {
            BoundSets &b = c->sets[i];
            if (b.first < first || b.first + b.sets.size() > first + count) continue;
            now = std::move(b);
            c->sets.erase(c->sets.begin() + i);
        }
        now.layout = layout;
        now.first = first;
        now.sets.assign(sets, sets + count);
        now.offsets.assign(offsets, offsets + offsetCount);
        c->sets.push_back(std::move(now));
    }
    d.CmdBindDescriptorSets(cmd, point, layout, first, count, sets, offsetCount, offsets);
}

PFN_vkVoidFunction findCommandHook(const char *name) {
    BCN_HOOK(AllocateCommandBuffers)
    BCN_HOOK(FreeCommandBuffers)
    BCN_HOOK(BeginCommandBuffer)
    BCN_HOOK(ResetCommandBuffer)
    BCN_HOOK(ResetCommandPool)
    BCN_HOOK(DestroyCommandPool)
    BCN_HOOK(CmdBindPipeline)
    BCN_HOOK(CmdBindDescriptorSets)
    return nullptr;
}

} // namespace bcn
