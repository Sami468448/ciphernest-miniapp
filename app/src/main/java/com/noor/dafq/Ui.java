package com.noor.dafq;

import android.content.Context;
import android.content.res.Resources;
import android.widget.ImageView;
import android.widget.Toast;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

final class Ui {
    static int dp(float v) {
        return Math.round(v * Resources.getSystem().getDisplayMetrics().density);
    }

    static void toast(Context c, String s) {
        Toast.makeText(c.getApplicationContext(), s, Toast.LENGTH_SHORT).show();
    }

    static void toast(Context c, int res) {
        Toast.makeText(c.getApplicationContext(), res, Toast.LENGTH_SHORT).show();
    }

    static String ago(long t) {
        if (t <= 0) return "";
        long s = (System.currentTimeMillis() - t) / 1000;
        if (s < 60) return "الآن";
        long m = s / 60;
        if (m < 60) return "قبل " + plural(m, "دقيقة", "دقيقتين", "دقائق");
        long h = m / 60;
        if (h < 24) return "قبل " + plural(h, "ساعة", "ساعتين", "ساعات");
        long d = h / 24;
        if (d < 30) return "قبل " + plural(d, "يوم", "يومين", "أيام");
        return new SimpleDateFormat("d MMM yyyy", new Locale("ar")).format(new Date(t));
    }

    private static String plural(long n, String one, String two, String few) {
        if (n == 1) return one;
        if (n == 2) return two;
        if (n <= 10) return n + " " + few;
        return n + " " + one;
    }

    static String count(int n) {
        if (n < 0) return "";
        if (n < 1000) return String.valueOf(n);
        if (n < 1000000) return String.format(Locale.US, "%.1fK", n / 1000f).replace(".0K", "K");
        return String.format(Locale.US, "%.1fM", n / 1000000f).replace(".0M", "M");
    }

    static void avatar(ImageView v, String url) {
        if (url == null || url.isEmpty()) {
            v.setImageResource(R.drawable.ic_person);
            return;
        }
        Glide.with(v).load(url).circleCrop().placeholder(R.drawable.ic_person).diskCacheStrategy(DiskCacheStrategy.ALL).into(v);
    }
}
