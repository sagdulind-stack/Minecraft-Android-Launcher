package com.minecraft.launcher.core.download;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** Read-only metadata clients for public project APIs. No API key is required for these endpoints. */
public final class ProjectCatalog {
    public static final class Release {
        public final String project;
        public final String version;
        public final String fileName;
        public final String downloadUrl;
        public final String sha256;
        public Release(String p, String v, String n, String u, String h) {
            project=p; version=v; fileName=n; downloadUrl=u; sha256=h;
        }
    }

    private ProjectCatalog() {}

    public static List<Release> searchModrinth(String query, String projectType, String gameVersion, String loader) throws Exception {
        StringBuilder address = new StringBuilder("https://api.modrinth.com/v2/search?query=")
                .append(java.net.URLEncoder.encode(query, "UTF-8"));
        if (projectType != null) address.append("&facets=").append(java.net.URLEncoder.encode(
                "[[\"project_type:" + projectType + "\"]]", "UTF-8"));
        HttpURLConnection c = (HttpURLConnection) new URL(address.toString()).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Minecraft-Android-Launcher/0.1.0-beta (Android app)");
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
            StringBuilder body = new StringBuilder(); String line;
            while ((line=reader.readLine())!=null) body.append(line);
            JSONArray hits = new JSONObject(body.toString()).optJSONArray("hits");
            ArrayList<Release> results = new ArrayList<>();
            if (hits != null) for (int i=0;i<hits.length();i++) {
                JSONObject item=hits.getJSONObject(i);
                results.add(new Release(item.optString("project_id"), item.optString("title"),
                        item.optString("slug"), item.optString("project_id"), ""));
            }
            return results;
        } finally { c.disconnect(); }
    }

    public static List<Release> versions(String projectId) throws Exception {
        String address = "https://api.modrinth.com/v2/project/" + projectId + "/version";
        HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Minecraft-Android-Launcher/0.1.0-beta");
        try (BufferedReader reader=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
            StringBuilder body=new StringBuilder(); String line;
            while((line=reader.readLine())!=null) body.append(line);
            JSONArray versions=new JSONArray(body.toString());
            ArrayList<Release> out=new ArrayList<>();
            for(int i=0;i<versions.length();i++) {
                JSONObject v=versions.getJSONObject(i);
                JSONArray files=v.optJSONArray("files");
                if(files==null) continue;
                for(int j=0;j<files.length();j++) {
                    JSONObject f=files.getJSONObject(j);
                    JSONObject hashes=f.optJSONObject("hashes");
                    out.add(new Release(projectId, v.optString("version_number"),
                            f.optString("filename"), f.optString("url"),
                            hashes==null?"":hashes.optString("sha256")));
                }
            }
            return out;
        } finally { c.disconnect(); }
    }
}
