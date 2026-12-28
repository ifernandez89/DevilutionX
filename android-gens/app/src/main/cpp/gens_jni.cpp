#include <jni.h>
#include <android/log.h>
#include <dlfcn.h>

#include <algorithm>
#include <atomic>
#include <cstdarg>
#include <cstdint>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <mutex>
#include <string>
#include <vector>

#include "libretro.h"
#include "gles_renderer.hpp"

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "RetroCore", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "RetroCore", __VA_ARGS__)

namespace {

constexpr int kConsoleGenesis = 0;
constexpr int kConsoleNes = 1;
constexpr int kConsoleSnes = 2;
constexpr int kConsolePs1 = 3;

constexpr unsigned kMdPad3Button = RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_JOYPAD, 0);
constexpr unsigned kMdPad6Button = RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_JOYPAD, 1);

#ifndef RETRO_ENVIRONMENT_GET_TARGET_SAMPLE_RATE
constexpr unsigned kEnvGetTargetSampleRate = (81u | RETRO_ENVIRONMENT_EXPERIMENTAL);
#else
constexpr unsigned kEnvGetTargetSampleRate = RETRO_ENVIRONMENT_GET_TARGET_SAMPLE_RATE;
#endif

struct CoreApi {
	void *handle = nullptr;
	void (*set_environment)(retro_environment_t) = nullptr;
	void (*set_video_refresh)(retro_video_refresh_t) = nullptr;
	void (*set_audio_sample)(retro_audio_sample_t) = nullptr;
	void (*set_audio_sample_batch)(retro_audio_sample_batch_t) = nullptr;
	void (*set_input_poll)(retro_input_poll_t) = nullptr;
	void (*set_input_state)(retro_input_state_t) = nullptr;
	void (*init)(void) = nullptr;
	void (*deinit)(void) = nullptr;
	bool (*load_game)(const struct retro_game_info *) = nullptr;
	void (*unload_game)(void) = nullptr;
	void (*run)(void) = nullptr;
	void (*reset)(void) = nullptr;
	void (*get_system_av_info)(struct retro_system_av_info *) = nullptr;
	void (*set_controller_port_device)(unsigned, unsigned) = nullptr;
	size_t (*serialize_size)(void) = nullptr;
	bool (*serialize)(void *, size_t) = nullptr;
	bool (*unserialize)(const void *, size_t) = nullptr;
	void *(*get_memory_data)(unsigned) = nullptr;
	size_t (*get_memory_size)(unsigned) = nullptr;

	template <typename T>
	bool LoadSym(T &fn, const char *name)
	{
		fn = reinterpret_cast<T>(dlsym(handle, name));
		if (!fn) {
			LOGE("Missing libretro symbol: %s (%s)", name, dlerror());
			return false;
		}
		return true;
	}

	bool Open(const char *soname)
	{
		Close();
		handle = dlopen(soname, RTLD_NOW | RTLD_LOCAL);
		if (!handle) {
			LOGE("dlopen(%s) failed: %s", soname, dlerror());
			return false;
		}
		bool ok = true;
		ok &= LoadSym(set_environment, "retro_set_environment");
		ok &= LoadSym(set_video_refresh, "retro_set_video_refresh");
		ok &= LoadSym(set_audio_sample, "retro_set_audio_sample");
		ok &= LoadSym(set_audio_sample_batch, "retro_set_audio_sample_batch");
		ok &= LoadSym(set_input_poll, "retro_set_input_poll");
		ok &= LoadSym(set_input_state, "retro_set_input_state");
		ok &= LoadSym(init, "retro_init");
		ok &= LoadSym(deinit, "retro_deinit");
		ok &= LoadSym(load_game, "retro_load_game");
		ok &= LoadSym(unload_game, "retro_unload_game");
		ok &= LoadSym(run, "retro_run");
		ok &= LoadSym(reset, "retro_reset");
		ok &= LoadSym(get_system_av_info, "retro_get_system_av_info");
		ok &= LoadSym(set_controller_port_device, "retro_set_controller_port_device");
		ok &= LoadSym(serialize_size, "retro_serialize_size");
		ok &= LoadSym(serialize, "retro_serialize");
		ok &= LoadSym(unserialize, "retro_unserialize");
		ok &= LoadSym(get_memory_data, "retro_get_memory_data");
		ok &= LoadSym(get_memory_size, "retro_get_memory_size");
		if (!ok) {
			Close();
			return false;
		}
		return true;
	}

