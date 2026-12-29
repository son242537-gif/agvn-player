/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The compute shaders that unpack blocks (bc*.comp), and the buffers they do it in (layer.h). */
#include "layer.h"

// SPIR-V of the four shaders, made by the build (bcn.cmake)
#include "bcn_bc123.h"
#include "bcn_bc45.h"
#include "bcn_bc6.h"
#include "bcn_bc7.h"

namespace bcn {

/** How many buffers wait for the next command buffers to need one; more than these are freed. */
static const size_t SPARE = 4;

static const struct { const uint32_t *code; size_t size; } SHADERS[] = {
    {bcn_bc123, sizeof bcn_bc123}, {bcn_bc45, sizeof bcn_bc45}, {bcn_bc6, sizeof bcn_bc6}, {bcn_bc7, sizeof bcn_bc7},
};

static bool open(Device &d) {
    if (d.layout) return true;
    VkDescriptorSetLayoutBinding bindings[2] = {
        {0, VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER_DYNAMIC, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
        {1, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr}};
    VkDescriptorSetLayoutCreateInfo set{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO, nullptr, 0, 2, bindings};
    if (!d.setLayout && d.CreateDescriptorSetLayout(d.handle, &set, nullptr, &d.setLayout)) return false;
    VkPipelineLayoutCreateInfo layout{VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO, nullptr, 0, 1, &d.setLayout, 0,
                                      nullptr};
    return d.CreatePipelineLayout(d.handle, &layout, nullptr, &d.layout) == VK_SUCCESS;
}

/** The shader that reads this format, made at its first use. */
static VkPipeline pipelineFor(Device &d, const Format &f, bool astc) {
    VkPipeline &pipeline = d.pipelines[f.shader << 3 | f.kind << 1 | uint32_t(astc)];
    if (pipeline || !open(d)) return pipeline;
    VkShaderModuleCreateInfo code{VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO, nullptr, 0, SHADERS[f.shader].size,
                                  SHADERS[f.shader].code};
    VkShaderModule module;
    if (d.CreateShaderModule(d.handle, &code, nullptr, &module)) return VK_NULL_HANDLE;
    const uint32_t values[2] = {f.kind, astc}; // KIND and ASTC
    const VkSpecializationMapEntry entries[2] = {{0, 0, 4}, {1, 4, 4}};
    VkSpecializationInfo constants{2, entries, sizeof values, values};
    VkComputePipelineCreateInfo info{VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO, nullptr, 0,
        {VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO, nullptr, 0, VK_SHADER_STAGE_COMPUTE_BIT, module, "main",
         &constants}, d.layout, VK_NULL_HANDLE, 0};
    if (d.CreateComputePipelines(d.handle, VK_NULL_HANDLE, 1, &info, nullptr, &pipeline)) pipeline = VK_NULL_HANDLE;
    d.DestroyShaderModule(d.handle, module, nullptr);
    return pipeline;
}

static void destroy(Device &d, Scratch *s) {
    d.DestroyDescriptorPool(d.handle, s->pool, nullptr);
    d.DestroyBuffer(d.handle, s->buffer, nullptr);
    d.FreeMemory(d.handle, s->memory, nullptr);
    delete s;
}

static Scratch *scratchFor(Device &d) {
    if (!d.spare.empty()) {
        Scratch *s = d.spare.back();
        d.spare.pop_back();
        return s;
    }
    auto *s = new Scratch{};
    VkBufferCreateInfo buffer{VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO, nullptr, 0, SIZE, VK_BUFFER_USAGE_TRANSFER_SRC_BIT
        | VK_BUFFER_USAGE_TRANSFER_DST_BIT | VK_BUFFER_USAGE_UNIFORM_BUFFER_BIT | VK_BUFFER_USAGE_STORAGE_BUFFER_BIT,
        VK_SHARING_MODE_EXCLUSIVE, 0, nullptr};
    bool made = d.CreateBuffer(d.handle, &buffer, nullptr, &s->buffer) == VK_SUCCESS;
    if (made) {
        VkMemoryRequirements needs;
        d.GetBufferMemoryRequirements(d.handle, s->buffer, &needs);
        uint32_t type = 0;
        while (type < d.memory.memoryTypeCount && !(needs.memoryTypeBits >> type & 1
                && d.memory.memoryTypes[type].propertyFlags & VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT)) type++;
        VkMemoryAllocateInfo memory{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO, nullptr, needs.size, type};
        VkDescriptorPoolSize sizes[2] = {{VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER_DYNAMIC, 1},
                                         {VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, 1}};
        VkDescriptorPoolCreateInfo pool{VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO, nullptr, 0, 1, 2, sizes};
        made = d.AllocateMemory(d.handle, &memory, nullptr, &s->memory) == VK_SUCCESS
                && d.BindBufferMemory(d.handle, s->buffer, s->memory, 0) == VK_SUCCESS
                && d.CreateDescriptorPool(d.handle, &pool, nullptr, &s->pool) == VK_SUCCESS;
    }
    VkDescriptorSetAllocateInfo set{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO, nullptr, s->pool, 1, &d.setLayout};
    if (!made || d.AllocateDescriptorSets(d.handle, &set, &s->set)) {
        destroy(d, s);
        return nullptr;
    }
    VkDescriptorBufferInfo strip{s->buffer, 0, 16}, words{s->buffer, 0, VK_WHOLE_SIZE};
    VkWriteDescriptorSet writes[2] = {
        {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, s->set, 0, 0, 1, VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER_DYNAMIC,
         nullptr, &strip, nullptr},
        {VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET, nullptr, s->set, 1, 0, 1, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER,
         nullptr, &words, nullptr}};
    d.UpdateDescriptorSets(d.handle, 2, writes, 0, nullptr);
    return s;
}

void giveBack(Device &d, Commands &c) {
    c.pipeline = VK_NULL_HANDLE;
    c.sets.clear();
    if (!c.scratch) return;
    c.scratch->used = 0;
    if (d.spare.size() < SPARE) d.spare.push_back(c.scratch);
    else destroy(d, c.scratch);
    c.scratch = nullptr;
}

bool prepare(Device &d, Commands &c, const Format &f, bool astc, VkPipeline *pipeline) {
    std::lock_guard<std::mutex> hold(d.lock);
    *pipeline = pipelineFor(d, f, astc);
    if (*pipeline && !c.scratch) c.scratch = scratchFor(d);
    return *pipeline && c.scratch;
}

void closeDecoder(Device &d) {
    std::lock_guard<std::mutex> hold(d.lock);
    for (auto &c : d.commands) {
        giveBack(d, *c.second);
        delete c.second;
    }
    d.commands.clear();
    for (Scratch *s : d.spare) destroy(d, s);
    d.spare.clear();
    for (VkPipeline p : d.pipelines) if (p) d.DestroyPipeline(d.handle, p, nullptr);
    if (d.layout) d.DestroyPipelineLayout(d.handle, d.layout, nullptr);
    if (d.setLayout) d.DestroyDescriptorSetLayout(d.handle, d.setLayout, nullptr);
}

} // namespace bcn
