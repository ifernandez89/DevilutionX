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
 * Manages Sega Genesis / Mega Drive ROM library, ZIP extraction, SMD deinterleaving,
 * battery SRAM (.srm), and Save States (.state).
 */
public final class RomManager {
	private static final Pattern TRAILING_COPY_NUM = Pattern.compile("\\s*\\(\\d+\\)\\s*$");
	private static final Pattern MANGLED_EXT = Pattern.compile(
		"\\.(smd|bin|gen|md|68k|sgd|sms|gg|sg|zip|srm|state)\\.(bin|txt|dat|octet-stream|download)$",
		Pattern.CASE_INSENSITIVE
	);
	private static final Pattern COPY_BEFORE_EXT = Pattern.compile(
		"\\s*\\(\\d+\\)(\\.(?:smd|bin|gen|md|68k|sgd|sms|gg|sg|zip|srm|state))$",
		Pattern.CASE_INSENSITIVE
	);

	private final File baseDir;
	private final File romsDir;
	private final File savesDir;
	private final File statesDir;
	private final File systemDir;

	public RomManager(Context context) {
		File root = context.getExternalFilesDir(null);
		if (root == null) {
			root = context.getFilesDir();
		}
		this.baseDir = root;
		this.romsDir = new File(baseDir, "roms");
		this.savesDir = new File(baseDir, "saves");
		this.statesDir = new File(baseDir, "states");
		this.systemDir = new File(baseDir, "system");
		//noinspection ResultOfMethodCallIgnored
		romsDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		savesDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		statesDir.mkdirs();
		//noinspection ResultOfMethodCallIgnored
		systemDir.mkdirs();
	}

	public File getRomsDir() { return romsDir; }
	public File getSavesDir() { return savesDir; }
	public File getStatesDir() { return statesDir; }
	public File getSystemDir() { return systemDir; }

	public static String normalizeFileName(String rawName) {
		if (rawName == null) return "";
		String name = rawName.trim();
		name = TRAILING_COPY_NUM.matcher(name).replaceAll("");
		name = MANGLED_EXT.matcher(name).replaceAll(".$1");
		name = COPY_BEFORE_EXT.matcher(name).replaceAll("$1");
		return name;
	}

