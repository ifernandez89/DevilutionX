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
		"\\.(smd|bin|gen|md|68k|sgd|sms|gg|sg|nes|fds|unf|unif|sfc|smc|cue|chd|zip|srm|state)\\.(bin|txt|dat|octet-stream|download)$",
		Pattern.CASE_INSENSITIVE
	);
	private static final Pattern COPY_BEFORE_EXT = Pattern.compile(
		"\\s*\\(\\d+\\)(\\.(?:smd|bin|gen|md|68k|sgd|sms|gg|sg|nes|fds|unf|unif|sfc|smc|cue|chd|zip|srm|state))$",
		Pattern.CASE_INSENSITIVE
	);

	private final File romsGenesisDir;
	private final File romsNesDir;
	private final File savesGenesisDir;
	private final File savesNesDir;
	private final File statesGenesisDir;
	private final File statesNesDir;
	private final File systemDir;
	private final File storageRoot;

	public RomManager(Context context) {
		File root = context.getExternalFilesDir(null);
		if (root == null) {
			root = context.getFilesDir();
		}
		storageRoot = root;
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
		if (consoleType == GensNative.CONSOLE_GENESIS) return romsGenesisDir;
		if (consoleType == GensNative.CONSOLE_NES) return romsNesDir;
		File dir = new File(storageRoot, "roms/" + (consoleType == GensNative.CONSOLE_SNES ? "snes" : "ps1"));
		dir.mkdirs();
		return dir;
	}

	public File getSavesDir(int consoleType) {
		if (consoleType == GensNative.CONSOLE_GENESIS) return savesGenesisDir;
		if (consoleType == GensNative.CONSOLE_NES) return savesNesDir;
		File dir = new File(storageRoot, "saves/" + (consoleType == GensNative.CONSOLE_SNES ? "snes" : "ps1"));
		dir.mkdirs();
		return dir;
	}

	public File getStatesDir(int consoleType) {
		if (consoleType == GensNative.CONSOLE_GENESIS) return statesGenesisDir;
		if (consoleType == GensNative.CONSOLE_NES) return statesNesDir;
		File dir = new File(storageRoot, "states/" + (consoleType == GensNative.CONSOLE_SNES ? "snes" : "ps1"));
		dir.mkdirs();
		return dir;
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

	private static int detectConsole(String name) {
		String low = name.toLowerCase(Locale.ROOT);
		if (low.endsWith(".sfc") || low.endsWith(".smc")) return GensNative.CONSOLE_SNES;
		if (low.endsWith(".cue") || low.endsWith(".chd")) return GensNative.CONSOLE_PS1;
		if (isNesExtension(low)) return GensNative.CONSOLE_NES;
		return isGenesisExtension(low) ? GensNative.CONSOLE_GENESIS : -1;
	}

	public static boolean isAnyRomExtension(String fileName) {
		return detectConsole(fileName) >= 0;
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
				if (detectConsole(f.getName()) == consoleType) {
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
		String clean = new File(normalizeFileName(rawName)).getName();
		String low = clean.toLowerCase(Locale.ROOT);

		if (activeTabConsole == GensNative.CONSOLE_PS1 && low.endsWith(".bin"))
			return copyRom(input, stripExtension(clean) + ".bin", GensNative.CONSOLE_PS1);
		if (low.endsWith(".cue")) {
			String stem = stripExtension(clean);
			String cue = new String(readAllBytes(input, 65536), java.nio.charset.StandardCharsets.UTF_8);
			java.util.regex.Matcher files = Pattern.compile("(?im)^\\s*FILE\\s+(.+)$").matcher(cue);
			String target = "\"" + stem + ".bin\" BINARY";
			if (!files.find() || !files.group(1).trim().equalsIgnoreCase(target) || files.find())
				throw new IOException("El CUE debe referenciar un solo BIN con el mismo nombre");
			String normalized = files.replaceFirst(java.util.regex.Matcher.quoteReplacement("FILE " + target));
			writeBytesAtomic(new File(getRomsDir(GensNative.CONSOLE_PS1), stem + ".cue"),
				normalized.getBytes(java.nio.charset.StandardCharsets.UTF_8));
			return new ImportResult(GensNative.CONSOLE_PS1, clean);
		}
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
					if (detectConsole(entryName) == GensNative.CONSOLE_PS1 || (activeTabConsole == GensNative.CONSOLE_PS1 && entryName.toLowerCase(Locale.ROOT).endsWith(".bin")))
						throw new IOException("Descomprimí el disco e importalo desde PS1");
					if (isAnyRomExtension(entryName)) return importRom(zis, entryName);
				}
			}
			throw new IOException("ZIP sin ROM compatible");
		}
		return importRom(input, clean);
	}

	private ImportResult importRom(InputStream input, String name) throws IOException {
		int type = detectConsole(name);
		if (type < 0) throw new IOException("Formato no compatible: " + name);
		return copyRom(input, name, type);
	}

	private ImportResult copyRom(InputStream input, String name, int type) throws IOException {
		int limit = type == GensNative.CONSOLE_PS1 ? 1024 : 16;
		File dir = getRomsDir(type);
		File tmp = File.createTempFile("rom", ".tmp", dir);
		int size = 0;
		try {
			try (FileOutputStream out = new FileOutputStream(tmp)) {
				byte[] buf = new byte[65536];
				int count;
				while ((count = input.read(buf)) != -1) {
					size += count;
					if (size > limit * 1024 * 1024) throw new IOException("Máximo " + limit + " MiB");
					out.write(buf, 0, count);
				}
			}
			if (size == 0 || !tmp.renameTo(new File(dir, new File(name).getName())))
				throw new IOException("No se pudo importar " + name);
		} finally {
			if (tmp.exists()) tmp.delete();
		}
		return new ImportResult(type, name + " (" + formatBytes(size) + ")");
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
