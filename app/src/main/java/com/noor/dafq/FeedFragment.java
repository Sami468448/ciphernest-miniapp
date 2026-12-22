package com.noor.dafq;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.List;

public class FeedFragment extends Fragment {
    private final Handler main = new Handler(Looper.getMainLooper());
    private Feed feed;
    private FeedAdapter adapter;
    private RecyclerView list;
    private SwipeRefreshLayout refresh;
    private View spin, state;
    private TextView message;
    private String next;
    private boolean busy, done;
    private int generation;
    private int seenChanges = -1;
    private boolean gridMode;

    static FeedFragment of(String spec, String grid) {
        FeedFragment f = new FeedFragment();
        Bundle b = new Bundle();
        b.putString("spec", spec);
        b.putString("grid", grid);
        f.setArguments(b);
        return f;
    }

    String spec() {
        return requireArguments().getString("spec", "");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle saved) {
        View v = inf.inflate(R.layout.fragment_feed, parent, false);
        list = v.findViewById(R.id.list);
        refresh = v.findViewById(R.id.refresh);
        spin = v.findViewById(R.id.spin);
        state = v.findViewById(R.id.state);
        message = v.findViewById(R.id.message);
        refresh.setColorSchemeColors(requireContext().getColor(R.color.accent));
        refresh.setProgressBackgroundColorSchemeColor(requireContext().getColor(R.color.surface2));
        refresh.setOnRefreshListener(this::reload);
        v.findViewById(R.id.retry).setOnClickListener(x -> reload());
        setup();
        list.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy <= 0 || busy || done) return;
                RecyclerView.LayoutManager lm = rv.getLayoutManager();
                int last = 0;
                if (lm instanceof LinearLayoutManager) last = ((LinearLayoutManager) lm).findLastVisibleItemPosition();
                else if (lm instanceof StaggeredGridLayoutManager) {
                    int[] pos = ((StaggeredGridLayoutManager) lm).findLastVisibleItemPositions(null);
                    for (int p : pos) last = Math.max(last, p);
                }
                if (last >= adapter.getItemCount() - 8) more();
            }
        });
        reload();
        return v;
    }

    private boolean wantGrid() {
        String g = requireArguments().getString("grid", "auto");
        if ("yes".equals(g)) return true;
        if ("no".equals(g)) return false;
        return Store.grid();
    }

    private void setup() {
        gridMode = wantGrid();
        adapter = new FeedAdapter(requireActivity(), gridMode);
        if (gridMode) {
            StaggeredGridLayoutManager lm = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
            lm.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);
            list.setLayoutManager(lm);
            int p = Ui.dp(4);
            list.setPadding(p, p, p, p);
        } else {
            list.setLayoutManager(new LinearLayoutManager(requireContext()));
            list.setPadding(0, 0, 0, Ui.dp(8));
        }
        list.setAdapter(adapter);
        seenChanges = Store.changes;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (seenChanges != Store.changes) {
            boolean modeChanged = gridMode != wantGrid();
            String s = spec();
            if (modeChanged) {
                List<Art> keep = new ArrayList<>(adapter.items);
                setup();
                adapter.replace(keep);
                adapter.setFooter(!done, done ? endText() : null);
            }
            if (s.equals("saved")) reload();
            else if (modeChanged) seenChanges = Store.changes;
            else {
                adapter.notifyItemRangeChanged(0, adapter.items.size());
                seenChanges = Store.changes;
            }
        }
    }

    void scrollTop() {
        if (list != null) list.smoothScrollToPosition(0);
    }

    void reload() {
        generation++;
        feed = Feed.of(spec());
        next = null;
        done = false;
        busy = false;
        seenChanges = Store.changes;
        if (adapter.items.isEmpty()) spin.setVisibility(refresh.isRefreshing() ? View.GONE : View.VISIBLE);
        state.setVisibility(View.GONE);
        fetch(true);
    }

    private void more() {
        if (next == null || done) return;
        fetch(false);
    }

    private void fetch(boolean fresh) {
        busy = true;
        int gen = generation;
        Feed f = feed;
        String cursor = fresh ? null : next;
        if (!fresh) adapter.setFooter(true, null);
        App.io.execute(() -> {
            Page page = null;
            Throwable err = null;
            try {
                page = f.load(cursor);
                int guard = 0;
                while (page != null && page.next != null && visible(page.items).isEmpty() && guard++ < 3) {
                    Page again = f.load(page.next);
                    again.notice = page.notice;
                    page = again;
                }
            } catch (Throwable e) {
                err = e;
            }
            Page result = page;
            Throwable error = err;
            main.post(() -> {
                if (gen != generation || !isAdded()) return;
                busy = false;
                spin.setVisibility(View.GONE);
                refresh.setRefreshing(false);
                if (error != null) {
                    if (fresh && adapter.items.isEmpty()) showState(explain(error), true);
                    else if (fresh) Ui.toast(requireContext(), explain(error));
                    adapter.setFooter(false, fresh ? null : "اسحب للأعلى لتحديث البث");
                    return;
                }
                List<Art> shown = visible(result.items);
                next = result.next;
                done = next == null;
                if (fresh) adapter.replace(shown);
                else adapter.add(shown);
                adapter.setFooter(!done, done && !adapter.items.isEmpty() ? endText() : null);
                if (adapter.items.isEmpty()) {
                    String n = result.notice != null ? result.notice : getString(R.string.empty);
                    showState(n, result.notice == null);
                } else state.setVisibility(View.GONE);
            });
        });
    }

    private String endText() {
        return "وصلت إلى النهاية";
    }

    private static List<Art> visible(List<Art> items) {
        if (Store.mature()) return items;
        List<Art> out = new ArrayList<>();
        for (Art a : items) if (!a.mature) out.add(a);
        return out;
    }

    private void showState(String text, boolean retry) {
        message.setText(text);
        state.findViewById(R.id.retry).setVisibility(retry ? View.VISIBLE : View.GONE);
        state.setVisibility(View.VISIBLE);
    }

    private String explain(Throwable e) {
        if (e instanceof Net.Failure) {
            int code = ((Net.Failure) e).code;
            if (code == 401 || code == 403) {
                if (spec().startsWith("api:")) return "رفض الموقع المفتاح أو الجلسة. افتح «حسابي» وتحقق من بيانات المطوّر أو سجّل الدخول من جديد.";
                return "رفض الموقع الطلب الآن. انتظر قليلًا ثم أعد المحاولة.";
            }
            if (code == 429) return "طلبات كثيرة في وقت قصير. انتظر دقيقة ثم أعد المحاولة.";
            if (code >= 500) return "الموقع لا يستجيب الآن. أعد المحاولة بعد قليل.";
            return "ردّ الموقع بخطأ " + code + ".";
        }
        if ("no keys".equals(e.getMessage())) return "هذا القسم يحتاج تسجيل الدخول أو مفتاح المطوّر.";
        return getString(R.string.error_net);
    }
}
