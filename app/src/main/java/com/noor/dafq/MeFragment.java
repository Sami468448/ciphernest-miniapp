package com.noor.dafq;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

public class MeFragment extends Fragment {
    private ImageView avatar;
    private TextView name, state;
    private MaterialButton login;
    private LinearLayout links;
    private MaterialSwitch grid, light, mature;
    private EditText keyId, keySecret;
    private int seen = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle saved) {
        View v = inf.inflate(R.layout.fragment_me, parent, false);
        avatar = v.findViewById(R.id.me_avatar);
        name = v.findViewById(R.id.me_name);
        state = v.findViewById(R.id.me_state);
        login = v.findViewById(R.id.me_login);
        links = v.findViewById(R.id.me_links);
        grid = v.findViewById(R.id.opt_grid);
        light = v.findViewById(R.id.opt_light);
        mature = v.findViewById(R.id.opt_mature);
        keyId = v.findViewById(R.id.key_id);
        keySecret = v.findViewById(R.id.key_secret);
        ((TextView) v.findViewById(R.id.keys_help)).setText(
                "البث يعمل دون أي رقم. لتسجيل الدخول بحسابك (ومنه الدخول بحساب Google) سجّل تطبيقًا مجانيًا من «صفحة التسجيل» "
                        + "واختر النوع Public، واكتب في روابط الرجوع (Redirect URI):\n"
                        + Store.REDIRECT + "\nثم الصق رقم client_id هنا واضغط «احفظ». خانة السر اختيارية، ويبقى كل شيء على جهازك.");
        keyId.setText(Store.clientId());
        keySecret.setText(Store.clientSecret());
        grid.setChecked(Store.grid());
        light.setChecked(Store.light());
        mature.setChecked(Store.mature());
        grid.setOnCheckedChangeListener((b, on) -> Store.setGrid(on));
        light.setOnCheckedChangeListener((b, on) -> Store.setLight(on));
        mature.setOnCheckedChangeListener((b, on) -> Store.setMature(on));
        login.setOnClickListener(x -> {
            if (Store.signedIn()) confirmLogout();
            else startActivity(new Intent(requireContext(), LoginActivity.class).putExtra("direct", true));
        });
        v.findViewById(R.id.key_save).setOnClickListener(x -> saveKeys());
        v.findViewById(R.id.key_page).setOnClickListener(x -> Tabs.open(requireActivity(), "https://www.deviantart.com/developers/apps"));
        v.findViewById(R.id.clear_cache).setOnClickListener(x -> {
            Glide.get(requireContext()).clearMemory();
            App.io.execute(() -> Glide.get(requireContext().getApplicationContext()).clearDiskCache());
            Ui.toast(requireContext(), "مُسحت الصور المؤقتة");
        });
        paint();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (avatar != null && seen != Store.changes) paint();
    }

    private void paint() {
        seen = Store.changes;
        Ui.avatar(avatar, Store.meIcon());
        String me = Store.me();
        if (Store.apiUser()) {
            name.setText(me.isEmpty() ? "حسابك" : me);
            state.setText("متصل بحسابك: القلب يحفظ في مفضلتك على الموقع أيضًا");
        } else if (Store.browserUser() && !Store.webUser()) {
            name.setText(me.isEmpty() ? "حسابك" : me);
            state.setText("مسجّل في المتصفح، وصفحات حسابك تُفتح فيه");
        } else if (Store.webUser()) {
            name.setText(me.isEmpty() ? "حسابك" : me);
            state.setText("مسجّل في الموقع داخل التطبيق");
        } else {
            name.setText("زائر");
            state.setText("تتصفح بلا حساب، ومحفوظاتك تبقى على جهازك");
        }
        login.setText(Store.signedIn() ? getString(R.string.logout) : getString(R.string.login_button));
        login.setTextColor(requireContext().getColor(Store.signedIn() ? R.color.text : R.color.bg));
        login.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                requireContext().getColor(Store.signedIn() ? R.color.surface2 : R.color.accent)));
        links.removeAllViews();
        if (!Store.signedIn()) return;
        if (!me.isEmpty()) {
            link(R.drawable.ic_heart, "مفضلتي على الموقع", () ->
                    TagActivity.feed(requireActivity(), "مفضلتي", Store.apiUser() ? Feed.myFaves() : Feed.favouritesOf(me)));
            link(R.drawable.ic_grid, "معرضي", () -> ArtistActivity.open(requireActivity(), me, Store.meIcon()));
        } else {
            link(R.drawable.ic_person, "اكتب اسم مستخدمك لتظهر مفضلتك ومعرضك", this::askName);
        }
        link(R.drawable.ic_bell, "الإشعارات", () -> WebActivity.open(requireActivity(), "https://www.deviantart.com/notifications"));
        link(R.drawable.ic_stream, "بث من أتابعهم على الموقع", () ->
                WebActivity.open(requireActivity(), "https://www.deviantart.com/notifications/watch"));
        link(R.drawable.ic_comment, "الرسائل الخاصة", () -> WebActivity.open(requireActivity(), "https://www.deviantart.com/notes"));
    }

    private void link(int icon, String label, Runnable r) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_link, links, false);
        ((ImageView) row.findViewById(R.id.icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.label)).setText(label);
        row.setOnClickListener(x -> r.run());
        links.addView(row);
    }

    private void askName() {
        EditText f = new EditText(requireContext());
        f.setHint("اسم المستخدم كما يظهر في رابط صفحتك");
        int p = Ui.dp(20);
        f.setPadding(p, p / 2, p, p / 2);
        new AlertDialog.Builder(requireContext())
                .setTitle("اسم مستخدمك")
                .setView(f)
                .setPositiveButton("حفظ", (d, w) -> {
                    String n = f.getText().toString().trim().replace("@", "");
                    if (!n.isEmpty()) Store.setMe(n, "");
                    paint();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmLogout() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.logout)
                .setMessage("تبقى محفوظاتك ومن تتابعهم على الجهاز.")
                .setPositiveButton(R.string.logout, (d, w) -> {
                    String tok = Store.userToken();
                    Store.signOut();
                    CookieManager.getInstance().removeAllCookies(null);
                    CookieManager.getInstance().flush();
                    if (!tok.isEmpty()) App.io.execute(() -> {
                        try {
                            java.util.Map<String, String> f = new java.util.HashMap<>();
                            f.put("token", tok);
                            Net.postForm("https://www.deviantart.com/oauth2/revoke", null, f);
                        } catch (Throwable ignored) {
                        }
                    });
                    paint();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void saveKeys() {
        String id = keyId.getText().toString().trim();
        String sec = keySecret.getText().toString().trim();
        Store.setKeys(id, sec);
        if (id.isEmpty()) {
            Ui.toast(requireContext(), sec.isEmpty() ? "أُزيل الرقم، والبث يعمل بالخلاصات العامة" : "اكتب رقم client_id أولًا");
            return;
        }
        if (sec.isEmpty()) {
            Ui.toast(requireContext(), "حُفظ الرقم. اضغط «تسجيل الدخول بحسابك» في الأعلى");
            return;
        }
        Ui.toast(requireContext(), "أجرّب المفتاح…");
        Handler main = new Handler(Looper.getMainLooper());
        App.io.execute(() -> {
            String msg;
            try {
                Api.get("placebo", false);
                msg = "يعمل المفتاح. تحدّث البث بالمصدر الرسمي";
            } catch (Net.Failure e) {
                msg = "رفض الموقع المفتاح (" + e.code + "). تأكد من الرقم والسر";
            } catch (Throwable e) {
                msg = "تعذّر التحقق الآن. تأكد من الإنترنت";
            }
            String m = msg;
            main.post(() -> {
                if (isAdded()) Ui.toast(requireContext(), m);
            });
        });
    }
}
