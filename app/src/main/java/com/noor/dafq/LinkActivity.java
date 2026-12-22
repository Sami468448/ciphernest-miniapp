package com.noor.dafq;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinkActivity extends Activity {
    private static final Pattern URL = Pattern.compile("https?://(www\\.)?deviantart\\.com/\\S+");

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String url = null;
        Intent in = getIntent();
        if (Intent.ACTION_SEND.equals(in.getAction())) {
            String text = in.getStringExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                Matcher m = URL.matcher(text);
                if (m.find()) url = m.group();
            }
        } else if (in.getData() != null) url = in.getData().toString();
        if (url == null) {
            Ui.toast(this, "لم أجد رابطًا أفتحه");
            finish();
            return;
        }
        Store.setStarted();
        route(url);
    }

    private void route(String url) {
        Uri u = Uri.parse(url);
        List<String> seg = u.getPathSegments();
        if (seg.size() >= 3 && "art".equals(seg.get(1))) {
            openArt(url);
            return;
        }
        if (seg.size() >= 2 && "tag".equals(seg.get(0))) {
            TagActivity.tag(this, seg.get(1));
        } else if (seg.size() == 1 && seg.get(0).matches("[A-Za-z0-9_-]{2,40}") && !reserved(seg.get(0))) {
            ArtistActivity.open(this, seg.get(0), "");
        } else if (seg.size() == 2 && ("gallery".equals(seg.get(1)) || "favourites".equals(seg.get(1)))) {
            ArtistActivity.open(this, seg.get(0), "");
        } else {
            WebActivity.open(this, url);
        }
        finish();
    }

    private static boolean reserved(String s) {
        switch (s.toLowerCase()) {
            case "notifications":
            case "notes":
            case "settings":
            case "users":
            case "join":
            case "developers":
            case "search":
            case "watch":
            case "daily-deviations":
            case "topic":
            case "popular":
            case "shop":
            case "core-membership":
                return true;
            default:
                return false;
        }
    }

    private void openArt(String url) {
        Handler main = new Handler(Looper.getMainLooper());
        App.io.execute(() -> {
            Art a = null;
            try {
                JSONObject o = Api.json(Net.get("https://backend.deviantart.com/oembed?url=" + Net.enc(url), null));
                a = new Art();
                a.link = url;
                a.id = Art.idFromLink(url);
                a.title = o.optString("title");
                a.author = o.optString("author_name");
                a.image = "photo".equals(o.optString("type")) ? o.optString("url") : "";
                a.preview = o.optString("thumbnail_url");
                a.width = o.optInt("width");
                a.height = o.optInt("height");
                a.category = o.optString("category");
                a.mature = "adult".equalsIgnoreCase(o.optString("safety"));
                if (a.image.isEmpty() && a.preview.isEmpty()) a = null;
            } catch (Exception ignored) {
            }
            Art art = a;
            main.post(() -> {
                if (art == null) WebActivity.open(this, url);
                else {
                    Holder.put(Collections.singletonList(art));
                    startActivity(new Intent(this, ViewerActivity.class).putExtra("index", 0));
                }
                finish();
            });
        });
    }
}
