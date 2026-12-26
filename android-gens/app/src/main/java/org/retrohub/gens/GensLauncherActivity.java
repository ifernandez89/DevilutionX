package org.retrohub.gens;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sega Genesis / Mega Drive ROM Library & Multi-File Importer Launcher.
 */
public class GensLauncherActivity extends Activity {
	private static final int REQUEST_IMPORT_ROMS = 0x5E6A16;

	private RomManager romManager;
	private SharedPreferences prefs;
	private LinearLayout romListContainer;
	private TextView txtLibraryHeader;
	private Button btnPadDefault;
	private Button btnCrtDefault;

	private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
	private final Handler mainHandler = new Handler(Looper.getMainLooper());
	private AlertDialog progressDialog;
	private TextView progressText;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_launcher);

		romManager = new RomManager(this);
		prefs = getSharedPreferences(GensGameActivity.PREFS_NAME, MODE_PRIVATE);

		romListContainer = findViewById(R.id.rom_list_container);
		txtLibraryHeader = findViewById(R.id.txt_library_header);
		btnPadDefault = findViewById(R.id.btn_toggle_pad_default);
		btnCrtDefault = findViewById(R.id.btn_toggle_crt_default);

		findViewById(R.id.btn_import_roms).setOnClickListener(v -> openRomPicker());
		findViewById(R.id.btn_delete_roms).setOnClickListener(v -> openDeleteDialog());

		btnPadDefault.setOnClickListener(v -> {
			boolean next = !prefs.getBoolean(GensGameActivity.KEY_SIX_BUTTON, true);
			prefs.edit().putBoolean(GensGameActivity.KEY_SIX_BUTTON, next).apply();
			updateToggleLabels();
		});

		btnCrtDefault.setOnClickListener(v -> {
			boolean next = !prefs.getBoolean(GensGameActivity.KEY_CRT_SCANLINES, false);
			prefs.edit().putBoolean(GensGameActivity.KEY_CRT_SCANLINES, next).apply();
			updateToggleLabels();
		});

		updateToggleLabels();
		refreshRomList();
	}

	@Override
	protected void onResume() {
		super.onResume();
		updateToggleLabels();
		refreshRomList();
	}

	@Override
	protected void onDestroy() {
		dismissProgress();
		ioExecutor.shutdownNow();
		super.onDestroy();
	}

	private void updateToggleLabels() {
		boolean sixB = prefs.getBoolean(GensGameActivity.KEY_SIX_BUTTON, true);
		boolean crt = prefs.getBoolean(GensGameActivity.KEY_CRT_SCANLINES, false);
		btnPadDefault.setText(sixB ? "🎮 Mando: 6 Botones" : "🎮 Mando: 3 Botones");
		btnCrtDefault.setText(crt ? "📺 CRT: ON" : "📺 CRT: OFF");
	}

	private int dp(int value) {
		return (int) TypedValue.applyDimension(
			TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()
		);
	}

	private void refreshRomList() {
		romListContainer.removeAllViews();
		List<File> roms = romManager.listRoms();
		txtLibraryHeader.setText("BIBLIOTECA DE CARTUCHOS (" + roms.size() + ")");

		if (roms.isEmpty()) {
			TextView empty = new TextView(this);
			empty.setText(
				"Todavía no cargaste ningún cartucho.\n\n"
					+ "Tocá «📂 CARGAR ROMs» arriba para elegir uno o varios juegos "
					+ "(.smd, .bin, .gen, .md, .zip, .sms, .gg) desde tu celular.\n\n"
					+ "Los archivos .smd se desentrelazan solos y los .zip se descomprimen automáticamente."
			);
			empty.setTextColor(Color.parseColor("#FF94A3B8"));
			empty.setTextSize(14f);
			empty.setGravity(Gravity.CENTER);
			empty.setPadding(dp(18), dp(42), dp(18), dp(24));
			romListContainer.addView(empty);
			return;
		}

		for (File rom : roms) {
			romListContainer.addView(buildRomCard(rom));
		}
	}

	private View buildRomCard(File rom) {
		LinearLayout card = new LinearLayout(this);
		card.setOrientation(LinearLayout.HORIZONTAL);
		card.setGravity(Gravity.CENTER_VERTICAL);
		card.setBackgroundColor(Color.parseColor("#FF131629"));
		card.setPadding(dp(14), dp(12), dp(14), dp(12));

		LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
		);
		cardLp.bottomMargin = dp(8);
		card.setLayoutParams(cardLp);

		// Format Badge
		TextView badge = new TextView(this);
		badge.setText(RomManager.getExtensionUpper(rom.getName()));
		badge.setTextColor(Color.parseColor("#FF22D3EE"));
		badge.setBackgroundColor(Color.parseColor("#FF1E293B"));
		badge.setTextSize(11f);
		badge.setGravity(Gravity.CENTER);
		badge.setPadding(dp(8), dp(6), dp(8), dp(6));
		LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(dp(50), LinearLayout.LayoutParams.WRAP_CONTENT);
		badgeLp.rightMargin = dp(12);
		card.addView(badge, badgeLp);

		// Title + Metadata
		LinearLayout info = new LinearLayout(this);
		info.setOrientation(LinearLayout.VERTICAL);
		LinearLayout.LayoutParams infoLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);

		TextView title = new TextView(this);
		title.setText(RomManager.stripExtension(rom.getName()));
		title.setTextColor(Color.parseColor("#FFF8FAFC"));
		title.setTextSize(15f);
		info.addView(title);

		boolean hasSave = romManager.hasAnySaveForRom(rom);
		TextView meta = new TextView(this);
		meta.setText(RomManager.formatBytes(rom.length()) + (hasSave ? "  •  💾 Partida guardada" : ""));
		meta.setTextColor(hasSave ? Color.parseColor("#FF86EFAC") : Color.parseColor("#FF94A3B8"));
		meta.setTextSize(12f);
		info.addView(meta);
		card.addView(info, infoLp);

		// Play Chevron
		TextView playTag = new TextView(this);
		playTag.setText("▶ JUGAR");
		playTag.setTextColor(Color.parseColor("#FF60A5FA"));
		playTag.setTextSize(12f);
		playTag.setPadding(dp(10), dp(6), dp(2), dp(6));
		card.addView(playTag);

		card.setOnClickListener(v -> launchRom(rom));
		return card;
	}

	private void launchRom(File rom) {
		Intent intent = new Intent(this, GensGameActivity.class);
		intent.putExtra(GensGameActivity.EXTRA_ROM_PATH, rom.getAbsolutePath());
		startActivity(intent);
	}

	private void openRomPicker() {
		Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
		intent.addCategory(Intent.CATEGORY_OPENABLE);
		intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
		intent.setType("*/*");
		startActivityForResult(intent, REQUEST_IMPORT_ROMS);
	}

	@Override
	protected void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		if (requestCode != REQUEST_IMPORT_ROMS || resultCode != Activity.RESULT_OK || data == null) {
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

		if (!uris.isEmpty()) {
			importUrisAsync(uris);
		}
	}

	private String queryFileName(Uri uri) {
		ContentResolver cr = getContentResolver();
		try (Cursor c = cr.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
			if (c != null && c.moveToFirst()) {
				int idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
				if (idx >= 0) {
					String name = c.getString(idx);
					if (name != null && !name.trim().isEmpty()) {
						return name;
					}
				}
			}
		} catch (Exception ignored) {
		}
		String seg = uri.getLastPathSegment();
		if (seg != null) {
			int slash = seg.lastIndexOf('/');
			return slash >= 0 ? seg.substring(slash + 1) : seg;
		}
		return "rom.bin";
	}

	private void showProgress(String text) {
		dismissProgress();
		LinearLayout box = new LinearLayout(this);
		box.setOrientation(LinearLayout.VERTICAL);
		int p = dp(20);
		box.setPadding(p, p, p, p);

		progressText = new TextView(this);
		progressText.setText(text);
		progressText.setTextColor(Color.parseColor("#FFF8FAFC"));
		progressText.setTextSize(14f);
		box.addView(progressText);

		ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
		bar.setIndeterminate(true);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
			LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
		);
		lp.topMargin = dp(10);
		box.addView(bar, lp);

		progressDialog = new AlertDialog.Builder(this)
			.setTitle("Importando ROMs...")
			.setView(box)
			.setCancelable(false)
			.create();
		progressDialog.show();
	}

	private void dismissProgress() {
		if (progressDialog != null) {
			try {
				progressDialog.dismiss();
			} catch (Exception ignored) {
			}
			progressDialog = null;
			progressText = null;
		}
	}

	private void importUrisAsync(List<Uri> uris) {
		showProgress("Procesando " + uris.size() + " archivo(s)...");
		ioExecutor.execute(() -> {
			List<String> installed = new ArrayList<>();
			List<String> errors = new ArrayList<>();

			for (int i = 0; i < uris.size(); i++) {
				Uri uri = uris.get(i);
				String rawName = queryFileName(uri);
				String clean = RomManager.normalizeFileName(rawName);
				int idx = i + 1;
				mainHandler.post(() -> {
					if (progressText != null) {
						progressText.setText("(" + idx + "/" + uris.size() + ") " + clean);
					}
				});

				if (!RomManager.isSupportedUpload(clean)) {
					errors.add(rawName + " (formato no compatible)");
					continue;
				}

				try (InputStream in = getContentResolver().openInputStream(uri)) {
					if (in == null) {
						errors.add(rawName + " (no se pudo abrir)");
						continue;
					}
					String summary = romManager.importStream(in, rawName);
					installed.add(summary);
				} catch (Exception ex) {
					errors.add(rawName + " (" + (ex.getMessage() != null ? ex.getMessage() : "error") + ")");
				}
			}

			mainHandler.post(() -> {
				dismissProgress();
				refreshRomList();

				StringBuilder sb = new StringBuilder();
				if (!installed.isEmpty()) {
					sb.append("Instalados (").append(installed.size()).append("):\n");
					for (String s : installed) sb.append("• ").append(s).append("\n");
				}
				if (!errors.isEmpty()) {
					sb.append("\nOmitidos / Errores:\n");
					for (String e : errors) sb.append("• ").append(e).append("\n");
				}

				new AlertDialog.Builder(this)
					.setTitle(errors.isEmpty() ? "ROMs listas para jugar" : "Importación con avisos")
					.setMessage(sb.toString().trim())
					.setPositiveButton("OK", null)
					.show();
			});
		});
	}

	private void openDeleteDialog() {
		List<File> roms = romManager.listRoms();
		if (roms.isEmpty()) {
			Toast.makeText(this, "No hay ROMs para borrar", Toast.LENGTH_SHORT).show();
			return;
		}

		String[] labels = new String[roms.size()];
		boolean[] checked = new boolean[roms.size()];
		for (int i = 0; i < roms.size(); i++) {
			File f = roms.get(i);
			labels[i] = f.getName() + " (" + RomManager.formatBytes(f.length()) + ")";
		}

		new AlertDialog.Builder(this)
			.setTitle("Seleccioná ROMs a eliminar")
			.setMultiChoiceItems(labels, checked, (d, which, isChecked) -> checked[which] = isChecked)
			.setNegativeButton("Cancelar", null)
			.setPositiveButton("Borrar seleccionadas", (d, w) -> {
				int deleted = 0;
				for (int i = 0; i < roms.size(); i++) {
					if (checked[i]) {
						//noinspection ResultOfMethodCallIgnored
						if (roms.get(i).delete()) deleted++;
					}
				}
				refreshRomList();
				if (deleted > 0) {
					Toast.makeText(this, "Eliminadas " + deleted + " ROM(s)", Toast.LENGTH_SHORT).show();
				}
			})
			.show();
	}
}
