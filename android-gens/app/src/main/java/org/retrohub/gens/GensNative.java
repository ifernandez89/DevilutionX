package org.retrohub.gens;

/**
 * Unified JNI bridge to native libretro cores (Genesis Plus GX & FCEUmm NES)
 * and OpenGL ES 2.0 renderer.
 */
public final class GensNative {
	static {
		System.loadLibrary("gens_native");
	}

	public static final int CONSOLE_GENESIS = 0;
	public static final int CONSOLE_NES     = 1;
	public static final int CONSOLE_SNES = 2;
	public static final int CONSOLE_PS1 = 3;

	// Standard libretro joypad bit positions shared across cores
	// Sega Genesis (RETRO_DEVICE_MDPAD_6B):
	public static final int BTN_B     = 1 << 0;  // RETRO_DEVICE_ID_JOYPAD_B      -> Genesis B / NES B
	public static final int BTN_A     = 1 << 1;  // RETRO_DEVICE_ID_JOYPAD_Y      -> Genesis A / NES Turbo B
	public static final int BTN_MODE  = 1 << 2;  // RETRO_DEVICE_ID_JOYPAD_SELECT -> Genesis MODE / NES SELECT
	public static final int BTN_START = 1 << 3;  // RETRO_DEVICE_ID_JOYPAD_START  -> START
	public static final int BTN_UP    = 1 << 4;  // UP
	public static final int BTN_DOWN  = 1 << 5;  // DOWN
	public static final int BTN_LEFT  = 1 << 6;  // LEFT
	public static final int BTN_RIGHT = 1 << 7;  // RIGHT
	public static final int BTN_C     = 1 << 8;  // RETRO_DEVICE_ID_JOYPAD_A      -> Genesis C / NES A
	public static final int BTN_Y     = 1 << 9;  // RETRO_DEVICE_ID_JOYPAD_X      -> Genesis Y / NES Turbo A
	public static final int BTN_X     = 1 << 10; // RETRO_DEVICE_ID_JOYPAD_L      -> Genesis X
	public static final int BTN_Z     = 1 << 11; // RETRO_DEVICE_ID_JOYPAD_R      -> Genesis Z

	// Explicit NES aliases for readability
	public static final int BTN_L2 = 1 << 12;
	public static final int BTN_R2 = 1 << 13;
	public static final int NES_B      = BTN_B;
	public static final int NES_A      = BTN_C;
	public static final int NES_TB     = BTN_A;
	public static final int NES_TA     = BTN_Y;
	public static final int NES_SELECT = BTN_MODE;
	public static final int NES_START  = BTN_START;

	private GensNative() { }

	public static native boolean nativeLoadRom(int consoleType, String romPath, String systemDir, String saveDir, boolean sixButton);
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
