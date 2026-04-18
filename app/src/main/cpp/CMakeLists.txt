cmake_minimum_required(VERSION 3.22.1)
project(moonai)

# 4 levels up from cpp/ → main/ → app/ → project root
set(LLAMA_CPP_DIR ${CMAKE_SOURCE_DIR}/../../../../llama.cpp)

# Enable optimizations for better performance
set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -march=armv8-a+fp+simd")
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -O3 -march=armv8-a+fp+simd")

# ✅ CPU-only for now (reliable, no build issues)
# GPU acceleration can be added later if needed

add_subdirectory(${LLAMA_CPP_DIR} llama.cpp-build)

add_library(
    moonai-engine
    SHARED
    llama_bridge.cpp
)

target_include_directories(moonai-engine PRIVATE
    ${LLAMA_CPP_DIR}/include
    ${LLAMA_CPP_DIR}/ggml/include
)

target_link_libraries(moonai-engine
    llama
    ggml
    android
    log
)
