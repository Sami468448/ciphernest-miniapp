package com.noor.dafq;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.URLUtil;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class WebActivity extends AppCompatActivity {
    private WebView web;

    static void open(Activity from, String url) {
        if (url == null || url.isEmpty()) return;
        if (Store.browserUser() && !Store.webUser()) {
            Tabs.open(from, url);
            return;
        }
        from.startActivity(new Intent(from, WebActivity.class).putExtra("url", url));
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_web);
        web = findViewById(R.id.web);
        ProgressBar bar = findViewById(R.id.bar);
        TextView title = findViewById(R.id.title);
        TextView host = findViewById(R.id.host);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setSaveFormData(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                bar.setVisibility(p >= 100 ? View.INVISIBLE : View.VISIBLE);
            }

            @Override
            public void onReceivedTitle(WebView v, String t) {
                title.setText(t);
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String scheme = u.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) return false;
                return true;
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                Uri u = Uri.parse(url);
                host.setText(u.getHost());
                CookieManager.getInstance().flush();
                if (!Store.webUser() && u.getHost() != null && u.getHost().endsWith("deviantart.com")) {
                    String c = CookieManager.getInstance().getCookie("https://www.deviantart.com");
                    if (c != null && (c.contains("auth_secure=") || c.contains("auth="))) Store.setWebUser(true);
                }
            }
        });
        web.setDownloadListener((url, ua, cd, mime, len) -> {
            try {
                DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                String cookies = CookieManager.getInstance().getCookie(url);
                if (cookies != null) r.addRequestHeader("Cookie", cookies);
                r.addRequestHeader("User-Agent", ua);
                r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, cd, mime));
                ((DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(r);
                Ui.toast(this, "بدأ التنزيل");
            } catch (Throwable e) {
                Ui.toast(this, "تعذّر التنزيل");
            }
        });
        findViewById(R.id.close).setOnClickListener(v -> finish());
        findViewById(R.id.reload).setOnClickListener(v -> web.reload());
        findViewById(R.id.external).setOnClickListener(v -> {
            String u = web.getUrl();
            if (u != null) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u)).addCategory(Intent.CATEGORY_BROWSABLE));
                } catch (Throwable ignored) {
                }
            }
        });
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (web.canGoBack()) web.goBack();
                else finish();
            }
        });
        if (b != null) web.restoreState(b);
        else web.loadUrl(getIntent().getStringExtra("url"));
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        web.destroy();
        super.onDestroy();
    }
}
