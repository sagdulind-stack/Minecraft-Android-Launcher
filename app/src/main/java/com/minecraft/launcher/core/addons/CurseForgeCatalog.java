package com.minecraft.launcher.core.addons;

import com.minecraft.launcher.core.server.ServerProfile;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Official CurseForge Minecraft catalogue client. A reviewed API key is required by CurseForge. */
public final class CurseForgeCatalog {
    private static final String API = "https://api.curseforge.com/v1";
    private static final int MINECRAFT_GAME_ID = 432;
    private static final long MAX_DOWNLOAD_BYTES = 1024L * 1024L * 1024L;

    public static final class Mod {
        public final int id;
        public final String name;
        public final String summary;
        public final long downloads;
        Mod(JSONObject json) {
            id = json.optInt("id");
            name = json.optString("name");
            summary = json.optString("summary");
            downloads = json.optLong("downloadCount");
        }
        @Override public String toString() { return name + " · " + downloads + " downloads"; }
    }

    public static final class ModFile {
        public final int id;
        public final int modId;
        public final String displayName;
        public final String fileName;
        public final String downloadUrl;
        public final String sha1;
        public final List<String> gameVersions;
        ModFile(JSONObject json) {
            id = json.optInt("id");
            modId = json.optInt("modId");
            displayName = json.optString("displayName");
            fileName = json.optString("fileName");
            downloadUrl = json.optString("downloadUrl", "");
            gameVersions = strings(json.optJSONArray("gameVersions"));
            String hash = "";
            JSONArray hashes = json.optJSONArray("hashes");
            if (hashes != null) for (int i=0; i<hashes.length(); i++) {
                JSONObject item = hashes.optJSONObject(i);
                if (item != null && item.optInt("algo", -1) == 1) { hash = item.optString("value"); break; }
            }
            sha1 = hash;
        }
    }

    private CurseForgeCatalog() {}

