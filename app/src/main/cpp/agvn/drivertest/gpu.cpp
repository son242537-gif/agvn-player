/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#include "draw-test.h"
#include <cstring>
#include <vector>

namespace agvn {

void check(VkResult result, const char *what) {
    if (result != VK_SUCCESS)
        throw Failure{std::string(what) + " " + std::to_string(result),
                      result == VK_ERROR_DEVICE_LOST || result == VK_TIMEOUT};
}

const char *orderExtension(PFN_vkGetInstanceProcAddr gipa, VkInstance instance, VkPhysicalDevice phone) {
    auto list = (PFN_vkEnumerateDeviceExtensionProperties) gipa(instance, "vkEnumerateDeviceExtensionProperties");
    uint32_t count = 0;
    list(phone, nullptr, &count, nullptr);
    std::vector<VkExtensionProperties> all(count);
    list(phone, nullptr, &count, all.data());
    for (const char *name : {VK_KHR_GLOBAL_PRIORITY_EXTENSION_NAME, VK_EXT_GLOBAL_PRIORITY_EXTENSION_NAME})
        for (const auto &e : all)
            if (!strcmp(e.extensionName, name)) return name;
    return nullptr;
}

Gpu::Gpu(PFN_vkGetInstanceProcAddr gipa, VkInstance instance, VkPhysicalDevice phone, bool urgent, bool ordered) {
    auto families = (PFN_vkGetPhysicalDeviceQueueFamilyProperties) gipa(instance, "vkGetPhysicalDeviceQueueFamilyProperties");
    auto create = (PFN_vkCreateDevice) gipa(instance, "vkCreateDevice");
    auto address = (PFN_vkGetDeviceProcAddr) gipa(instance, "vkGetDeviceProcAddr");
    ((PFN_vkGetPhysicalDeviceMemoryProperties) gipa(instance, "vkGetPhysicalDeviceMemoryProperties"))(phone, &memory);

    uint32_t count = 0, family = 0;
    families(phone, &count, nullptr);
    std::vector<VkQueueFamilyProperties> all(count);
    families(phone, &count, all.data());
    while (family < count && !(all[family].queueFlags & VK_QUEUE_GRAPHICS_BIT)) family++;
    if (family == count) throw Failure{"no graphics queue", false};

    // the picture gives way: "low" and "medium" are for any app, "high" is not
    VkDeviceQueueGlobalPriorityCreateInfoKHR order{VK_STRUCTURE_TYPE_DEVICE_QUEUE_GLOBAL_PRIORITY_CREATE_INFO_KHR, nullptr,
            urgent ? VK_QUEUE_GLOBAL_PRIORITY_MEDIUM_KHR : VK_QUEUE_GLOBAL_PRIORITY_LOW_KHR};
    const float share = 1;
    VkDeviceQueueCreateInfo one{};
    one.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    one.pNext = ordered ? &order : nullptr;
    one.queueFamilyIndex = family;
    one.queueCount = 1;
    one.pQueuePriorities = &share;
    const char *extension = ordered ? orderExtension(gipa, instance, phone) : nullptr;
    VkDeviceCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    info.queueCreateInfoCount = 1;
    info.pQueueCreateInfos = &one;
    info.enabledExtensionCount = extension ? 1 : 0;
    info.ppEnabledExtensionNames = &extension;
    VkResult made = create(phone, &info, nullptr, &device);
    if (made && ordered) { // knows the order, but not for this app
        one.pNext = nullptr;
        made = create(phone, &info, nullptr, &device);
    }
    check(made, "device");
#define X(name) \
    name = (PFN_vk##name) address(device, "vk" #name); \
    if (!name) throw Failure{"no vk" #name, false};
    AGVN_CALLS(X)
#undef X
    GetDeviceQueue(device, family, 0, &queue);

    VkCommandPoolCreateInfo pool{VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO, nullptr,
            VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT, family};
    VkCommandPool commandPool;
    check(CreateCommandPool(device, &pool, nullptr, &commandPool), "command pool");
    VkCommandBufferAllocateInfo buffers{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO, nullptr, commandPool,
            VK_COMMAND_BUFFER_LEVEL_PRIMARY, 1};
    check(AllocateCommandBuffers(device, &buffers, &commands), "command buffer");
    VkFenceCreateInfo fenceInfo{VK_STRUCTURE_TYPE_FENCE_CREATE_INFO, nullptr, 0};
    check(CreateFence(device, &fenceInfo, nullptr, &fence), "fence");
}

VkDeviceMemory Gpu::allocate(const VkMemoryRequirements &needs, VkMemoryPropertyFlags wanted) {
    for (uint32_t i = 0; i < memory.memoryTypeCount; i++) {
        if (!(needs.memoryTypeBits >> i & 1) || (memory.memoryTypes[i].propertyFlags & wanted) != wanted) continue;
        VkMemoryAllocateInfo info{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO, nullptr, needs.size, i};
        VkDeviceMemory out;
        check(AllocateMemory(device, &info, nullptr, &out), "memory");
        return out;
    }
    return VK_NULL_HANDLE;
}

VkBuffer Gpu::buffer(VkDeviceSize size, VkBufferUsageFlags usage, VkMemoryPropertyFlags wanted, VkDeviceMemory *out) {
    VkBufferCreateInfo info{};
    info.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    info.size = size;
    info.usage = usage;
    VkBuffer made;
    check(CreateBuffer(device, &info, nullptr, &made), "buffer");
    VkMemoryRequirements needs;
    GetBufferMemoryRequirements(device, made, &needs);
    *out = allocate(needs, wanted | VK_MEMORY_PROPERTY_HOST_CACHED_BIT); // read in one go below, slow without a cache
    if (!*out) *out = allocate(needs, wanted);
    if (!*out) throw Failure{"no memory for a buffer", false};
    check(BindBufferMemory(device, made, *out, 0), "bind buffer");
    return made;
}

void Gpu::begin() {
    VkCommandBufferBeginInfo info{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO, nullptr, 0, nullptr};
    check(BeginCommandBuffer(commands, &info), "begin");
}

void Gpu::submit() {
    check(EndCommandBuffer(commands), "end");
    VkSubmitInfo info{};
    info.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    info.commandBufferCount = 1;
    info.pCommandBuffers = &commands;
    check(QueueSubmit(queue, 1, &info, fence), "submit");
}

void Gpu::wait() {
    check(WaitForFences(device, 1, &fence, VK_TRUE, 8000000000ull), "wait");
    check(ResetFences(device, 1, &fence), "reset");
}

} // namespace agvn
