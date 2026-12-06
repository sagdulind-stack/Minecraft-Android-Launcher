package com.minecraft.launcher.core.server;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Persists server profile metadata in app-private storage. */
public final class ServerRepository {
    private static final String PREFS = "server_profiles";
    private static final String KEY = "profiles";
    private final SharedPreferences preferences;

    public ServerRepository(Context context) {
        preferences = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public synchronized List<ServerProfile> all() {
        ArrayList<ServerProfile> result = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(preferences.getString(KEY, "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                result.add(new ServerProfile(o.getString("id"), o.getString("name"),
                        o.getString("engine"), o.getString("version"), o.getString("directory")));
            }
        } catch (Exception ignored) { }
        return Collections.unmodifiableList(result);
    }

    public synchronized ServerProfile create(String name, String engine, String version, String rootPath) {
        String id = UUID.randomUUID().toString();
        ServerProfile profile = new ServerProfile(id, name.trim(), engine, version, rootPath + "/" + id);
        ArrayList<ServerProfile> list = new ArrayList<>(all());
        list.add(profile);
        save(list);
        return profile;
    }

    public synchronized void delete(String id) {
        ArrayList<ServerProfile> list = new ArrayList<>(all());
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id.equals(id)) list.remove(i);
        }
        save(list);
    }

    private void save(List<ServerProfile> list) {
        JSONArray array = new JSONArray();
        try {
            for (ServerProfile p : list) {
                JSONObject o = new JSONObject();
                o.put("id", p.id);
                o.put("name", p.name);
                o.put("engine", p.engineId);
                o.put("version", p.minecraftVersion);
                o.put("directory", p.dataDirectory);
                array.put(o);
            }
            preferences.edit().putString(KEY, array.toString()).apply();
        } catch (Exception e) {
            throw new IllegalStateException("Could not save server profiles", e);
        }
    }
}