	public static boolean isRomExtension(String fileName) {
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

	public static boolean isSupportedUpload(String fileName) {
		String low = fileName.toLowerCase(Locale.ROOT);
		return isRomExtension(low) || low.endsWith(".zip") || low.endsWith(".srm") || low.endsWith(".state");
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

	public File getSramFile(File romFile) {
		return new File(savesDir, stripExtension(romFile.getName()) + ".srm");
	}

	public File getStateFile(File romFile, int slot) {
		return new File(statesDir, stripExtension(romFile.getName()) + "_slot" + slot + ".state");
	}

	public boolean hasAnySaveForRom(File romFile) {
		if (getSramFile(romFile).exists()) return true;
		for (int s = 1; s <= 3; s++) {
			if (getStateFile(romFile, s).exists()) return true;
		}
		return false;
	}

	public List<File> listRoms() {
		File[] list = romsDir.listFiles();
		if (list == null || list.length == 0) {
			return Collections.emptyList();
		}
		List<File> roms = new ArrayList<>();
		for (File f : list) {
			if (f.isFile() && isRomExtension(f.getName()) && f.length() > 0) {
				roms.add(f);
			}
		}
		Collections.sort(roms, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		return roms;
	}

	/**
	 * Deinterleaves Super Magic Drive (.smd) 16KB blocks or strips 512-byte copier header
	 * into a clean flat binary Genesis ROM.
	 */
	public static byte[] deinterleaveIfSmd(byte[] data) {
		if (data == null || data.length <= 512) {
			return data;
		}

		boolean isSmdSize = ((data.length - 512) % 16384) == 0;
		boolean hasSmdSig = (data[8] & 0xFF) == 0xAA && (data[9] & 0xFF) == 0xBB;
		boolean isStandardSega = data.length > 0x104
			&& data[0x100] == 'S' && data[0x101] == 'E'
			&& data[0x102] == 'G' && data[0x103] == 'A';

		if ((hasSmdSig || isSmdSize) && !isStandardSega) {
			int bodyLen = data.length - 512;
			int numBlocks = bodyLen / 16384;
			byte[] result = new byte[numBlocks * 16384];
			int outIdx = 0;
			for (int b = 0; b < numBlocks; b++) {
				int blkOffset = 512 + b * 16384;
				int half = 8192;
				for (int i = 0; i < half; i++) {
					result[outIdx++] = data[blkOffset + half + i]; // Even byte
					result[outIdx++] = data[blkOffset + i];        // Odd byte
				}
			}
			return result;
		}

		// Plain 512-byte header without interleaving
		if (data.length > 0x104 + 512
			&& data[0x100 + 512] == 'S' && data[0x101 + 512] == 'E'
			&& data[0x102 + 512] == 'G' && data[0x103 + 512] == 'A') {
			byte[] trimmed = new byte[data.length - 512];
			System.arraycopy(data, 512, trimmed, 0, trimmed.length);
			return trimmed;
		}

		return data;
	}

	/**
	 * Imports a ROM (.smd/.bin/.gen/.md/.zip/...) or save (.srm/.state) stream into app storage.
	 * Returns the installed filename(s) description.
	 */
	public String importStream(InputStream input, String rawName) throws IOException {
		String clean = normalizeFileName(rawName);
		String low = clean.toLowerCase(Locale.ROOT);

		if (low.endsWith(".srm")) {
			byte[] bytes = readAllBytes(input, 2 * 1024 * 1024);
			File dst = new File(savesDir, clean);
			writeBytesAtomic(dst, bytes);
			return clean + " (Save SRAM)";
		}

		if (low.endsWith(".state")) {
			byte[] bytes = readAllBytes(input, 8 * 1024 * 1024);
			File dst = new File(statesDir, clean);
			writeBytesAtomic(dst, bytes);
			return clean + " (Save State)";
		}

		if (low.endsWith(".zip")) {
			try (ZipInputStream zis = new ZipInputStream(input)) {
				ZipEntry entry;
				while ((entry = zis.getNextEntry()) != null) {
					if (entry.isDirectory()) continue;
					String entryName = new File(entry.getName()).getName();
					if (entryName.startsWith("._") || entry.getName().contains("__MACOSX")) continue;
					if (isRomExtension(entryName)) {
						byte[] rawRom = readAllBytes(zis, 16 * 1024 * 1024);
						return saveProcessedRom(entryName, rawRom);
					}
				}
			}
			throw new IOException("No se encontró ninguna ROM compatible dentro del ZIP");
		}

		if (isRomExtension(low)) {
			byte[] rawRom = readAllBytes(input, 16 * 1024 * 1024);
			return saveProcessedRom(clean, rawRom);
		}

		throw new IOException("Formato no compatible: " + rawName);
	}

	private String saveProcessedRom(String fileName, byte[] rawBytes) throws IOException {
		String low = fileName.toLowerCase(Locale.ROOT);
		byte[] finalBytes = rawBytes;
		String destName = fileName;

		boolean isGenesisCandidate = low.endsWith(".smd") || low.endsWith(".bin")
			|| low.endsWith(".gen") || low.endsWith(".md") || low.endsWith(".68k");
		if (isGenesisCandidate) {
			byte[] converted = deinterleaveIfSmd(rawBytes);
			if (converted != rawBytes) {
				finalBytes = converted;
				if (low.endsWith(".smd")) {
					destName = stripExtension(fileName) + ".bin";
				}
			}
		}

		File dst = new File(romsDir, destName);
		writeBytesAtomic(dst, finalBytes);
		return destName + " (" + formatBytes(finalBytes.length) + ")";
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
