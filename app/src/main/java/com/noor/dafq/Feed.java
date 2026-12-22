package com.noor.dafq;

import java.io.IOException;

abstract class Feed {
    abstract Page load(String cursor) throws IOException;

    static Feed of(String spec) {
        int c = spec.indexOf(':');
        String kind = c < 0 ? spec : spec.substring(0, c);
        String arg = c < 0 ? "" : spec.substring(c + 1);
        switch (kind) {
            case "rss":
                return new RssFeed(arg);
            case "api":
                return new ApiFeed(arg);
            case "follow":
                return new FollowFeed();
            case "saved":
                return new SavedFeed();
            default:
                return new RssFeed(arg);
        }
    }

    static String popular() {
        return Api.usable() ? "api:browse/home" : "rss:boost:popular";
    }

    static String newest() {
        return "rss:sort:time";
    }

    static String daily() {
        return Api.usable() ? "api:browse/dailydeviations" : "rss:special:dd";
    }

    static String following() {
        return Store.apiUser() ? "api:browse/deviantsyouwatch" : "follow";
    }

    static String tag(String t) {
        return Api.usable() ? "api:browse/tags?tag=" + Net.enc(t) : "rss:tag:" + t;
    }

    static String search(String q) {
        return Api.usable() ? "api:browse/home?q=" + Net.enc(q) : "rss:" + q;
    }

    static String gallery(String user) {
        return Api.usable() ? "api:gallery/all?username=" + Net.enc(user) : "rss:gallery:" + user;
    }

    static String favouritesOf(String user) {
        return Api.usable() ? "api:collections/all?username=" + Net.enc(user) : "rss:favby:" + user;
    }

    static String myFaves() {
        return "api:collections/all";
    }
}
