package com.noor.dafq;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Store {
    static final String REDIRECT = "dafq://auth";
    private static SharedPreferences p;
    private static final LinkedHashMap<String, Art> saved = new LinkedHashMap<>();
    private static final LinkedHashMap<String, String> artists = new LinkedHashMap<>();
    private static final List<String> tags = new ArrayList<>();
    static int changes;

    static void init(Context c) {
        p = c.getSharedPreferences("dafq", Context.MODE_PRIVATE);
        try {
            JSONArray a = new JSONArray(p.getString("saved", "[]"));
            for (int i = 0; i < a.length(); i++) {
                Art art = Art.fromJson(a.getJSONObject(i));
                saved.put(art.id, art);
            }
            JSONArray b = new JSONArray(p.getString("artists", "[]"));
            for (int i = 0; i < b.length(); i++) {
                JSONObject o = b.getJSONObject(i);
                artists.put(o.getString("n"), o.optString("i"));
            }
            JSONArray t = new JSONArray(p.getString("tags", "[]"));
            for (int i = 0; i < t.length(); i++) tags.add(t.getString(i));
        } catch (JSONException ignored) {
        }
    }

    static boolean isSaved(Art a) {
        return saved.containsKey(a.id);
    }

    static boolean toggleSaved(Art a) {
        boolean now;
        if (saved.containsKey(a.id)) {
            saved.remove(a.id);
            now = false;
        } else {
            LinkedHashMap<String, Art> copy = new LinkedHashMap<>();
            copy.put(a.id, a);
            copy.putAll(saved);
            saved.clear();
            saved.putAll(copy);
            now = true;
        }
        JSONArray arr = new JSONArray();
        for (Art s : saved.values()) arr.put(s.toJson());
        p.edit().putString("saved", arr.toString()).apply();
        changes++;
        return now;
    }

    static List<Art> savedList() {
        return new ArrayList<>(saved.values());
    }

    static boolean follows(String name) {
        for (String k : artists.keySet()) if (k.equalsIgnoreCase(name)) return true;
        return false;
    }

    static boolean toggleArtist(String name, String icon) {
        String hit = null;
        for (String k : artists.keySet()) if (k.equalsIgnoreCase(name)) hit = k;
        boolean now;
        if (hit != null) {
            artists.remove(hit);
            now = false;
        } else {
            artists.put(name, icon == null ? "" : icon);
            now = true;
        }
        saveArtists();
        return now;
    }

    static void touchArtistIcon(String name, String icon) {
        if (icon == null || icon.isEmpty()) return;
        for (Map.Entry<String, String> e : artists.entrySet()) {
            if (e.getKey().equalsIgnoreCase(name) && !icon.equals(e.getValue())) {
                e.setValue(icon);
                saveArtists();
                return;
            }
        }
    }

    private static void saveArtists() {
        JSONArray arr = new JSONArray();
        for (Map.Entry<String, String> e : artists.entrySet()) {
            JSONObject o = new JSONObject();
            try {
                o.put("n", e.getKey()).put("i", e.getValue());
            } catch (JSONException ignored) {
            }
            arr.put(o);
        }
        p.edit().putString("artists", arr.toString()).apply();
        changes++;
    }

    static Map<String, String> artists() {
        return new LinkedHashMap<>(artists);
    }

    static List<String> tags() {
        return new ArrayList<>(tags);
    }

    static boolean followsTag(String t) {
        return tags.contains(t.toLowerCase());
    }

    static boolean toggleTag(String t) {
        String k = t.toLowerCase();
        boolean now;
        if (tags.contains(k)) {
            tags.remove(k);
            now = false;
        } else {
            tags.add(k);
            now = true;
        }
        p.edit().putString("tags", new JSONArray(tags).toString()).apply();
        changes++;
        return now;
    }

    static boolean grid() {
        return p.getBoolean("grid", false);
    }

    static void setGrid(boolean v) {
        p.edit().putBoolean("grid", v).apply();
        changes++;
    }

    static boolean mature() {
        return p.getBoolean("mature", false);
    }

    static void setMature(boolean v) {
        p.edit().putBoolean("mature", v).apply();
        changes++;
    }

    static boolean light() {
        return p.getBoolean("light", false);
    }

    static void setLight(boolean v) {
        p.edit().putBoolean("light", v).apply();
        changes++;
    }

    static boolean started() {
        return p.getBoolean("started", false);
    }

    static void setStarted() {
        p.edit().putBoolean("started", true).apply();
    }

    static final String APP_ID = "88174";

    static String clientId() {
        String id = p.getString("cid", "").trim();
        return id.isEmpty() ? APP_ID : id;
    }

    static String clientSecret() {
        return p.getString("csec", "").trim();
    }

    static void setKeys(String id, String secret) {
        p.edit().putString("cid", id == null ? "" : id.trim()).putString("csec", secret == null ? "" : secret.trim())
                .remove("app_tok").remove("app_exp").apply();
        changes++;
    }

    static boolean hasKeys() {
        return !clientId().isEmpty() && !clientSecret().isEmpty();
    }

    static String appToken() {
        return p.getLong("app_exp", 0) > System.currentTimeMillis() ? p.getString("app_tok", "") : "";
    }

    static void setAppToken(String t, long expiresInSec) {
        p.edit().putString("app_tok", t).putLong("app_exp", System.currentTimeMillis() + (expiresInSec - 60) * 1000).apply();
    }

    static String userToken() {
        return p.getString("u_tok", "");
    }

    static boolean userTokenFresh() {
        return !userToken().isEmpty() && p.getLong("u_exp", 0) > System.currentTimeMillis();
    }

    static String refreshToken() {
        return p.getString("u_ref", "");
    }

    static void setUserToken(String t, String refresh, long expiresInSec) {
        SharedPreferences.Editor e = p.edit().putString("u_tok", t).putLong("u_exp", System.currentTimeMillis() + (expiresInSec - 60) * 1000);
        if (refresh != null && !refresh.isEmpty()) e.putString("u_ref", refresh);
        e.apply();
        changes++;
    }

    static boolean apiUser() {
        return !refreshToken().isEmpty() || !userToken().isEmpty();
    }

    static boolean webUser() {
        return p.getBoolean("web", false);
    }

    static void setWebUser(boolean v) {
        p.edit().putBoolean("web", v).apply();
        changes++;
    }

    static boolean browserUser() {
        return p.getBoolean("browser", false);
    }

    static void setBrowserUser(boolean v) {
        p.edit().putBoolean("browser", v).apply();
        changes++;
    }

    static String me() {
        return p.getString("me", "");
    }

    static String meIcon() {
        return p.getString("me_icon", "");
    }

    static void setMe(String name, String icon) {
        p.edit().putString("me", name == null ? "" : name.trim()).putString("me_icon", icon == null ? "" : icon).apply();
        changes++;
    }

    static boolean signedIn() {
        return apiUser() || webUser() || browserUser();
    }

    static void signOut() {
        p.edit().remove("u_tok").remove("u_exp").remove("u_ref").remove("web").remove("browser").remove("me").remove("me_icon").apply();
        changes++;
    }

    static String oauthState() {
        return p.getString("ostate", "");
    }

    static void setOauthState(String v) {
        p.edit().putString("ostate", v).apply();
    }

    static boolean pendingBrowser() {
        return p.getBoolean("pbrowser", false);
    }

    static void setPendingBrowser(boolean v) {
        p.edit().putBoolean("pbrowser", v).apply();
    }

    static String verifier() {
        return p.getString("pkce", "");
    }

    static void setVerifier(String v) {
        p.edit().putString("pkce", v).apply();
    }
}
