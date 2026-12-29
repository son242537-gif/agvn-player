/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/* The BCn formats, which of them this GPU's driver cannot read, and the format kept in the place of each (layer.h). */
#include "layer.h"

#include <cstdlib>

namespace bcn {

#define COLOUR(shader, kind, bytes, type) {shader, kind, bytes, 4, VK_FORMAT_R8G8B8A8_##type, \
    VK_FORMAT_ASTC_4x4_##type##_BLOCK}
#define VALUES(shader, kind, bytes, size, format) {shader, kind, bytes, size, VK_FORMAT_##format, VK_FORMAT_UNDEFINED}

/** From VK_FORMAT_BC1_RGB_UNORM_BLOCK on, in the order of their numbers. */
static const Format FORMATS[] = {
    COLOUR(BC123, 0, 8, UNORM), COLOUR(BC123, 0, 8, SRGB), COLOUR(BC123, 1, 8, UNORM), COLOUR(BC123, 1, 8, SRGB),
    COLOUR(BC123, 2, 16, UNORM), COLOUR(BC123, 2, 16, SRGB), COLOUR(BC123, 3, 16, UNORM), COLOUR(BC123, 3, 16, SRGB),
    VALUES(BC45, 0, 8, 1, R8_UNORM), VALUES(BC45, 1, 8, 1, R8_SNORM),
    VALUES(BC45, 2, 16, 2, R8G8_UNORM), VALUES(BC45, 3, 16, 2, R8G8_SNORM),
    VALUES(BC6, 0, 16, 8, R16G16B16A16_SFLOAT), VALUES(BC6, 1, 16, 8, R16G16B16A16_SFLOAT),
    COLOUR(BC7, 0, 16, UNORM), COLOUR(BC7, 0, 16, SRGB),
};
static_assert(sizeof FORMATS / sizeof *FORMATS == VK_FORMAT_BC7_SRGB_BLOCK - VK_FORMAT_BC1_RGB_UNORM_BLOCK + 1);

const Format *formatOf(VkFormat format) {
    if (format < VK_FORMAT_BC1_RGB_UNORM_BLOCK || format > VK_FORMAT_BC7_SRGB_BLOCK) return nullptr;
    return &FORMATS[format - VK_FORMAT_BC1_RGB_UNORM_BLOCK];
}

static bool reads(const Instance &next, VkPhysicalDevice gpu, VkFormat format) {
    VkFormatProperties p{};
    next.GetPhysicalDeviceFormatProperties(gpu, format, &p);
    return p.optimalTilingFeatures & VK_FORMAT_FEATURE_SAMPLED_IMAGE_BIT;
}

/** The formats the driver cannot read, or all of them where the player asked for that; and whether to pack as ASTC. */
Kept keptOn(Instance &next, VkPhysicalDevice gpu) {
    static const bool all = getenv("AGVN_BCN_ALL"), pack = getenv("AGVN_BCN_ASTC");
    std::lock_guard<std::mutex> hold(next.lock);
    auto known = next.kept.find(gpu);
    if (known != next.kept.end()) return known->second;
    Kept k{0, false};
    for (int f = VK_FORMAT_BC1_RGB_UNORM_BLOCK; f <= VK_FORMAT_BC7_SRGB_BLOCK; f++)
        if (all || !reads(next, gpu, VkFormat(f))) k.formats |= 1u << (f - VK_FORMAT_BC1_RGB_UNORM_BLOCK);
    VkPhysicalDeviceFeatures real{};
    next.GetPhysicalDeviceFeatures(gpu, &real);
    k.astc = pack && real.textureCompressionASTC_LDR && reads(next, gpu, VK_FORMAT_ASTC_4x4_SRGB_BLOCK);
    return next.kept[gpu] = k;
}

/** The format kept for a BCn one, or VK_FORMAT_UNDEFINED where the driver has it, and for any other format. */
VkFormat keptFor(const Kept &k, VkFormat format, VkImageType type) {
    const Format *f = formatOf(format);
    if (!f || !(k.formats >> (format - VK_FORMAT_BC1_RGB_UNORM_BLOCK) & 1)) return VK_FORMAT_UNDEFINED;
    return k.astc && type == VK_IMAGE_TYPE_2D && f->packed ? f->packed : f->texels;
}

/** What a view in `format` reads of an image kept as `kept`. */
VkFormat viewFormat(VkFormat format, VkFormat kept) {
    const Format *f = formatOf(format);
    if (!f) return kept; // blocks seen as numbers: there are none
    return kept == VK_FORMAT_ASTC_4x4_UNORM_BLOCK || kept == VK_FORMAT_ASTC_4x4_SRGB_BLOCK ? f->packed : f->texels;
}

ViewFormats::ViewFormats(const void *chain, VkFormat kept) {
    if (!kept) return;
    for (auto *s = static_cast<const VkBaseInStructure *>(chain); s; s = s->pNext) {
        if (s->sType != VK_STRUCTURE_TYPE_IMAGE_FORMAT_LIST_CREATE_INFO) continue;
        list = const_cast<VkImageFormatListCreateInfo *>(reinterpret_cast<const VkImageFormatListCreateInfo *>(s));
        theirs = list->pViewFormats;
        for (uint32_t i = 0; i < list->viewFormatCount; i++) ours.push_back(viewFormat(theirs[i], kept));
        list->pViewFormats = ours.data();
        return;
    }
}

ViewFormats::~ViewFormats() {
    if (list) list->pViewFormats = theirs;
}

} // namespace bcn
