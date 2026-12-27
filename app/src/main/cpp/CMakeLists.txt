cmake_minimum_required(VERSION 3.22.1)
project("ps4_bridge" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Bibliotecas nativas Android
find_library(LOG_LIB log)
find_library(ANDROID_LIB android)
find_library(VULKAN_LIB vulkan)

# 1. Tradutor de instruções PS4 (Orbis x86_64 -> ARM64 + Syscalls + DualShock 4)
add_library(ps4_cpu_translator SHARED
    ps4_cpu_bridge.cpp
)

target_compile_options(ps4_cpu_translator PRIVATE
    -O3
    -Wall
    -Wextra
    -fvisibility=hidden
)

target_link_libraries(ps4_cpu_translator
    ${LOG_LIB}
    ${ANDROID_LIB}
)

# 2. Tradutor gráfico PS4 (GNM -> Vulkan 1.3 + SPIR-V Shader Cache + ANativeWindow)
add_library(ps4_gpu_translator SHARED
    ps4_gpu_bridge.cpp
)

target_compile_options(ps4_gpu_translator PRIVATE
    -O3
    -Wall
    -Wextra
    -fvisibility=hidden
)

target_link_libraries(ps4_gpu_translator
    ${LOG_LIB}
    ${ANDROID_LIB}
    ${VULKAN_LIB}
)
