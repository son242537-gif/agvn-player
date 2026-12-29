/* AGVN Player (agvn.io) - MIT License (see LICENSE).
 * Does the graphics driver copy each plane of a movie's NV12 frame right? A buffer holding the number of every pixel is
 * copied into an image and back; each line says how much came back right and how long a row of the buffer was taken to
 * be. Turnip 26.2.0 on Adreno 830 (POCO F8 Pro, 29/12/2026) took 320 bytes for the brightness of a frame 2560 wide.
 * run-test.sh runs it on a PC with libagvnmovie.so; on a phone the .exe is added to the app as a game, and plane-copy.txt
 * beside it has the lines.
 */
#include <windows.h>
#include <cstdio>
#include <cstring>
#include <string>
#include <vector>
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan_core.h>

static PFN_vkGetInstanceProcAddr find;
static VkInstance instance;
static VkDevice device;
static VkQueue queue;
static VkCommandPool pool;
static VkPhysicalDeviceMemoryProperties memories;
static FILE* out;
#define VK(name) ((PFN_##name)find(instance, #name))
#define OK(call) do { VkResult r = (call); if (r) { fprintf(out, "%s: %d\n", #call, r); fclose(out); exit(2); } } while (0)

static VkDeviceMemory allocate(const VkMemoryRequirements& needs, VkMemoryPropertyFlags flags) {
    VkMemoryAllocateInfo info = {VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO, nullptr, needs.size, 0};
    while (!(needs.memoryTypeBits >> info.memoryTypeIndex & 1)
            || (memories.memoryTypes[info.memoryTypeIndex].propertyFlags & flags) != flags) info.memoryTypeIndex++;
    VkDeviceMemory memory;
    OK(VK(vkAllocateMemory)(device, &info, nullptr, &memory));
    return memory;
}

struct Buffer {
    VkBuffer handle;
    VkDeviceMemory memory;
    unsigned char* bytes;

    explicit Buffer(VkDeviceSize size) {
        VkBufferCreateInfo info = {VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO};
        info.size = size;
        info.usage = VK_BUFFER_USAGE_TRANSFER_SRC_BIT | VK_BUFFER_USAGE_TRANSFER_DST_BIT;
        OK(VK(vkCreateBuffer)(device, &info, nullptr, &handle));
        VkMemoryRequirements needs;
        VK(vkGetBufferMemoryRequirements)(device, handle, &needs);
        memory = allocate(needs, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT | VK_MEMORY_PROPERTY_HOST_CACHED_BIT);
        OK(VK(vkBindBufferMemory)(device, handle, memory, 0));
        OK(VK(vkMapMemory)(device, memory, 0, VK_WHOLE_SIZE, 0, (void**)&bytes));
    }

    ~Buffer() {
        VK(vkDestroyBuffer)(device, handle, nullptr);
        VK(vkFreeMemory)(device, memory, nullptr);
    }
};

static void barrier(VkCommandBuffer cmd, VkImage image, VkImageLayout from, VkImageLayout to) {
    VkImageMemoryBarrier b = {VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER, nullptr, VK_ACCESS_TRANSFER_WRITE_BIT,
            VK_ACCESS_TRANSFER_READ_BIT | VK_ACCESS_TRANSFER_WRITE_BIT, from, to, VK_QUEUE_FAMILY_IGNORED,
            VK_QUEUE_FAMILY_IGNORED, image, {VK_IMAGE_ASPECT_COLOR_BIT, 0, 1, 0, 1}};
    VK(vkCmdPipelineBarrier)(cmd, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, VK_PIPELINE_STAGE_ALL_COMMANDS_BIT, 0, 0, nullptr, 0,
            nullptr, 1, &b);
}

