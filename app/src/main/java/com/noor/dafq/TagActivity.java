package com.noor.dafq;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.button.MaterialButton;

public class TagActivity extends AppCompatActivity {
    private MaterialButton follow;
    private String tag;

    static void tag(Activity from, String t) {
        if (t == null || t.trim().isEmpty()) return;
        String clean = t.trim().toLowerCase();
        from.startActivity(new Intent(from, TagActivity.class).putExtra("title", "#" + clean).putExtra("tag", clean).putExtra("spec", Feed.tag(clean)));
    }

    static void search(Activity from, String q) {
        from.startActivity(new Intent(from, TagActivity.class).putExtra("title", q).putExtra("sub", "نتائج البحث").putExtra("spec", Feed.search(q)));
    }

    static void feed(Activity from, String title, String spec) {
        from.startActivity(new Intent(from, TagActivity.class).putExtra("title", title).putExtra("spec", spec));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_list);
        tag = getIntent().getStringExtra("tag");
        String spec = getIntent().getStringExtra("spec");
        ((TextView) findViewById(R.id.title)).setText(getIntent().getStringExtra("title"));
        String sub = getIntent().getStringExtra("sub");
        TextView subtitle = findViewById(R.id.subtitle);
        subtitle.setText(sub == null ? (tag != null ? "وسم" : "") : sub);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        View site = findViewById(R.id.site);
        follow = findViewById(R.id.follow);
        if (tag != null) {
            site.setOnClickListener(v -> WebActivity.open(this, "https://www.deviantart.com/tag/" + Net.enc(tag)));
            paint();
            follow.setOnClickListener(v -> {
                boolean now = Store.toggleTag(tag);
                paint();
                Ui.toast(this, now ? "أُضيف #" + tag + " تبويبًا في البث" : "أُزيل #" + tag + " من البث");
            });
        } else {
            site.setVisibility(View.GONE);
            follow.setVisibility(View.GONE);
        }
        ViewPager2 pager = findViewById(R.id.pager);
        pager.setUserInputEnabled(false);
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return FeedFragment.of(spec, "auto");
            }

            @Override
            public int getItemCount() {
                return 1;
            }
        });
    }

    private void paint() {
        boolean on = Store.followsTag(tag);
        follow.setText(on ? "في البث ✓" : "أضف للبث");
        follow.setTextColor(getColor(on ? R.color.text : R.color.bg));
        follow.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(on ? R.color.surface2 : R.color.accent)));
    }
}
