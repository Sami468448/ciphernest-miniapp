package com.noor.dafq;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import androidx.browser.customtabs.CustomTabColorSchemeParams;
import androidx.browser.customtabs.CustomTabsIntent;

final class Tabs {
    static void open(Activity from, String url) {
        Uri uri = Uri.parse(url);
        try {
            CustomTabColorSchemeParams colors = new CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(from.getColor(R.color.bg))
                    .setNavigationBarColor(from.getColor(R.color.bg))
                    .build();
            CustomTabsIntent tab = new CustomTabsIntent.Builder()
                    .setDefaultColorSchemeParams(colors)
                    .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
                    .setShowTitle(true)
                    .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                    .build();
            tab.launchUrl(from, uri);
        } catch (Exception e) {
            try {
                from.startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (Exception ignored) {
                Ui.toast(from, "لا يوجد متصفح لفتح الصفحة");
            }
        }
    }
}
