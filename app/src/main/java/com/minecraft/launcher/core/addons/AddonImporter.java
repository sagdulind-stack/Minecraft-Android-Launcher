package com.minecraft.launcher.core.addons;

import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Imports a user-selected archive using Android's Storage Access Framework. */
public final class AddonImporter {
    private AddonImporter() {}

    public static File importFile(ContentResolver resolver, Uri source, File serverDirectory,
                                  boolean resourcePack) throws Exception {
        String folder = resourcePack ? "resource_packs" : "behavior_packs";
        File targetFolder = new File(serverDirectory, folder);
        if (!targetFolder.exists() && !targetFolder.mkdirs())
            throw new IllegalStateException("Cannot create add-on folder");
        String name = displayName(resolver, source);
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        String lower = name.toLowerCase(java.util.Locale.ROOT);
        if (!(lower.endsWith(".mcpack") || lower.endsWith(".mcaddon") || lower.endsWith(".zip")))
            throw new IllegalArgumentException("Supported formats: .mcpack, .mcaddon, .zip");
        File target = new File(targetFolder, System.currentTimeMillis() + "-" + name);
        try (InputStream in = resolver.openInputStream(source); FileOutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IllegalStateException("Cannot open selected file");
            byte[] buffer = new byte[16384]; int n; long total = 0;
            while ((n = in.read(buffer)) != -1) {
                total += n;
                if (total > 512L * 1024L * 1024L)
                    throw new IllegalArgumentException("Add-on exceeds 512 MiB import limit");
                out.write(buffer, 0, n);
            }
            out.getFD().sync();
        } catch (Exception e) {
            target.delete();
            throw e;
        }
        return target;
    }

    private static String displayName(ContentResolver resolver, Uri uri) {
        try (Cursor cursor = resolver.query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String value = cursor.getString(index);
                    if (value != null && !value.trim().isEmpty()) return value;
                }
            }
        } catch (Exception ignored) { }
        String fallback = uri.getLastPathSegment();
        return fallback == null ? "imported-addon.mcpack" : fallback;
    }
}
