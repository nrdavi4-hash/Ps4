#pragma once

#include <android/log.h>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <string>

#define PS4_LOG_TAG "PS4BridgeV27"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, PS4_LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, PS4_LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, PS4_LOG_TAG, __VA_ARGS__)

namespace ps4 {

constexpr const char* kBridgeVersion = "2.7";
constexpr uint32_t kPkgMagicCnt = 0x7F434E54;   // "\x7FCNT"
constexpr uint32_t kSelfMagicOrbis = 0x4F153D1D; // PS4 SELF (eboot.bin assinado)
constexpr uint32_t kElfMagic = 0x7F454C46;       // ELF64

// Entrada da tabela PKG PS4 (32 bytes big-endian a partir de entryTableOffset 0x18)
struct Ps4PkgEntry {
    uint32_t id = 0;
    uint32_t filenameOffset = 0;
    uint32_t flags1 = 0;
    uint32_t flags2 = 0;
    uint32_t dataOffset = 0;
    uint32_t dataSize = 0;
};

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
    bool hasParamSfoEntry = false;
    bool hasIcon0Entry = false;
    char contentId[37] = {0};
};

// IDs padrão de entradas internas PS4 PKG
constexpr uint32_t kEntryIdParamSfo = 0x00001000;
constexpr uint32_t kEntryIdIcon0Png = 0x00001200;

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

struct DualShock4State {
    std::atomic<uint32_t> buttonsMask{0};
    std::atomic<float> leftX{0.0f};
    std::atomic<float> leftY{0.0f};
    std::atomic<float> rightX{0.0f};
    std::atomic<float> rightY{0.0f};
};

enum Ds4Bit : uint32_t {
    kCross     = 1u << 0,
    kCircle    = 1u << 1,
    kSquare    = 1u << 2,
    kTriangle  = 1u << 3,
    kDpadUp    = 1u << 4,
    kDpadDown  = 1u << 5,
    kDpadLeft  = 1u << 6,
    kDpadRight = 1u << 7,
    kL1        = 1u << 8,
    kR1        = 1u << 9,
    kL2        = 1u << 10,
    kR2        = 1u << 11,
    kL3        = 1u << 12,
    kR3        = 1u << 13,
    kOptions   = 1u << 14,
    kShare     = 1u << 15,
    kTouchpad  = 1u << 16,
    kPsButton  = 1u << 17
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
    if (id == "touchpad") return kTouchpad;
    if (id == "ps") return kPsButton;
    return 0u;
}

} // namespace ps4