	void Close()
	{
		if (handle) {
			dlclose(handle);
			handle = nullptr;
		}
		set_environment = nullptr;
		set_video_refresh = nullptr;
		set_audio_sample = nullptr;
		set_audio_sample_batch = nullptr;
		set_input_poll = nullptr;
		set_input_state = nullptr;
		init = nullptr;
		deinit = nullptr;
		load_game = nullptr;
		unload_game = nullptr;
		run = nullptr;
		reset = nullptr;
		get_system_av_info = nullptr;
		set_controller_port_device = nullptr;
		serialize_size = nullptr;
		serialize = nullptr;
		unserialize = nullptr;
		get_memory_data = nullptr;
		get_memory_size = nullptr;
	}
};

std::mutex gCoreMutex;
std::mutex gVideoMutex;

CoreApi gCore;
int gActiveConsole = kConsoleGenesis;
bool gCoreInitialized = false;
bool gGameLoaded = false;

std::string gSystemDir;
std::string gSaveDir;

// Atomic 16-bit libretro joypad bitmask per player
std::atomic<uint32_t> gInputMask[2] { 0u, 0u };
std::atomic<bool> gCrtEnabled { false };

// Packed RGB565 front frame buffer for OpenGL ES 2.0
std::vector<uint16_t> gVideoFrame;
int gVideoWidth = 0;
int gVideoHeight = 0;
enum retro_pixel_format gPixelFormat = RETRO_PIXEL_FORMAT_RGB565;

// Per-frame stereo PCM audio buffer (interleaved L/R int16_t)
std::vector<int16_t> gAudioBuffer;
int gSampleRate = 44100;
double gFps = 59.922743;

void CoreLogCallback(enum retro_log_level level, const char *fmt, ...)
{
	int prio = ANDROID_LOG_INFO;
	if (level == RETRO_LOG_DEBUG) prio = ANDROID_LOG_DEBUG;
	else if (level == RETRO_LOG_WARN) prio = ANDROID_LOG_WARN;
	else if (level == RETRO_LOG_ERROR) prio = ANDROID_LOG_ERROR;

	char buf[512];
	va_list ap;
	va_start(ap, fmt);
	vsnprintf(buf, sizeof(buf), fmt, ap);
	va_end(ap);
	__android_log_print(prio, gActiveConsole == kConsolePs1 ? "PCSX" : gActiveConsole == kConsoleNes ? "FCEUmm" : gActiveConsole == kConsoleSnes ? "Snes9x" : "GenesisPlusGX", "%s", buf);
}

