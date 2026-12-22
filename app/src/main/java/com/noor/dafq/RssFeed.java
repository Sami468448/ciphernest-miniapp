package com.noor.dafq;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.io.StringReader;
import java.text.SimpleDateFormat;
import java.util.Locale;

final class RssFeed extends Feed {
    private final String query;

    RssFeed(String query) {
        this.query = query;
    }

    @Override
    Page load(String cursor) throws IOException {
        int offset = cursor == null ? 0 : Integer.parseInt(cursor);
        String url = "https://backend.deviantart.com/rss.xml?type=deviation&q=" + Net.enc(query)
                + (offset > 0 ? "&offset=" + offset : "");
        String xml = Net.get(url, null);
        Page page = parse(xml);
        int count = page.items.size();
        if (page.next == null && count > 0) page.next = String.valueOf(offset + count);
        if (count == 0) page.next = null;
        return page;
    }

    static Page parse(String xml) throws IOException {
        Page page = new Page();
        SimpleDateFormat df = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US);
        try {
            XmlPullParser x = Xml.newPullParser();
            x.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false);
            x.setInput(new StringReader(xml));
            Art a = null;
            int thumbW = 0;
            for (int ev = x.getEventType(); ev != XmlPullParser.END_DOCUMENT; ev = x.next()) {
                if (ev == XmlPullParser.START_TAG) {
                    String n = x.getName();
                    if ("item".equals(n)) {
                        a = new Art();
                        thumbW = 0;
                    } else if (a == null) {
                        if ("atom:link".equals(n) && "next".equals(x.getAttributeValue(null, "rel"))) {
                            String href = x.getAttributeValue(null, "href");
                            String off = param(href, "offset");
                            if (off != null) page.next = off;
                        }
                    } else {
                        switch (n) {
                            case "title":
                                a.title = text(x);
                                break;
                            case "link":
                                a.link = text(x);
                                break;
                            case "pubDate":
                                try {
                                    java.util.Date d = df.parse(text(x));
                                    if (d != null) a.time = d.getTime();
                                } catch (Exception ignored) {
                                }
                                break;
                            case "media:title":
                                String t = text(x);
                                if (a.title.isEmpty()) a.title = t;
                                break;
                            case "media:rating":
                                a.mature = "adult".equalsIgnoreCase(text(x).trim());
                                break;
                            case "media:category":
                                String label = x.getAttributeValue(null, "label");
                                if (label != null) a.category = label;
                                break;
                            case "media:credit":
                                String v = text(x).trim();
                                if (v.startsWith("http")) a.authorIcon = v;
                                else if (a.author.isEmpty()) a.author = v;
                                break;
                            case "media:description":
                                a.about = strip(text(x));
                                break;
                            case "media:thumbnail": {
                                String u = x.getAttributeValue(null, "url");
                                int w = num(x.getAttributeValue(null, "width"));
                                if (u != null && w >= thumbW) {
                                    thumbW = w;
                                    a.preview = u;
                                    if (a.width == 0) {
                                        a.width = w;
                                        a.height = num(x.getAttributeValue(null, "height"));
                                    }
                                }
                                break;
                            }
                            case "media:content": {
                                String u = x.getAttributeValue(null, "url");
                                String medium = x.getAttributeValue(null, "medium");
                                if (u != null && (medium == null || "image".equals(medium))) {
                                    a.image = u;
                                    int w = num(x.getAttributeValue(null, "width"));
                                    int h = num(x.getAttributeValue(null, "height"));
                                    if (w > 0 && h > 0) {
                                        a.width = w;
                                        a.height = h;
                                    }
                                }
                                break;
                            }
                            default:
                                break;
                        }
                    }
                } else if (ev == XmlPullParser.END_TAG && "item".equals(x.getName()) && a != null) {
                    a.id = Art.idFromLink(a.link);
                    if (!a.image.isEmpty() || !a.preview.isEmpty()) page.items.add(a);
                    a = null;
                }
            }
        } catch (XmlPullParserException e) {
            throw new IOException("bad feed", e);
        }
        return page;
    }

    private static String text(XmlPullParser x) throws IOException, XmlPullParserException {
        StringBuilder b = new StringBuilder();
        int depth = 1;
        while (depth > 0) {
            int ev = x.next();
            if (ev == XmlPullParser.TEXT || ev == XmlPullParser.CDSECT) b.append(x.getText());
            else if (ev == XmlPullParser.START_TAG) depth++;
            else if (ev == XmlPullParser.END_TAG) depth--;
            else if (ev == XmlPullParser.END_DOCUMENT) break;
        }
        return b.toString();
    }

    static String strip(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?i)<br\\s*/?>", "\n").replaceAll("<[^>]+>", "");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#039;", "'").replace("&#39;", "'");
        return s.replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
    }

    private static int num(String s) {
        try {
            return s == null ? 0 : Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String param(String url, String key) {
        if (url == null) return null;
        int q = url.indexOf('?');
        if (q < 0) return null;
        for (String part : url.substring(q + 1).split("&")) {
            int e = part.indexOf('=');
            if (e > 0 && part.substring(0, e).equals(key)) return part.substring(e + 1);
        }
        return null;
    }
}
