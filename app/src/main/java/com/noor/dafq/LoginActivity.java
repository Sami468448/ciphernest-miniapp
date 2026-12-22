package com.noor.dafq;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class LoginActivity extends AppCompatActivity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private View finishing;
    private RecyclerView mosaic;
    private String state;
    private boolean finished;
    private final Runnable drift = new Runnable() {
        @Override
        public void run() {
            if (mosaic != null) {
                if (!mosaic.canScrollVertically(1)) mosaic.scrollToPosition(0);
                else mosaic.scrollBy(0, 1);
            }
            main.postDelayed(this, 24);
        }
    };

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        finishing = findViewById(R.id.finishing);
        mosaic = findViewById(R.id.mosaic);
        mosaic.setLayoutManager(new StaggeredGridLayoutManager(3, StaggeredGridLayoutManager.VERTICAL));
        mosaic.setOnTouchListener((v, e) -> true);
        loadMosaic();

        findViewById(R.id.login).setOnClickListener(v -> signIn());
        findViewById(R.id.skip).setOnClickListener(v -> done());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (finished) return;
                if (direct()) finish();
                else done();
            }
        });

        if (direct()) findViewById(R.id.skip).setVisibility(View.GONE);
        Uri data = getIntent().getData();
        if (data != null && data.toString().startsWith(Store.REDIRECT)) callback(data);
        else if (direct() && b == null) signIn();
    }

    private boolean direct() {
        return getIntent().getBooleanExtra("direct", false);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent.putExtra("direct", direct()));
        Uri data = intent.getData();
        if (data != null && data.toString().startsWith(Store.REDIRECT)) callback(data);
    }

    private void signIn() {
        finished = false;
        String v = Api.verifierNew();
        Store.setVerifier(v);
        state = UUID.randomUUID().toString();
        Store.setOauthState(state);
        Tabs.open(this, Api.authorizeUrl(v, state));
    }

    private void callback(Uri u) {
        if (finished) return;
        String code = u.getQueryParameter("code");
        String err = u.getQueryParameter("error");
        String st = u.getQueryParameter("state");
        String want = state != null ? state : Store.oauthState();
        if (code == null || want.isEmpty() || !want.equals(st)) {
            String why = u.getQueryParameter("error_description");
            fail(err != null && err.contains("denied") ? "أُلغي الدخول" : "لم يكتمل الدخول" + (why != null ? ": " + why : ". حاول مرة أخرى"));
            return;
        }
        finished = true;
        Store.setOauthState("");
        finishing.setVisibility(View.VISIBLE);
        App.io.execute(() -> {
            String msg = null;
            try {
                Api.exchange(code);
                Store.setBrowserUser(true);
            } catch (Net.Failure e) {
                msg = "رفض الموقع الربط (" + e.code + "). تأكد من رقم client_id في صفحة حسابي";
            } catch (Throwable e) {
                msg = "تعذّر إكمال الربط. حاول مرة أخرى.";
            }
            String m = msg;
            main.post(() -> {
                if (m != null) {
                    finished = false;
                    fail(m);
                } else welcome();
            });
        });
    }

    private void welcome() {
        String me = Store.me();
        ((TextView) findViewById(R.id.finishing_text)).setText(me.isEmpty() ? "تم تسجيل الدخول" : "أهلًا " + me);
        main.postDelayed(this::done, 700);
    }

    private void fail(String m) {
        finishing.setVisibility(View.GONE);
        Ui.toast(this, m);
    }

    private void done() {
        Store.setStarted();
        if (!direct()) {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        }
        finish();
    }

    private void loadMosaic() {
        App.io.execute(() -> {
            List<Art> arts = new ArrayList<>();
            try {
                for (Art a : new RssFeed("boost:popular").load(null).items) if (!a.mature) arts.add(a);
            } catch (Throwable ignored) {
            }
            if (arts.isEmpty()) arts.addAll(Store.savedList());
            main.post(() -> {
                if (isFinishing() || arts.isEmpty()) return;
                mosaic.setAdapter(new Tiles(arts));
                mosaic.animate().alpha(0.55f).setDuration(900).start();
                main.removeCallbacks(drift);
                main.postDelayed(drift, 600);
            });
        });
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private static final class Tiles extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<Art> arts;

        Tiles(List<Art> arts) {
            this.arts = arts;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mosaic, parent, false);
            return new RecyclerView.ViewHolder(v) {
            };
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
            Art a = arts.get(position);
            AspectImageView img = (AspectImageView) h.itemView;
            img.setRatio(a.ratio());
            Glide.with(img).load(a.preview.isEmpty() ? a.image : a.preview).diskCacheStrategy(DiskCacheStrategy.ALL).into(img);
        }

        @Override
        public int getItemCount() {
            return arts.size();
        }
    }
}
