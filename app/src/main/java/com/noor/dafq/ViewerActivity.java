package com.noor.dafq;

import android.app.AlertDialog;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ViewerActivity extends AppCompatActivity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Set<String> faved = new HashSet<>();
    private List<Art> items;
    private ViewPager2 pager;
    private View top, bottom;
    private TextView title, author, counter;
    private ImageView avatar;
    private ImageButton heart, fave;
    private boolean chrome = true;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_viewer);
        items = Holder.take();
        if (items.isEmpty()) {
            finish();
            return;
        }
        pager = findViewById(R.id.pager);
        top = findViewById(R.id.top);
        bottom = findViewById(R.id.bottom);
        title = findViewById(R.id.title);
        author = findViewById(R.id.author);
        counter = findViewById(R.id.counter);
        avatar = findViewById(R.id.avatar);
        heart = findViewById(R.id.heart);
        fave = findViewById(R.id.fave);
        pager.setAdapter(new Pages());
        pager.setOffscreenPageLimit(1);
        int start = Math.max(0, Math.min(getIntent().getIntExtra("index", 0), items.size() - 1));
        pager.setCurrentItem(start, false);
        pager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                bind(position);
            }
        });
        bind(start);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.who).setOnClickListener(v -> {
            Art a = cur();
            ArtistActivity.open(this, a.author, a.authorIcon);
        });
        heart.setOnClickListener(v -> {
            boolean now = Store.toggleSaved(cur());
            paintHeart();
            Ui.toast(this, now ? R.string.saved_toast : R.string.unsaved_toast);
        });
        fave.setOnClickListener(v -> siteFave());
        findViewById(R.id.comments).setOnClickListener(v -> WebActivity.open(this, cur().link + "#comments"));
        findViewById(R.id.open).setOnClickListener(v -> WebActivity.open(this, cur().link));
        findViewById(R.id.download).setOnClickListener(v -> Saver.download(this, cur()));
        findViewById(R.id.share).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setItems(new String[]{getString(R.string.share_image), getString(R.string.share_link)}, (d, w) -> {
                    if (w == 0) Saver.shareImage(this, cur());
                    else Saver.shareLink(this, cur());
                }).show());
        findViewById(R.id.info).setOnClickListener(v -> info());
        immersive(false);
    }

    private Art cur() {
        return items.get(pager.getCurrentItem());
    }

    private void bind(int position) {
        Art a = items.get(position);
        title.setText(a.title);
        author.setText(a.author);
        Ui.avatar(avatar, a.authorIcon);
        counter.setText((position + 1) + " / " + items.size());
        paintHeart();
        fave.setVisibility(Store.apiUser() && !a.uuid.isEmpty() ? View.VISIBLE : View.GONE);
        fave.setColorFilter(getColor(faved.contains(a.uuid) ? R.color.accent2 : android.R.color.white));
    }

    private void paintHeart() {
        boolean s = Store.isSaved(cur());
        heart.setImageResource(s ? R.drawable.ic_heart_fill : R.drawable.ic_heart);
        heart.setColorFilter(getColor(s ? R.color.heart : android.R.color.white));
    }

    private void siteFave() {
        Art a = cur();
        boolean add = !faved.contains(a.uuid);
        App.io.execute(() -> {
            String msg;
            try {
                Api.fave(a.uuid, add);
                if (add) faved.add(a.uuid);
                else faved.remove(a.uuid);
                msg = add ? "أُضيف إلى مفضلتك على الموقع" : "أُزيل من مفضلتك على الموقع";
            } catch (Throwable e) {
                msg = "تعذّر الوصول إلى حسابك الآن";
            }
            String m = msg;
            main.post(() -> {
                Ui.toast(this, m);
                if (!isFinishing()) bind(pager.getCurrentItem());
            });
        });
    }

    private void info() {
        Art a = cur();
        StringBuilder s = new StringBuilder();
        if (!a.category.isEmpty()) s.append("التصنيف: ").append(a.category).append('\n');
        if (a.time > 0) s.append("النشر: ").append(new SimpleDateFormat("d MMMM yyyy", new Locale("ar")).format(new Date(a.time))).append('\n');
        if (a.width > 0) s.append("الأبعاد: ").append(a.width).append(" × ").append(a.height).append('\n');
        if (a.favs >= 0) s.append("الإعجابات: ").append(Ui.count(a.favs)).append('\n');
        if (a.comments >= 0) s.append("التعليقات: ").append(Ui.count(a.comments)).append('\n');
        if (a.mature) s.append("مصنّف للكبار\n");
        if (!a.about.isEmpty()) s.append('\n').append(a.about);
        new AlertDialog.Builder(this)
                .setTitle(a.title.isEmpty() ? a.author : a.title)
                .setMessage(s.toString().trim().isEmpty() ? "لا تفاصيل إضافية" : s.toString().trim())
                .setPositiveButton("حسنًا", null)
                .setNeutralButton(R.string.open_site, (d, w) -> WebActivity.open(this, a.link))
                .show();
    }

    private void toggleChrome() {
        chrome = !chrome;
        float to = chrome ? 1f : 0f;
        top.animate().alpha(to).setDuration(180).start();
        bottom.animate().alpha(to).setDuration(180).start();
        top.setVisibility(View.VISIBLE);
        bottom.setVisibility(View.VISIBLE);
        if (!chrome) main.postDelayed(() -> {
            if (!chrome) {
                top.setVisibility(View.INVISIBLE);
                bottom.setVisibility(View.INVISIBLE);
            }
        }, 200);
        immersive(!chrome);
    }

    private void immersive(boolean hideAll) {
        WindowInsetsController c = getWindow().getInsetsController();
        if (c == null) return;
        c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if (hideAll) c.hide(WindowInsets.Type.systemBars());
        else c.show(WindowInsets.Type.systemBars());
    }

    private final class Pages extends RecyclerView.Adapter<Page> {
        @NonNull
        @Override
        public Page onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Page(LayoutInflater.from(parent.getContext()).inflate(R.layout.page_viewer, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Page h, int position) {
            Art a = items.get(position);
            h.zoom.reset();
            h.spin.setVisibility(View.VISIBLE);
            String full = a.best(false);
            var req = Glide.with(h.zoom).load(full)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .override(Target.SIZE_ORIGINAL)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, @NonNull Target<Drawable> t, boolean first) {
                            h.spin.setVisibility(View.GONE);
                            return false;
                        }

                        @Override
                        public boolean onResourceReady(@NonNull Drawable r, @NonNull Object model, Target<Drawable> t, @NonNull DataSource ds, boolean first) {
                            h.spin.setVisibility(View.GONE);
                            return false;
                        }
                    });
            if (!a.preview.isEmpty() && !a.preview.equals(full)) req = req.thumbnail(Glide.with(h.zoom).load(a.preview));
            req.into(h.zoom);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private final class Page extends RecyclerView.ViewHolder {
        final ZoomImageView zoom;
        final View spin;

        Page(View v) {
            super(v);
            zoom = v.findViewById(R.id.zoom);
            spin = v.findViewById(R.id.spin);
            zoom.setOnTap(ViewerActivity.this::toggleChrome);
        }
    }
}
