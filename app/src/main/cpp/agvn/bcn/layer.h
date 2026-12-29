/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * libagvnbcn.so, a Vulkan layer in the games' Vulkan loader (AgvnBcnLayer.java): BCn textures on a GPU that cannot read
 * them, which no Mali but the newest can.
 *
 * DirectX games keep their textures as BCn (DXT1, DXT5, BC7...). The two unpackers the app had (libbcn_layer.so and the
 * wrapper's own) catch only vkCmdCopyBufferToImage, the copy of DXVK 1.x. DXVK 2.x copies with vkCmdCopyBufferToImage2
 * and asks for the formats in another way too, so with either of them a Mali is held at DXVK 1.10.3. This one answers
 * and catches both, for every format DirectX 11 has, and with AGVN_BCN_ASTC=1 it packs colour textures again as ASTC,
 * which a Mali reads by itself, in a quarter of the memory of unpacked ones.
 *
 * What it does:
 *   - queries.cpp says yes to the formats the driver has not, and gives the answers of the format kept in their place
 *     (formats.cpp);
 *   - images.cpp makes such an image, and its views, in the format kept;
 *   - copies.cpp catches the copies into it; strips.cpp takes the blocks to a buffer of the layer's, has a shader
 *     unpack them (decoder.cpp, bc*.comp) and copies the result into the image, all in the game's command buffer;
 *   - commands.cpp remembers what the game had bound for compute, and binds it again afterwards.
 * The game's own buffers are only copied from, so its barriers fit as they are. A copy out of such an image into a
 * buffer has no blocks to give and is left out.
 *
 * The idea, the compute decoders and the packing to ASTC are after github.com/leegao/bcn_layer (MIT, 68b7292f), whose
 * build needs a compiler this project has not; the code is new.
 */
#pragma once
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
#include <vulkan/vk_layer.h>

#include <cstring>
#include <mutex>
#include <unordered_map>
#include <vector>

namespace bcn {

enum Shader : uint8_t { BC123, BC45, BC6, BC7 };

/** A BCn format: how to read it, and the formats that can stand in for it. */
struct Format {
    Shader shader; // bc*.comp
    uint8_t kind;  // its KIND
    uint8_t blockBytes, texelBytes;
    VkFormat texels; // unpacked
    VkFormat packed; // as ASTC, or VK_FORMAT_UNDEFINED
};

/** The BCn formats the layer stands in for on a GPU, a bit each from VK_FORMAT_BC1_RGB_UNORM_BLOCK on. */
struct Kept {
    uint32_t formats;
    bool astc; // colour is packed as ASTC
};

/** An image whose BCn format the driver has not. */
struct Image {
    const Format *bcn;
    VkFormat kept;
    VkExtent3D extent;
    uint32_t layers;
};

/** A buffer of the layer's for one command buffer: blocks, their strips' sizes and the results. */
struct Scratch {
    VkBuffer buffer;
    VkDeviceMemory memory;
    VkDescriptorPool pool;
    VkDescriptorSet set;
    VkDeviceSize used;
};

struct BoundSets {
    VkPipelineLayout layout;
    uint32_t first;
    std::vector<VkDescriptorSet> sets;
    std::vector<uint32_t> offsets;
};

/** What the game did in one of its command buffers that a copy must leave as it was. */
struct Commands {
    VkCommandPool pool;
    Scratch *scratch;
    VkPipeline pipeline; // for compute, as the sets
    std::vector<BoundSets> sets;
};

#define BCN_INSTANCE_CALLS(X) X(DestroyInstance) X(GetPhysicalDeviceFeatures) X(GetPhysicalDeviceFeatures2) \
    X(GetPhysicalDeviceFormatProperties) X(GetPhysicalDeviceFormatProperties2) \
    X(GetPhysicalDeviceImageFormatProperties) X(GetPhysicalDeviceImageFormatProperties2) \
    X(GetPhysicalDeviceSparseImageFormatProperties) X(GetPhysicalDeviceSparseImageFormatProperties2) \
    X(GetPhysicalDeviceQueueFamilyProperties) X(GetPhysicalDeviceQueueFamilyProperties2) \
    X(GetPhysicalDeviceMemoryProperties)

#define BCN_DEVICE_CALLS(X) X(DestroyDevice) X(CreateImage) X(DestroyImage) X(CreateImageView) \
    X(GetDeviceImageMemoryRequirements) X(AllocateCommandBuffers) X(FreeCommandBuffers) X(BeginCommandBuffer) \
    X(ResetCommandBuffer) X(ResetCommandPool) X(DestroyCommandPool) X(CmdBindPipeline) X(CmdBindDescriptorSets) \
    X(CmdCopyBufferToImage) X(CmdCopyBufferToImage2) X(CmdCopyImage) X(CmdCopyImage2) X(CmdCopyImageToBuffer) \
    X(CmdCopyImageToBuffer2) X(CmdCopyBuffer) X(CmdUpdateBuffer) X(CmdPipelineBarrier) X(CmdDispatch) \
    X(CreateBuffer) X(DestroyBuffer) X(GetBufferMemoryRequirements) X(AllocateMemory) X(FreeMemory) \
    X(BindBufferMemory) X(CreateDescriptorSetLayout) X(DestroyDescriptorSetLayout) X(CreatePipelineLayout) \
    X(DestroyPipelineLayout) X(CreateDescriptorPool) X(DestroyDescriptorPool) X(AllocateDescriptorSets) \
    X(UpdateDescriptorSets) X(CreateShaderModule) X(DestroyShaderModule) X(CreateComputePipelines) X(DestroyPipeline)

#define BCN_POINTER(name) PFN_vk##name name;

struct Instance {
    VkInstance handle;
    PFN_vkGetInstanceProcAddr find;
    BCN_INSTANCE_CALLS(BCN_POINTER)
    std::mutex lock;
    std::unordered_map<VkPhysicalDevice, Kept> kept;
};

struct Device {
    void *key;
    VkDevice handle;
    PFN_vkGetDeviceProcAddr find;
    BCN_DEVICE_CALLS(BCN_POINTER)
    Kept kept;
    VkPhysicalDeviceMemoryProperties memory;

    std::mutex lock; // all below
    std::unordered_map<VkImage, Image> images;
    std::unordered_map<VkCommandBuffer, Commands *> commands;
    std::vector<Scratch *> spare;
    VkDescriptorSetLayout setLayout;
    VkPipelineLayout layout;
    VkPipeline pipelines[32];
};

Instance *instanceOf(void *handle);
Device *deviceOf(void *handle);
/** A line in the game's log, each text once. */
void note(const char *text);

// formats.cpp
const Format *formatOf(VkFormat format);
Kept keptOn(Instance &next, VkPhysicalDevice gpu);
VkFormat keptFor(const Kept &k, VkFormat format, VkImageType type);
VkFormat viewFormat(VkFormat format, VkFormat kept);
/** The game's list of the formats it will view an image in, in the formats kept, for the length of one call. */
class ViewFormats {
    VkImageFormatListCreateInfo *list = nullptr;
    const VkFormat *theirs = nullptr;
    std::vector<VkFormat> ours;
public:
    ViewFormats(const void *chain, VkFormat kept);
    ~ViewFormats();
};

#define BCN_HOOK_NAMED(text, call) if (!strcmp(name, text)) return reinterpret_cast<PFN_vkVoidFunction>(call);
#define BCN_HOOK(call) BCN_HOOK_NAMED("vk" #call, call)
#define BCN_HOOK_KHR(call) BCN_HOOK(call) BCN_HOOK_NAMED("vk" #call "KHR", call)

// queries.cpp, images.cpp, commands.cpp and copies.cpp: the function that stands before the driver's, or nullptr
PFN_vkVoidFunction findQuery(const char *name);
PFN_vkVoidFunction findImageHook(const char *name);
PFN_vkVoidFunction findCommandHook(const char *name);
PFN_vkVoidFunction findCopyHook(const char *name);

bool findImage(Device &d, VkImage image, Image *out);
VkExtent3D within(const Image &image, uint32_t mip, VkOffset3D at, VkExtent3D extent);
Commands *commandsOf(Device &d, VkCommandBuffer cmd);
void bindAgain(Device &d, VkCommandBuffer cmd, const Commands &c);

/** Where blocks come from: a buffer, or an image with texels as big as a block. */
struct Source {
    VkBuffer buffer;
    VkDeviceSize offset;
    uint32_t rowBlocks, sliceRows; // the blocks from one row to the next, and the rows from one slice to the next
    VkImage image;
    VkImageLayout layout;
    VkImageSubresourceLayers layers;
    VkOffset3D at;
};
/** Where they go: part of an image kept in another format, in texels. */
struct Target {
    VkImage image;
    VkImageLayout layout;
    VkImageSubresourceLayers layers;
    VkOffset3D at;
    VkExtent3D extent;
};

// strips.cpp
void decode(Device &d, VkCommandBuffer cmd, const Image &image, const Source &s, const Target &t);

// decoder.cpp
/** The size of a command buffer's own buffer: a large image goes through it in strips. */
constexpr VkDeviceSize SIZE = 4u << 20;
/** What offsets in it are aligned to; no driver asks for more. */
constexpr VkDeviceSize STEP = 256;
inline VkDeviceSize align(VkDeviceSize n) { return (n + STEP - 1) & ~(STEP - 1); }
/** The shader for `f` and the command buffer's own buffer. */
bool prepare(Device &d, Commands &c, const Format &f, bool astc, VkPipeline *pipeline);
/** Takes both from a command buffer the GPU is done with; with the lock held. */
void giveBack(Device &d, Commands &c);
void closeDecoder(Device &d);

} // namespace bcn
