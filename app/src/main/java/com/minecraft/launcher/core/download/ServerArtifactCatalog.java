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
        String address="https://fill.papermc.io/v3/projects/"+project+"/versions/"+segment(version)+"/builds";
        JSONArray builds=getArray(address);
        JSONObject selected=null;
        for(int i=0;i<builds.length();i++) {
            JSONObject candidate=builds.getJSONObject(i);
            if("STABLE".equalsIgnoreCase(candidate.optString("channel"))) {
                selected=candidate;
                break;
            }
        }
        if(selected==null) throw new IllegalStateException("No stable PaperMC build for selected version");
        JSONObject downloads=selected.getJSONObject("downloads");
        JSONObject application=downloads.getJSONObject("server:default");
        JSONObject checksums=application.optJSONObject("checksums");
        String name=application.getString("name");
        return new Artifact(project,version,String.valueOf(selected.optInt("id")),name,
                application.getString("url"),"",
                checksums==null?"":checksums.optString("sha256"));
    }

    public static Artifact purpurLatest(String version) throws Exception {
        JSONObject response=getJson("https://api.purpurmc.org/v2/purpur/"+segment(version));
        JSONObject buildInfo=response.getJSONObject("builds");
        String build=buildInfo.optString("latest");
        if(build==null || build.isEmpty() || "null".equals(build))
            throw new IllegalStateException("No Purpur builds for selected version");
        String url="https://api.purpurmc.org/v2/purpur/"+segment(version)+"/"+build+"/download";
        return new Artifact("purpur",version,build,"purpur-"+version+"-"+build+".jar",url,"","");
    }

    private static String segment(String value) throws Exception {
        if(value==null || !value.matches("[A-Za-z0-9._-]+")) throw new IllegalArgumentException("Invalid version");
        return URLEncoder.encode(value,"UTF-8");
    }

    private static boolean allowedMetadataHost(String host) {
        String h=host.toLowerCase(java.util.Locale.ROOT);
        return h.equals("piston-meta.mojang.com") || h.equals("piston-data.mojang.com")
                || h.equals("launcher.mojang.com") || h.equals("fill.papermc.io")
                || h.equals("api.purpurmc.org");
    }

    private static JSONArray getArray(String address) throws Exception {
        URL url=new URL(address);
        if(!"https".equalsIgnoreCase(url.getProtocol())) throw new SecurityException("HTTPS required");
        String host=url.getHost().toLowerCase(java.util.Locale.ROOT);
        if(!host.equals("piston-meta.mojang.com") && !host.equals("fill.papermc.io")
                && !host.equals("api.purpurmc.org"))
            throw new SecurityException("Untrusted server metadata host: "+host);
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(25000);
        c.setRequestProperty("User-Agent","Minecraft-Android-Launcher/0.1.0-beta (https://github.com/sagdulind-stack/Minecraft-Android-Launcher)");
        int status=c.getResponseCode();
        if(status<200 || status>=300) { c.disconnect(); throw new IllegalStateException("Metadata HTTP "+status); }
        if(!"https".equalsIgnoreCase(c.getURL().getProtocol()) || !allowedMetadataHost(c.getURL().getHost())) {
            c.disconnect(); throw new SecurityException("Untrusted metadata redirect rejected");
        }
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
            return new JSONArray(b.toString());
        } finally { c.disconnect(); }
    }

    private static JSONObject getJson(String address) throws Exception {
        URL url=new URL(address);
        if(!"https".equalsIgnoreCase(url.getProtocol()) || !allowedMetadataHost(url.getHost()))
            throw new SecurityException("Untrusted official metadata host");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(15000); c.setReadTimeout(25000);
        c.setRequestProperty("User-Agent","Minecraft-Android-Launcher/0.1.0-beta (https://github.com/sagdulind-stack/Minecraft-Android-Launcher)");
        int status=c.getResponseCode();
        if(status<200 || status>=300) { c.disconnect(); throw new IllegalStateException("Metadata HTTP "+status); }
        if(!"https".equalsIgnoreCase(c.getURL().getProtocol()) || !allowedMetadataHost(c.getURL().getHost())) {
            c.disconnect(); throw new SecurityException("Untrusted metadata redirect rejected");
        }
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
            return new JSONObject(b.toString());
        } finally { c.disconnect(); }
    }
}
