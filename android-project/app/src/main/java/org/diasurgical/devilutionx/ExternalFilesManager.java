package org.diasurgical.devilutionx;

import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExternalFilesManager {
	public static final String[] REQUIRED_HELLFIRE_MPQS = new String[]{
		"hellfire.mpq", "hfmonk.mpq", "hfmusic.mpq", "hfvoice.mpq"
	};

	private static final Pattern TRAILING_COPY_NUM = Pattern.compile("\\s*\\(\\d+\\)\\s*$");
	private static final Pattern MANGLED_EXT = Pattern.compile(
		"\\.(mpq|sv|hsv|dsv|ini)\\.(bin|txt|dat|octet-stream|download)$", Pattern.CASE_INSENSITIVE
	);
	private static final Pattern COPY_BEFORE_EXT = Pattern.compile(
		"\\s*\\(\\d+\\)(\\.(?:mpq|sv|hsv|dsv|ini))$", Pattern.CASE_INSENSITIVE
	);
	private static final Pattern STANDARD_SAVE = Pattern.compile(
		"^(single|spawn|multi|share)_(\\d+)\\.(sv|hsv|dsv)$"
	);

	private final String externalFilesDirectory;

	public ExternalFilesManager(Context context) {
		externalFilesDirectory = chooseExternalFilesDirectory(context);
		File dir = new File(externalFilesDirectory);
		if (!dir.exists()) {
			//noinspection ResultOfMethodCallIgnored
			dir.mkdirs();
		}
	}

	public String getExternalFilesDirectory() {
		return externalFilesDirectory;
	}

	public boolean hasFile(String fileName) {
		File file = getFile(fileName);
		return file.exists() && file.length() > 0;
	}

	public boolean hasFileIgnoreCase(String fileName) {
		File found = findFileIgnoreCase(fileName);
		return found != null && found.exists() && found.length() > 0;
	}

	public File findFileIgnoreCase(String fileName) {
		File direct = getFile(fileName);
		if (direct.exists()) {
			return direct;
		}
		File dir = new File(externalFilesDirectory);
		File[] list = dir.listFiles();
		if (list == null) {
			return null;
		}
		String target = fileName.toLowerCase(Locale.ROOT);
		for (File f : list) {
			if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).equals(target)) {
				return f;
			}
		}
		return null;
	}

	public List<File> listAllFiles() {
		File dir = new File(externalFilesDirectory);
		File[] list = dir.listFiles();
		if (list == null || list.length == 0) {
			return Collections.emptyList();
		}
		List<File> result = new ArrayList<>();
		for (File f : list) {
			if (f.isFile() && !f.getName().endsWith(".tmp") && !f.getName().endsWith("~")) {
				result.add(f);
			}
		}
		Collections.sort(result, (a, b) -> a.getName().compareToIgnoreCase(b.getName()));
		return result;
	}

	public Set<String> getLowercaseFileSet() {
		Set<String> set = new HashSet<>();
		for (File f : listAllFiles()) {
			set.add(f.getName().toLowerCase(Locale.ROOT));
		}
		return set;
	}

	public long fileSize(String fileName) {
		File file = findFileIgnoreCase(fileName);
		return file != null ? file.length() : 0L;
	}

	public File getFile(String fileName) {
		return new File(externalFilesDirectory, fileName);
	}

	public void deleteOtherCasingVariants(String canonicalName) {
		File dir = new File(externalFilesDirectory);
		File[] list = dir.listFiles();
		if (list == null) {
			return;
		}
		String lower = canonicalName.toLowerCase(Locale.ROOT);
		for (File f : list) {
			if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).equals(lower) && !f.getName().equals(canonicalName)) {
				//noinspection ResultOfMethodCallIgnored
				f.delete();
			}
		}
	}

	public void deleteFileIgnoreCase(String fileName) {
		File dir = new File(externalFilesDirectory);
		File[] list = dir.listFiles();
		if (list == null) {
			return;
		}
		String lower = fileName.toLowerCase(Locale.ROOT);
		for (File f : list) {
			if (f.isFile() && f.getName().toLowerCase(Locale.ROOT).equals(lower)) {
				//noinspection ResultOfMethodCallIgnored
				f.delete();
			}
		}
	}

	public static String normalizeUploadName(String rawName) {
		if (rawName == null) {
			return "";
		}
		String name = rawName.trim().toLowerCase(Locale.ROOT);
		name = TRAILING_COPY_NUM.matcher(name).replaceAll("");
		name = MANGLED_EXT.matcher(name).replaceAll(".$1");
		name = COPY_BEFORE_EXT.matcher(name).replaceAll("$1");
		return name;
	}

	public static boolean isSupportedName(String lowerName) {
		return lowerName.endsWith(".mpq")
			|| lowerName.endsWith(".hsv")
			|| lowerName.endsWith(".sv")
			|| lowerName.endsWith(".dsv")
			|| lowerName.endsWith(".ini");
	}

	public static int findNextFreeSlot(String prefix, String ext, Set<String> occupiedLower) {
		for (int i = 0; i < 10; i++) {
			String candidate = (prefix + i + "." + ext).toLowerCase(Locale.ROOT);
			if (!occupiedLower.contains(candidate)) {
				occupiedLower.add(candidate);
				return i;
			}
		}
		return 0;
	}

	public static String resolveDestinationFilename(String cleanLower, Set<String> occupiedLower, boolean hasDiabdat) {
		if (cleanLower.endsWith(".mpq")) {
			return cleanLower;
		}
		if (cleanLower.endsWith(".ini")) {
			return "diablo.ini";
		}
		if (cleanLower.contains("stash")) {
			String stashName = cleanLower.endsWith(".hsv") ? "stash.hsv" : "stash.sv";
			occupiedLower.add(stashName);
			return stashName;
		}

		String ext = cleanLower.endsWith(".hsv") ? "hsv" : "sv";
		String prefix = "single_";
		if (cleanLower.startsWith("multi_")) {
			prefix = "multi_";
		} else if (cleanLower.startsWith("share_")) {
			prefix = "share_";
		} else if (cleanLower.startsWith("spawn_")) {
			prefix = "spawn_";
		} else if (!hasDiabdat && !cleanLower.startsWith("single_")) {
			prefix = "spawn_";
		}

		Matcher m = STANDARD_SAVE.matcher(cleanLower);
		int chosenSlot;
		if (m.matches()) {
			int requested = 0;
			try {
				requested = Integer.parseInt(m.group(2));
			} catch (NumberFormatException ignored) {
			}
			if (requested >= 0 && requested < 10) {
				chosenSlot = requested;
				occupiedLower.add((prefix + chosenSlot + "." + ext).toLowerCase(Locale.ROOT));
			} else {
				chosenSlot = findNextFreeSlot(prefix, ext, occupiedLower);
			}
		} else {
			chosenSlot = findNextFreeSlot(prefix, ext, occupiedLower);
		}
		return prefix + chosenSlot + "." + ext;
	}

	public List<String> getMissingHellfireMpqs() {
		Set<String> present = getLowercaseFileSet();
		List<String> missing = new ArrayList<>();
		for (String req : REQUIRED_HELLFIRE_MPQS) {
			if (!present.contains(req)) {
				missing.add(req);
			}
		}
		return missing;
	}

	public String readIniText() {
		File ini = findFileIgnoreCase("diablo.ini");
		if (ini == null || !ini.exists()) {
			return "";
		}
		try (FileInputStream fis = new FileInputStream(ini)) {
			byte[] data = new byte[(int) Math.min(ini.length(), 1024 * 1024)];
			int read = fis.read(data);
			return read > 0 ? new String(data, 0, read, StandardCharsets.UTF_8) : "";
		} catch (IOException e) {
			Log.w("ExternalFilesManager", "Failed reading diablo.ini", e);
			return "";
		}
	}

	public void writeIniText(String content) {
		deleteOtherCasingVariants("diablo.ini");
		File ini = getFile("diablo.ini");
		try (FileOutputStream fos = new FileOutputStream(ini)) {
			fos.write(content.getBytes(StandardCharsets.UTF_8));
		} catch (IOException e) {
			Log.w("ExternalFilesManager", "Failed writing diablo.ini", e);
		}
	}

	public static String setIniKey(String iniText, String section, String key, String value) {
		String normalized = iniText == null ? "" : iniText.replace("\r\n", "\n");
		List<String> lines = new ArrayList<>(Arrays.asList(normalized.split("\n", -1)));
		String sectionHeader = "[" + section + "]";
		int sectionIdx = -1;
		for (int i = 0; i < lines.size(); i++) {
			if (lines.get(i).trim().equalsIgnoreCase(sectionHeader)) {
				sectionIdx = i;
				break;
			}
		}

		String keyPrefix = key.toLowerCase(Locale.ROOT) + "=";
		if (sectionIdx == -1) {
			if (!lines.isEmpty() && !lines.get(lines.size() - 1).trim().isEmpty()) {
				lines.add("");
			}
			lines.add(sectionHeader);
			lines.add(key + "=" + value);
		} else {
			int nextSection = lines.size();
			int existingKeyIdx = -1;
			for (int i = sectionIdx + 1; i < lines.size(); i++) {
				String trimmed = lines.get(i).trim();
				if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
					nextSection = i;
					break;
				}
				String noSpaces = trimmed.replaceAll("\\s*=\\s*", "=").toLowerCase(Locale.ROOT);
				if (noSpaces.startsWith(keyPrefix)) {
					existingKeyIdx = i;
					break;
				}
			}
			if (existingKeyIdx != -1) {
				lines.set(existingKeyIdx, key + "=" + value);
			} else {
				lines.add(nextSection, key + "=" + value);
			}
		}

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < lines.size(); i++) {
			if (i > 0) sb.append('\n');
			sb.append(lines.get(i));
		}
		return sb.toString();
	}

	public void ensureNightmareDefaults(boolean forceHellfire) {
		String ini = readIniText();
		boolean wasEmpty = ini.trim().isEmpty();
		if (wasEmpty) {
			ini = "[Game]\nTest Barbarian=1\nTest Bard=1\nRun in Town=1\nCow Quest=1\nTheo Quest=1\n\n[Mods]\nclock=1\n";
		} else {
			ini = setIniKey(ini, "Game", "Test Barbarian", "1");
			ini = setIniKey(ini, "Game", "Test Bard", "1");
			ini = setIniKey(ini, "Game", "Run in Town", "1");
			ini = setIniKey(ini, "Mods", "clock", "1");
		}
		if (forceHellfire) {
			// StartUpGameMode enum: Ask=0, Hellfire=1, Diablo=2
			ini = setIniKey(ini, "GameMode", "Game", "1");
			ini = setIniKey(ini, "Mods", "Hellfire", "1");
		}
		if (wasEmpty || forceHellfire) {
			writeIniText(ini);
		}
	}

	public void setGameMode(boolean hellfire) {
		String ini = readIniText();
		if (ini.trim().isEmpty()) {
			ini = "[Game]\nTest Barbarian=1\nTest Bard=1\nRun in Town=1\nCow Quest=1\nTheo Quest=1\n";
		}
		ini = setIniKey(ini, "GameMode", "Game", hellfire ? "1" : "2");
		ini = setIniKey(ini, "Mods", "Hellfire", hellfire ? "1" : "0");
		ini = setIniKey(ini, "Mods", "clock", "1");
		writeIniText(ini);
	}

	public boolean isHellfireMode() {
		String ini = readIniText();
		boolean gameMode = false;
		for (String line : ini.split("\n")) {
			String trimmed = line.trim();
			if (trimmed.startsWith("[")) {
				gameMode = trimmed.equalsIgnoreCase("[GameMode]");
			} else if (gameMode && trimmed.matches("(?i)Game\\s*=\\s*[12]")) {
				return trimmed.endsWith("1");
			}
		}
		return getMissingHellfireMpqs().isEmpty();
	}

	public static String formatBytes(long bytes) {
		if (bytes < 1024L) return bytes + " B";
		double kb = bytes / 1024.0;
		if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
		double mb = kb / 1024.0;
		return String.format(Locale.US, "%.1f MB", mb);
	}

	public void migrateFile(File file) {
		File newPath = new File(externalFilesDirectory, file.getName());

		if (newPath.exists()) {
			if (file.canWrite()) {
				//noinspection ResultOfMethodCallIgnored
				file.delete();
			}
			return;
		}
		if (!file.renameTo(newPath)) {
			if (copyFile(file, newPath) && file.canWrite()) {
				//noinspection ResultOfMethodCallIgnored
				file.delete();
			}
		}
	}

	private String chooseExternalFilesDirectory(Context context) {
		if (Build.VERSION.SDK_INT >= 19) {
			File[] externalDirs = context.getExternalFilesDirs(null);

			for (File dir : externalDirs) {
				if (dir == null) {
					continue;
				}
				File[] iniFiles = dir.listFiles((dir1, name) -> name.equalsIgnoreCase("diablo.ini"));
				if (iniFiles != null && iniFiles.length > 0) {
					return dir.getAbsolutePath();
				}
			}

			for (File dir : externalDirs) {
				if (dir == null) {
					continue;
				}
				File[] lastFiles = dir.listFiles();
				if (lastFiles != null && lastFiles.length > 0) {
					return dir.getAbsolutePath();
				}
			}
		}

		// Fallback to the primary external storage directory
		File primary = context.getExternalFilesDir(null);
		return primary != null ? primary.getAbsolutePath() : context.getFilesDir().getAbsolutePath();
	}

	public boolean copyFile(File src, File dst) {
		try {
			try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dst)) {
				byte[] buf = new byte[256 * 1024];
				int len;
				while ((len = in.read(buf)) > 0) {
					out.write(buf, 0, len);
				}
			}
		} catch (IOException exception) {
			Log.e("copyFile", exception.getMessage() != null ? exception.getMessage() : "IOException");
			if (dst.exists()) {
				//noinspection ResultOfMethodCallIgnored
				dst.delete();
			}
			return false;
		}

		return true;
	}
}