bool EnvironmentCallback(unsigned cmd, void *data)
{
	switch (cmd) {
	case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
		const auto *fmt = static_cast<const enum retro_pixel_format *>(data);
		if (!fmt) return false;
		if (*fmt == RETRO_PIXEL_FORMAT_RGB565 || *fmt == RETRO_PIXEL_FORMAT_XRGB8888 || *fmt == RETRO_PIXEL_FORMAT_0RGB1555) {
			gPixelFormat = *fmt;
			return true;
		}
		return false;
	}
	case RETRO_ENVIRONMENT_GET_CAN_DUPE: {
		if (data) *static_cast<bool *>(data) = true;
		return true;
	}
	case RETRO_ENVIRONMENT_GET_SYSTEM_DIRECTORY: {
		if (data) *static_cast<const char **>(data) = gSystemDir.c_str();
		return true;
	}
	case RETRO_ENVIRONMENT_GET_SAVE_DIRECTORY: {
		if (data) *static_cast<const char **>(data) = gSaveDir.c_str();
		return true;
	}
	case RETRO_ENVIRONMENT_GET_LOG_INTERFACE: {
		if (data) {
			auto *cb = static_cast<struct retro_log_callback *>(data);
			cb->log = CoreLogCallback;
			return true;
		}
		return false;
	}
	case RETRO_ENVIRONMENT_GET_INPUT_BITMASKS: {
		return true;
	}
	case kEnvGetTargetSampleRate: {
		if (data) *static_cast<unsigned *>(data) = 44100u;
		return true;
	}
	case RETRO_ENVIRONMENT_GET_VARIABLE: {
		auto *var = static_cast<struct retro_variable *>(data);
		if (!var || !var->key) return false;

		// CRITICAL libretro spec requirement: always clear var->value before checking key,
		// because cores like Genesis Plus GX reuse the same struct across 50+ calls without resetting value!
		var->value = nullptr;

		if (gActiveConsole == kConsoleGenesis) {
			if (strcmp(var->key, "genesis_plus_gx_region_detect") == 0) {
				var->value = "auto";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_ym2612") == 0) {
				var->value = "mame (ym2612)";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_audio_filter") == 0) {
				var->value = "low-pass";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_sound_output") == 0) {
				var->value = "stereo";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_overscan") == 0) {
				var->value = "disabled";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_aspect_ratio") == 0) {
				var->value = "auto";
				return true;
			}
			if (strcmp(var->key, "genesis_plus_gx_frameskip") == 0) {
				var->value = "disabled";
				return true;
			}
		} else {
			// Nintendo NES (FCEUmm) clean defaults
			if (strcmp(var->key, "fceumm_region") == 0) {
				var->value = "Auto";
				return true;
			}
			if (strcmp(var->key, "fceumm_palette") == 0) {
				var->value = "default";
				return true;
			}
			if (strcmp(var->key, "fceumm_nospritelimit") == 0) {
				var->value = "enabled";
				return true;
			}
			if (strcmp(var->key, "fceumm_turbo_enable") == 0) {
				var->value = "Both";
				return true;
			}
			if (strcmp(var->key, "fceumm_turbo_delay") == 0) {
				var->value = "3";
				return true;
			}
			if (strcmp(var->key, "fceumm_overscan_v_top") == 0 || strcmp(var->key, "fceumm_overscan_v_bottom") == 0) {
				var->value = "8";
				return true;
			}
		}
		return false;
	}
	case RETRO_ENVIRONMENT_GET_VARIABLE_UPDATE: {
		if (data) *static_cast<bool *>(data) = false;
		return true;
	}
	case RETRO_ENVIRONMENT_SET_GEOMETRY: {
		return true;
	}
	case RETRO_ENVIRONMENT_SET_SYSTEM_AV_INFO: {
		if (data) {
			const auto *av = static_cast<const struct retro_system_av_info *>(data);
			if (av->timing.sample_rate > 8000.0)
				gSampleRate = static_cast<int>(av->timing.sample_rate);
			if (av->timing.fps > 10.0)
				gFps = av->timing.fps;
		}
		return true;
	}
	case RETRO_ENVIRONMENT_SET_MESSAGE: {
		if (data) {
			const auto *msg = static_cast<const struct retro_message *>(data);
			if (msg->msg) LOGI("Core msg: %s", msg->msg);
		}
		return true;
	}
	case RETRO_ENVIRONMENT_SET_PERFORMANCE_LEVEL:
	case RETRO_ENVIRONMENT_SET_VARIABLES:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_DISPLAY:
	case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
	case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
	case RETRO_ENVIRONMENT_SET_MEMORY_MAPS:
	case RETRO_ENVIRONMENT_SET_SUPPORT_ACHIEVEMENTS:
	case RETRO_ENVIRONMENT_SET_SERIALIZATION_QUIRKS:
	case RETRO_ENVIRONMENT_SET_DISK_CONTROL_INTERFACE:
	case RETRO_ENVIRONMENT_SET_CONTENT_INFO_OVERRIDE:
	case RETRO_ENVIRONMENT_SET_MINIMUM_AUDIO_LATENCY:
		return true;
	default:
		return false;
	}
}

