#include <jni.h>
#include <android/log.h>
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

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "GensCore", __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "GensCore", __VA_ARGS__)

namespace {

constexpr unsigned kMdPad3Button = RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_JOYPAD, 0);
constexpr unsigned kMdPad6Button = RETRO_DEVICE_SUBCLASS(RETRO_DEVICE_JOYPAD, 1);

std::mutex gCoreMutex;
std::mutex gVideoMutex;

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
	__android_log_print(prio, "GenesisPlusGX", "%s", buf);
}

bool EnvironmentCallback(unsigned cmd, void *data)
{
	switch (cmd) {
	case RETRO_ENVIRONMENT_SET_PIXEL_FORMAT: {
		const auto *fmt = static_cast<const enum retro_pixel_format *>(data);
		if (fmt && *fmt == RETRO_PIXEL_FORMAT_RGB565)
			return true;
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
	case RETRO_ENVIRONMENT_GET_VARIABLE: {
		auto *var = static_cast<struct retro_variable *>(data);
		if (!var || !var->key) return false;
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
	case RETRO_ENVIRONMENT_SET_PERFORMANCE_LEVEL:
	case RETRO_ENVIRONMENT_SET_VARIABLES:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_INTL:
	case RETRO_ENVIRONMENT_SET_CORE_OPTIONS_V2_INTL:
	case RETRO_ENVIRONMENT_SET_CONTROLLER_INFO:
	case RETRO_ENVIRONMENT_SET_INPUT_DESCRIPTORS:
	case RETRO_ENVIRONMENT_SET_MEMORY_MAPS:
	case RETRO_ENVIRONMENT_SET_SUPPORT_ACHIEVEMENTS:
	case RETRO_ENVIRONMENT_SET_SERIALIZATION_QUIRKS:
	case RETRO_ENVIRONMENT_SET_DISK_CONTROL_INTERFACE:
	case RETRO_ENVIRONMENT_SET_CONTENT_INFO_OVERRIDE:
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
	const size_t rowBytes = static_cast<size_t>(width) * sizeof(uint16_t);
	for (unsigned y = 0; y < height; ++y) {
		memcpy(gVideoFrame.data() + static_cast<size_t>(y) * width,
		       srcBytes + static_cast<size_t>(y) * pitch,
		       rowBytes);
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

} // namespace

extern "C" {

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeLoadRom(JNIEnv *env, jclass /*cls*/, jstring jRomPath, jstring jSystemDir, jstring jSaveDir, jboolean sixButton)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);

	if (gGameLoaded) {
		retro_unload_game();
		gGameLoaded = false;
	}
	if (gCoreInitialized) {
		retro_deinit();
		gCoreInitialized = false;
	}

	gSystemDir = JStringToStd(env, jSystemDir);
	gSaveDir = JStringToStd(env, jSaveDir);
	const std::string romPath = JStringToStd(env, jRomPath);

	gAudioBuffer.reserve(8192);
	gAudioBuffer.clear();
	gInputMask[0].store(0u, std::memory_order_relaxed);
	gInputMask[1].store(0u, std::memory_order_relaxed);

	retro_set_environment(EnvironmentCallback);
	retro_set_video_refresh(VideoRefreshCallback);
	retro_set_audio_sample(AudioSampleCallback);
	retro_set_audio_sample_batch(AudioSampleBatchCallback);
	retro_set_input_poll(InputPollCallback);
	retro_set_input_state(InputStateCallback);

	retro_init();
	gCoreInitialized = true;

	// Read ROM into memory too so libretro has both path and buffer
	std::ifstream file(romPath, std::ios::binary | std::ios::ate);
	if (!file.is_open()) {
		LOGE("Cannot open ROM file: %s", romPath.c_str());
		return JNI_FALSE;
	}
	const std::streamsize size = file.tellg();
	if (size <= 0) {
		LOGE("Empty ROM file: %s", romPath.c_str());
		return JNI_FALSE;
	}
	file.seekg(0, std::ios::beg);
	std::vector<uint8_t> romData(static_cast<size_t>(size));
	if (!file.read(reinterpret_cast<char *>(romData.data()), size)) {
		LOGE("Failed reading ROM file: %s", romPath.c_str());
		return JNI_FALSE;
	}

	struct retro_game_info gameInfo {};
	gameInfo.path = romPath.c_str();
	gameInfo.data = romData.data();
	gameInfo.size = romData.size();
	gameInfo.meta = nullptr;

	if (!retro_load_game(&gameInfo)) {
		LOGE("retro_load_game failed for: %s", romPath.c_str());
		retro_deinit();
		gCoreInitialized = false;
		return JNI_FALSE;
	}

	gGameLoaded = true;
	const unsigned padDev = sixButton ? kMdPad6Button : kMdPad3Button;
	retro_set_controller_port_device(0, padDev);
	retro_set_controller_port_device(1, padDev);

	struct retro_system_av_info avInfo {};
	retro_get_system_av_info(&avInfo);
	if (avInfo.timing.sample_rate > 8000.0)
		gSampleRate = static_cast<int>(avInfo.timing.sample_rate);
	if (avInfo.timing.fps > 10.0)
		gFps = avInfo.timing.fps;

	LOGI("Loaded ROM %s (%zu bytes) | %d Hz | %.2f FPS | %s",
	     romPath.c_str(), romData.size(), gSampleRate, gFps,
	     sixButton ? "6-button" : "3-button");
	return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeUnloadRom(JNIEnv * /*env*/, jclass /*cls*/)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (gGameLoaded) {
		retro_unload_game();
		gGameLoaded = false;
	}
	if (gCoreInitialized) {
		retro_deinit();
		gCoreInitialized = false;
	}
	std::lock_guard<std::mutex> vlock(gVideoMutex);
	gVideoFrame.clear();
	gVideoWidth = 0;
	gVideoHeight = 0;
}

JNIEXPORT jint JNICALL
Java_org_retrohub_gens_GensNative_nativeStepFrame(JNIEnv *env, jclass /*cls*/, jshortArray outAudio)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded)
		return 0;

	gAudioBuffer.clear();
	retro_run();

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
	if (!gGameLoaded)
		return;
	const unsigned padDev = sixButton ? kMdPad6Button : kMdPad3Button;
	retro_set_controller_port_device(0, padDev);
	retro_set_controller_port_device(1, padDev);
}

JNIEXPORT void JNICALL
Java_org_retrohub_gens_GensNative_nativeReset(JNIEnv * /*env*/, jclass /*cls*/)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (gGameLoaded)
		retro_reset();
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
	if (!gGameLoaded)
		return JNI_FALSE;

	const size_t size = retro_serialize_size();
	if (size == 0)
		return JNI_FALSE;

	std::vector<uint8_t> buf(size);
	if (!retro_serialize(buf.data(), size))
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
	if (!gGameLoaded)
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

	return retro_unserialize(buf.data(), buf.size()) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_org_retrohub_gens_GensNative_nativeSaveSram(JNIEnv *env, jclass /*cls*/, jstring jPath)
{
	std::lock_guard<std::mutex> lock(gCoreMutex);
	if (!gGameLoaded)
		return JNI_FALSE;

	const size_t size = retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
	const void *mem = retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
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
	if (!gGameLoaded)
		return JNI_FALSE;

	const size_t maxSize = retro_get_memory_size(RETRO_MEMORY_SAVE_RAM);
	void *mem = retro_get_memory_data(RETRO_MEMORY_SAVE_RAM);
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
