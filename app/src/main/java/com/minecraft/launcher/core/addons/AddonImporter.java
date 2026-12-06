package com.minecraft.launcher.core.addons;

import android.content.ContentResolver;
import android.net.Uri;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/** Copies user-selected add-on archives into one server's private add-on directory. */
public final class AddonImporter {
    private AddonImporter() {}

    public static File importFile(ContentResolver resolver, Uri source, File serverDirectory,
                                  boolean resourcePack) throws Exception {
        String folder = resourcePack ? "resource_packs" : "behavior_packs";
        File targetFolder = new File(serverDirectory, folder);
        if (!targetFolder.exists() && !targetFolder.mkdirs()) throw new IllegalStateException("Cannot create add-on folder");
        String name = source.getLastPathSegment();
        if (name == null || name.trim().isEmpty()) name = "imported-addon.mcpack";
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (!(name.endsWith(".mcpack") || name.endsWith(".mcaddon") || name.endsWith(".zip")))
            throw new IllegalArgumentException("Supported formats: .mcpack, .mcaddon, .zip");
        File target = new File(targetFolder, System.currentTimeMillis() + "-" + name);
        try (InputStream in = resolver.openInputStream(source); FileOutputStream out = new FileOutputStream(target)) {
            if (in == null) throw new IllegalStateException("Cannot open selected file");
            byte[] buffer = new byte[16384]; int n; long total=0;
            while ((n=in.read(buffer))!=-1) {
                total += n;
                if (total > 512L*1024L*1024L) throw new IllegalArgumentException("Add-on exceeds 512 MiB import limit");
                out.write(buffer,0,n);
            }
            out.getFD().sync();
        } catch (Exception e) {
            target.delete();
            throw e;
        }
        return target;
    }
}
