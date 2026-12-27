#include "ps4_common.h"

#include <android/native_window.h>
#include <android/native_window_jni.h>
#include <jni.h>
#include <mutex>
#include <sstream>
#include <vulkan/vulkan.h>

namespace {

std::mutex gGpuMutex;
ANativeWindow* gWindow = nullptr;
std::string gShaderCacheDir;
bool gGpuInitialized = false;
std::string gLastGpuStatus = "GPU bridge não inicializada";

std::string JStringToStd(JNIEnv* env, jstring str) {
    if (!str) return "";
    const char* chars = env->GetStringUTFChars(str, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(str, chars);
    return out;
}

} // namespace

/**
 * Fluxo C++ Gráfico PS4 (GNM -> Vulkan 1.3):
 *
 * 1. nativeGpuInit: configura diretório de cache de shaders SPIR-V.
 * 2. nativeGpuAttachSurface: converte Surface Android em ANativeWindow*.
 * 3. PONTO DE ACOPLAMENTO: aqui você cria:
 *    - VkInstance + VkAndroidSurfaceKHR + VkDevice (Vulkan 1.3)
 *    - Swapchain com dimensões reais da ANativeWindow
 *    - Tradutor de command buffers GNM -> VkCommandBuffer
 *    - Compilador de shaders GCN -> SPIR-V salvo em gShaderCacheDir
 */

extern "C" JNIEXPORT jint JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuInit(
        JNIEnv* env,
        jobject /* thiz */,
        jstring shaderCachePath) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    gShaderCacheDir = JStringToStd(env, shaderCachePath);
    gGpuInitialized = true;

    std::ostringstream oss;
    oss << "PS4 GNM->Vulkan bridge pronta (SPIR-V cache=" << gShaderCacheDir << ")";
    gLastGpuStatus = oss.str();
    LOGI("%s", gLastGpuStatus.c_str());
    return 0;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuAttachSurface(
        JNIEnv* env,
        jobject /* thiz */,
        jobject surface) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    if (!surface) {
        gLastGpuStatus = "Surface nula enviada ao renderer Vulkan";
        return env->NewStringUTF(gLastGpuStatus.c_str());
    }

    if (gWindow) {
        ANativeWindow_release(gWindow);
        gWindow = nullptr;
    }

    gWindow = ANativeWindow_fromSurface(env, surface);
    if (!gWindow) {
        gLastGpuStatus = "Falha em ANativeWindow_fromSurface()";
        LOGE("%s", gLastGpuStatus.c_str());
        return env->NewStringUTF(gLastGpuStatus.c_str());
    }

    const int32_t width = ANativeWindow_getWidth(gWindow);
    const int32_t height = ANativeWindow_getHeight(gWindow);

    std::ostringstream oss;
    oss << "ANativeWindow vinculada (" << width << "x" << height
        << ") — pronta para VkAndroidSurfaceKHR e pipeline GNM->Vulkan 1.3.";
    gLastGpuStatus = oss.str();
    LOGI("%s", gLastGpuStatus.c_str());
    return env->NewStringUTF(gLastGpuStatus.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuDetachSurface(
        JNIEnv* /* env */,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    if (gWindow) {
        ANativeWindow_release(gWindow);
        gWindow = nullptr;
        gLastGpuStatus = "ANativeWindow liberada";
        LOGI("%s", gLastGpuStatus.c_str());
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuGetStatus(
        JNIEnv* env,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    return env->NewStringUTF(gLastGpuStatus.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuShutdown(
        JNIEnv* /* env */,
        jobject /* thiz */) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    if (gWindow) {
        ANativeWindow_release(gWindow);
        gWindow = nullptr;
    }
    gGpuInitialized = false;
    gLastGpuStatus = "PS4 GPU bridge finalizada";
    LOGI("%s", gLastGpuStatus.c_str());
}
