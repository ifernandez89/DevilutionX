cmake_minimum_required(VERSION 3.22.1)
project(retrohub_native LANGUAGES C CXX)

set(THIRD_PARTY_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../../../../third_party")
set(GENPLUS_DIR     "${THIRD_PARTY_DIR}/Genesis-Plus-GX")
set(FCEUMM_DIR      "${THIRD_PARTY_DIR}/libretro-fceumm")

if(NOT EXISTS "${GENPLUS_DIR}/libretro/libretro.c")
    message(FATAL_ERROR "Genesis-Plus-GX source not found at ${GENPLUS_DIR}")
endif()
if(NOT EXISTS "${FCEUMM_DIR}/src/drivers/libretro/libretro.c")
    message(FATAL_ERROR "libretro-fceumm source not found at ${FCEUMM_DIR}")
endif()

# ============================================================================
# 1. Core Shared Library #1: Sega Genesis / Mega Drive (Genesis Plus GX)
# ============================================================================
set(GP_LIBRETRO_DIR      "${GENPLUS_DIR}/libretro")
set(GP_LIBRETRO_COMM_DIR "${GENPLUS_DIR}/libretro/libretro-common")
set(GP_LIBRETRO_DEPS_DIR "${GENPLUS_DIR}/libretro/deps")
set(GP_TREMOR_SRC_DIR    "${GENPLUS_DIR}/core/sound/tremor")

set(GP_SRC_DIRS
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

set(GP_SOURCES "")
foreach(dir ${GP_SRC_DIRS})
    file(GLOB dir_sources "${dir}/*.c")
    list(APPEND GP_SOURCES ${dir_sources})
endforeach()

file(GLOB GP_TREMOR_SOURCES "${GP_TREMOR_SRC_DIR}/*.c")
list(APPEND GP_SOURCES ${GP_TREMOR_SOURCES})

list(APPEND GP_SOURCES
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/Alloc.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/Bra86.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/BraIA64.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/CpuArch.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/Delta.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzFind.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/Lzma86Dec.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzmaDec.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/LzmaEnc.c"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/src/Sort.c"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_bitstream.c"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_cdrom.c"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_chd.c"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_flac.c"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/src/libchdr_huffman.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/common/entropy_common.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/common/error_private.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/common/fse_decompress.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/common/zstd_common.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/common/xxhash.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/decompress/huf_decompress.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_ddict.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_decompress.c"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib/decompress/zstd_decompress_block.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/adler32.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/crc32.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/inffast.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/inflate.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/inftrees.c"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11/zutil.c"
    "${GP_LIBRETRO_COMM_DIR}/streams/file_stream.c"
    "${GP_LIBRETRO_COMM_DIR}/streams/file_stream_transforms.c"
    "${GP_LIBRETRO_COMM_DIR}/compat/fopen_utf8.c"
    "${GP_LIBRETRO_COMM_DIR}/compat/compat_snprintf.c"
    "${GP_LIBRETRO_COMM_DIR}/compat/compat_strl.c"
    "${GP_LIBRETRO_COMM_DIR}/compat/compat_strcasestr.c"
    "${GP_LIBRETRO_COMM_DIR}/compat/compat_posix_string.c"
    "${GP_LIBRETRO_COMM_DIR}/encodings/encoding_utf.c"
    "${GP_LIBRETRO_COMM_DIR}/file/file_path.c"
    "${GP_LIBRETRO_COMM_DIR}/file/retro_dirent.c"
    "${GP_LIBRETRO_COMM_DIR}/lists/string_list.c"
    "${GP_LIBRETRO_COMM_DIR}/lists/dir_list.c"
    "${GP_LIBRETRO_COMM_DIR}/memmap/memalign.c"
    "${GP_LIBRETRO_COMM_DIR}/string/stdstring.c"
    "${GP_LIBRETRO_COMM_DIR}/vfs/vfs_implementation.c"
    "${GP_LIBRETRO_DIR}/libretro.c"
)

add_library(core_genesis SHARED ${GP_SOURCES})

target_include_directories(core_genesis PRIVATE
    ${GP_SRC_DIRS}
    "${GP_LIBRETRO_DIR}"
    "${GP_LIBRETRO_COMM_DIR}/include"
    "${GP_LIBRETRO_DEPS_DIR}/libchdr/include"
    "${GP_LIBRETRO_DEPS_DIR}/lzma-19.00/include"
    "${GP_LIBRETRO_DEPS_DIR}/zlib-1.2.11"
    "${GP_LIBRETRO_DEPS_DIR}/zstd/lib"
)

target_compile_definitions(core_genesis PRIVATE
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
    "INLINE=static inline"
)

target_compile_options(core_genesis PRIVATE
    -O3
    -DNDEBUG
    -ffast-math
    -funroll-loops
    -Wno-unused-variable
    -Wno-unused-function
    -Wno-sign-compare
    -Wno-implicit-function-declaration
)

target_link_libraries(core_genesis m)

# ============================================================================
# 2. Core Shared Library #2: Nintendo NES / Famicom (FCEUmm)
# ============================================================================
set(NES_SRC_DIR          "${FCEUMM_DIR}/src")
set(NES_LIBRETRO_DIR     "${NES_SRC_DIR}/drivers/libretro")
set(NES_LIBRETRO_COMM    "${NES_LIBRETRO_DIR}/libretro-common")

file(GLOB NES_BOARD_SOURCES "${NES_SRC_DIR}/boards/*.c")
file(GLOB NES_INPUT_SOURCES "${NES_SRC_DIR}/input/*.c")

set(NES_SOURCES
    ${NES_BOARD_SOURCES}
    ${NES_INPUT_SOURCES}
    "${NES_LIBRETRO_DIR}/libretro.c"
    "${NES_LIBRETRO_DIR}/libretro_dipswitch.c"
    "${NES_SRC_DIR}/cart.c"
    "${NES_SRC_DIR}/cheat.c"
    "${NES_SRC_DIR}/crc32.c"
    "${NES_SRC_DIR}/fceu-endian.c"
    "${NES_SRC_DIR}/fceu-memory.c"
    "${NES_SRC_DIR}/fceu.c"
    "${NES_SRC_DIR}/fds.c"
    "${NES_SRC_DIR}/fds_apu.c"
    "${NES_SRC_DIR}/file.c"
    "${NES_SRC_DIR}/filter.c"
    "${NES_SRC_DIR}/general.c"
    "${NES_SRC_DIR}/input.c"
    "${NES_SRC_DIR}/md5.c"
    "${NES_SRC_DIR}/nsf.c"
    "${NES_SRC_DIR}/palette.c"
    "${NES_SRC_DIR}/ppu.c"
    "${NES_SRC_DIR}/sound.c"
    "${NES_SRC_DIR}/state.c"
    "${NES_SRC_DIR}/video.c"
    "${NES_SRC_DIR}/vsuni.c"
    "${NES_SRC_DIR}/ines.c"
    "${NES_SRC_DIR}/unif.c"
    "${NES_SRC_DIR}/x6502.c"
    "${NES_LIBRETRO_COMM}/compat/compat_posix_string.c"
    "${NES_LIBRETRO_COMM}/compat/compat_snprintf.c"
    "${NES_LIBRETRO_COMM}/compat/compat_strcasestr.c"
    "${NES_LIBRETRO_COMM}/compat/compat_strl.c"
    "${NES_LIBRETRO_COMM}/compat/fopen_utf8.c"
    "${NES_LIBRETRO_COMM}/encodings/encoding_crc32.c"
    "${NES_LIBRETRO_COMM}/encodings/encoding_utf.c"
    "${NES_LIBRETRO_COMM}/features/features_cpu.c"
    "${NES_LIBRETRO_COMM}/file/file_path.c"
    "${NES_LIBRETRO_COMM}/file/file_path_io.c"
    "${NES_LIBRETRO_COMM}/streams/file_stream.c"
    "${NES_LIBRETRO_COMM}/string/rstrtod.c"
    "${NES_LIBRETRO_COMM}/string/stdstring.c"
    "${NES_LIBRETRO_COMM}/time/rtime.c"
    "${NES_LIBRETRO_COMM}/vfs/vfs_implementation.c"
)

add_library(core_nes SHARED ${NES_SOURCES})

target_include_directories(core_nes PRIVATE
    "${NES_LIBRETRO_DIR}"
    "${NES_LIBRETRO_COMM}/include"
    "${NES_SRC_DIR}"
)

target_compile_definitions(core_nes PRIVATE
    __LIBRETRO__
    PATH_MAX=1024
    FCEU_VERSION_NUMERIC=9901
    FRONTEND_SUPPORTS_RGB565
    LSB_FIRST
    LOCAL_LE=1
    PSS_STYLE=1
    "INLINE=static inline"
)

target_compile_options(core_nes PRIVATE
    -O3
    -DNDEBUG
    -Wno-write-strings
    -Wno-unused-variable
    -Wno-unused-function
    -Wno-sign-compare
    -Wno-undef
    -Wno-missing-prototypes
)

target_link_libraries(core_nes m)

# ============================================================================
# 3. Unified JNI Libretro Host + OpenGL ES 2.0 Renderer (loads cores via dlopen)
# ============================================================================
# Snes9x 2005: match Makefile.common with the original APU and in-memory ROMs.
set(SNES_DIR "${THIRD_PARTY_DIR}/snes9x2005")
file(GLOB SNES_SOURCES "${SNES_DIR}/source/*.c")
# dsp1.c includes the DSP implementations directly.
list(FILTER SNES_SOURCES EXCLUDE REGEX "/(apu_blargg|dsp[124]emu)[.]c$")
add_library(core_snes SHARED ${SNES_SOURCES} "${SNES_DIR}/libretro.c")
target_include_directories(core_snes PRIVATE
    "${SNES_DIR}/source" "${SNES_DIR}" "${SNES_DIR}/libretro-common/include")
target_compile_definitions(core_snes PRIVATE LOAD_FROM_MEMORY)
target_compile_options(core_snes PRIVATE -O3 -ffast-math)
target_link_libraries(core_snes m)

add_library(gens_native SHARED
    gens_jni.cpp
    gles_renderer.cpp
)

set_target_properties(gens_native PROPERTIES
    CXX_STANDARD 17
    CXX_STANDARD_REQUIRED ON
)

target_include_directories(gens_native PRIVATE
    "${GP_LIBRETRO_COMM_DIR}/include"
)

target_compile_options(gens_native PRIVATE -O3 -DNDEBUG -Wall -Wextra)

target_link_libraries(gens_native
    GLESv2
    log
    dl
    m
)
