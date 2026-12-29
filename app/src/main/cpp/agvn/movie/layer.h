/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
/*
 * libagvnmovie.so, a Vulkan layer in the games' Vulkan loader (AgvnMovieRows.java): the brightness of a movie frame,
 * copied row by row.
 *
 * Turnip (26.2.0, Adreno 830) copies a buffer into the first plane of an NV12 image with an eighth of the rows'
 * length, rounded up to 64 bytes: 320 for a frame 2560 wide, 256 for 1920, 192 for 1280. The whole picture is then
 * made of its first rows, drawn as thin stripes. The second plane (colour) and every image of one plane are right,
 * so only movies showed it. scripts/agvn/movie/plane-copy-test.cpp measures it, on a phone or a PC.
 *
 * A copy of one row has no row length to get wrong. So such a copy goes to the driver as one region for each row,
 * which any driver takes, 3.5 ms for a frame of 2560x1440 instead of 1 ms. Every other call goes on as it is.
 */
#pragma once
#define VK_NO_PROTOTYPES
#include <vulkan/vulkan.h>
#include <vulkan/vk_layer.h>

namespace movie {

/** The driver's calls that the layer takes. */
struct Calls {
    PFN_vkGetDeviceProcAddr find;
    PFN_vkDestroyDevice destroy;
    PFN_vkCreateImage createImage;
    PFN_vkDestroyImage destroyImage;
    PFN_vkCmdCopyBufferToImage copy;
    PFN_vkCmdCopyBufferToImage2 copy2;
};

/** The calls of the device {@code handle}, a device or a command buffer, is of (layer.cpp). */
Calls callsOf(void *handle);

/** The layer's call {@code name}, or nullptr (copies.cpp). */
PFN_vkVoidFunction findHook(const char *name);

} // namespace movie

#define MOVIE_HOOK(call) if (!strcmp(name, "vk" #call)) return reinterpret_cast<PFN_vkVoidFunction>(call);
