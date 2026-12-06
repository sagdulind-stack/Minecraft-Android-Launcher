package com.minecraft.launcher.core.addons;

import com.minecraft.launcher.core.download.ProjectCatalog;
import com.minecraft.launcher.core.download.VerifiedDownloader;
import com.minecraft.launcher.core.server.ServerProfile;
import java.io.File;
import java.util.List;

/** Installs a Modrinth file only when the release explicitly matches the selected game version and loader. */
public final class ModrinthInstaller {
    private ModrinthInstaller() {}

    public static File install(String projectId, ServerProfile server, String projectType,
                               File serverDirectory) throws Exception {
        List<ProjectCatalog.VersionFile> versions=ProjectCatalog.versions(projectId);
        ProjectCatalog.VersionFile selected=null;
        String engine=server.engineId.toLowerCase(java.util.Locale.ROOT);
        for(ProjectCatalog.VersionFile version:versions) {
            if(!version.gameVersions.contains(server.minecraftVersion)) continue;
            boolean loaderMatch="resourcepack".equals(projectType) || "datapack".equals(projectType)
                    || version.loaders.contains(engine);
            if(!loaderMatch && ("paper".equals(engine)||"purpur".equals(engine)||"folia".equals(engine)||"spigot".equals(engine)||"bukkit".equals(engine)))
                loaderMatch=version.loaders.contains("paper")||version.loaders.contains("purpur")
                        ||version.loaders.contains("spigot")||version.loaders.contains("bukkit");
            if(loaderMatch && (selected==null || version.primary)) {
                selected=version;
                if(version.primary) break;
            }
        }
        if(selected==null) throw new IllegalStateException("No release explicitly matches Minecraft "
                +server.minecraftVersion+" and loader "+engine);
        if(selected.sha256==null || selected.sha256.trim().isEmpty())
            throw new SecurityException("Modrinth did not provide SHA-256 for the selected file; installation is blocked.");
        if(selected.downloadUrl==null || selected.downloadUrl.trim().isEmpty())
            throw new IllegalStateException("Modrinth did not provide a direct download URL.");
        String folder;
        switch(projectType) {
            case "plugin": folder="plugins"; break;
            case "mod": folder="mods"; break;
            case "resourcepack": folder="resource_packs"; break;
            case "datapack": folder="world/datapacks"; break;
            default: throw new IllegalArgumentException("Unsupported Modrinth project type: "+projectType);
        }
        File destinationFolder=new File(serverDirectory,folder);
        if(!destinationFolder.exists()&&!destinationFolder.mkdirs()) throw new IllegalStateException("Cannot create add-on folder");
        String safe=selected.fileName.replaceAll("[^A-Za-z0-9._-]","_");
        File target=new File(destinationFolder,safe);
        return VerifiedDownloader.download(selected.downloadUrl,target,selected.sha256);
    }
}
