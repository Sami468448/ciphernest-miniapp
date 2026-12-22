package com.noor.dafq;

import android.Manifest;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;

import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

final class Saver {
    static void download(Activity act, Art a) {
        String url = a.best(false);
        if (url.isEmpty()) return;
        if (Build.VERSION.SDK_INT < 29 && act.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            act.requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 7);
            Ui.toast(act, "اسمح بالتخزين ثم اضغط التنزيل مرة أخرى");
            return;
        }
        try {
            String ext = extOf(url);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.addRequestHeader("User-Agent", Net.UA);
            r.setTitle(a.title.isEmpty() ? act.getString(R.string.app_name) : a.title);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_PICTURES, "Dafq/" + a.safeName() + ext);
            DownloadManager dm = (DownloadManager) act.getSystemService(Context.DOWNLOAD_SERVICE);
            dm.enqueue(r);
            Ui.toast(act, R.string.download_started);
        } catch (Exception e) {
            Ui.toast(act, "تعذّر التنزيل");
        }
    }

    static void shareLink(Activity act, Art a) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, (a.title.isEmpty() ? "" : a.title + " — " + a.author + "\n") + a.link);
        act.startActivity(Intent.createChooser(i, act.getString(R.string.share)));
    }

    static void shareImage(Activity act, Art a) {
        String url = a.best(false);
        Ui.toast(act, "جارٍ تجهيز الصورة…");
        Context app = act.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        App.io.execute(() -> {
            try {
                File src = Glide.with(app).downloadOnly().load(url).submit().get();
                File dir = new File(app.getCacheDir(), "shared");
                dir.mkdirs();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) f.delete();
                File out = new File(dir, a.safeName() + extOf(url));
                try (InputStream in = new FileInputStream(src); OutputStream o = new FileOutputStream(out)) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
                }
                Uri uri = FileProvider.getUriForFile(app, app.getPackageName() + ".files", out);
                main.post(() -> {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("image/*");
                    i.putExtra(Intent.EXTRA_STREAM, uri);
                    i.putExtra(Intent.EXTRA_TEXT, a.link);
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    act.startActivity(Intent.createChooser(i, act.getString(R.string.share_image)));
                });
            } catch (Exception e) {
                main.post(() -> shareLink(act, a));
            }
        });
    }

    static String extOf(String url) {
        String path = url;
        int q = path.indexOf('?');
        if (q >= 0) path = path.substring(0, q);
        String low = path.toLowerCase();
        if (low.endsWith(".png")) return ".png";
        if (low.endsWith(".gif")) return ".gif";
        if (low.endsWith(".webp")) return ".webp";
        return ".jpg";
    }
}