/** One plane of a {@code width} x {@code height} image; the buffer's rows are {@code rowLength} pixels, 0 for as wide. */
static bool plane(const char* name, VkFormat format, VkImageAspectFlagBits aspect, uint32_t width, uint32_t height, uint32_t rowLength) {
    bool colour = aspect == VK_IMAGE_ASPECT_PLANE_1_BIT;
    uint32_t w = colour ? width / 2 : width, h = colour ? height / 2 : height, size = colour ? 2 : 1;
    uint32_t row = (rowLength ? rowLength : w) * size;
    Buffer from((VkDeviceSize)row * h), back((VkDeviceSize)w * size * h);
    VkImageCreateInfo info = {VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO, nullptr, 0, VK_IMAGE_TYPE_2D, format, {width, height, 1},
            1, 1, VK_SAMPLE_COUNT_1_BIT, VK_IMAGE_TILING_OPTIMAL, VK_IMAGE_USAGE_TRANSFER_SRC_BIT | VK_IMAGE_USAGE_TRANSFER_DST_BIT};
    VkImage image;
    OK(VK(vkCreateImage)(device, &info, nullptr, &image));
    VkMemoryRequirements needs;
    VK(vkGetImageMemoryRequirements)(device, image, &needs);
    VkDeviceMemory memory = allocate(needs, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
    OK(VK(vkBindImageMemory)(device, image, memory, 0));
    VkCommandBufferAllocateInfo one = {VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO, nullptr, pool, VK_COMMAND_BUFFER_LEVEL_PRIMARY, 1};
    VkCommandBuffer cmd;
    OK(VK(vkAllocateCommandBuffers)(device, &one, &cmd));

    std::vector<uint32_t> got((size_t)w * h);
    for (int part = 0; part < 3; part++) { // the lowest three bytes of each address, one copy for each
        for (VkDeviceSize i = 0; i < (VkDeviceSize)row * h; i++) from.bytes[i] = (unsigned char)(i >> (8 * part));
        VkCommandBufferBeginInfo begin = {VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};
        OK(VK(vkBeginCommandBuffer)(cmd, &begin));
        barrier(cmd, image, VK_IMAGE_LAYOUT_UNDEFINED, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL);
        VkBufferImageCopy copy = {0, rowLength, 0, {(VkImageAspectFlags)aspect, 0, 0, 1}, {0, 0, 0}, {w, h, 1}};
        VK(vkCmdCopyBufferToImage)(cmd, from.handle, image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, 1, &copy);
        barrier(cmd, image, VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL);
        copy.bufferRowLength = 0;
        VK(vkCmdCopyImageToBuffer)(cmd, image, VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, back.handle, 1, &copy);
        OK(VK(vkEndCommandBuffer)(cmd));
        VkSubmitInfo submit = {VK_STRUCTURE_TYPE_SUBMIT_INFO};
        submit.commandBufferCount = 1;
        submit.pCommandBuffers = &cmd;
        OK(VK(vkQueueSubmit)(queue, 1, &submit, VK_NULL_HANDLE));
        OK(VK(vkQueueWaitIdle)(queue));
        for (size_t i = 0; i < got.size(); i++) got[i] |= (uint32_t)back.bytes[i * size] << (8 * part);
    }
    size_t right = 0;
    for (size_t i = 0; i < got.size(); i++) right += got[i] == (i / w * row + i % w * size);
    fprintf(out, "%-4s %-24s %ux%u: %.3f%% right, a row of %u bytes was taken as %d\n", right == got.size() ? "ok" : "BAD",
            name, w, h, 100.0 * right / got.size(), row, (int)(got[w] - got[0]));
    fflush(out);
    VK(vkFreeCommandBuffers)(device, pool, 1, &cmd);
    VK(vkDestroyImage)(device, image, nullptr);
    VK(vkFreeMemory)(device, memory, nullptr);
    return right == got.size();
}

int main() {
    char path[MAX_PATH];
    GetModuleFileNameA(nullptr, path, MAX_PATH);
    out = fopen((std::string(path, strrchr(path, '\\') + 1) + "plane-copy.txt").c_str(), "w");
    find = (PFN_vkGetInstanceProcAddr)GetProcAddress(LoadLibraryA("vulkan-1.dll"), "vkGetInstanceProcAddr");
    VkApplicationInfo app = {VK_STRUCTURE_TYPE_APPLICATION_INFO, nullptr, "plane-copy", 1, nullptr, 0, VK_API_VERSION_1_3};
    VkInstanceCreateInfo made = {VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO, nullptr, 0, &app, 0, nullptr, 0, nullptr};
    OK(VK(vkCreateInstance)(&made, nullptr, &instance));
    uint32_t count = 1;
    VkPhysicalDevice gpu;
    VK(vkEnumeratePhysicalDevices)(instance, &count, &gpu);
    VkPhysicalDeviceProperties about;
    VK(vkGetPhysicalDeviceProperties)(gpu, &about);
    fprintf(out, "%s\n", about.deviceName);
    VK(vkGetPhysicalDeviceMemoryProperties)(gpu, &memories);
    float priority = 1;
    VkDeviceQueueCreateInfo queues = {VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO, nullptr, 0, 0, 1, &priority};
    VkDeviceCreateInfo wanted = {VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO, nullptr, 0, 1, &queues, 0, nullptr, 0, nullptr, nullptr};
    OK(VK(vkCreateDevice)(gpu, &wanted, nullptr, &device));
    VK(vkGetDeviceQueue)(device, 0, 0, &queue);
    VkCommandPoolCreateInfo resets = {VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO, nullptr, VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT, 0};
    OK(VK(vkCreateCommandPool)(device, &resets, nullptr, &pool));

    const VkFormat nv12 = VK_FORMAT_G8_B8R8_2PLANE_420_UNORM;
    int bad = 0;
    bad += !plane("brightness", nv12, VK_IMAGE_ASPECT_PLANE_0_BIT, 2560, 1440, 0);
    bad += !plane("brightness", nv12, VK_IMAGE_ASPECT_PLANE_0_BIT, 1920, 1080, 0);
    bad += !plane("brightness, 1000 wide", nv12, VK_IMAGE_ASPECT_PLANE_0_BIT, 1000, 562, 0);
    bad += !plane("brightness, longer rows", nv12, VK_IMAGE_ASPECT_PLANE_0_BIT, 1280, 720, 1536);
    bad += !plane("colour", nv12, VK_IMAGE_ASPECT_PLANE_1_BIT, 1920, 1080, 0);
    bad += !plane("a picture of one plane", VK_FORMAT_R8_UNORM, VK_IMAGE_ASPECT_COLOR_BIT, 1920, 1080, 0);
    fprintf(out, "%d bad\n", bad);
    fclose(out);
    return bad ? 1 : 0;
}
