package com.minecraft.launcher.core.server;

import com.minecraft.launcher.core.download.ServerArtifactCatalog;
import com.minecraft.launcher.core.download.VerifiedDownloader;
import java.io.File;

/** Downloads supported server artifacts into the selected profile after official metadata lookup. */
public final class ServerInstallCoordinator {
    public static final class Result {
        public final File jar;
        public final String message;
        Result(File f,String m){jar=f;message=m;}
    }
    private ServerInstallCoordinator() {}

    public static Result install(ServerProfile profile, File serverDirectory) throws Exception {
        ServerArtifactCatalog.Artifact artifact;
        switch(profile.engineId.toLowerCase(java.util.Locale.ROOT)) {
            case "vanilla": artifact=ServerArtifactCatalog.vanillaServer(profile.minecraftVersion); break;
            case "paper": artifact=ServerArtifactCatalog.paperLatest("paper",profile.minecraftVersion); break;
            case "folia": artifact=ServerArtifactCatalog.paperLatest("folia",profile.minecraftVersion); break;
            case "purpur": artifact=ServerArtifactCatalog.purpurLatest(profile.minecraftVersion); break;
            default:
                throw new UnsupportedOperationException("For this engine an installer/loader-specific workflow is required; no direct JAR download is offered.");
        }
        File jar=new File(serverDirectory,"server.jar");
        if(artifact.sha256!=null && !artifact.sha256.isEmpty())
            VerifiedDownloader.download(artifact.downloadUrl,jar,artifact.sha256);
        else if(artifact.sha1!=null && !artifact.sha1.isEmpty())
            VerifiedDownloader.downloadSha1(artifact.downloadUrl,jar,artifact.sha1);
        else
            VerifiedDownloader.download(artifact.downloadUrl,jar,null);
        return new Result(jar,artifact.engine+" "+artifact.gameVersion+" downloaded. Publisher checksum "
                +((artifact.sha1==null || artifact.sha1.isEmpty()) && (artifact.sha256==null || artifact.sha256.isEmpty())
                ?"was not provided; HTTPS source only.":"verified.") );
    }
}
