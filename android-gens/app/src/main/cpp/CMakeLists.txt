cmake_minimum_required(VERSION 3.22.1)
project(gens_native LANGUAGES C CXX)

set(GENPLUS_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../../../third_party/Genesis-Plus-GX")
if(NOT EXISTS "${GENPLUS_DIR}/libretro/libretro.c")
    message(FATAL_ERROR "Genesis-Plus-GX source not found at ${GENPLUS_DIR}. Clone https://github.com/libretro/Genesis-Plus-GX.git there first.")
endif()

set(LIBRETRO_DIR      "${GENPLUS_DIR}/libretro")
set(LIBRETRO_COMM_DIR "${GENPLUS_DIR}/libretro/libretro-common")
set(LIBRETRO_DEPS_DIR "${GENPLUS_DIR}/libretro/deps")
set(TREMOR_SRC_DIR    "${GENPLUS_DIR}/core/sound/tremor")

set(GENPLUS_SRC_DIRS
    "${GENPLUS_DIR}/core"
    "${GENPLUS_DIR}/core/z80"
    "${GENPLUS_DIR}/core/m68k"
    "${GENPLUS_DIR}/core/ntsc"
    "${GENPLUS_DIR}/core/sound"
    "${GENPLUS_DIR}/core/sound/minimp3"
    "${GENPLUS_DIR}/core/input_hw"
    "${GENPLUS_DIR}/core/cd_hw"
    "${GENPLUS_DIR}/core/cart_hw"
    "${GENPLUS_DIR}/core/cart_hw/svp"
)

set(GENPLUS_SOURCES "")
foreach(dir ${GENPLUS_SRC_DIRS})
    file(GLOB dir_sources "${dir}/*.c")
    list(APPEND GENPLUS_SOURCES ${dir_sources})
endforeach()

file(GLOB TREMOR_SOURCES "${TREMOR_SRC_DIR}/*.c")
list(APPEND GENPLUS_SOURCES ${TREMOR_SOURCES})

list(APPEND GENPLUS_SOURCES
    # libchdr + lzma + zstd (CHD / Sega CD / compressed support)
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/Alloc.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/Bra86.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/BraIA64.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/CpuArch.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/Delta.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzFind.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/Lzma86Dec.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzmaDec.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzmaEnc.c"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/src/Sort.c"
    "${LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_bitstream.c"
    "${LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_cdrom.c"
    "${LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_chd.c"
    "${LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_flac.c"
    "${LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_huffman.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/common/entropy_common.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/common/error_private.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/common/fse_decompress.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/common/zstd_common.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/common/xxhash.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/decompress/huf_decompress.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_ddict.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_decompress.c"
    "${LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_decompress_block.c"
    # Bundled zlib-1.2.11
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/adler32.c"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/crc32.c"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/inffast.c"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/inflate.c"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/inftrees.c"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11/zutil.c"
    # libretro-common VFS & helpers
    "${LIBRETRO_COMM_DIR}/streams/file_stream.c"
    "${LIBRETRO_COMM_DIR}/streams/file_stream_transforms.c"
    "${LIBRETRO_COMM_DIR}/compat/fopen_utf8.c"
    "${LIBRETRO_COMM_DIR}/compat/compat_snprintf.c"
    "${LIBRETRO_COMM_DIR}/compat/compat_strl.c"
    "${LIBRETRO_COMM_DIR}/compat/compat_strcasestr.c"
    "${LIBRETRO_COMM_DIR}/compat/compat_posix_string.c"
    "${LIBRETRO_COMM_DIR}/encodings/encoding_utf.c"
    "${LIBRETRO_COMM_DIR}/file/file_path.c"
    "${LIBRETRO_COMM_DIR}/file/retro_dirent.c"
    "${LIBRETRO_COMM_DIR}/lists/string_list.c"
    "${LIBRETRO_COMM_DIR}/lists/dir_list.c"
    "${LIBRETRO_COMM_DIR}/memmap/memalign.c"
    "${LIBRETRO_COMM_DIR}/string/stdstring.c"
    "${LIBRETRO_COMM_DIR}/vfs/vfs_implementation.c"
    # libretro entry points
    "${LIBRETRO_DIR}/libretro.c"
)

add_library(genesis_plus_gx_core STATIC ${GENPLUS_SOURCES})

target_include_directories(genesis_plus_gx_core PUBLIC
    ${GENPLUS_SRC_DIRS}
    "${LIBRETRO_DIR}"
    "${LIBRETRO_COMM_DIR}/include"
    "${LIBRETRO_DEPS_DIR}/libchdr/include"
    "${LIBRETRO_DEPS_DIR}/lzma-19.00/include"
    "${LIBRETRO_DEPS_DIR}/zlib-1.2.11"
    "${LIBRETRO_DEPS_DIR}/zstd/lib"
)

target_compile_definitions(genesis_plus_gx_core PRIVATE
    USE_LIBTREMOR
    USE_16BPP_RENDERING
    LSB_FIRST
    BYTE_ORDER=LITTLE_ENDIAN
    __LIBRETRO__
    FRONTEND_SUPPORTS_RGB565
    ALIGN_LONG
    ALIGN_WORD
    M68K_OVERCLOCK_SHIFT=20
    Z80_OVERCLOCK_SHIFT=20
    HAVE_YM3438_CORE
    USE_LIBCHDR
    _7ZIP_ST
    ZSTD_DISABLE_ASM
    USE_LIBRETRO_VFS
    HAVE_OPLL_CORE
    USE_PER_SOUND_CHANNELS_CONFIG
    MAXROMSIZE=16777216
    GIT_VERSION=" native"
)

target_compile_options(genesis_plus_gx_core PRIVATE
    -O3
    -DNDEBUG
    -ffast-math
    -funroll-loops
    "-DINLINE=static inline"
    -Wno-unused-variable
    -Wno-unused-function
    -Wno-sign-compare
    -Wno-implicit-function-declaration
)

if(ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_definitions(genesis_plus_gx_core PRIVATE _ARM_ASSEM_)
endif()

add_library(gens_native SHARED
    gens_jni.cpp
    gles_renderer.cpp
)

set_target_properties(gens_native PROPERTIES
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED ON
)

target_compile_options(gens_native PRIVATE -O3 -DNDEBUG -Wall -Wextra)

target_link_libraries(gens_native
    genesis_plus_gx_core
    GLESv2
    log
    m
)