void VideoRefreshCallback(const void *data, unsigned width, unsigned height, size_t pitch)
{
	if (!data || width == 0 || height == 0)
		return; // Dupe frame — keep previous frame intact

	std::lock_guard<std::mutex> lock(gVideoMutex);
	const size_t pixelCount = static_cast<size_t>(width) * static_cast<size_t>(height);
	if (gVideoFrame.size() != pixelCount) {
		gVideoFrame.resize(pixelCount);
	}
	const auto *srcBytes = static_cast<const uint8_t *>(data);

	if (gPixelFormat == RETRO_PIXEL_FORMAT_RGB565) {
		const size_t rowBytes = static_cast<size_t>(width) * sizeof(uint16_t);
		for (unsigned y = 0; y < height; ++y) {
			memcpy(gVideoFrame.data() + static_cast<size_t>(y) * width,
			       srcBytes + static_cast<size_t>(y) * pitch,
			       rowBytes);
		}
	} else if (gPixelFormat == RETRO_PIXEL_FORMAT_XRGB8888) {
		for (unsigned y = 0; y < height; ++y) {
			const auto *srcRow = reinterpret_cast<const uint32_t *>(srcBytes + static_cast<size_t>(y) * pitch);
			uint16_t *dstRow = gVideoFrame.data() + static_cast<size_t>(y) * width;
			for (unsigned x = 0; x < width; ++x) {
				const uint32_t p = srcRow[x];
				const uint16_t r = static_cast<uint16_t>((p >> 19) & 0x1Fu);
				const uint16_t g = static_cast<uint16_t>((p >> 10) & 0x3Fu);
				const uint16_t b = static_cast<uint16_t>((p >> 3) & 0x1Fu);
				dstRow[x] = static_cast<uint16_t>((r << 11) | (g << 5) | b);
			}
		}
	} else {
		// 0RGB1555 -> RGB565
		for (unsigned y = 0; y < height; ++y) {
			const auto *srcRow = reinterpret_cast<const uint16_t *>(srcBytes + static_cast<size_t>(y) * pitch);
			uint16_t *dstRow = gVideoFrame.data() + static_cast<size_t>(y) * width;
			for (unsigned x = 0; x < width; ++x) {
				const uint16_t p = srcRow[x];
				const uint16_t r = (p >> 10) & 0x1Fu;
				const uint16_t g = ((p >> 5) & 0x1Fu) << 1;
				const uint16_t b = p & 0x1Fu;
				dstRow[x] = static_cast<uint16_t>((r << 11) | (g << 5) | b);
			}
		}
	}
	gVideoWidth = static_cast<int>(width);
	gVideoHeight = static_cast<int>(height);
}

void AudioSampleCallback(int16_t left, int16_t right)
{
	gAudioBuffer.push_back(left);
	gAudioBuffer.push_back(right);
}

size_t AudioSampleBatchCallback(const int16_t *data, size_t frames)
{
	if (data && frames > 0) {
		const size_t samples = frames * 2;
		const size_t oldSize = gAudioBuffer.size();
		gAudioBuffer.resize(oldSize + samples);
		memcpy(gAudioBuffer.data() + oldSize, data, samples * sizeof(int16_t));
	}
	return frames;
}

void InputPollCallback()
{
	// Atomic bitmasks are updated live from touch & hardware gamepad events
}

int16_t InputStateCallback(unsigned port, unsigned device, unsigned /*index*/, unsigned id)
{
	if (port >= 2)
		return 0;
	const unsigned baseDevice = device & RETRO_DEVICE_MASK;
	if (baseDevice != RETRO_DEVICE_JOYPAD)
		return 0;

	const uint32_t mask = gInputMask[port].load(std::memory_order_relaxed);
	if (id == RETRO_DEVICE_ID_JOYPAD_MASK)
		return static_cast<int16_t>(mask & 0xFFFFu);
	if (id < 16)
		return (mask & (1u << id)) ? 1 : 0;
	return 0;
}

std::string JStringToStd(JNIEnv *env, jstring str)
{
	if (!str) return {};
	const char *chars = env->GetStringUTFChars(str, nullptr);
	if (!chars) return {};
	std::string out(chars);
	env->ReleaseStringUTFChars(str, chars);
	return out;
}

