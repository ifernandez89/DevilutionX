package org.retrohub.gens;

/**
 * JNI bridge to native Genesis Plus GX libretro core and OpenGL ES 2.0 renderer.
 */
public final class GensNative {
	static {
		System.loadLibrary("gens_native");
	}

	// Exact libretro Genesis Plus GX 6-button joypad bitmask constants
	// Matches libretro/libretro.c (RETRO_DEVICE_MDPAD_6B)
	public static final int BTN_B     = 1 << 0;  // RETRO_DEVICE_ID_JOYPAD_B      -> Sega B
	public static final int BTN_A     = 1 << 1;  // RETRO_DEVICE_ID_JOYPAD_Y      -> Sega A
	public static final int BTN_MODE  = 1 << 2;  // RETRO_DEVICE_ID_JOYPAD_SELECT -> Sega MODE
	public static final int BTN_START = 1 << 3;  // RETRO_DEVICE_ID_JOYPAD_START  -> Sega START
	public static final int BTN_UP    = 1 << 4;  // RETRO_DEVICE_ID_JOYPAD_UP
	public static final int BTN_DOWN  = 1 << 5;  // RETRO_DEVICE_ID_JOYPAD_DOWN
	public static final int BTN_LEFT  = 1 << 6;  // RETRO_DEVICE_ID_JOYPAD_LEFT
	public static final int BTN_RIGHT = 1 << 7;  // RETRO_DEVICE_ID_JOYPAD_RIGHT
	public static final int BTN_C     = 1 << 8;  // RETRO_DEVICE_ID_JOYPAD_A      -> Sega C
	public static final int BTN_Y     = 1 << 9;  // RETRO_DEVICE_ID_JOYPAD_X      -> Sega Y
	public static final int BTN_X     = 1 << 10; // RETRO_DEVICE_ID_JOYPAD_L      -> Sega X
	public static final int BTN_Z     = 1 << 11; // RETRO_DEVICE_ID_JOYPAD_R      -> Sega Z

	private GensNative() { }

	public static native boolean nativeLoadRom(String romPath, String systemDir, String saveDir, boolean sixButton);
	public static native void nativeUnloadRom();
	public static native int nativeStepFrame(short[] outAudio);
	public static native void nativeSetInputMask(int port, int mask);
	public static native void nativeSetControllerMode(boolean sixButton);
	public static native void nativeReset();
	public static native int nativeGetSampleRate();
	public static native double nativeGetFps();

	public static native boolean nativeSaveState(String path);
	public static native boolean nativeLoadState(String path);
	public static native boolean nativeSaveSram(String path);
	public static native boolean nativeLoadSram(String path);

	public static native void nativeSetCrtScanlines(boolean enabled);
	public static native void nativeGlInit();
	public static native void nativeGlResize(int width, int height);
	public static native void nativeGlRender();
	public static native void nativeGlDestroy();
}
