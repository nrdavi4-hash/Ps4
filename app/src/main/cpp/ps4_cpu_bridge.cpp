#include "ps4_common.h"

#include <jni.h>
#include <mutex>
#include <sstream>
#include <unistd.h>
#include <vector>

namespace {

std::mutex gCpuMutex;
bool gCpuInitialized = false;
uint64_t gGuestMemBase = 0x10000000ULL;
ps4::Ps4PkgHeaderInfo gActivePkg{};
ps4::DualShock4State gPadState{};
std::vector<ps4::Ps4PkgEntry> gPkgEntries;
std::string gSaveDataPath;
std::string gLastStatus = "v2.7 não inicializado";

std::string JStringToStd(JNIEnv* env, jstring str) {
    if (!str) return "";
    const char* chars = env->GetStringUTFChars(str, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(str, chars);
    return out;
}

} // namespace

/**
 * Fluxo C++ PS4 v2.7 (Orbis x86_64 -> ARM64):
 *
 * - Lê cabeçalho CNT (7F 43 4E 54) via POSIX pread(fd)
 * - Percorre a tabela real de entradas PKG em entryTableOffset (0x18)
 * - Localiza PARAM.SFO (0x1000) e ICON0.PNG (0x1200)
 * - Mantém DualShock 4 thread-safe incluindo Touchpad (kTouchpad)
 * - PONTO DE ACOPLAMENTO REAL: conectar um recompilador x86_64->ARM64 + loader
 *   SELF/eboot.bin + syscalls Orbis (sceKernel*, scePadReadState, sceSaveData*).
 */

extern "C" JNIEXPORT jint JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuInit(
        JNIEnv* env,
        jobject /* thiz */,
        jlong memBaseAddress,
        jstring saveDataDir) {
    std::lock_guard<std::mutex> lock(gCpuMutex);
    gGuestMemBase = static_cast<uint64_t>(memBaseAddress);
    gSaveDataPath = JStringToStd(env, saveDataDir);
    gPkgEntries.clear();
    gCpuInitialized = true;

    std::ostringstream oss;
    oss << "PS4 CPU v" << ps4::kBridgeVersion << " pronta (base=0x"
        << std::hex << gGuestMemBase << ", savedata=" << gSaveDataPath << ")";
    gLastStatus = oss.str();
    LOGI("%s", gLastStatus.c_str());
    return 0;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuParsePkgFd(
        JNIEnv* env,
        jobject /* thiz */,
        jint fd,
        jstring entryOffsetHex) {
    std::lock_guard<std::mutex> lock(gCpuMutex);

    if (fd < 0) {
        gLastStatus = "FD inválido recebido do Android ContentResolver";
        LOGE("%s", gLastStatus.c_str());
        return env->NewStringUTF(gLastStatus.c_str());
    }

    const int dupFd = dup(fd);
    if (dupFd < 0) {
        gLastStatus = "Falha ao duplicar descritor de arquivo .pkg";
        LOGE("%s", gLastStatus.c_str());
        return env->NewStringUTF(gLastStatus.c_str());
    }

    uint8_t header[0x100] = {0};
    const ssize_t readBytes = pread(dupFd, header, sizeof(header), 0);
    if (readBytes < 0x80) {
        close(dupFd);
        gLastStatus = "Leitura insuficiente do cabeçalho PS4 PKG";
        LOGE("%s", gLastStatus.c_str());
        return env->NewStringUTF(gLastStatus.c_str());
    }

    ps4::Ps4PkgHeaderInfo info{};
    info.magic = ps4::ReadBe32(header + 0x00);
    info.validMagic = (info.magic == ps4::kPkgMagicCnt);
    info.pkgType = ps4::ReadBe32(header + 0x04);
    info.entryCount = ps4::ReadBe32(header + 0x10);
    info.entryTableOffset = ps4::ReadBe32(header + 0x18);
    info.bodyOffset = ps4::ReadBe64(header + 0x20);
    info.bodySize = ps4::ReadBe64(header + 0x28);
    info.drmType = ps4::ReadBe32(header + 0x6C);
    info.contentFlags = ps4::ReadBe32(header + 0x74);
    std::memcpy(info.contentId, header + 0x40, 36);
    info.contentId[36] = '\0';

    gPkgEntries.clear();

    if (info.validMagic && info.entryCount > 0 && info.entryCount <= 4096) {
        const size_t tableSize = static_cast<size_t>(info.entryCount) * 32u;
        std::vector<uint8_t> tableBuf(tableSize);
        const ssize_t tableRead = pread(
            dupFd,
            tableBuf.data(),
            tableBuf.size(),
            static_cast<off_t>(info.entryTableOffset)
        );
        if (tableRead >= 32) {
            const size_t entriesAvailable = static_cast<size_t>(tableRead) / 32u;
            gPkgEntries.reserve(entriesAvailable);
            for (size_t i = 0; i < entriesAvailable; ++i) {
                const uint8_t* row = tableBuf.data() + i * 32u;
                ps4::Ps4PkgEntry entry{};
                entry.id = ps4::ReadBe32(row + 0x00);
                entry.filenameOffset = ps4::ReadBe32(row + 0x04);
                entry.flags1 = ps4::ReadBe32(row + 0x08);
                entry.flags2 = ps4::ReadBe32(row + 0x0C);
                entry.dataOffset = ps4::ReadBe32(row + 0x10);
                entry.dataSize = ps4::ReadBe32(row + 0x14);
                if (entry.id == ps4::kEntryIdParamSfo) info.hasParamSfoEntry = true;
                if (entry.id == ps4::kEntryIdIcon0Png) info.hasIcon0Entry = true;
                gPkgEntries.push_back(entry);
            }
        }
    }

    close(dupFd);
    gActivePkg = info;

    std::ostringstream oss;
    if (!info.validMagic) {
        oss << "REJEITADO: apenas PS4 CNT (7F 43 4E 54) é suportado. Magic=0x"
            << std::hex << info.magic;
        gLastStatus = oss.str();
        LOGW("%s", gLastStatus.c_str());
        return env->NewStringUTF(gLastStatus.c_str());
    }

    const std::string offsetHint = JStringToStd(env, entryOffsetHex);
    oss << "PS4 CNT v2.7 lido | ContentID=" << info.contentId
        << " | entries=" << gPkgEntries.size() << "/" << info.entryCount
        << " | PARAM.SFO=" << (info.hasParamSfoEntry ? "OK" : "N/A")
        << " | ICON0=" << (info.hasIcon0Entry ? "OK" : "N/A")
        << " | offsetHint=" << offsetHint
        << " | Aguardando módulo recompilador x86_64->ARM64 e decriptador SELF/eboot.bin.";
    gLastStatus = oss.str();
    LOGI("%s", gLastStatus.c_str());
    return env->NewStringUTF(gLastStatus.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuDispatchButton(
        JNIEnv* env,
        jobject /* thiz */,
        jstring buttonId,
        jboolean pressed) {
    const std::string id = JStringToStd(env, buttonId);
    const uint32_t mask = ps4::ButtonIdToMask(id);
    if (mask == 0u) return;

    if (pressed) {
        gPadState.buttonsMask.fetch_or(mask, std::memory_order_relaxed);
    } else {
        gPadState.buttonsMask.fetch_and(~mask, std::memory_order_relaxed);
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuDispatchAnalog(
        JNIEnv* env,
        jobject /* thiz */,
        jstring stickId,
        jfloat x,
        jfloat y) {
    const std::string id = JStringToStd(env, stickId);
    if (id == "left") {
        gPadState.leftX.store(x, std::memory_order_relaxed);
        gPadState.leftY.store(y, std::memory_order_relaxed);
    } else if (id == "right") {
        gPadState.rightX.store(x, std::memory_order_relaxed);
        gPadState.rightY.store(y, std::memory_order_relaxed);
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuGetStatus(
        JNIEnv* env,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(gCpuMutex);
    return env->NewStringUTF(gLastStatus.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeCpuShutdown(
        JNIEnv* /* env */,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(gCpuMutex);
    gCpuInitialized = false;
    gActivePkg = {};
    gPkgEntries.clear();
    gPadState.buttonsMask.store(0, std::memory_order_relaxed);
    gLastStatus = "PS4 CPU v2.7 finalizada";
    LOGI("%s", gLastStatus.c_str());
}
