package org.retrohub.gens;

import android.app.Activity;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Toast;

import java.io.File;

/**
 * Unified native fullscreen gameplay activity for Sega Genesis (Genesis Plus GX)
 * and Nintendo NES (FCEUmm). Drives low-latency AudioTrack and OpenGL ES 2.0 on demand.
 */
public class GensGameActivity extends Activity {
	public static final String EXTRA_ROM_PATH = "gens_rom_path";
	public static final String EXTRA_CONSOLE_TYPE = "gens_console_type";
	public static final String PREFS_NAME = "gens_native_prefs";
	public static final String KEY_SIX_BUTTON = "six_button_pad";
	public static final String KEY_CRT_SCANLINES = "crt_scanlines";
	public static final String KEY_LAST_CONSOLE = "last_console_tab";

	private GensGLSurfaceView glView;
	private GamepadOverlayView gamepadOverlay;
	private View quickMenuBar;
	private Button btnPause;
	private Button btnSlot;
	private Button btnCrt;
	private Button btnPadMode;

	private RomManager romManager;
	private File romFile;
	private File sramFile;
	private int consoleType = GensNative.CONSOLE_GENESIS;

	private volatile boolean running = false;
	private volatile boolean paused = false;
	private boolean crtEnabled = false;
	private boolean sixButtonMode = true;
	private int currentSlot = 1;

	private int touchMask = 0;
	private int hardwareKeyMask = 0;
	private int hardwareAxisMask = 0;

