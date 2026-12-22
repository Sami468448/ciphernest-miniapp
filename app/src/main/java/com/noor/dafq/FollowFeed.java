package com.noor.dafq;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

final class FollowFeed extends Feed {
    private static final int CHUNK = 30;
    private List<Art> merged;

    @Override
    Page load(String cursor) throws IOException {
        Page page = new Page();
        Map<String, String> people = Store.artists();
        if (people.isEmpty()) {
            page.notice = "تابع فنانين من صفحاتهم، وسيجتمع جديدهم هنا في بثّ واحد.";
            return page;
        }
        if (cursor == null || merged == null) merged = gather(people);
        int from = cursor == null ? 0 : Integer.parseInt(cursor);
        int to = Math.min(merged.size(), from + CHUNK);
        if (from < to) page.items.addAll(merged.subList(from, to));
        page.next = to < merged.size() ? String.valueOf(to) : null;
        return page;
    }

    private static List<Art> gather(Map<String, String> people) throws IOException {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<Page>> jobs = new ArrayList<>();
        int n = 0;
        for (String name : people.keySet()) {
            if (n++ >= 40) break;
            jobs.add(pool.submit(() -> new RssFeed("gallery:" + name).load(null)));
        }
        List<Art> all = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        int failures = 0;
        for (Future<Page> f : jobs) {
            try {
                for (Art a : f.get().items) if (seen.add(a.id)) all.add(a);
            } catch (Throwable e) {
                failures++;
            }
        }
        pool.shutdown();
        if (all.isEmpty() && failures > 0) throw new IOException("follow");
        Collections.sort(all, (x, y) -> Long.compare(y.time, x.time));
        return all;
    }
}
