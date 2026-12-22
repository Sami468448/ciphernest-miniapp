package com.noor.dafq;

import org.json.JSONException;
import org.json.JSONObject;

final class Art {
    String id = "";
    String uuid = "";
    String title = "";
    String link = "";
    String author = "";
    String authorIcon = "";
    String image = "";
    String preview = "";
    String category = "";
    String about = "";
    int width;
    int height;
    int favs = -1;
    int comments = -1;
    boolean mature;
    long time;

    String best(boolean light) {
        if (light && !preview.isEmpty()) return preview;
        return image.isEmpty() ? preview : image;
    }

    float ratio() {
        if (width <= 0 || height <= 0) return 1f;
        float r = (float) height / width;
        return Math.max(0.4f, Math.min(r, 1.9f));
    }

    String safeName() {
        String base = (title.isEmpty() ? "art" : title) + (author.isEmpty() ? "" : " - " + author);
        base = base.replaceAll("[\\\\/:*?\"<>|\\n\\r\\t]", " ").trim();
        if (base.length() > 80) base = base.substring(0, 80).trim();
        return base.isEmpty() ? "art" : base;
    }

    JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id).put("uuid", uuid).put("title", title).put("link", link)
                    .put("author", author).put("icon", authorIcon).put("image", image)
                    .put("preview", preview).put("cat", category).put("about", about)
                    .put("w", width).put("h", height).put("favs", favs).put("com", comments)
                    .put("m", mature).put("t", time);
        } catch (JSONException ignored) {
        }
        return o;
    }

    static Art fromJson(JSONObject o) {
        Art a = new Art();
        a.id = o.optString("id");
        a.uuid = o.optString("uuid");
        a.title = o.optString("title");
        a.link = o.optString("link");
        a.author = o.optString("author");
        a.authorIcon = o.optString("icon");
        a.image = o.optString("image");
        a.preview = o.optString("preview");
        a.category = o.optString("cat");
        a.about = o.optString("about");
        a.width = o.optInt("w");
        a.height = o.optInt("h");
        a.favs = o.optInt("favs", -1);
        a.comments = o.optInt("com", -1);
        a.mature = o.optBoolean("m");
        a.time = o.optLong("t");
        return a;
    }

    static String idFromLink(String link) {
        if (link == null) return "";
        String s = link;
        int q = s.indexOf('?');
        if (q >= 0) s = s.substring(0, q);
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        int dash = s.lastIndexOf('-');
        if (dash >= 0) {
            String tail = s.substring(dash + 1);
            if (tail.matches("\\d+")) return tail;
        }
        return s;
    }
}
