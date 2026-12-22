package com.noor.dafq;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LoginActivity extends AppCompatActivity {
    private static final String LOGIN_URL = "https://www.deviantart.com/users/login";
    private final Handler main = new Handler(Looper.getMainLooper());
    private View sheet, finishing;
    private WebView web;
    private ProgressBar bar;
    private TextView host;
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

    @SuppressLint({"SetJavaScriptEnabled", "ClickableViewAccessibility"})
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_login);
        sheet = findViewById(R.id.sheet);
        finishing = findViewById(R.id.finishing);
        web = findViewById(R.id.web);
        bar = findViewById(R.id.bar);
        host = findViewById(R.id.host);
        mosaic = findViewById(R.id.mosaic);
        mosaic.setLayoutManager(new StaggeredGridLayoutManager(3, StaggeredGridLayoutManager.VERTICAL));
        mosaic.setOnTouchListener((v, e) -> true);
        loadMosaic();

        findViewById(R.id.login).setOnClickListener(v -> openSheet());
        findViewById(R.id.skip).setOnClickListener(v -> done());
        findViewById(R.id.close).setOnClickListener(v -> closeSheet());

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSaveFormData(false);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int p) {
                bar.setProgress(p);
                bar.setVisibility(p >= 100 ? View.INVISIBLE : View.VISIBLE);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return route(req.getUrl());
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                showHost(url);
                if (route(Uri.parse(url))) view.stopLoading();
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                showHost(url);
                if (!usesApi()) checkWebLogin(url);
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (sheet.getVisibility() == View.VISIBLE) {
                    if (web.canGoBack()) web.goBack();
                    else closeSheet();
                } else if (getIntent().getBooleanExtra("direct", false)) finish();
                else done();
            }
        });

        Uri data = getIntent().getData();
        if (data != null && data.toString().startsWith(Store.REDIRECT)) {
            callback(data);
        } else if (getIntent().getBooleanExtra("direct", false)) {
            findViewById(R.id.skip).setVisibility(View.GONE);
            openSheet();
        }
    }

    private boolean usesApi() {
        return !Store.clientId().isEmpty();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent.putExtra("direct", getIntent().getBooleanExtra("direct", false)));
        Uri data = intent.getData();
        if (data != null) callback(data);
    }

    private boolean left;

    @Override
    protected void onPause() {
        super.onPause();
        left = true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Store.pendingBrowser()) Store.setPendingBrowser(false);
        left = false;
    }

    private void openSheet() {
        finished = false;
        if (usesApi()) {
            String v = Api.verifierNew();
            Store.setVerifier(v);
            state = UUID.randomUUID().toString();
            Store.setOauthState(state);
            Ui.toast(this, "سجّل في صفحة الموقع، وسيعود التطبيق وحده");
            Tabs.open(this, Api.authorizeUrl(v, state));
            return;
        }
        finishing.setVisibility(View.GONE);
        sheet.setVisibility(View.VISIBLE);
        sheet.setTranslationY(getResources().getDisplayMetrics().heightPixels);
        sheet.animate().translationY(0).setDuration(280).start();
        web.loadUrl(LOGIN_URL);
    }

    private void closeSheet() {
        closeSheet(true);
    }

    private void closeSheet(boolean leave) {
        sheet.animate().translationY(getResources().getDisplayMetrics().heightPixels).setDuration(240)
                .withEndAction(() -> {
                    sheet.setVisibility(View.GONE);
                    web.loadUrl("about:blank");
                    if (leave && getIntent().getBooleanExtra("direct", false)) finish();
                }).start();
    }

    private void showHost(String url) {
        Uri u = Uri.parse(url);
        String h = u.getHost() == null ? "" : u.getHost();
        host.setText(h);
        findViewById(R.id.lock).setVisibility("https".equals(u.getScheme()) ? View.VISIBLE : View.INVISIBLE);
    }

    private static boolean social(Uri u) {
        String h = u.getHost();
        if (h == null) return false;
        h = h.toLowerCase();
        return h.endsWith("accounts.google.com") || h.endsWith("appleid.apple.com") || h.endsWith("facebook.com")
                || h.endsWith("twitter.com") || h.equals("x.com") || h.endsWith("live.com") || h.endsWith("microsoftonline.com");
    }

    private boolean route(Uri u) {
        String s = u.toString();
        if (s.startsWith(Store.REDIRECT)) {
            callback(u);
            return true;
        }
        if (social(u)) {
            browserLogin();
            return true;
        }
        String scheme = u.getScheme();
        return scheme != null && !scheme.startsWith("http") && !"about".equals(scheme);
    }

    private void browserLogin() {
        web.stopLoading();
        web.loadUrl(LOGIN_URL);
        askClientId();
    }

    private void askClientId() {
        android.widget.EditText f = new android.widget.EditText(this);
        f.setHint("client_id");
        f.setSingleLine(true);
        f.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        f.setText(Store.clientId());
        int p = Ui.dp(20);
        android.widget.FrameLayout box = new android.widget.FrameLayout(this);
        box.setPadding(p, p / 2, p, 0);
        box.addView(f);
        new android.app.AlertDialog.Builder(this)
                .setTitle("الدخول بحساب Google")
                .setMessage("Google لا يسمح بالدخول داخل التطبيقات، فيتم الدخول في المتصفح ثم يعود التطبيق متصلًا بحسابك. "
                        + "يلزم لذلك رقم client_id من تطبيق مطوّر مجاني في DeviantArt (النوع Public، ورابط الرجوع " + Store.REDIRECT + "). "
                        + "أو ادخل هنا باسم المستخدم وكلمة المرور.")
                .setView(box)
                .setPositiveButton("ادخل عبر المتصفح", (d, w) -> {
                    String id = f.getText().toString().trim();
                    if (id.isEmpty()) {
                        Ui.toast(this, "الصق رقم client_id أولًا");
                        return;
                    }
                    Store.setKeys(id, Store.clientSecret());
                    closeSheet(false);
                    openSheet();
                })
                .setNegativeButton("أدخل بكلمة المرور", null)
                .show();
    }

    private void callback(Uri u) {
        if (finished) return;
        String code = u.getQueryParameter("code");
        String err = u.getQueryParameter("error");
        String st = u.getQueryParameter("state");
        String want = state != null ? state : Store.oauthState();
        if (code == null || want.isEmpty() || !want.equals(st)) {
            String why = u.getQueryParameter("error_description");
            fail(err != null && err.contains("denied") ? "أُلغي الدخول" : "لم يكتمل الدخول" + (why != null ? ": " + why : ". تأكد أن رابط الرجوع في تطبيق المطوّر هو " + Store.REDIRECT));
            return;
        }
        finished = true;
        Store.setOauthState("");
        sheet.setVisibility(View.VISIBLE);
        sheet.setTranslationY(0);
        finishing.setVisibility(View.VISIBLE);
        App.io.execute(() -> {
            String msg = null;
            try {
                Api.exchange(code);
                Store.setBrowserUser(true);
            } catch (Net.Failure e) {
                msg = "رفض الموقع الربط (" + e.code + "). تأكد أن نوع التطبيق Public وأن رابط الرجوع " + Store.REDIRECT;
            } catch (Throwable e) {
                msg = "تعذّر إكمال الربط. حاول مرة أخرى.";
            }
            String m = msg;
            main.post(() -> {
                if (m != null) {
                    finished = false;
                    finishing.setVisibility(View.GONE);
                    sheet.setVisibility(View.GONE);
                    fail(m);
                } else welcome();
            });
        });
    }

    private void checkWebLogin(String url) {
        if (finished || url == null) return;
        Uri u = Uri.parse(url);
        String h = u.getHost();
        if (h == null || !h.endsWith("deviantart.com")) return;
        String path = u.getPath() == null ? "" : u.getPath();
        if (path.startsWith("/users/") || path.contains("login") || path.contains("join") || path.contains("_sisu")) return;
        String cookies = CookieManager.getInstance().getCookie("https://www.deviantart.com");
        if (cookies == null || !(cookies.contains("auth_secure=") || cookies.contains("auth="))) return;
        finished = true;
        CookieManager.getInstance().flush();
        Store.setWebUser(true);
        String name = nameFrom(cookies);
        if (name != null) Store.setMe(name, "");
        finishing.setVisibility(View.VISIBLE);
        welcome();
    }

    private static String nameFrom(String cookies) {
        try {
            String d = URLDecoder.decode(cookies, StandardCharsets.UTF_8.name());
            Matcher m = Pattern.compile("\"username\"\\s*:\\s*\"([A-Za-z0-9_-]{2,40})\"").matcher(d);
            if (m.find()) return m.group(1);
        } catch (Throwable ignored) {
        }
        return null;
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
        if (!getIntent().getBooleanExtra("direct", false)) {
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
        web.destroy();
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
