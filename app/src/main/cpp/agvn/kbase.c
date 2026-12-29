/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
// The version of the kernel driver of a Mali GPU (kbase, /dev/mali0), asked as every Mali driver asks it before all else.
// The numbers are the kernel's public interface: a chip with a firmware scheduler (G610 and newer) takes request 52, an
// older one request 0. Nothing is set up, so the file closes with nothing left behind. AgvnKbase.java.

#include <fcntl.h>
#include <jni.h>
#include <stdint.h>
#include <sys/ioctl.h>
#include <unistd.h>

struct agvn_kbase_version {
    uint16_t major;
    uint16_t minor;
};

/** major << 16 | minor; 0 when the phone has no such file, does not let an app open it, or did not answer. */
JNIEXPORT jint JNICALL
Java_com_winlator_cmod_agvn_AgvnKbase_version(JNIEnv *env, jclass type) {
    (void) env;
    (void) type;
    int fd = open("/dev/mali0", O_RDWR | O_CLOEXEC);
    if (fd < 0) return 0;
    struct agvn_kbase_version v = {0, 0};
    if (ioctl(fd, _IOWR(0x80, 52, struct agvn_kbase_version), &v) != 0) {
        v = (struct agvn_kbase_version) {0, 0};
        if (ioctl(fd, _IOWR(0x80, 0, struct agvn_kbase_version), &v) != 0) v = (struct agvn_kbase_version) {0, 0};
    }
    close(fd);
    return (jint) ((uint32_t) v.major << 16 | v.minor);
}
