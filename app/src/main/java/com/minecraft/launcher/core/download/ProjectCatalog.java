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

/** Public Modrinth metadata API client. Search results and downloadable version files are distinct types. */
public final class ProjectCatalog {
    public static final class Project {
        public final String id, slug, title, projectType, description;
        Project(JSONObject o) {
            id=o.optString("project_id"); slug=o.optString("slug"); title=o.optString("title");
            projectType=o.optString("project_type"); description=o.optString("description");
        }
    }
    public static final class VersionFile {
        public final String projectId, versionId, versionNumber, fileName, downloadUrl, sha256;
        public final List<String> gameVersions, loaders;
        public final boolean primary;
        VersionFile(String p,String id,String version,String name,String url,String hash,
                    List<String> games,List<String> loaderList,boolean isPrimary) {
            projectId=p; versionId=id; versionNumber=version; fileName=name; downloadUrl=url;
            sha256=hash; gameVersions=games; loaders=loaderList; primary=isPrimary;
        }
    }

    private ProjectCatalog() {}

    public static List<Project> search(String query,String projectType,String gameVersion,String loader) throws Exception {
        StringBuilder address=new StringBuilder("https://api.modrinth.com/v2/search?query=")
                .append(URLEncoder.encode(query,"UTF-8"));
        JSONArray facets=new JSONArray();
        if(projectType!=null && !projectType.trim().isEmpty()) facets.put(new JSONArray().put("project_type:"+projectType));
        if(gameVersion!=null && !gameVersion.trim().isEmpty()) facets.put(new JSONArray().put("versions:"+gameVersion));
        String category=loader==null?"":loader.trim().toLowerCase(java.util.Locale.ROOT);
        if("purpur".equals(category)||"folia".equals(category)||"spigot".equals(category)||"bukkit".equals(category)) category="paper";
        if(!category.isEmpty() && !"vanilla".equals(category)) facets.put(new JSONArray().put("categories:"+category));
        if(facets.length()>0) address.append("&facets=").append(URLEncoder.encode(facets.toString(),"UTF-8"));
        JSONObject response=getJson(address.toString());
        JSONArray hits=response.optJSONArray("hits");
        ArrayList<Project> out=new ArrayList<>();
        if(hits!=null) for(int i=0;i<hits.length();i++) out.add(new Project(hits.getJSONObject(i)));
        return out;
    }

    public static List<VersionFile> versions(String projectId) throws Exception {
        if(projectId==null || !projectId.matches("[A-Za-z0-9_-]+")) throw new IllegalArgumentException("Invalid Modrinth project ID");
        JSONArray versions=getArray("https://api.modrinth.com/v2/project/"+projectId+"/version");
        ArrayList<VersionFile> out=new ArrayList<>();
        for(int i=0;i<versions.length();i++) {
            JSONObject v=versions.getJSONObject(i);
            List<String> games=strings(v.optJSONArray("game_versions"));
            List<String> loaders=strings(v.optJSONArray("loaders"));
            JSONArray files=v.optJSONArray("files");
            if(files==null) continue;
            for(int j=0;j<files.length();j++) {
                JSONObject f=files.getJSONObject(j);
                JSONObject hashes=f.optJSONObject("hashes");
                out.add(new VersionFile(projectId,v.optString("id"),v.optString("version_number"),
                        f.optString("filename"),f.optString("url"),hashes==null?"":hashes.optString("sha256"),
                        games,loaders,f.optBoolean("primary")));
            }
        }
        return out;
    }

    private static List<String> strings(JSONArray array) {
        ArrayList<String> out=new ArrayList<>();
        if(array!=null) for(int i=0;i<array.length();i++) out.add(array.optString(i));
        return out;
    }

    private static JSONObject getJson(String address) throws Exception {
        HttpURLConnection c=open(address);
        try {
            if(c.getResponseCode()<200 || c.getResponseCode()>=300) throw new IllegalStateException("Modrinth API HTTP "+c.getResponseCode());
            if(!"https".equalsIgnoreCase(c.getURL().getProtocol()) || !"api.modrinth.com".equalsIgnoreCase(c.getURL().getHost())) throw new SecurityException("Unexpected Modrinth API redirect");
        } catch(Exception e) { c.disconnect(); throw e; }
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
            return new JSONObject(b.toString());
        } finally { c.disconnect(); }
    }

    private static JSONArray getArray(String address) throws Exception {
        HttpURLConnection c=open(address);
        try {
            if(c.getResponseCode()<200 || c.getResponseCode()>=300) throw new IllegalStateException("Modrinth API HTTP "+c.getResponseCode());
            if(!"https".equalsIgnoreCase(c.getURL().getProtocol()) || !"api.modrinth.com".equalsIgnoreCase(c.getURL().getHost())) throw new SecurityException("Unexpected Modrinth API redirect");
        } catch(Exception e) { c.disconnect(); throw e; }
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder b=new StringBuilder(); String line; while((line=r.readLine())!=null)b.append(line);
            return new JSONArray(b.toString());
        } finally { c.disconnect(); }
    }

    private static HttpURLConnection open(String address) throws Exception {
        URL url=new URL(address);
        if(!"https".equalsIgnoreCase(url.getProtocol()) || !"api.modrinth.com".equalsIgnoreCase(url.getHost()))
            throw new SecurityException("Only the official Modrinth API host is allowed");
        HttpURLConnection c=(HttpURLConnection)url.openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent","Minecraft-Android-Launcher/0.1.0-beta (Android)");
        return c;
    }
}
