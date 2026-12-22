package com.noor.dafq;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

final class Api {
    static final String BASE = "https://www.deviantart.com/api/v1/oauth2/";
    static final String TOKEN = "https://www.deviantart.com/oauth2/token";
    static final String SCOPES = "basic browse collection user feed";

    static boolean usable() {
        return Store.hasKeys() || Store.apiUser();
    }

    static synchronized String token(boolean preferUser) throws IOException {
        if (preferUser && Store.apiUser()) {
            if (Store.userTokenFresh()) return Store.userToken();
            if (!Store.refreshToken().isEmpty()) {
                refresh();
                return Store.userToken();
            }
        }
        String t = Store.appToken();
        if (!t.isEmpty()) return t;
        if (!Store.hasKeys()) {
            if (Store.apiUser()) {
                refresh();
                return Store.userToken();
            }
            throw new IOException("no keys");
        }
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "client_credentials");
        f.put("client_id", Store.clientId());
        f.put("client_secret", Store.clientSecret());
        JSONObject o = json(Net.postForm(TOKEN, null, f));
        String at = o.optString("access_token");
        if (at.isEmpty()) throw new IOException(o.optString("error_description", "token"));
        Store.setAppToken(at, o.optLong("expires_in", 3600));
        return at;
    }

    private static void refresh() throws IOException {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "refresh_token");
        f.put("refresh_token", Store.refreshToken());
        f.put("client_id", Store.clientId());
        if (!Store.clientSecret().isEmpty()) f.put("client_secret", Store.clientSecret());
        try {
            JSONObject o = json(Net.postForm(TOKEN, null, f));
            Store.setUserToken(o.optString("access_token"), o.optString("refresh_token"), o.optLong("expires_in", 3600));
        } catch (Net.Failure e) {
            if (e.code == 400 || e.code == 401) Store.signOut();
            throw e;
        }
    }

    static JSONObject get(String pathAndQuery, boolean user) throws IOException {
        String t = token(user);
        try {
            return json(Net.get(BASE + pathAndQuery, auth(t)));
        } catch (Net.Failure e) {
            if (e.code != 401) throw e;
            if (user && Store.apiUser()) {
                Store.setUserToken("", null, 0);
            } else {
                Store.setAppToken("", 0);
            }
            return json(Net.get(BASE + pathAndQuery, auth(token(user))));
        }
    }

    static JSONObject post(String path, Map<String, String> form) throws IOException {
        return json(Net.postForm(BASE + path, auth(token(true)), form));
    }

    private static Map<String, String> auth(String token) {
        Map<String, String> h = new HashMap<>();
        h.put("Authorization", "Bearer " + token);
        h.put("Accept", "application/json");
        return h;
    }

    static JSONObject json(String s) throws IOException {
        try {
            return new JSONObject(s);
        } catch (JSONException e) {
            throw new IOException("bad reply");
        }
    }

    static Art art(JSONObject d) {
        Art a = new Art();
        a.uuid = d.optString("deviationid");
        a.link = d.optString("url");
        a.id = Art.idFromLink(a.link);
        if (a.id.isEmpty()) a.id = a.uuid;
        a.title = d.optString("title");
        a.mature = d.optBoolean("is_mature");
        JSONObject au = d.optJSONObject("author");
        if (au != null) {
            a.author = au.optString("username");
            a.authorIcon = au.optString("usericon");
        }
        JSONObject st = d.optJSONObject("stats");
        if (st != null) {
            a.favs = st.optInt("favourites", -1);
            a.comments = st.optInt("comments", -1);
        }
        String pt = d.optString("published_time");
        try {
            if (!pt.isEmpty()) a.time = Long.parseLong(pt) * 1000L;
        } catch (NumberFormatException ignored) {
        }
        JSONObject content = d.optJSONObject("content");
        JSONObject preview = d.optJSONObject("preview");
        if (content != null) {
            a.image = content.optString("src");
            a.width = content.optInt("width");
            a.height = content.optInt("height");
        }
        if (preview != null) {
            a.preview = preview.optString("src");
            if (a.width == 0) {
                a.width = preview.optInt("width");
                a.height = preview.optInt("height");
            }
        }
        JSONArray thumbs = d.optJSONArray("thumbs");
        if (a.preview.isEmpty() && thumbs != null && thumbs.length() > 0) {
            JSONObject t = thumbs.optJSONObject(thumbs.length() - 1);
            if (t != null) a.preview = t.optString("src");
        }
        return a;
    }

    static String verifierNew() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return b64(b);
    }

    static String challenge(String verifier) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return b64(md.digest(verifier.getBytes("US-ASCII")));
        } catch (Exception e) {
            return verifier;
        }
    }

    private static String b64(byte[] b) {
        return android.util.Base64.encodeToString(b, android.util.Base64.URL_SAFE | android.util.Base64.NO_PADDING | android.util.Base64.NO_WRAP);
    }

    static String authorizeUrl(String verifier, String state) {
        return "https://www.deviantart.com/oauth2/authorize?response_type=code"
                + "&client_id=" + Net.enc(Store.clientId())
                + "&redirect_uri=" + Net.enc(Store.REDIRECT)
                + "&scope=" + Net.enc(SCOPES)
                + "&state=" + Net.enc(state)
                + "&code_challenge=" + Net.enc(challenge(verifier))
                + "&code_challenge_method=S256"
                + "&view=login";
    }

    static void exchange(String code) throws IOException {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("grant_type", "authorization_code");
        f.put("code", code);
        f.put("redirect_uri", Store.REDIRECT);
        f.put("client_id", Store.clientId());
        f.put("code_verifier", Store.verifier());
        if (!Store.clientSecret().isEmpty()) f.put("client_secret", Store.clientSecret());
        JSONObject o = json(Net.postForm(TOKEN, null, f));
        String at = o.optString("access_token");
        if (at.isEmpty()) throw new IOException(o.optString("error_description", "login"));
        Store.setUserToken(at, o.optString("refresh_token"), o.optLong("expires_in", 3600));
        whoami();
    }

    static void whoami() throws IOException {
        JSONObject me = get("user/whoami", true);
        Store.setMe(me.optString("username"), me.optString("usericon"));
    }

    static void fave(String uuid, boolean add) throws IOException {
        Map<String, String> f = new LinkedHashMap<>();
        f.put("deviationid", uuid);
        post(add ? "collections/fave" : "collections/unfave", f);
    }
}
