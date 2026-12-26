package org.retrohub.gens;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Dual-console ROM & Save Manager for Sega Genesis (16-Bit) and Nintendo NES (8-Bit).
 * Automatically routes imported ROMs (including .zip archives) to the proper console library
 * and keeps battery SRAM (.srm) and Save States (.state) cleanly separated per console.
 */
public final class RomManager {
	public static final class ImportResult {
		public final int consoleType; // CONSOLE_GENESIS, CONSOLE_NES, or -1 for generic save
		public final String summary;

		public ImportResult(int consoleType, String summary) {
			this.consoleType = consoleType;
			this.summary = summary;
		}
	}

	private static final Pattern TRAILING_COPY_NUM = Pattern.compile("\\s*\\(\\d+\\)\\s*$");
	private static final Pattern MANGLED_EXT = Pattern.compile(
		"\\.(smd|bin|gen|md|68k|sgd|sms|gg|sg|nes|fds|unf|unif|zip|srm|state)\\.(bin|txt|dat|octet-stream|download)$",
		Pattern.CASE_INSENSITIVE
	);
	private static final Pattern COPY_BEFORE_EXT = Pattern.compile(
		"\\s*\\(\\d+\\)(\\.(?:smd|bin|gen|md|68k|sgd|sms|gg|sg|nes|fds|unf|unif|zip|srm|state))$",
		Pattern.CASE_INSENSITIVE
	);

	private final File romsGenesisDir;
	private final File romsNesDir;
	private final File savesGenesisDir;
	private final File savesNesDir;
	private final File statesGenesisDir;
	private final File statesNesDir;
	private final File systemDir;

	public RomManager(Context context) {
		File root = context.getExternalFilesDir(null);
		if (root == null) {
			root = context.getFilesDir();
		}
		File legacyRomsDir = new File(root, "roms");
		this.romsGenesisDir = new File(legacyRomsDir, "genesis");
		this.romsNesDir = new File(legacyRomsDir, "nes");
		this.savesGenesisDir = new File(new File(root, "saves"), "genesis");
		this.savesNesDir = new File(new File(root, "saves"), "nes");
		this.statesGenesisDir = new File(new File(root, "states"), "genesis");
		this.statesNesDir = new File(new File(root, "states"), "nes");
		this.systemDir = new File(root, "system");

		//noinspection ResultOfMethodCallIgnored
		romsGenesisDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		romsNesDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		savesGenesisDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		savesNesDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		statesGenesisDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		statesNesDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		systemDir.mkdirs();

		migrateLegacyFlatRoms(legacyRomsDir);
	}

	private void migrateLegacyFlatRoms(File legacyRomsDir) {
		File[] list = legacyRomsDir.listFiles();
		if (list == null) return;
		for (File f : list) {
			if (!f.isFile()) continue;
			if (isGenesisExtension(f.getName())) {
				File dst = new File(romsGenesisDir, f.getName());
				if (!dst.exists()) {
					//noinspection ResultOfMethodCallIgnored
					f.renameTo(dst);
				}
			} else if (isNesExtension(f.getName())) {
				File dst = new File(romsNesDir, f.getName());
				if (!dst.exists()) {
					//noinspection ResultOfMethodCallIgnored
					f.renameTo(dst);
				}
			}
		}
	}

	public File getRomsDir(int consoleType) {
		return consoleType == GensNative.CONSOLE_NES ? romsNesDir : romsGenesisDir;
	}

	public File getSavesDir(int consoleType) {
		return consoleType == GensNative.CONSOLE_NES ? savesNesDir : savesGenesisDir;
	}

	public File getStatesDir(int consoleType) {
		return consoleType == GensNative.CONSOLE_NES ? statesNesDir : statesGenesisDir;
	}

	public File getSystemDir() {
		return systemDir;
	}

	public static String normalizeFileName(String rawName) {
		if (rawName == null) return "";
		String name = rawName.trim();
		name = TRAILING_COPY_NUM.matcher(name).replaceAll("");
		name = MANGLED_EXT.matcher(name).replaceAll(".$1");
		name = COPY_BEFORE_EXT.matcher(name).replaceAll("$1");
		return name;
	}

	public static boolean isGenesisExtension(String fileName) {
		String low = fileName.toLowerCase(Locale.ROOT);
		return low.endsWith(".smd")
			|| low.endsWith(".bin")
			|| low.endsWith(".gen")
			|| low.endsWith(".md")
			|| low.endsWith(".68k")
			|| low.endsWith(".sgd")
			|| low.endsWith(".sms")
			|| low.endsWith(".gg")
			|| low.endsWith(".sg");
	}

	public static boolean isNesExtension(String fileName) {
		String low = fileName.toLowerCase(Locale.ROOT);
		return low.endsWith(".nes")
			|| low.endsWith(".fds")
			|| low.endsWith(".unf")
			|| low.endsWith(".unif");
	}

	public static boolean isAnyRomExtension(String fileName) {
		return isGenesisExtension(fileName) || isNesExtension(fileName);
	}

	public static boolean isSupportedUpload(String fileName) {
		String low = fileName.toLowerCase(Locale.ROOT);
		return isAnyRomExtension(low) || low.endsWith(".zip") || low.endsWith(".srm") || low.endsWith(".state");
	}

	public static String stripExtension(String fileName) {
		int dot = fileName.lastIndexOf('.');
		return dot > 0 ? fileName.substring(0, dot) : fileName;
	}

	public static String getExtensionUpper(String fileName) {
		int dot = fileName.lastIndexOf('.');
		return (dot > 0 && dot + 1 < fileName.length())
			? fileName.substring(dot + 1).toUpperCase(Locale.ROOT)
			: "ROM";
	}

