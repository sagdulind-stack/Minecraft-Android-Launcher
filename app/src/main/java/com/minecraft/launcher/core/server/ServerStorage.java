package com.minecraft.launcher.core.server;

import android.content.Context;
import java.io.File;
import java.io.IOException;

/** Creates isolated private folders for every server profile. */
public final class ServerStorage {
    private final File serversRoot;

    public ServerStorage(Context context) {
        serversRoot = new File(context.getFilesDir(), "servers");
    }

    public File createLayout(ServerProfile profile) throws IOException {
        File root = new File(serversRoot, profile.id);
        String[] folders = {"world", "plugins", "mods", "resource_packs", "behavior_packs", "datapacks",
                "config", "logs", "runtime", "downloads"};
        if (!root.exists() && !root.mkdirs()) throw new IOException("Cannot create server directory");
        for (String folder : folders) {
            File dir = new File(root, folder);
            if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create " + folder);
        }
        return root;
    }

    public File directory(ServerProfile profile) {
        return new File(serversRoot, profile.id);
    }

    public boolean delete(ServerProfile profile) {
        return deleteRecursively(directory(profile));
    }

    private boolean deleteRecursively(File file) {
        if (!file.exists()) return true;
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) for (File child : children) if (!deleteRecursively(child)) return false;
        }
        return file.delete();
    }
}
