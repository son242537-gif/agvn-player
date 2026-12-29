// AGVN Player (agvn.io) - MIT License (see LICENSE).
// compare.cpp's Vulkan device, with the layer or without, and a shader that reads an image's texels into a buffer.
// Nothing is freed: the program ends soon.
#pragma once
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
#ifdef _WIN32
#define NOMINMAX
#include <windows.h>
#define FROM_LOADER(name) (void *) GetProcAddress(LoadLibraryA("vulkan-1.dll"), name)
#else
#include <dlfcn.h>
#define FROM_LOADER(name) dlsym(dlopen("libvulkan.so.1", RTLD_NOW), name)
#endif
#include <cstdio>
#include <cstdlib>
#include "read_comp.h"

#define CALLS(X) X(EnumeratePhysicalDevices) X(GetPhysicalDeviceProperties) X(GetPhysicalDeviceFeatures) \
    X(GetPhysicalDeviceMemoryProperties) X(GetPhysicalDeviceQueueFamilyProperties) X(CreateDevice) X(GetDeviceQueue) \
    X(CreateImage) X(GetImageMemoryRequirements) X(AllocateMemory) X(BindImageMemory) X(CreateImageView) \
    X(CreateSampler) X(CreateBuffer) X(GetBufferMemoryRequirements) X(BindBufferMemory) X(MapMemory) \
    X(CreateDescriptorSetLayout) X(CreatePipelineLayout) X(CreateShaderModule) X(CreateComputePipelines) \
    X(CreateDescriptorPool) X(ResetDescriptorPool) X(AllocateDescriptorSets) X(UpdateDescriptorSets) \
    X(CreateCommandPool) X(AllocateCommandBuffers) X(ResetCommandPool) X(BeginCommandBuffer) X(EndCommandBuffer) \
    X(CmdPipelineBarrier) X(CmdBindPipeline) X(CmdBindDescriptorSets) X(CmdPushConstants) X(CmdDispatch) \
    X(CmdCopyBufferToImage) X(CmdCopyBufferToImage2) X(CmdCopyImage) X(QueueSubmit) X(QueueWaitIdle)
#define CHECK(call) do { VkResult r = call; if (r) { printf("FAIL: %s gave %d\n", #call, r); exit(1); } } while (0)

struct Gpu {
#define DECLARE(name) PFN_vk##name name = nullptr;
    CALLS(DECLARE)
    VkPhysicalDevice gpu{};
    VkPhysicalDeviceProperties about{};
    VkDevice device{};
    VkQueue queue{};
    VkCommandPool commands{};
    VkCommandBuffer cb{};
    VkDescriptorSetLayout set{};
    VkDescriptorPool sets{};
    VkPipelineLayout layout{};
    VkPipeline reader{};
    VkSampler sampler{};

    /** The PC's GPU of this number; {@code layer}: the name of a layer to go through, or null. */
    Gpu(uint32_t number, const char *layer) {
        open(number, layer);
        prepareReader();
    }

    VkDeviceMemory memory(const VkMemoryRequirements &need, VkMemoryPropertyFlags kind) {
        VkPhysicalDeviceMemoryProperties has;
        GetPhysicalDeviceMemoryProperties(gpu, &has);
        uint32_t type = 0;
        while (!(need.memoryTypeBits >> type & 1) || (has.memoryTypes[type].propertyFlags & kind) != kind) type++;
        VkMemoryAllocateInfo info{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO, nullptr, need.size, type};
        VkDeviceMemory memory;
        CHECK(AllocateMemory(device, &info, nullptr, &memory));
        return memory;
    }

    VkBuffer buffer(VkDeviceSize bytes, VkBufferUsageFlags use, void **mapped) {
        VkBufferCreateInfo info{VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO, nullptr, 0, bytes, use, VK_SHARING_MODE_EXCLUSIVE,
                                0, nullptr};
        VkBuffer buffer;
        CHECK(CreateBuffer(device, &info, nullptr, &buffer));
        VkMemoryRequirements need;
        GetBufferMemoryRequirements(device, buffer, &need);
        VkDeviceMemory at = memory(need, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);
        CHECK(BindBufferMemory(device, buffer, at, 0));
        CHECK(MapMemory(device, at, 0, VK_WHOLE_SIZE, 0, mapped));
        return buffer;
    }

    VkImage image(VkFormat format, VkExtent3D size, uint32_t mips, uint32_t layers) {
        VkImageCreateInfo info{VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO, nullptr, 0, VK_IMAGE_TYPE_2D, format, size, mips,
            layers, VK_SAMPLE_COUNT_1_BIT, VK_IMAGE_TILING_OPTIMAL,
            VK_IMAGE_USAGE_SAMPLED_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT | VK_IMAGE_USAGE_TRANSFER_SRC_BIT,
            VK_SHARING_MODE_EXCLUSIVE, 0, nullptr, VK_IMAGE_LAYOUT_UNDEFINED};
        VkImage image;
        CHECK(CreateImage(device, &info, nullptr, &image));
        VkMemoryRequirements need;
        GetImageMemoryRequirements(device, image, &need);
        CHECK(BindImageMemory(device, image, memory(need, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT), 0));
        return image;
    }

private:
    void open(uint32_t number, const char *layer);
    void prepareReader();
};

