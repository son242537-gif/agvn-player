/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
#include "picture.h"
#include <algorithm>
#include <atomic>
#include <thread>
#include <vector>

namespace agvn {
using Clock = std::chrono::steady_clock;

static double ms(Clock::duration d) { return std::chrono::duration<double, std::milli>(d).count(); }

/** Small urgent jobs, one after another, until told to stop: when each began and ended. */
class Interrupter {
public:
    explicit Interrupter(Gpu &gpu) : gpu(gpu) {
        VkDeviceMemory memory;
        VkBuffer target = gpu.buffer(65536, VK_BUFFER_USAGE_TRANSFER_DST_BIT, 0, &memory);
        thread = std::thread([this, target] { run(target); });
    }

    ~Interrupter() {
        stop = true;
        thread.join();
    }

    /** Jobs that began after `from` and were done before `to`: the picture drawn meanwhile had to wait for them. */
    int between(Clock::time_point from, Clock::time_point to) {
        int count = 0;
        for (int i = 0; i < done; i++) if (jobs[i % KEPT].first > from && jobs[i % KEPT].second < to) count++;
        done = 0;
        return count;
    }

    std::atomic<bool> on{false}, idle{true};

private:
    static constexpr int KEPT = 4096;
    Gpu &gpu;
    std::vector<std::pair<Clock::time_point, Clock::time_point>> jobs{KEPT};
    std::atomic<int> done{0};
    std::atomic<bool> stop{false};
    std::thread thread;

    void run(VkBuffer target) {
        try {
            while (!stop) {
                std::this_thread::sleep_for(std::chrono::milliseconds(2));
                if (!on || done >= KEPT) { idle = true; continue; }
                idle = false;
                auto began = Clock::now();
                gpu.begin();
                gpu.CmdFillBuffer(gpu.commands, target, 0, VK_WHOLE_SIZE, (uint32_t) done);
                gpu.submit();
                gpu.wait();
                jobs[done] = {began, Clock::now()};
                done++;
            }
        } catch (const Failure &) { // the picture's own thread meets the same end, and tells it
        }
        idle = true;
    }
};

static std::string test(PFN_vkGetInstanceProcAddr gipa, bool spoil, std::string &out) {
    auto createInstance = (PFN_vkCreateInstance) gipa(nullptr, "vkCreateInstance");
    if (!createInstance) throw Failure{"no vkCreateInstance", false};
    VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO, nullptr, "AGVN", 1, "AGVN", 1, VK_API_VERSION_1_1};
    VkInstanceCreateInfo info{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO, nullptr, 0, &app, 0, nullptr, 0, nullptr};
    VkInstance instance;
    check(createInstance(&info, nullptr, &instance), "instance");
    uint32_t count = 1;
    VkPhysicalDevice phone = VK_NULL_HANDLE;
    VkResult listed = ((PFN_vkEnumeratePhysicalDevices) gipa(instance, "vkEnumeratePhysicalDevices"))(instance, &count, &phone);
    if (!count || !phone) check(listed ? listed : VK_ERROR_INITIALIZATION_FAILED, "no GPU");
    VkPhysicalDeviceProperties about;
    ((PFN_vkGetPhysicalDeviceProperties) gipa(instance, "vkGetPhysicalDeviceProperties"))(phone, &about);
    out += "gpu=" + std::string(about.deviceName) + "\n";

    const bool ordered = orderExtension(gipa, instance, phone);
    Gpu gpu(gipa, instance, phone, false, ordered), urgent(gipa, instance, phone, true, ordered);
    Picture picture(gpu);
    // how much work makes a picture last 120 ms: long enough to be interrupted, short enough for no phone to stop it
    uint32_t work = 8;
    double lasted = 0;
    for (int i = 0; i < 4 && lasted < 80; i++) {
        if (i) work = (uint32_t) std::min(4000.0, work * std::clamp(120 / std::max(lasted, 1.0), 1.5, 16.0));
        picture.draw(work, false, false);
        lasted = ms(picture.ended - picture.began);
    }
    out += "ms=" + std::to_string((int) lasted) + "\n";
    picture.draw(work, false, false);
    out += "wrong-plain=" + std::to_string(picture.wrong()) + "\n";
    picture.draw(work, true, false);
    out += "wrong-cut=" + std::to_string(picture.wrong()) + "\n";

    Interrupter other(urgent);
    const int rounds = 12;
    int interrupted = 0;
    uint32_t wrong = 0;
    for (int i = 0; i < rounds; i++) {
        other.on = true;
        picture.draw(work, i % 2, spoil && i == rounds - 1);
        other.on = false;
        while (!other.idle) std::this_thread::yield();
        // 5 ms at both ends, where the picture may not have begun yet, or be done already
        const auto margin = std::chrono::milliseconds(5);
        if (other.between(picture.began + margin, picture.ended - margin)) interrupted++;
        wrong = std::max(wrong, picture.wrong());
    }
    out += "rounds=" + std::to_string(rounds) + "\ninterrupted=" + std::to_string(interrupted) + "\n";
    return "wrong-interrupted=" + std::to_string(wrong) + "\n";
}

std::string drawTest(PFN_vkGetInstanceProcAddr gipa, bool spoil) {
    std::string out;
    try {
        out += test(gipa, spoil, out);
    } catch (const Failure &f) {
        out += (f.hung ? "hung=" : "error=") + f.what + "\n";
    }
    return out;
}

} // namespace agvn
