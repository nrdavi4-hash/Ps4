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
std::string gSaveDataPath;
std::string gLastStatus = "Não inicializado";

std::string JStringToStd(JNIEnv* env, jstring str) {
    if (!str) return "";
    const char* chars = env->GetStringUTFChars(str, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(str, chars);
    return out;
}

} // namespace

/**
 * Fluxo C++ PS4 (Orbis x86_64 -> ARM64):
 *
 * 1. nativeCpuInit: inicializa base de memória guest e monta diretório Save Data.
 * 2. nativeCpuParsePkgFd: recebe o FD real do ContentResolver (Android), valida
 *    assinatura 7F 43 4E 54 e prepara a tabela de entradas PKG para o loader ELF/SELF.
 * 3. PONTO DE ACOPLAMENTO: aqui você conecta:
 *    - Descriptografia/extração de eboot.bin (SELF/ELF PS4)
 *    - Recompilador dinâmico x86_64 -> ARM64 (ex.: Dynarmic/FEX/custom JIT)
 *    - Dispatcher de syscalls Orbis (sceKernel*, scePadReadState, sceSaveData*)
 * 4. nativeCpuDispatchButton / Analog: atualiza DualShock 4 atomicamente.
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
    gCpuInitialized = true;

    std::ostringstream oss;
    oss << "Orbis CPU bridge pronta (base=0x" << std::hex << gGuestMemBase
        << ", savedata=" << gSaveDataPath << ")";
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

    // Duplica o descritor para não fechar o FD controlado pelo Kotlin/ParcelFileDescriptor
    const int dupFd = dup(fd);
    if (dupFd < 0) {
        gLastStatus = "Falha ao duplicar descritor de arquivo .pkg";
        LOGE("%s", gLastStatus.c_str());
        return env->NewStringUTF(gLastStatus.c_str());
    }

    uint8_t header[0x100] = {0};
    const ssize_t readBytes = pread(dupFd, header, sizeof(header), 0);
    close(dupFd);

    if (readBytes < 0x80) {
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
    oss << "PS4 CNT validado nativamente | ContentID=" << info.contentId
        << " | entries=" << info.entryCount
        << " | table=0x" << std::hex << info.entryTableOffset
        << " | hint=" << offsetHint
        << " | Pronto para acoplar loader SELF/eboot.bin e JIT x86_64->ARM64.";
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
    gPadState.buttonsMask.store(0, std::memory_order_relaxed);
    gLastStatus = "Orbis CPU bridge finalizada";
    LOGI("%s", gLastStatus.c_str());
}
