package com.minecraft.launcher.core.download;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;

/** Metadata adapters for official Mojang and PaperMC-family release services. */
public final class ServerArtifactCatalog {
    public static final class Artifact {
        public final String engine, gameVersion, build, fileName, downloadUrl, sha1, sha256;
        Artifact(String e,String v,String b,String n,String u,String s1,String s256) {
            engine=e; gameVersion=v; build=b; fileName=n; downloadUrl=u; sha1=s1; sha256=s256;
        }
    }

    private ServerArtifactCatalog() {}

    public static List<String> vanillaVersions() throws Exception {
        JSONObject manifest=getJson("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
        JSONArray versions=manifest.getJSONArray("versions");
        ArrayList<String> result=new ArrayList<>();
        for(int i=0;i<versions.length();i++) result.add(versions.getJSONObject(i).getString("id"));
        return result;
    }

    public static Artifact vanillaServer(String version) throws Exception {
        JSONObject manifest=getJson("https://piston-meta.mojang.com/mc/game/version_manifest_v2.json");
        JSONArray versions=manifest.getJSONArray("versions");
        String metadataUrl=null;
        for(int i=0;i<versions.length();i++) {
            JSONObject item=versions.getJSONObject(i);
            if(version.equals(item.optString("id"))) { metadataUrl=item.optString("url"); break; }
        }
        if(metadataUrl==null) throw new IllegalArgumentException("Unknown official Minecraft version");
        JSONObject metadata=getJson(metadataUrl);
        JSONObject downloads=metadata.getJSONObject("downloads");
        JSONObject server=downloads.optJSONObject("server");
        if(server==null) throw new IllegalStateException("Official server download is unavailable for this version");
        return new Artifact("vanilla",version,"", "server.jar",server.getString("url"),
                server.optString("sha1"),"");
    }

    public static Artifact paperLatest(String project, String version) throws Exception {
        if(!"paper".equals(project) && !"folia".equals(project))
            throw new IllegalArgumentException("Only Paper and Folia are supported by this adapter");
        String base="https://api.papermc.io/v2/projects/"+project+"/versions/"+segment(version)+"/builds";
        JSONObject response=getJson(base);
        JSONArray builds=response.getJSONArray("builds");
        if(builds.length()==0) throw new IllegalStateException("No builds for selected version");
        JSONObject build=builds.getJSONObject(builds.length()-1);
        JSONObject downloads=build.getJSONObject("downloads");
        JSONObject application=downloads.getJSONObject("application");
        String name=application.getString("name");
        return new Artifact(project,version,String.valueOf(build.getInt("build")),name,
                "https://api.papermc.io/v2/projects/"+project+"/versions/"+segment(version)+"/builds/"
                        +build.getInt("build")+"/downloads/"+segment(name),
                "",application.optString("sha256"));
    }

    public static Artifact purpurLatest(String version) throws Exception {
        JSONObject response=getJson("https://api.purpurmc.org/v2/purpur/"+segment(version));
        JSONArray builds=response.getJSONObject("builds").getJSONArray("all");
        if(builds.length()==0) throw new IllegalStateException("No Purpur builds for selected version");
        String build=String.valueOf(builds.getInt(builds.length()-1));
        String url="https://api.purpurmc.org/v2/purpur/"+segment(version)+"/"+build+"/download";
        return new Artifact("purpur",version,build,"purpur-"+version+"-"+build+".jar",url,"","");
    }

    private static String segment(String value) throws Exception {
        if(value==null || !value.matches("[A-Za-z0-9._-]+")) throw new IllegalArgumentException("Invalid version");
        return URLEncoder.encode(value,"UTF-8");
    }

    private static JSONObject getJson(String address) throws Exception {
        URL url=new URL(address);
        if(!"https".equalsIgnoreCase(url.getProtocol())) throw new SecurityException("HTTPS required");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(25000);
        c.setRequestProperty("User-Agent","Minecraft-Android-Launcher/0.1.0-beta");
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
            return new JSONObject(b.toString());
        } finally { c.disconnect(); }
    }
}