void UnloadCoreLocked()
{
	if (gGameLoaded && gCore.unload_game) {
		gCore.unload_game();
		gGameLoaded = false;
	}
	if (gCoreInitialized && gCore.deinit) {
		gCore.deinit();
		gCoreInitialized = false;
	}
	gCore.Close();
	std::lock_guard<std::mutex> vlock(gVideoMutex);
	gVideoFrame.clear();
	gVideoWidth = 0;
	gVideoHeight = 0;
}

} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeLoadRom(
    JNIEnv *env, jclass /*cls*/,
    jint consoleType, jstring jRomPath, jstring jSystemDir, jstring jSaveDir, jboolean sixButton)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);

	UnloadCoreLocked();

	if (consoleType < kConsoleGenesis || consoleType > kConsolePs1) return JNI_FALSE;
	gActiveConsole = consoleType;
	const char *coreSoname = gActiveConsole == kConsolePs1 ? "libcore_ps1.so"
	    : gActiveConsole == kConsoleSnes ? "libcore_snes.so"
	    : gActiveConsole == kConsoleNes ? "libcore_nes.so" : "libcore_genesis.so";
	if (!gCore.Open(coreSoname)) {
		return JNI_FALSE;
	}

	gSystemDir = JStringToStd(env, jSystemDir);
	gSaveDir = JStringToStd(env, jSaveDir);
	const std::string romPath = JStringToStd(env, jRomPath);

	gPixelFormat = RETRO_PIXEL_FORMAT_RGB565;
	gSampleRate = 44100;
	gFps = 60.0;
	gAudioBuffer.reserve(8192);
	gAudioBuffer.clear();
	gInputMask[0].store(0u, std::memory_order_relaxed);
	gInputMask[1].store(0u, std::memory_order_relaxed);

	gCore.set_environment(EnvironmentCallback);
	gCore.set_video_refresh(VideoRefreshCallback);
	gCore.set_audio_sample(AudioSampleCallback);
	gCore.set_audio_sample_batch(AudioSampleBatchCallback);
	gCore.set_input_poll(InputPollCallback);
	gCore.set_input_state(InputStateCallback);

	gCore.init();
	gCoreInitialized = true;

	struct retro_game_info gameInfo {};
	gameInfo.path = romPath.c_str();
	std::vector<uint8_t> romData;
	// PCSX streams disc sectors and resolves tracks relative to the CUE.
	if (gActiveConsole != kConsolePs1) {
		std::ifstream file(romPath, std::ios::binary | std::ios::ate);
		if (!file.is_open()) {
			LOGE("Cannot open ROM file: %s", romPath.c_str());
			UnloadCoreLocked();
			return JNI_FALSE;
		}
		const std::streamsize size = file.tellg();
		if (size <= 0) {
			LOGE("Empty ROM file: %s", romPath.c_str());
			UnloadCoreLocked();
			return JNI_FALSE;
		}
		file.seekg(0, std::ios::beg);
		romData.resize(static_cast<size_t>(size));
		if (!file.read(reinterpret_cast<char *>(romData.data()), size)) {
			LOGE("Failed reading ROM file: %s", romPath.c_str());
			UnloadCoreLocked();
			return JNI_FALSE;
		}
		gameInfo.data = romData.data();
		gameInfo.size = romData.size();
	}

	if (!gCore.load_game(&gameInfo)) {
		LOGE("retro_load_game failed for: %s (core=%s)", romPath.c_str(), coreSoname);
		UnloadCoreLocked();
		return JNI_FALSE;
	}

	gGameLoaded = true;
	if (gActiveConsole == kConsoleGenesis) {
		const unsigned padDev = sixButton ? kMdPad6Button : kMdPad3Button;
		gCore.set_controller_port_device(0, padDev);
		gCore.set_controller_port_device(1, padDev);
	} else {
		gCore.set_controller_port_device(0, RETRO_DEVICE_JOYPAD);
		gCore.set_controller_port_device(1, RETRO_DEVICE_JOYPAD);
	}

	struct retro_system_av_info avInfo {};
	gCore.get_system_av_info(&avInfo);
	if (avInfo.timing.sample_rate > 8000.0)
		gSampleRate = static_cast<int>(avInfo.timing.sample_rate);
	if (avInfo.timing.fps > 10.0)
		gFps = avInfo.timing.fps;

	LOGI("Loaded [%s] %s (%zu bytes) | %d Hz | %.2f FPS",
	     coreSoname, romPath.c_str(), romData.size(), gSampleRate, gFps);
	return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeUnloadRom(JNIEnv * /*env*/, jclass /*cls*/)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	UnloadCoreLocked();
}

JNIEXPORT jint JNICALL
Java_org_retrohub_gens_GensNative_nativeStepFrame(JNIEnv *env, jclass /*cls*/, jshortArray outAudio)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.run)
		return 0;

	gAudioBuffer.clear();
	gCore.run();

	if (!outAudio || gAudioBuffer.empty())
		return 0;

	const jsize cap = env->GetArrayLength(outAudio);
	const jsize count = static_cast<jsize>(std::min<size_t>(gAudioBuffer.size(), static_cast<size_t>(cap)));
	if (count > 0) {
		env->SetShortArrayRegion(outAudio, 0, count, gAudioBuffer.data());
	}
	return count;
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeSetInputMask(JNIEnv * /*env*/, jclass /*cls*/, jint port, jint mask)
{
	if (port >= 0 && port < 2) {
		gInputMask[port].store(static_cast<uint32_t>(mask), std::memory_order_relaxed);
	}
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeSetControllerMode(JNIEnv * /*env*/, jclass /*cls*/, jboolean sixButton)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.set_controller_port_device || gActiveConsole != kConsoleGenesis)
		return;
	const unsigned padDev = sixButton ? kMdPad6Button : kMdPad3Button;
	gCore.set_controller_port_device(0, padDev);
	gCore.set_controller_port_device(1, padDev);
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeReset(JNIEnv * /*env*/, jclass /*cls*/)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (gGameLoaded && gCore.reset)
		gCore.reset();
}

