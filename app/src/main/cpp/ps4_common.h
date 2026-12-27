#pragma once

#include <android/log.h>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <string>

#define PS4_LOG_TAG "PS4BridgeNative"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, PS4_LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, PS4_LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, PS4_LOG_TAG, __VA_ARGS__)

namespace ps4 {

// Assinatura mágica obrigatória de pacotes PS4 (.pkg / CNT)
constexpr uint32_t kPkgMagicCnt = 0x7F434E54; // "\x7FCNT"

// Estrutura simplificada do cabeçalho PS4 CNT PKG (campos big-endian)
struct Ps4PkgHeaderInfo {
    bool validMagic = false;
    uint32_t magic = 0;
    uint32_t pkgType = 0;
    uint32_t entryCount = 0;
    uint32_t entryTableOffset = 0;
    uint64_t bodyOffset = 0;
    uint64_t bodySize = 0;
    uint32_t drmType = 0;
    uint32_t contentFlags = 0;
    char contentId[37] = {0};
};

inline uint32_t ReadBe32(const uint8_t* p) {
    return (static_cast<uint32_t>(p[0]) << 24) |
           (static_cast<uint32_t>(p[1]) << 16) |
           (static_cast<uint32_t>(p[2]) << 8) |
           static_cast<uint32_t>(p[3]);
}

inline uint64_t ReadBe64(const uint8_t* p) {
    return (static_cast<uint64_t>(ReadBe32(p)) << 32) |
           static_cast<uint64_t>(ReadBe32(p + 4));
}

// Estado thread-safe do DualShock 4 compartilhado entre JNI e runtime Orbis
struct DualShock4State {
    std::atomic<uint32_t> buttonsMask{0};
    std::atomic<float> leftX{0.0f};
    std::atomic<float> leftY{0.0f};
    std::atomic<float> rightX{0.0f};
    std::atomic<float> rightY{0.0f};
};

enum Ds4Bit : uint32_t {
    kCross    = 1u << 0,
    kCircle   = 1u << 1,
    kSquare   = 1u << 2,
    kTriangle = 1u << 3,
    kDpadUp   = 1u << 4,
    kDpadDown = 1u << 5,
    kDpadLeft = 1u << 6,
    kDpadRight= 1u << 7,
    kL1       = 1u << 8,
    kR1       = 1u << 9,
    kL2       = 1u << 10,
    kR2       = 1u << 11,
    kL3       = 1u << 12,
    kR3       = 1u << 13,
    kOptions  = 1u << 14,
    kShare    = 1u << 15,
    kPsButton = 1u << 16
};

inline uint32_t ButtonIdToMask(const std::string& id) {
    if (id == "cross") return kCross;
    if (id == "circle") return kCircle;
    if (id == "square") return kSquare;
    if (id == "triangle") return kTriangle;
    if (id == "dpad_up") return kDpadUp;
    if (id == "dpad_down") return kDpadDown;
    if (id == "dpad_left") return kDpadLeft;
    if (id == "dpad_right") return kDpadRight;
    if (id == "l1") return kL1;
    if (id == "r1") return kR1;
    if (id == "l2") return kL2;
    if (id == "r2") return kR2;
    if (id == "l3") return kL3;
    if (id == "r3") return kR3;
    if (id == "options") return kOptions;
    if (id == "share") return kShare;
    if (id == "ps") return kPsButton;
    return 0u;
}

} // namespace ps4