	public File getSramFile(int consoleType, File romFile) {
		return new File(getSavesDir(consoleType), stripExtension(romFile.getName()) + ".srm");
	}

	public File getStateFile(int consoleType, File romFile, int slot) {
		return new File(getStatesDir(consoleType), stripExtension(romFile.getName()) + "_slot" + slot + ".state");
	}

	public boolean hasAnySaveForRom(int consoleType, File romFile) {
		if (getSramFile(consoleType, romFile).exists()) return true;
		for (int s = 1; s <= 3; s++) {
			if (getStateFile(consoleType, romFile, s).exists()) return true;
		}
		return false;
	}

	public List<File> listRoms(int consoleType) {
		File dir = getRomsDir(consoleType);
		File[] list = dir.listFiles();
		if (list == null || list.length == 0) {
			return Collections.emptyList();
		}
		List<File> roms = new ArrayList<>();
		for (File f : list) {
			if (f.isFile() && f.length() > 0 && !f.getName().endsWith(".tmp")) {
				if (consoleType == GensNative.CONSOLE_NES ? isNesExtension(f.getName()) : isGenesisExtension(f.getName())) {
					roms.add(f);
				}
			}
		}
		Collections.sort(roms, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		return roms;
	}

	/**
	 * Imports a Genesis or NES ROM (raw or inside .zip) or save file (.srm / .state).
	 * Keeps original Genesis bytes intact so Genesis-Plus-GX's official load_rom() handles
	 * .smd deinterleaving, 512-byte headers, and byte-swapping cleanly without corruption.
	 */
	public ImportResult importStream(InputStream input, String rawName, int activeTabConsole) throws IOException {
		String clean = normalizeFileName(rawName);
		String low = clean.toLowerCase(Locale.ROOT);

		if (low.endsWith(".srm")) {
			byte[] bytes = readAllBytes(input, 2 * 1024 * 1024);
			File dst = new File(getSavesDir(activeTabConsole), clean);
			writeBytesAtomic(dst, bytes);
			return new ImportResult(activeTabConsole, clean + " (Save SRAM)");
		}

		if (low.endsWith(".state")) {
			byte[] bytes = readAllBytes(input, 8 * 1024 * 1024);
			File dst = new File(getStatesDir(activeTabConsole), clean);
			writeBytesAtomic(dst, bytes);
			return new ImportResult(activeTabConsole, clean + " (Save State)");
		}

		if (low.endsWith(".zip")) {
			try (ZipInputStream zis = new ZipInputStream(input)) {
				ZipEntry entry;
				while ((entry = zis.getNextEntry()) != null) {
					if (entry.isDirectory()) continue;
					String entryName = new File(entry.getName()).getName();
					if (entryName.startsWith("._") || entry.getName().contains("__MACOSX")) continue;
					if (isNesExtension(entryName)) {
						byte[] data = readAllBytes(zis, 16 * 1024 * 1024);
						File dst = new File(romsNesDir, entryName);
						writeBytesAtomic(dst, data);
						return new ImportResult(GensNative.CONSOLE_NES, "[NES] " + entryName + " (" + formatBytes(data.length) + ")");
					}
					if (isGenesisExtension(entryName)) {
						byte[] data = readAllBytes(zis, 16 * 1024 * 1024);
						File dst = new File(romsGenesisDir, entryName);
						writeBytesAtomic(dst, data);
						return new ImportResult(GensNative.CONSOLE_GENESIS, "[Genesis] " + entryName + " (" + formatBytes(data.length) + ")");
					}
				}
			}
			throw new IOException("No se encontró ninguna ROM Genesis/NES compatible dentro del ZIP");
		}

		if (isNesExtension(low)) {
			byte[] data = readAllBytes(input, 16 * 1024 * 1024);
			File dst = new File(romsNesDir, clean);
			writeBytesAtomic(dst, data);
			return new ImportResult(GensNative.CONSOLE_NES, "[NES] " + clean + " (" + formatBytes(data.length) + ")");
		}

		if (isGenesisExtension(low)) {
			byte[] data = readAllBytes(input, 16 * 1024 * 1024);
			File dst = new File(romsGenesisDir, clean);
			writeBytesAtomic(dst, data);
			return new ImportResult(GensNative.CONSOLE_GENESIS, "[Genesis] " + clean + " (" + formatBytes(data.length) + ")");
		}

		throw new IOException("Formato no compatible: " + rawName);
	}

	private static byte[] readAllBytes(InputStream in, int maxBytes) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream(65536);
		byte[] buf = new byte[64 * 1024];
		int read;
		int total = 0;
		while ((read = in.read(buf)) > 0) {
			total += read;
			if (total > maxBytes) {
				throw new IOException("Archivo demasiado grande (máximo " + formatBytes(maxBytes) + ")");
			}
			baos.write(buf, 0, read);
		}
		return baos.toByteArray();
	}

	private static void writeBytesAtomic(File dest, byte[] data) throws IOException {
		File tmp = new File(dest.getParentFile(), dest.getName() + ".tmp");
		try (FileOutputStream fos = new FileOutputStream(tmp)) {
			fos.write(data);
		}
		if (dest.exists()) {
			//noinspection ResultOfMethodCallIgnored
			dest.delete();
		}
		if (!tmp.renameTo(dest)) {
			try (FileOutputStream fos = new FileOutputStream(dest)) {
				fos.write(data);
			}
			//noinspection ResultOfMethodCallIgnored
			tmp.delete();
		}
	}

	public static String formatBytes(long bytes) {
		if (bytes < 1024L) return bytes + " B";
		double kb = bytes / 1024.0;
		if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb);
		double mb = kb / 1024.0;
		return String.format(Locale.US, "%.2f MB", mb);
	}
}
