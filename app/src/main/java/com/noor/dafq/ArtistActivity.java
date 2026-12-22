package com.noor.dafq;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class ArtistActivity extends AppCompatActivity {
    private String name, icon;
    private MaterialButton follow;

    static void open(Activity from, String name, String icon) {
        if (name == null || name.trim().isEmpty()) return;
        from.startActivity(new Intent(from, ArtistActivity.class).putExtra("name", name.trim()).putExtra("icon", icon));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        name = getIntent().getStringExtra("name");
        icon = getIntent().getStringExtra("icon");
        if (icon == null || icon.isEmpty()) {
            String known = Store.artists().get(name);
            icon = known == null ? "" : known;
        }
        Store.touchArtistIcon(name, icon);
        ImageView av = findViewById(R.id.avatar);
        av.setVisibility(View.VISIBLE);
        Ui.avatar(av, icon);
        ((TextView) findViewById(R.id.title)).setText(name);
        ((TextView) findViewById(R.id.subtitle)).setText("@" + name);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.site).setOnClickListener(v -> WebActivity.open(this, "https://www.deviantart.com/" + name));
        follow = findViewById(R.id.follow);
        paint();
        follow.setOnClickListener(v -> {
            boolean now = Store.toggleArtist(name, icon);
            paint();
            Ui.toast(this, now ? "سيظهر جديد " + name + " في «متابَعاتي»" : "ألغيت متابعة " + name);
        });
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.setVisibility(View.VISIBLE);
        ViewPager2 pager = findViewById(R.id.pager);
        String[] specs = {Feed.gallery(name), Feed.favouritesOf(name)};
        String[] titles = {getString(R.string.gallery), getString(R.string.favourites)};
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return FeedFragment.of(specs[position], "yes");
            }

            @Override
            public int getItemCount() {
                return specs.length;
            }
        });
        new TabLayoutMediator(tabs, pager, (tab, pos) -> tab.setText(titles[pos])).attach();
    }

    private void paint() {
        boolean on = Store.follows(name);
        follow.setText(on ? R.string.unfollow : R.string.follow);
        follow.setTextColor(getColor(on ? R.color.text : R.color.bg));
        follow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(on ? R.color.surface2 : R.color.accent)));
    }
}