JNIEXPORT jint JNICALL
Java_org_retrohub_gens_GensNative_nativeGetSampleRate(JNIEnv * /*env*/, jclass /*cls*/)
{
	return gSampleRate;
}

JNIEXPORT jdouble JNICALL
Java_org_retrohub_gens_GensNative_nativeGetFps(JNIEnv * /*env*/, jclass /*cls*/)
{
	return gFps;
}

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeSaveState(JNIEnv *env, jclass /*cls*/, jstring jPath)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.serialize_size || !gCore.serialize)
		return JNI_FALSE;

	const size_t size = gCore.serialize_size();
	if (size == 0)
		return JNI_FALSE;

	std::vector<uint8_t> buf(size);
	if (!gCore.serialize(buf.data(), size))
		return JNI_FALSE;

	const std::string path = JStringToStd(env, jPath);
	std::ofstream out(path, std::ios::binary | std::ios::trunc);
	if (!out.is_open())
		return JNI_FALSE;
	out.write(reinterpret_cast<const char *>(buf.data()), static_cast<std::streamsize>(buf.size()));
	return out.good() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeLoadState(JNIEnv *env, jclass /*cls*/, jstring jPath)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.unserialize)
		return JNI_FALSE;

	const std::string path = JStringToStd(env, jPath);
	std::ifstream in(path, std::ios::binary | std::ios::ate);
	if (!in.is_open())
		return JNI_FALSE;

	const std::streamsize size = in.tellg();
	if (size <= 0)
		return JNI_FALSE;
	in.seekg(0, std::ios::beg);
	std::vector<uint8_t> buf(static_cast<size_t>(size));
	if (!in.read(reinterpret_cast<char *>(buf.data()), size))
		return JNI_FALSE;

	return gCore.unserialize(buf.data(), buf.size()) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeSaveSram(JNIEnv *env, jclass /*cls*/, jstring jPath)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.get_memory_size || !gCore.get_memory_data)
		return JNI_FALSE;

	const size_t size = gCore.get_memory_size(RETRO_MEMORY_SAVE_RAM);
	const void *mem = gCore.get_memory_data(RETRO_MEMORY_SAVE_RAM);
	if (!mem || size == 0)
		return JNI_FALSE;

	const std::string path = JStringToStd(env, jPath);
	std::ofstream out(path, std::ios::binary | std::ios::trunc);
	if (!out.is_open())
		return JNI_FALSE;
	out.write(static_cast<const char *>(mem), static_cast<std::streamsize>(size));
	return out.good() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeLoadSram(JNIEnv *env, jclass /*cls*/, jstring jPath)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded || !gCore.get_memory_size || !gCore.get_memory_data)
		return JNI_FALSE;

	const size_t maxSize = gCore.get_memory_size(RETRO_MEMORY_SAVE_RAM);
	void *mem = gCore.get_memory_data(RETRO_MEMORY_SAVE_RAM);
	if (!mem || maxSize == 0)
		return JNI_FALSE;

	const std::string path = JStringToStd(env, jPath);
	std::ifstream in(path, std::ios::binary | std::ios::ate);
	if (!in.is_open())
		return JNI_FALSE;

	const std::streamsize size = in.tellg();
	if (size <= 0)
		return JNI_FALSE;
	in.seekg(0, std::ios::beg);
	const size_t toRead = std::min<size_t>(static_cast<size_t>(size), maxSize);
	in.read(static_cast<char *>(mem), static_cast<std::streamsize>(toRead));
	return in.good() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeSetCrtScanlines(JNIEnv * /*env*/, jclass /*cls*/, jboolean enabled)
{
	gCrtEnabled.store(enabled == JNI_TRUE, std::memory_order_relaxed);
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeGlInit(JNIEnv * /*env*/, jclass /*cls*/)
{
	gens_gl::Init();
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeGlResize(JNIEnv * /*env*/, jclass /*cls*/, jint width, jint height)
{
	gens_gl::Resize(width, height);
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeGlRender(JNIEnv * /*env*/, jclass /*cls*/)
{
	std::lock_guard<std::mutex> lock(gVideoMutex);
	gens_gl::RenderFrame(gVideoFrame.data(), gVideoWidth, gVideoHeight, gCrtEnabled.load(std::memory_order_relaxed));
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeGlDestroy(JNIEnv * /*env*/, jclass /*cls*/)
{
	gens_gl::Destroy();
}

} // extern "C"