    public static List<Mod> search(String query, ServerProfile profile, String apiKey) throws Exception {
        if (query == null || query.trim().isEmpty()) throw new IllegalArgumentException("Search query is empty");
        String engine = profile.engineId.toLowerCase(Locale.ROOT);
        int classId;
        if ("paper".equals(engine) || "purpur".equals(engine) || "folia".equals(engine)
                || "spigot".equals(engine) || "bukkit".equals(engine)) classId = 5;
        else if ("fabric".equals(engine) || "forge".equals(engine) || "neoforge".equals(engine)
                || "quilt".equals(engine)) classId = 6;
        else throw new UnsupportedOperationException("CurseForge installation is intended for mod/plugin-capable Java engines");
        int loaderType = modLoaderType(engine);
        String address = API + "/mods/search?gameId=" + MINECRAFT_GAME_ID
                + "&classId=" + classId + "&searchFilter=" + URLEncoder.encode(query.trim(), "UTF-8")
                + "&gameVersion=" + URLEncoder.encode(profile.minecraftVersion, "UTF-8")
                + (loaderType == 0 ? "" : "&modLoaderType=" + loaderType)
                + "&pageSize=20&sortField=2&sortOrder=desc";
        JSONObject response = getJson(address, apiKey);
        JSONArray data = response.optJSONArray("data");
        ArrayList<Mod> result = new ArrayList<>();
        if (data != null) for (int i=0; i<data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item != null && item.optInt("id") > 0) result.add(new Mod(item));
        }
        return result;
    }

    public static List<ModFile> compatibleFiles(int modId, ServerProfile profile, String apiKey) throws Exception {
        if (modId <= 0) throw new IllegalArgumentException("Invalid CurseForge project id");
        String engine = profile.engineId.toLowerCase(Locale.ROOT);
        int loaderType = modLoaderType(engine);
        String address = API + "/mods/" + modId + "/files?gameVersion="
                + URLEncoder.encode(profile.minecraftVersion, "UTF-8")
                + (loaderType == 0 ? "" : "&modLoaderType=" + loaderType) + "&pageSize=50";
        JSONObject response = getJson(address, apiKey);
        JSONArray data = response.optJSONArray("data");
        ArrayList<ModFile> result = new ArrayList<>();
        if (data != null) for (int i=0; i<data.length(); i++) {
            JSONObject item = data.optJSONObject(i);
            if (item == null) continue;
            ModFile file = new ModFile(item);
            if (!file.fileName.isEmpty() && !file.sha1.isEmpty()
                    && file.gameVersions.contains(profile.minecraftVersion)) result.add(file);
        }
        return result;
    }

    private static int modLoaderType(String engine) {
        switch (engine) {
            case "forge": return 1;
            case "fabric": return 4;
            case "quilt": return 5;
            case "neoforge": return 6;
            default: return 0;
        }
    }

    public static File install(ModFile file, ServerProfile profile, File serverDirectory,
                               String apiKey) throws Exception {
        if (file == null) throw new IllegalArgumentException("No CurseForge file selected");
        String downloadUrl = file.downloadUrl;
        if (downloadUrl.isEmpty()) {
            JSONObject resolved = getJson(API + "/mods/" + file.modId + "/files/" + file.id + "/download-url", apiKey);
            downloadUrl = resolved.optString("data", "");
        }
        if (downloadUrl.isEmpty())
            throw new IllegalStateException("CurseForge did not provide a permitted download URL for this file");
        String engine = profile.engineId.toLowerCase(Locale.ROOT);
        String folder;
        if ("paper".equals(engine) || "purpur".equals(engine) || "folia".equals(engine)
                || "spigot".equals(engine) || "bukkit".equals(engine)) folder = "plugins";
        else if ("fabric".equals(engine) || "forge".equals(engine) || "neoforge".equals(engine)
                || "quilt".equals(engine)) folder = "mods";
        else throw new UnsupportedOperationException("This server engine cannot install CurseForge Java add-ons");
        File targetFolder = new File(serverDirectory, folder);
        if (!targetFolder.exists() && !targetFolder.mkdirs()) throw new IllegalStateException("Cannot create " + folder);
        String safe = file.fileName.replaceAll("[^A-Za-z0-9._-]", "_");
        File target = new File(targetFolder, safe);
        download(downloadUrl, target, file.sha1, apiKey);
        return target;
    }

    private static JSONObject getJson(String address, String apiKey) throws Exception {
        HttpURLConnection connection = open(address, apiKey);
        try {
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder body = new StringBuilder();
            if (stream != null) try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line; while ((line = reader.readLine()) != null) body.append(line);
            }
            if (status == 401 || status == 403)
                throw new SecurityException("CurseForge rejected the API key (HTTP " + status + "). Apply for an approved key in the CurseForge developer console.");
            if (status < 200 || status >= 300) throw new IllegalStateException("CurseForge API HTTP " + status + ": " + body);
            return new JSONObject(body.toString());
        } finally { connection.disconnect(); }
    }

    private static HttpURLConnection open(String address, String apiKey) throws Exception {
        if (apiKey == null || apiKey.trim().isEmpty()) throw new SecurityException("CurseForge API key is required");
        URL url = new URL(address);
        if (!"https".equalsIgnoreCase(url.getProtocol()) || !"api.curseforge.com".equalsIgnoreCase(url.getHost()))
            throw new SecurityException("Only the official CurseForge API is allowed");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(25000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("x-api-key", apiKey.trim());
        c.setRequestProperty("User-Agent", "Minecraft-Android-Launcher/0.1.0-beta");
        return c;
    }

    private static void download(String address, File destination, String expectedSha1, String apiKey) throws Exception {
        URL url = new URL(address);
        if (!"https".equalsIgnoreCase(url.getProtocol()) || !allowedCdn(url.getHost()))
            throw new SecurityException("Untrusted CurseForge download host");
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(60000); c.setInstanceFollowRedirects(false);
        c.setRequestProperty("x-api-key", apiKey.trim());
        int status = c.getResponseCode();
        if (status < 200 || status >= 300) {
            c.disconnect();
            if (status == 401 || status == 403) throw new SecurityException("CurseForge CDN requires a valid approved API key (HTTP " + status + ")");
            throw new IllegalStateException("CurseForge download HTTP " + status);
        }
        if (!"https".equalsIgnoreCase(c.getURL().getProtocol()) || !allowedCdn(c.getURL().getHost())) {
            c.disconnect(); throw new SecurityException("Unsafe CurseForge redirect rejected");
        }
        long length = c.getContentLengthLong();
        if (length > MAX_DOWNLOAD_BYTES) { c.disconnect(); throw new IllegalArgumentException("File exceeds 1 GiB limit"); }
        File part = new File(destination.getAbsolutePath() + ".part");
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        long total = 0;
        try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(part)) {
            byte[] buffer = new byte[32768]; int count;
            while ((count = in.read(buffer)) != -1) {
                total += count;
                if (total > MAX_DOWNLOAD_BYTES) throw new IllegalArgumentException("File exceeds 1 GiB limit");
                digest.update(buffer, 0, count); out.write(buffer, 0, count);
            }
            out.getFD().sync();
        } catch (Exception e) { part.delete(); throw e; }
        finally { c.disconnect(); }
        if (!hex(digest.digest()).equalsIgnoreCase(expectedSha1)) {
            part.delete(); throw new SecurityException("CurseForge SHA-1 verification failed");
        }
        try {
            try {
                java.nio.file.Files.move(part.toPath(), destination.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING,
                        java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException unsupported) {
                java.nio.file.Files.move(part.toPath(), destination.toPath(),
                        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Exception e) {
            part.delete();
            throw new IllegalStateException("Cannot finalize CurseForge download", e);
        }
    }

    private static boolean allowedCdn(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        return h.equals("edge.forgecdn.net") || h.endsWith(".forgecdn.net");
    }

    private static List<String> strings(JSONArray values) {
        ArrayList<String> result = new ArrayList<>();
        if (values != null) for (int i=0; i<values.length(); i++) result.add(values.optString(i));
        return result;
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format(Locale.ROOT, "%02x", b & 0xff));
        return out.toString();
    }
}
