package com.noor.dafq;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

final class ApiFeed extends Feed {
    private final String path;

    ApiFeed(String path) {
        this.path = path;
    }

    @Override
    Page load(String cursor) throws IOException {
        boolean daily = path.startsWith("browse/dailydeviations");
        boolean user = path.startsWith("browse/deviantsyouwatch") || path.equals("collections/all") || Store.apiUser();
        String sep = path.contains("?") ? "&" : "?";
        String q;
        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        if (daily) {
            String date = cursor == null ? df.format(Calendar.getInstance().getTime()) : cursor;
            q = path + sep + "date=" + date;
        } else {
            int limit = path.startsWith("gallery/") || path.startsWith("collections/") ? 24 : 30;
            q = path + sep + "limit=" + limit;
            if (cursor != null) {
                if (cursor.startsWith("c:")) q += "&cursor=" + Net.enc(cursor.substring(2));
                else q += "&offset=" + cursor;
            }
        }
        if (Store.mature()) q += "&mature_content=true";
        JSONObject o = Api.get(q, user);
        Page page = new Page();
        JSONArray r = o.optJSONArray("results");
        if (r != null) {
            for (int i = 0; i < r.length(); i++) {
                JSONObject d = r.optJSONObject(i);
                if (d == null || d.optBoolean("is_deleted")) continue;
                Art a = Api.art(d);
                if (!a.image.isEmpty() || !a.preview.isEmpty()) page.items.add(a);
            }
        }
        if (daily) {
            try {
                Calendar c = Calendar.getInstance();
                c.setTime(df.parse(cursor == null ? df.format(c.getTime()) : cursor));
                c.add(Calendar.DAY_OF_MONTH, -1);
                Calendar limit = Calendar.getInstance();
                limit.add(Calendar.DAY_OF_MONTH, -60);
                page.next = c.after(limit) ? df.format(c.getTime()) : null;
            } catch (Exception e) {
                page.next = null;
            }
        } else if (o.optBoolean("has_more")) {
            String nc = o.optString("next_cursor", "");
            if (!nc.isEmpty() && !"null".equals(nc)) page.next = "c:" + nc;
            else if (!o.isNull("next_offset")) page.next = String.valueOf(o.optInt("next_offset"));
        }
        return page;
    }
}
