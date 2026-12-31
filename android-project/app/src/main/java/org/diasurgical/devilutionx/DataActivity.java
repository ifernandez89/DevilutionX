package org.diasurgical.devilutionx;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DataActivity extends Activity {
	public static final String EXTRA_OPEN_MANAGER = "nightmare_open_manager";
	public static final String EXTRA_AUTO_PICKER = "nightmare_auto_picker";

	private static final int IMPORT_REQUEST_CODE = 0xD1AB70;
	private static final String PREFS_NAME = "nightmare_launcher_prefs";
	private static final String KEY_AUTO_LAUNCH = "auto_launch_game";
	private static final String TV_STUB_PACKAGE = "com.android.tv.frameworkpackagestubs";

	private ExternalFilesManager fileManager;
	private DownloadReceiver mReceiver;
	private boolean isDownloadingSpawn = false;
	private boolean isDownloadingTranslation = false;
	private boolean isDownloadingFonts = false;
	private int pendingDownloads = 0;
	private boolean autoLaunchedOnce = false;
	private boolean autoPickerTriggered = false;

	private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private AlertDialog progressDialog;
	private ProgressBar progressBar;
	private TextView progressMessage;

	private Button playButton;
	private Button modeHellfireBtn;
	private Button modeDiabloBtn;
	private TextView statusBaseMpq;
	private TextView statusHellfireMpq;
	private TextView statusStash;
	private TextView statusSaves;
	private TextView statusWarning;
	private TextView storagePathText;
	private CheckBox autoLaunchCheck;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		fileManager = new ExternalFilesManager(this);

		boolean openManager = getIntent() != null && getIntent().getBooleanExtra(EXTRA_OPEN_MANAGER, false);
		boolean autoPicker = getIntent() != null && getIntent().getBooleanExtra(EXTRA_AUTO_PICKER, false);

		SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
		boolean autoLaunch = prefs.getBoolean(KEY_AUTO_LAUNCH, false);

		if (autoLaunch && !openManager && !autoPicker && !isMissingGameData()
				&& (!fileManager.isHellfireMode() || fileManager.getMissingHellfireMpqs().isEmpty())) {
			autoLaunchedOnce = true;
			launchGameActivity();
			return;
		}

		setContentView(R.layout.activity_data);

		playButton = findViewById(R.id.play_button);
		modeHellfireBtn = findViewById(R.id.mode_hellfire_btn);
		modeDiabloBtn = findViewById(R.id.mode_diablo_btn);
		statusBaseMpq = findViewById(R.id.status_base_mpq);
		statusHellfireMpq = findViewById(R.id.status_hellfire_mpq);
		statusStash = findViewById(R.id.status_stash);
		statusSaves = findViewById(R.id.status_saves);
		statusWarning = findViewById(R.id.status_warning);
		storagePathText = findViewById(R.id.storage_path_text);
		autoLaunchCheck = findViewById(R.id.auto_launch_checkbox);

		autoLaunchCheck.setChecked(autoLaunch);
		autoLaunchCheck.setOnCheckedChangeListener((btn, checked) ->
			prefs.edit().putBoolean(KEY_AUTO_LAUNCH, checked).apply()
		);

		storagePathText.setText("Carpeta de datos: " + fileManager.getExternalFilesDirectory());

		boolean isTelevision = getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK);
		if (isTelevision) {
			findViewById(R.id.gamepad_text).setVisibility(View.VISIBLE);
			findViewById(R.id.gamepad_icon).setVisibility(View.VISIBLE);
		}

		refreshStatusUI();

		if (autoPicker && !autoPickerTriggered) {
			autoPickerTriggered = true;
			mainHandler.post(this::openSystemFilePicker);
		}
	}

	@Override
	protected void onResume() {
		super.onResume();
		if (autoLaunchedOnce) {
			return;
		}
		fileManager = new ExternalFilesManager(this);
		refreshStatusUI();
	}

	@Override
	protected void onDestroy() {
		if (mReceiver != null) {
			try {
				unregisterReceiver(mReceiver);
			} catch (IllegalArgumentException ignored) {
			}
		}
		dismissProgressDialog();
		ioExecutor.shutdownNow();
		super.onDestroy();
	}

	private void refreshStatusUI() {
		if (statusBaseMpq == null) {
			return;
		}

		File diabdat = fileManager.findFileIgnoreCase("diabdat.mpq");
		File spawn = fileManager.findFileIgnoreCase("spawn.mpq");
		boolean hasBase = (diabdat != null && diabdat.length() > 0) || (spawn != null && spawn.length() > 0);

		if (diabdat != null && diabdat.length() > 0) {
			statusBaseMpq.setText("✅ Diablo Base: " + diabdat.getName() + " (" + ExternalFilesManager.formatBytes(diabdat.length()) + ")");
			statusBaseMpq.setTextColor(Color.parseColor("#FFA5D6A7"));
		} else if (spawn != null && spawn.length() > 0) {
			statusBaseMpq.setText("✅ Modo Demo: " + spawn.getName() + " (" + ExternalFilesManager.formatBytes(spawn.length()) + ")");
			statusBaseMpq.setTextColor(Color.parseColor("#FFFFE082"));
		} else {
			statusBaseMpq.setText("❌ Diablo Base: falta diabdat.mpq (o spawn.mpq)");
			statusBaseMpq.setTextColor(Color.parseColor("#FFEF9A9A"));
		}

		// Hellfire 4-MPQ status
		List<String> presentHf = new ArrayList<>();
		List<String> missingHf = new ArrayList<>();
		for (String req : ExternalFilesManager.REQUIRED_HELLFIRE_MPQS) {
			if (fileManager.hasFileIgnoreCase(req)) {
				presentHf.add(req);
			} else {
				missingHf.add(req);
			}
		}
		if (missingHf.isEmpty()) {
			statusHellfireMpq.setText("✅ Hellfire completo (4/4): hellfire, hfmonk, hfmusic, hfvoice");
			statusHellfireMpq.setTextColor(Color.parseColor("#FFA5D6A7"));
		} else if (presentHf.isEmpty()) {
			statusHellfireMpq.setText("⚪ Hellfire (0/4): no instalado (opcional para Diablo 1, obligatorio para .hsv)");
			statusHellfireMpq.setTextColor(Color.parseColor("#FFB3A38C"));
		} else {
			statusHellfireMpq.setText("⚠️ Hellfire incompleto (" + presentHf.size() + "/4) — faltan: " + joinList(missingHf, ", "));
			statusHellfireMpq.setTextColor(Color.parseColor("#FFFFB74D"));
		}

		// Stash & Hero saves status
		List<String> stashes = new ArrayList<>();
		List<String> heroes = new ArrayList<>();
		boolean hasAnyHsv = false;
		for (File f : fileManager.listAllFiles()) {
			String low = f.getName().toLowerCase(Locale.ROOT);
			if (low.endsWith(".hsv")) {
				hasAnyHsv = true;
			}
			if (low.equals("stash.hsv") || low.equals("stash.sv")) {
				stashes.add(f.getName() + " (" + ExternalFilesManager.formatBytes(f.length()) + ")");
			} else if ((low.endsWith(".hsv") || low.endsWith(".sv")) && !low.startsWith("stash")) {
				heroes.add(f.getName() + " (" + ExternalFilesManager.formatBytes(f.length()) + ")");
			}
		}

		if (stashes.isEmpty()) {
			statusStash.setText("⚪ Alijo Compartido: sin stash.hsv / stash.sv cargado");
			statusStash.setTextColor(Color.parseColor("#FFB3A38C"));
		} else {
			statusStash.setText("✅ Alijo Compartido: " + joinList(stashes, ", "));
			statusStash.setTextColor(Color.parseColor("#FFA5D6A7"));
		}

		if (heroes.isEmpty()) {
			statusSaves.setText("⚪ Personajes: sin partidas guardadas (.hsv / .sv)");
			statusSaves.setTextColor(Color.parseColor("#FFB3A38C"));
		} else {
			statusSaves.setText("✅ Personajes (" + heroes.size() + "): " + joinList(heroes, ", "));
			statusSaves.setTextColor(Color.parseColor("#FFA5D6A7"));
		}

		// Actionable warning if .hsv files are installed without all 4 Hellfire MPQs
		if (hasAnyHsv && !missingHf.isEmpty()) {
			statusWarning.setVisibility(View.VISIBLE);
			statusWarning.setText("⚠️ Tenés archivos .hsv cargados pero faltan MPQs de Hellfire ("
				+ joinList(missingHf, ", ")
				+ "). Sin los 4 archivos de Hellfire, DevilutionX abre en modo Diablo 1 y no muestra tus personajes ni alijo .hsv.");
		} else {
			statusWarning.setVisibility(View.GONE);
		}

		// Mode buttons highlighting
		boolean hellfireMode = fileManager.isHellfireMode();
		modeHellfireBtn.setBackgroundColor(hellfireMode ? Color.parseColor("#8B2500") : Color.parseColor("#2A221D"));
		modeDiabloBtn.setBackgroundColor(!hellfireMode ? Color.parseColor("#7E1212") : Color.parseColor("#2A221D"));

		// Play button state
		playButton.setEnabled(hasBase && pendingDownloads == 0);
		playButton.setAlpha(hasBase ? 1.0f : 0.45f);
		if (hasBase && hellfireMode && !missingHf.isEmpty()) {
			playButton.setText("FALTAN ARCHIVOS DE HELLFIRE");
		} else if (hasBase) {
			playButton.setText(hellfireMode
				? "🔥  JUGAR HELLFIRE NIGHTMARE"
				: "⚔️  JUGAR DIABLO NIGHTMARE");
		} else {
			playButton.setText("⚔️  CARGÁ DIABDAT.MPQ PARA JUGAR");
		}
	}

	public void selectHellfireMode(View view) {
		fileManager.setGameMode(true);
		refreshStatusUI();
		Toast.makeText(this, "Modo configurado a Hellfire (.hsv)", Toast.LENGTH_SHORT).show();
	}

	public void selectDiabloMode(View view) {
		fileManager.setGameMode(false);
		refreshStatusUI();
		Toast.makeText(this, "Modo configurado a Diablo 1 (.sv)", Toast.LENGTH_SHORT).show();
	}

	public void startGame(View view) {
		if (isMissingGameData()) {
			Toast.makeText(getApplicationContext(), getString(R.string.missing_game_data), Toast.LENGTH_SHORT).show();
			return;
		}
		List<String> missing = fileManager.getMissingHellfireMpqs();
		if (fileManager.isHellfireMode() && !missing.isEmpty()) {
			Toast.makeText(this, "Faltan archivos de Hellfire: " + joinList(missing, ", "), Toast.LENGTH_LONG).show();
			return;
		}
		fileManager.ensureNightmareDefaults(false);
		launchGameActivity();
	}

	private void launchGameActivity() {
		Intent intent = new Intent(this, DevilutionXSDLActivity.class);
		startActivity(intent);
		finish();
	}

	public void importData(View view) {
		openSystemFilePicker();
	}

	private void openSystemFilePicker() {
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
		intent.setType("*/*");

		PackageManager pm = getPackageManager();
		ComponentName resolved = intent.resolveActivity(pm);
		if (resolved == null || TV_STUB_PACKAGE.equals(resolved.getPackageName())) {
			new AlertDialog.Builder(this)
				.setTitle("Explorador no encontrado")
				.setMessage(getString(R.string.no_file_browser) + "\n\nCarpeta manual:\n" + fileManager.getExternalFilesDirectory())
				.setPositiveButton(R.string.ok_button, null)
				.show();
			return;
		}

		startActivityForResult(intent, IMPORT_REQUEST_CODE);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode != IMPORT_REQUEST_CODE || resultCode != Activity.RESULT_OK || data == null) {
			return;
		}

		List<Uri> uris = new ArrayList<>();
		ClipData clipData = data.getClipData();
		if (clipData != null) {
			for (int i = 0; i < clipData.getItemCount(); i++) {
				ClipData.Item item = clipData.getItemAt(i);
				if (item != null && item.getUri() != null) {
					uris.add(item.getUri());
				}
			}
		} else if (data.getData() != null) {
			uris.add(data.getData());
		}

		if (uris.isEmpty()) {
			return;
		}

		importUrisAsync(uris);
	}

	private static class UriMeta {
		final Uri uri;
		final String rawName;
		final String cleanName;
		final long sizeBytes;

		UriMeta(Uri uri, String rawName, String cleanName, long sizeBytes) {
			this.uri = uri;
			this.rawName = rawName;
			this.cleanName = cleanName;
			this.sizeBytes = sizeBytes;
		}
	}

	private UriMeta queryUriMeta(Uri uri) {
		String name = null;
		long size = -1L;
		ContentResolver cr = getContentResolver();
		try (Cursor c = cr.query(uri, new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
			if (c != null && c.moveToFirst()) {
				int nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
				int sizeIdx = c.getColumnIndex(OpenableColumns.SIZE);
				if (nameIdx >= 0) {
					name = c.getString(nameIdx);
				}
				if (sizeIdx >= 0 && !c.isNull(sizeIdx)) {
					size = c.getLong(sizeIdx);
				}
			}
		} catch (Exception e) {
			Log.w("DataActivity", "queryUriMeta fallback", e);
		}
		if (name == null || name.trim().isEmpty()) {
			String seg = uri.getLastPathSegment();
			if (seg != null) {
				int slash = seg.lastIndexOf('/');
				name = slash >= 0 ? seg.substring(slash + 1) : seg;
			} else {
				name = "unknown";
			}
		}
		String clean = ExternalFilesManager.normalizeUploadName(name);
		return new UriMeta(uri, name, clean, size);
	}

	private void showProgressDialog(String initialText) {
		dismissProgressDialog();
		LinearLayout container = new LinearLayout(this);
		container.setOrientation(LinearLayout.VERTICAL);
		int pad = (int) (20 * getResources().getDisplayMetrics().density);
		container.setPadding(pad, pad, pad, pad);

		progressMessage = new TextView(this);
		progressMessage.setText(initialText);
		progressMessage.setTextColor(Color.parseColor("#FFF2E6D0"));
		progressMessage.setTextSize(14f);
		container.addView(progressMessage);

		progressBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
		progressBar.setMax(100);
		progressBar.setIndeterminate(true);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = pad / 2;
		container.addView(progressBar, lp);

		progressDialog = new AlertDialog.Builder(this)
			.setTitle("Copiando archivos...")
			.setView(container)
			.setCancelable(false)
			.create();
		progressDialog.show();
	}

	private void updateProgressDialog(String text, int percent, boolean indeterminate) {
		mainHandler.post(() -> {
			if (progressMessage != null) {
				progressMessage.setText(text);
			}
			if (progressBar != null) {
				progressBar.setIndeterminate(indeterminate);
				if (!indeterminate) {
					progressBar.setProgress(Math.max(0, Math.min(100, percent)));
				}
			}
		});
	}

	private void dismissProgressDialog() {
		if (progressDialog != null) {
			try {
				progressDialog.dismiss();
			} catch (Exception ignored) {
			}
			progressDialog = null;
			progressBar = null;
			progressMessage = null;
		}
	}

	private void importUrisAsync(List<Uri> uris) {
		showProgressDialog("Analizando " + uris.size() + " archivo(s)...");

		ioExecutor.execute(() -> {
			List<UriMeta> valid = new ArrayList<>();
			List<String> skipped = new ArrayList<>();

			for (Uri uri : uris) {
				UriMeta meta = queryUriMeta(uri);
				if (ExternalFilesManager.isSupportedName(meta.cleanName)) {
					valid.add(meta);
				} else {
					skipped.add(meta.rawName);
				}
			}

			if (valid.isEmpty()) {
				mainHandler.post(() -> {
					dismissProgressDialog();
					new AlertDialog.Builder(this)
						.setTitle("Sin archivos compatibles")
						.setMessage("Seleccioná archivos .mpq, .hsv, .sv, .dsv o .ini.\n\nOmitidos: " + joinList(skipped, ", "))
						.setPositiveButton(R.string.ok_button, null)
						.show();
				});
				return;
			}

			Set<String> occupied = fileManager.getLowercaseFileSet();
			boolean batchHasDiabdat = occupied.contains("diabdat.mpq");
			boolean batchHasHellfireTrigger = false;
			boolean batchHasHsv = false;

			for (UriMeta m : valid) {
				if (m.cleanName.equals("diabdat.mpq")) {
					batchHasDiabdat = true;
				}
				if (m.cleanName.endsWith(".hsv") || m.cleanName.equals("hellfire.mpq")) {
					batchHasHellfireTrigger = true;
				}
				if (m.cleanName.endsWith(".hsv")) {
					batchHasHsv = true;
				}
			}

			List<String> installed = new ArrayList<>();
			List<String> errors = new ArrayList<>();
			byte[] buffer = new byte[256 * 1024];

			for (int idx = 0; idx < valid.size(); idx++) {
				UriMeta meta = valid.get(idx);
				String destName = ExternalFilesManager.resolveDestinationFilename(meta.cleanName, occupied, batchHasDiabdat);
				File destFile = fileManager.getFile(destName);
				File tmpFile = fileManager.getFile(destName + ".tmp");

				String header = "(" + (idx + 1) + "/" + valid.size() + ") " + destName;
				updateProgressDialog("Copiando " + header + "...", 0, meta.sizeBytes <= 0);

				try {
					long copied = 0L;
					int lastPct = -1;
					try (InputStream in = getContentResolver().openInputStream(meta.uri);
					     OutputStream out = new FileOutputStream(tmpFile)) {
						if (in == null) {
							throw new IOException("No se pudo abrir el archivo seleccionado");
						}
						int read;
						while ((read = in.read(buffer)) > 0) {
							out.write(buffer, 0, read);
							copied += read;
							if (meta.sizeBytes > 0) {
								int pct = (int) Math.min(100L, (copied * 100L) / meta.sizeBytes);
								if (pct != lastPct) {
									lastPct = pct;
									updateProgressDialog(
										"Copiando " + header + "\n"
											+ ExternalFilesManager.formatBytes(copied) + " / "
											+ ExternalFilesManager.formatBytes(meta.sizeBytes) + " (" + pct + "%)",
										pct, false
									);
								}
							}
						}
					}

					fileManager.deleteOtherCasingVariants(destName);
					if (destFile.exists()) {
						//noinspection ResultOfMethodCallIgnored
						destFile.delete();
					}
					if (!tmpFile.renameTo(destFile)) {
						if (!fileManager.copyFile(tmpFile, destFile)) {
							throw new IOException("Error finalizando archivo en disco");
						}
						//noinspection ResultOfMethodCallIgnored
						tmpFile.delete();
					}

					String summary = meta.rawName.equals(destName)
						? destName + " (" + ExternalFilesManager.formatBytes(copied) + ")"
						: meta.rawName + " -> " + destName + " (" + ExternalFilesManager.formatBytes(copied) + ")";
					installed.add(summary);

					// Stash twin compatibility (retail <-> spawn)
					if (destName.equals("stash.hsv")) {
						fileManager.copyFile(destFile, fileManager.getFile("stash_spawn.hsv"));
					} else if (destName.equals("stash.sv")) {
						fileManager.copyFile(destFile, fileManager.getFile("stash_spawn.sv"));
					}

					// Mirror PC multiplayer saves (multi_X) into a Single Player slot so they are immediately playable offline
					if (destName.startsWith("multi_")) {
						String spExt = destName.endsWith(".hsv") ? "hsv" : "sv";
						int spSlot = ExternalFilesManager.findNextFreeSlot("single_", spExt, occupied);
						String spName = "single_" + spSlot + "." + spExt;
						if (fileManager.copyFile(destFile, fileManager.getFile(spName))) {
							installed.add(destName + " -> " + spName + " (copia Un Jugador)");
						}
					}

					// Mirror single_ to spawn_ if running demo without diabdat.mpq
					if (!batchHasDiabdat && destName.startsWith("single_")) {
						String spawnName = "spawn_" + destName.substring("single_".length());
						fileManager.copyFile(destFile, fileManager.getFile(spawnName));
					}
				} catch (Exception ex) {
					Log.e("DataActivity", "Error importing " + meta.rawName, ex);
					if (tmpFile.exists()) {
						//noinspection ResultOfMethodCallIgnored
						tmpFile.delete();
					}
					errors.add(meta.rawName + " (" + (ex.getMessage() != null ? ex.getMessage() : "Error") + ")");
				}
			}

			if (batchHasHellfireTrigger) {
				fileManager.ensureNightmareDefaults(true);
			} else {
				fileManager.ensureNightmareDefaults(false);
			}

			List<String> missingHf = fileManager.getMissingHellfireMpqs();
			boolean warnMissingHf = batchHasHsv && !missingHf.isEmpty();

			mainHandler.post(() -> {
				dismissProgressDialog();
				refreshStatusUI();

				StringBuilder msg = new StringBuilder();
				if (!installed.isEmpty()) {
					msg.append("Instalados (").append(installed.size()).append("):\n");
					for (String s : installed) {
						msg.append("• ").append(s).append("\n");
					}
				}
				if (!errors.isEmpty()) {
					msg.append("\nErrores:\n");
					for (String e : errors) {
						msg.append("• ").append(e).append("\n");
					}
				}
				if (!skipped.isEmpty()) {
					msg.append("\nOmitidos (extensión no compatible):\n• ")
						.append(joinList(skipped, ", "))
						.append("\n");
				}
				if (warnMissingHf) {
					msg.append("\n⚠️ AVISO HELLFIRE: Para que carguen los .hsv necesitás los 4 MPQ de Hellfire. Faltan: ")
						.append(joinList(missingHf, ", "))
						.append(".");
				}

				new AlertDialog.Builder(this)
					.setTitle(errors.isEmpty() ? "Carga completada" : "Carga finalizada con avisos")
					.setMessage(msg.toString().trim())
					.setPositiveButton(R.string.ok_button, null)
					.show();
			});
		});
	}

	public void openDeleteDialog(View view) {
		List<File> files = fileManager.listAllFiles();
		List<File> manageable = new ArrayList<>();
		for (File f : files) {
			String low = f.getName().toLowerCase(Locale.ROOT);
			if (ExternalFilesManager.isSupportedName(low)) {
				manageable.add(f);
			}
		}

		if (manageable.isEmpty()) {
			Toast.makeText(this, "No hay archivos MPQ ni partidas para borrar", Toast.LENGTH_SHORT).show();
			return;
		}

		String[] labels = new String[manageable.size()];
		boolean[] checked = new boolean[manageable.size()];
		for (int i = 0; i < manageable.size(); i++) {
			File f = manageable.get(i);
			labels[i] = f.getName() + " (" + ExternalFilesManager.formatBytes(f.length()) + ")";
		}

		new AlertDialog.Builder(this)
			.setTitle("Seleccioná archivos a borrar")
			.setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
			.setNegativeButton(R.string.cancel_button, null)
			.setPositiveButton("Borrar seleccionados", (dialog, which) -> {
				int deleted = 0;
				for (int i = 0; i < manageable.size(); i++) {
					if (checked[i]) {
						String name = manageable.get(i).getName();
						String low = name.toLowerCase(Locale.ROOT);
						fileManager.deleteFileIgnoreCase(name);
						if (low.equals("stash.hsv")) {
							fileManager.deleteFileIgnoreCase("stash_spawn.hsv");
						} else if (low.equals("stash.sv")) {
							fileManager.deleteFileIgnoreCase("stash_spawn.sv");
						}
						deleted++;
					}
				}
				refreshStatusUI();
				if (deleted > 0) {
					Toast.makeText(this, "Eliminados " + deleted + " archivo(s)", Toast.LENGTH_SHORT).show();
				}
			})
			.show();
	}

	protected boolean pendingTranslationFile(String language) {
		String lang = Locale.getDefault().toString();
		if (!lang.startsWith(language)) {
			return false;
		}

		String translationFile = language + ".mpq";
		if (fileManager.hasFileIgnoreCase(translationFile)) {
			isDownloadingTranslation = false;
			return false;
		}

		if (isDownloadingTranslation) {
			return true;
		}

		isDownloadingTranslation = true;
		sendDownloadRequest(
			"https://github.com/diasurgical/devilutionx-assets/releases/download/v2/" + language + ".mpq",
			language + ".mpq",
			"Translation Data"
		);

		return true;
	}

	private boolean isMissingGameData() {
		String lang = Locale.getDefault().toString();
		if (pendingTranslationFile("pl") || pendingTranslationFile("ru")) {
			return true;
		}

		File fontsMpq = fileManager.getFile("fonts.mpq");
		if (lang.startsWith("ko") || lang.startsWith("zh") || lang.startsWith("ja") || fontsMpq.exists()) {
			boolean outOfDate = false;
			if (fontsMpq.exists()) {
				try {
					outOfDate = DevilutionXSDLActivity.areFontsOutOfDate(fontsMpq.getAbsolutePath());
				} catch (UnsatisfiedLinkError ignored) {
					// Native libdevilutionx.so is loaded later by DevilutionXSDLActivity
				}
			}
			if (!fontsMpq.exists() || outOfDate) {
				if (!isDownloadingFonts) {
					//noinspection ResultOfMethodCallIgnored
					fontsMpq.delete();
					isDownloadingFonts = true;
					sendDownloadRequest(
						"https://github.com/diasurgical/devilutionx-assets/releases/download/v4/fonts.mpq",
						"fonts.mpq",
						"Extra Game Fonts"
					);
				}
				return true;
			}
		}

		return !fileManager.hasFileIgnoreCase("diabdat.mpq")
			&& (!fileManager.hasFileIgnoreCase("spawn.mpq") || isDownloadingSpawn);
	}

	public void sendDownloadRequest(View view) {
		isDownloadingSpawn = true;
		sendDownloadRequest(
			"https://github.com/diasurgical/devilutionx-assets/releases/download/v2/spawn.mpq",
			"spawn.mpq",
			getString(R.string.shareware_data)
		);

		view.setEnabled(false);
		Toast.makeText(getApplicationContext(), getString(R.string.download_started), Toast.LENGTH_SHORT).show();
	}

	public void sendDownloadRequest(String url, String fileName, String description) {
		DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url))
			.setTitle(fileName)
			.setDescription(description)
			.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);

		File file = fileManager.getFile(fileName + "~");
		try {
			Uri destination = Uri.fromFile(file);
			request.setDestinationUri(destination);
		} catch (Exception e) {
			request.setDestinationInExternalFilesDir(this, null, fileName + "~");
		}

		if (mReceiver == null) {
			mReceiver = new DownloadReceiver();
			IntentFilter filter = new IntentFilter("android.intent.action.DOWNLOAD_COMPLETE");
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
				registerReceiver(mReceiver, filter, Context.RECEIVER_EXPORTED);
			} else {
				registerReceiver(mReceiver, filter);
			}
		}

		DownloadManager downloadManager = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
		if (downloadManager != null) {
			pendingDownloads++;
			downloadManager.enqueue(request);
		}
	}

	private static String joinList(List<String> items, String sep) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < items.size(); i++) {
			if (i > 0) sb.append(sep);
			sb.append(items.get(i));
		}
		return sb.toString();
	}

	private class DownloadReceiver extends BroadcastReceiver {
		@Override
		public void onReceive(Context context, Intent intent) {
			long receivedID = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L);
			DownloadManager mgr = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
			if (mgr == null) {
				return;
			}

			DownloadManager.Query query = new DownloadManager.Query();
			query.setFilterById(receivedID);
			try (Cursor cur = mgr.query(query)) {
				if (cur != null && cur.moveToFirst()) {
					int statusIndex = cur.getColumnIndex(DownloadManager.COLUMN_STATUS);
					int status = cur.getInt(statusIndex);
					if (status == DownloadManager.STATUS_SUCCESSFUL) {
						int titleIndex = cur.getColumnIndex(DownloadManager.COLUMN_TITLE);
						String fileName = cur.getString(titleIndex);
						File temp = fileManager.getFile(fileName + "~");
						File file = fileManager.getFile(fileName);
						//noinspection ResultOfMethodCallIgnored
						temp.renameTo(file);
						pendingDownloads = Math.max(0, pendingDownloads - 1);
					} else if (status == DownloadManager.STATUS_FAILED) {
						isDownloadingSpawn = false;
						isDownloadingFonts = false;
						isDownloadingTranslation = false;
						pendingDownloads = Math.max(0, pendingDownloads - 1);
					}
				}
			}

			if (pendingDownloads == 0) {
				isDownloadingSpawn = false;
				isDownloadingFonts = false;
				isDownloadingTranslation = false;
				View dlBtn = findViewById(R.id.download_button);
				if (dlBtn != null) {
					dlBtn.setEnabled(true);
				}
				refreshStatusUI();
			}
		}
	}
}