inline void Gpu::open(uint32_t number, const char *layer) {
    auto from = (PFN_vkGetInstanceProcAddr) FROM_LOADER("vkGetInstanceProcAddr");
    VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO, nullptr, "compare", 1, "", 1, VK_API_VERSION_1_3};
    VkInstanceCreateInfo info{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO, nullptr, 0, &app, layer ? 1u : 0u, &layer, 0,
                              nullptr};
    VkInstance instance;
    CHECK(((PFN_vkCreateInstance) from(nullptr, "vkCreateInstance"))(&info, nullptr, &instance));
#define FIND(name) name = (PFN_vk##name) from(instance, "vk" #name);
    CALLS(FIND)
    uint32_t count = 16;
    VkPhysicalDevice gpus[16];
    EnumeratePhysicalDevices(instance, &count, gpus);
    if (number >= count) { printf("FAIL: this PC has %u GPUs\n", count); exit(1); }
    gpu = gpus[number];
    GetPhysicalDeviceProperties(gpu, &about);
    VkPhysicalDeviceFeatures has;
    GetPhysicalDeviceFeatures(gpu, &has);
    printf("%s: %s\n", layer ? layer : "the driver alone", about.deviceName);
    if (!has.textureCompressionBC) {
        printf("FAIL: it reads no BCn texture, so there is nothing to compare with\n");
        exit(1);
    }
    count = 16;
    VkQueueFamilyProperties families[16];
    GetPhysicalDeviceQueueFamilyProperties(gpu, &count, families);
    uint32_t family = 0;
    while (!(families[family].queueFlags & VK_QUEUE_COMPUTE_BIT)) family++;
    float first = 1;
    VkDeviceQueueCreateInfo queues{VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO, nullptr, 0, family, 1, &first};
    VkPhysicalDeviceFeatures wants{};
    wants.textureCompressionBC = VK_TRUE;
    VkDeviceCreateInfo d{VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO, nullptr, 0, 1, &queues, 0, nullptr, 0, nullptr, &wants};
    CHECK(CreateDevice(gpu, &d, nullptr, &device));
    GetDeviceQueue(device, family, 0, &queue);
    VkCommandPoolCreateInfo pool{VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO, nullptr, 0, family};
    CHECK(CreateCommandPool(device, &pool, nullptr, &commands));
    VkCommandBufferAllocateInfo one{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO, nullptr, commands,
                                    VK_COMMAND_BUFFER_LEVEL_PRIMARY, 1};
    CHECK(AllocateCommandBuffers(device, &one, &cb));
}

inline void Gpu::prepareReader() {
    VkSamplerCreateInfo s{};
    s.sType = VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO;
    CHECK(CreateSampler(device, &s, nullptr, &sampler));
    VkDescriptorSetLayoutBinding bound[2] = {
        {0, VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr},
        {1, VK_DESCRIPTOR_TYPE_STORAGE_BUFFER, 1, VK_SHADER_STAGE_COMPUTE_BIT, nullptr}};
    VkDescriptorSetLayoutCreateInfo l{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO, nullptr, 0, 2, bound};
    CHECK(CreateDescriptorSetLayout(device, &l, nullptr, &set));
    VkDescriptorPoolSize sizes[2] = {{bound[0].descriptorType, 1}, {bound[1].descriptorType, 1}};
    VkDescriptorPoolCreateInfo p{VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO, nullptr, 0, 1, 2, sizes};
    CHECK(CreateDescriptorPool(device, &p, nullptr, &sets));
    VkPushConstantRange push{VK_SHADER_STAGE_COMPUTE_BIT, 0, 20};
    VkPipelineLayoutCreateInfo k{VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO, nullptr, 0, 1, &set, 1, &push};
    CHECK(CreatePipelineLayout(device, &k, nullptr, &layout));
    VkShaderModuleCreateInfo code{VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO, nullptr, 0, sizeof read_comp, read_comp};
    VkShaderModule shader;
    CHECK(CreateShaderModule(device, &code, nullptr, &shader));
    VkComputePipelineCreateInfo c{VK_STRUCTURE_TYPE_COMPUTE_PIPELINE_CREATE_INFO, nullptr, 0,
        {VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO, nullptr, 0, VK_SHADER_STAGE_COMPUTE_BIT, shader, "main",
         nullptr}, layout, VK_NULL_HANDLE, 0};
    CHECK(CreateComputePipelines(device, VK_NULL_HANDLE, 1, &c, nullptr, &reader));
}
