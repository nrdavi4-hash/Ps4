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
uint32_t gVulkanApiVersion = 0;
bool gGpuInitialized = false;
std::string gLastGpuStatus = "GPU v2.7 não inicializada";

std::string JStringToStd(JNIEnv* env, jstring str) {
    if (!str) return "";
    const char* chars = env->GetStringUTFChars(str, nullptr);
    std::string out = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(str, chars);
    return out;
}

uint32_t ProbeVulkanApiVersion() {
    uint32_t apiVersion = VK_API_VERSION_1_0;
    auto enumerateFn = reinterpret_cast<PFN_vkEnumerateInstanceVersion>(
        vkGetInstanceProcAddr(nullptr, "vkEnumerateInstanceVersion")
    );
    if (enumerateFn) {
        enumerateFn(&apiVersion);
    }
    return apiVersion;
}

} // namespace

/**
 * Fluxo C++ Gráfico PS4 v2.7 (GNM -> Vulkan 1.3):
 *
 * - Detecta a versão real do driver Vulkan disponível no dispositivo Android.
 * - Converte Surface Android em ANativeWindow* com dimensões exatas.
 * - PONTO DE ACOPLAMENTO REAL: acoplar VkInstance + VkAndroidSurfaceKHR +
 *   Swapchain + tradutor de command buffers GNM -> VkCommandBuffer + shaders GCN->SPIR-V.
 */

extern "C" JNIEXPORT jint JNICALL
Java_com_example_core_bridge_NativeBridgeBindings_nativeGpuInit(
        JNIEnv* env,
        jobject /* thiz */,
        jstring shaderCachePath) {
    std::lock_guard<std::mutex> lock(gGpuMutex);
    gShaderCacheDir = JStringToStd(env, shaderCachePath);
    gVulkanApiVersion = ProbeVulkanApiVersion();
    gGpuInitialized = true;

    const uint32_t major = VK_VERSION_MAJOR(gVulkanApiVersion);
    const uint32_t minor = VK_VERSION_MINOR(gVulkanApiVersion);

    std::ostringstream oss;
    oss << "PS4 GPU v" << ps4::kBridgeVersion
        << " pronta | Vulkan " << major << "." << minor
        << " | SPIR-V cache=" << gShaderCacheDir;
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
    oss << "ANativeWindow v2.7 ativa (" << width << "x" << height
        << ") — pronta para VkAndroidSurfaceKHR e pipeline GNM->Vulkan.";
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
    gLastGpuStatus = "PS4 GPU v2.7 finalizada";
    LOGI("%s", gLastGpuStatus.c_str());
}