	private Thread emuThread;
	private AudioTrack audioTrack;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			getWindow().getAttributes().layoutInDisplayCutoutMode =
				WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
		}
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

		setContentView(R.layout.activity_game);
		applyImmersiveFullscreen();

		String romPath = getIntent() != null ? getIntent().getStringExtra(EXTRA_ROM_PATH) : null;
		consoleType = getIntent() != null
			? getIntent().getIntExtra(EXTRA_CONSOLE_TYPE, GensNative.CONSOLE_GENESIS)
			: GensNative.CONSOLE_GENESIS;

		if (romPath == null || !new File(romPath).exists()) {
			Toast.makeText(this, "No se encontró el archivo ROM", Toast.LENGTH_SHORT).show();
			finish();
			return;
		}

		romManager = new RomManager(this);
		romFile = new File(romPath);
		sramFile = romManager.getSramFile(consoleType, romFile);

		SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
		sixButtonMode = prefs.getBoolean(KEY_SIX_BUTTON, true);
		crtEnabled = prefs.getBoolean(KEY_CRT_SCANLINES, false);

		glView = findViewById(R.id.gens_gl_view);
		gamepadOverlay = findViewById(R.id.gamepad_overlay);
		quickMenuBar = findViewById(R.id.quick_menu_bar);
		btnPause = findViewById(R.id.btn_pause);
		btnSlot = findViewById(R.id.btn_slot);
		btnCrt = findViewById(R.id.btn_crt);
		btnPadMode = findViewById(R.id.btn_pad_mode);

		gamepadOverlay.setConsoleType(consoleType);
		gamepadOverlay.setSixButtonMode(sixButtonMode);
		gamepadOverlay.setInputListener(mask -> {
			touchMask = mask;
			pushCombinedInput();
		});

		btnPadMode.setVisibility(consoleType == GensNative.CONSOLE_GENESIS ? View.VISIBLE : View.GONE);
		setupQuickMenuButtons(prefs);

		boolean loaded = GensNative.nativeLoadRom(
			consoleType,
			romFile.getAbsolutePath(),
			romManager.getSystemDir().getAbsolutePath(),
			romManager.getSavesDir(consoleType).getAbsolutePath(),
			sixButtonMode
		);
		if (!loaded) {
			Toast.makeText(this, "No se pudo iniciar la ROM: " + romFile.getName(), Toast.LENGTH_LONG).show();
			finish();
			return;
		}

		if (sramFile.exists()) {
			GensNative.nativeLoadSram(sramFile.getAbsolutePath());
		}
		GensNative.nativeSetCrtScanlines(crtEnabled);

		updateToolbarLabels();
		startEmulationLoop();
	}

	private void setupQuickMenuButtons(SharedPreferences prefs) {
		findViewById(R.id.btn_quick_menu_toggle).setOnClickListener(v -> {
			boolean show = quickMenuBar.getVisibility() != View.VISIBLE;
			quickMenuBar.setVisibility(show ? View.VISIBLE : View.GONE);
		});

		btnPause.setOnClickListener(v -> {
			paused = !paused;
			updateAudioPauseState();
			updateToolbarLabels();
			if (!paused) {
				quickMenuBar.setVisibility(View.GONE);
			}
		});

		btnSlot.setOnClickListener(v -> {
			currentSlot = (currentSlot % 3) + 1;
			updateToolbarLabels();
			Toast.makeText(this, "Slot de guardado " + currentSlot, Toast.LENGTH_SHORT).show();
		});

		findViewById(R.id.btn_save_state).setOnClickListener(v -> {
			File stateFile = romManager.getStateFile(consoleType, romFile, currentSlot);
			boolean ok = GensNative.nativeSaveState(stateFile.getAbsolutePath());
			Toast.makeText(this, ok ? "💾 Guardado en Slot " + currentSlot : "Error al guardar estado", Toast.LENGTH_SHORT).show();
			quickMenuBar.setVisibility(View.GONE);
		});

		findViewById(R.id.btn_load_state).setOnClickListener(v -> {
			File stateFile = romManager.getStateFile(consoleType, romFile, currentSlot);
			if (!stateFile.exists()) {
				Toast.makeText(this, "No hay partida guardada en Slot " + currentSlot, Toast.LENGTH_SHORT).show();
				return;
			}
			boolean ok = GensNative.nativeLoadState(stateFile.getAbsolutePath());
			Toast.makeText(this, ok ? "📂 Cargado Slot " + currentSlot : "Error al cargar estado", Toast.LENGTH_SHORT).show();
			quickMenuBar.setVisibility(View.GONE);
		});

		btnCrt.setOnClickListener(v -> {
			crtEnabled = !crtEnabled;
			prefs.edit().putBoolean(KEY_CRT_SCANLINES, crtEnabled).apply();
			GensNative.nativeSetCrtScanlines(crtEnabled);
			glView.requestRender();
			updateToolbarLabels();
		});

		btnPadMode.setOnClickListener(v -> {
			sixButtonMode = !sixButtonMode;
			prefs.edit().putBoolean(KEY_SIX_BUTTON, sixButtonMode).apply();
			gamepadOverlay.setSixButtonMode(sixButtonMode);
			GensNative.nativeSetControllerMode(sixButtonMode);
			updateToolbarLabels();
			Toast.makeText(this, sixButtonMode ? "Mando 6 Botones (A/B/C/X/Y/Z)" : "Mando Clásico 3 Botones (A/B/C)", Toast.LENGTH_SHORT).show();
		});

		findViewById(R.id.btn_reset).setOnClickListener(v -> {
			GensNative.nativeReset();
			paused = false;
			updateAudioPauseState();
			updateToolbarLabels();
			quickMenuBar.setVisibility(View.GONE);
			Toast.makeText(this, "🔄 Consola reiniciada", Toast.LENGTH_SHORT).show();
		});

		findViewById(R.id.btn_exit).setOnClickListener(v -> finish());
	}

	private void updateToolbarLabels() {
		btnPause.setText(paused ? "▶️ Seguir" : "⏸️ Pausa");
		btnSlot.setText("Slot " + currentSlot);
		btnCrt.setText(crtEnabled ? "📺 CRT: ON" : "📺 CRT: OFF");
		btnPadMode.setText(sixButtonMode ? "🎮 6B" : "🎮 3B");
	}

	private void pushCombinedInput() {
		GensNative.nativeSetInputMask(0, touchMask | hardwareKeyMask | hardwareAxisMask);
	}

	private AudioTrack createLowLatencyAudioTrack(int sampleRate) {
		try {
			int minBufBytes = AudioTrack.getMinBufferSize(
				sampleRate,
				AudioFormat.CHANNEL_OUT_STEREO,
				AudioFormat.ENCODING_PCM_16BIT
			);
			if (minBufBytes <= 0) {
				minBufBytes = 4096;
			}
			int frameBytes = (sampleRate / 60) * 4;
			int bufferBytes = Math.max(minBufBytes, frameBytes * 3);

			AudioTrack track;
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
				AudioAttributes attrs = new AudioAttributes.Builder()
					.setUsage(AudioAttributes.USAGE_GAME)
					.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
					.build();
				AudioFormat fmt = new AudioFormat.Builder()
					.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
					.setSampleRate(sampleRate)
					.setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
					.build();
				track = new AudioTrack.Builder()
					.setAudioAttributes(attrs)
					.setAudioFormat(fmt)
					.setBufferSizeInBytes(bufferBytes)
					.setTransferMode(AudioTrack.MODE_STREAM)
					.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
					.build();
			} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				AudioAttributes attrs = new AudioAttributes.Builder()
					.setUsage(AudioAttributes.USAGE_GAME)
					.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
					.build();
				AudioFormat fmt = new AudioFormat.Builder()
					.setEncoding(AudioFormat.ENCODING_PCM_16BIT)
					.setSampleRate(sampleRate)
					.setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
					.build();
				track = new AudioTrack.Builder()
					.setAudioAttributes(attrs)
					.setAudioFormat(fmt)
					.setBufferSizeInBytes(bufferBytes)
					.setTransferMode(AudioTrack.MODE_STREAM)
					.build();
			} else {
				//noinspection deprecation
				track = new AudioTrack(
					AudioManager.STREAM_MUSIC,
					sampleRate,
					AudioFormat.CHANNEL_OUT_STEREO,
					AudioFormat.ENCODING_PCM_16BIT,
					bufferBytes,
					AudioTrack.MODE_STREAM
				);
			}
			if (track.getState() == AudioTrack.STATE_INITIALIZED) {
				return track;
			}
			track.release();
		} catch (Exception ignored) {
		}
		return null;
	}

	private void startEmulationLoop() {
		int sampleRate = Math.max(22050, GensNative.nativeGetSampleRate());
		double fps = GensNative.nativeGetFps();
		final long frameNs = (long) (1_000_000_000.0 / (fps > 10.0 ? fps : 60.0));

		audioTrack = createLowLatencyAudioTrack(sampleRate);
		if (audioTrack != null) {
			audioTrack.play();
		}

		running = true;
		emuThread = new Thread(() -> {
			Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO);
			short[] pcm = new short[4096];
			int frameCounter = 0;
			long nextFrameTime = System.nanoTime();

			while (running) {
				if (paused) {
					nextFrameTime = System.nanoTime();
					try {
						Thread.sleep(20);
					} catch (InterruptedException ignored) {
						break;
					}
					continue;
				}

				int sampleCount = GensNative.nativeStepFrame(pcm);
				glView.requestRender();

				if (sampleCount > 0 && audioTrack != null) {
					audioTrack.write(pcm, 0, sampleCount);
				} else {
					// Fallback nanosecond frame pacer if no audio samples or AudioTrack unavailable
					nextFrameTime += frameNs;
					long sleepNs = nextFrameTime - System.nanoTime();
					if (sleepNs > 1_000_000L) {
						try {
							Thread.sleep(sleepNs / 1_000_000L, (int) (sleepNs % 1_000_000L));
						} catch (InterruptedException ignored) {
							break;
						}
					} else if (sleepNs < -frameNs * 4L) {
						nextFrameTime = System.nanoTime();
					}
				}

				frameCounter++;
				if (frameCounter >= 900) {
					frameCounter = 0;
					GensNative.nativeSaveSram(sramFile.getAbsolutePath());
				}
			}
		}, "RetroEmuThread");
		emuThread.start();
	}

	private void updateAudioPauseState() {
		AudioTrack track = audioTrack;
		if (track == null) return;
		try {
			if (paused) {
				track.pause();
				track.flush();
			} else {
				track.play();
			}
		} catch (IllegalStateException ignored) {
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		applyImmersiveFullscreen();
		if (glView != null) glView.onResume();
		paused = false;
		updateAudioPauseState();
		if (btnPause != null) updateToolbarLabels();
	}

	@Override
	protected void onPause() {
		paused = true;
		updateAudioPauseState();
		if (sramFile != null) {
			GensNative.nativeSaveSram(sramFile.getAbsolutePath());
		}
		if (glView != null) glView.onPause();
		super.onPause();
	}

	@Override
	protected void onDestroy() {
		running = false;
		if (emuThread != null) {
			try {
				emuThread.join(1000);
			} catch (InterruptedException ignored) {
			}
			emuThread = null;
		}
		if (audioTrack != null) {
			try {
				audioTrack.stop();
				audioTrack.release();
			} catch (Exception ignored) {
			}
			audioTrack = null;
		}
		if (sramFile != null) {
			GensNative.nativeSaveSram(sramFile.getAbsolutePath());
		}
		GensNative.nativeUnloadRom();
		super.onDestroy();
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus) {
			applyImmersiveFullscreen();
		}
	}

	private void applyImmersiveFullscreen() {
		View decor = getWindow().getDecorView();
		//noinspection deprecation
		decor.setSystemUiVisibility(
			View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
				| View.SYSTEM_UI_FLAG_FULLSCREEN
				| View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
				| View.SYSTEM_UI_FLAG_LAYOUT_STABLE
				| View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
				| View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
		);
	}

	// Physical Bluetooth / USB Gamepad support for both Genesis & NES
	private int mapHardwareKey(int keyCode) {
		if (consoleType == GensNative.CONSOLE_PS1) {
			if (keyCode == KeyEvent.KEYCODE_BUTTON_L2) return GensNative.BTN_L2;
			if (keyCode == KeyEvent.KEYCODE_BUTTON_R2) return GensNative.BTN_R2;
		}
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP:    return GensNative.BTN_UP;
			case KeyEvent.KEYCODE_DPAD_DOWN:  return GensNative.BTN_DOWN;
			case KeyEvent.KEYCODE_DPAD_LEFT:  return GensNative.BTN_LEFT;
			case KeyEvent.KEYCODE_DPAD_RIGHT: return GensNative.BTN_RIGHT;
			case KeyEvent.KEYCODE_BUTTON_X:   return GensNative.BTN_A; // Genesis A / NES Turbo B
			case KeyEvent.KEYCODE_BUTTON_A:   return GensNative.BTN_B; // Genesis B / NES B
			case KeyEvent.KEYCODE_BUTTON_B:   return GensNative.BTN_C; // Genesis C / NES A
			case KeyEvent.KEYCODE_BUTTON_Y:   return GensNative.BTN_Y; // Genesis Y / NES Turbo A
			case KeyEvent.KEYCODE_BUTTON_L1:  return GensNative.BTN_X; // Genesis X
			case KeyEvent.KEYCODE_BUTTON_R1:  return GensNative.BTN_Z; // Genesis Z
			case KeyEvent.KEYCODE_BUTTON_START:  return GensNative.BTN_START;
			case KeyEvent.KEYCODE_BUTTON_SELECT: return GensNative.BTN_MODE;
			default: return 0;
		}
	}

	@Override
	public boolean onKeyDown(int keyCode, KeyEvent event) {
		int bit = mapHardwareKey(keyCode);
		if (bit != 0) {
			hardwareKeyMask |= bit;
			pushCombinedInput();
			return true;
		}
		if (keyCode == KeyEvent.KEYCODE_BACK) {
			boolean show = quickMenuBar.getVisibility() != View.VISIBLE;
			quickMenuBar.setVisibility(show ? View.VISIBLE : View.GONE);
			return true;
		}
		return super.onKeyDown(keyCode, event);
	}

	@Override
	public boolean onKeyUp(int keyCode, KeyEvent event) {
		int bit = mapHardwareKey(keyCode);
		if (bit != 0) {
			hardwareKeyMask &= ~bit;
			pushCombinedInput();
			return true;
		}
		return super.onKeyUp(keyCode, event);
	}

	@Override
	public boolean onGenericMotionEvent(MotionEvent event) {
		if ((event.getSource() & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
			&& event.getAction() == MotionEvent.ACTION_MOVE) {
			float x = event.getAxisValue(MotionEvent.AXIS_HAT_X);
			float y = event.getAxisValue(MotionEvent.AXIS_HAT_Y);
			if (Math.abs(x) < 0.25f) x = event.getAxisValue(MotionEvent.AXIS_X);
			if (Math.abs(y) < 0.25f) y = event.getAxisValue(MotionEvent.AXIS_Y);

			int mask = 0;
			if (x < -0.45f) mask |= GensNative.BTN_LEFT;
			else if (x > 0.45f) mask |= GensNative.BTN_RIGHT;
			if (y < -0.45f) mask |= GensNative.BTN_UP;
			else if (y > 0.45f) mask |= GensNative.BTN_DOWN;

			if (mask != hardwareAxisMask) {
				hardwareAxisMask = mask;
				pushCombinedInput();
			}
			return true;
		}
		return super.onGenericMotionEvent(event);
	}
}
