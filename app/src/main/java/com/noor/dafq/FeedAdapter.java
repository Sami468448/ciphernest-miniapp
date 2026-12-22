package com.noor.dafq;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.view.GestureDetector;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.resource.drawable.DrawableTransitionOptions;

import java.util.ArrayList;
import java.util.List;

final class FeedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int STREAM = 1, GRID = 2, FOOT = 3;
    final List<Art> items = new ArrayList<>();
    private final Activity act;
    private final boolean grid;
    private boolean more;
    private String endText;

    FeedAdapter(Activity act, boolean grid) {
        this.act = act;
        this.grid = grid;
    }

    void setFooter(boolean loadingMore, String end) {
        more = loadingMore;
        endText = end;
        notifyItemChanged(items.size());
    }

    void add(List<Art> list) {
        int start = items.size();
        items.addAll(list);
        notifyItemRangeInserted(start, list.size());
    }

    @SuppressLint("NotifyDataSetChanged")
    void replace(List<Art> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @Override
    public int getItemCount() {
        return items.size() + 1;
    }

    @Override
    public int getItemViewType(int position) {
        if (position == items.size()) return FOOT;
        return grid ? GRID : STREAM;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (type == FOOT) {
            View v = inf.inflate(R.layout.item_footer, parent, false);
            if (grid) {
                StaggeredGridLayoutManager.LayoutParams lp = new StaggeredGridLayoutManager.LayoutParams(v.getLayoutParams());
                lp.setFullSpan(true);
                v.setLayoutParams(lp);
            }
            return new Foot(v);
        }
        if (type == GRID) return new Tile(inf.inflate(R.layout.item_grid, parent, false));
        return new Post(inf.inflate(R.layout.item_stream, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder h, int position) {
        if (h instanceof Foot) {
            Foot f = (Foot) h;
            f.spin.setVisibility(more ? View.VISIBLE : View.GONE);
            f.end.setVisibility(!more && endText != null ? View.VISIBLE : View.GONE);
            f.end.setText(endText);
            return;
        }
        Art a = items.get(position);
        if (h instanceof Tile) ((Tile) h).bind(a);
        else ((Post) h).bind(a);
    }

    private void open(int position) {
        if (position < 0 || position >= items.size()) return;
        Holder.put(items);
        Intent i = new Intent(act, ViewerActivity.class);
        i.putExtra("index", position);
        act.startActivity(i);
    }

    private void artist(Art a) {
        if (a.author.isEmpty()) return;
        ArtistActivity.open(act, a.author, a.authorIcon);
    }

    private final class Tile extends RecyclerView.ViewHolder {
        final AspectImageView image;
        final TextView title, author;
        final ImageView mark;

        Tile(View v) {
            super(v);
            image = v.findViewById(R.id.image);
            title = v.findViewById(R.id.title);
            author = v.findViewById(R.id.author);
            mark = v.findViewById(R.id.mark);
            v.setOnClickListener(x -> open(getBindingAdapterPosition()));
            v.setOnLongClickListener(x -> {
                int p = getBindingAdapterPosition();
                if (p < 0 || p >= items.size()) return false;
                boolean now = Store.toggleSaved(items.get(p));
                Ui.toast(act, now ? R.string.saved_toast : R.string.unsaved_toast);
                mark.setVisibility(now ? View.VISIBLE : View.GONE);
                return true;
            });
        }

        void bind(Art a) {
            image.setRatio(a.ratio());
            title.setText(a.title);
            author.setText(a.author);
            mark.setVisibility(Store.isSaved(a) ? View.VISIBLE : View.GONE);
            Glide.with(image).load(a.preview.isEmpty() ? a.image : a.preview)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade(180))
                    .into(image);
        }
    }

    private final class Post extends RecyclerView.ViewHolder {
        final ImageView avatar, pop;
        final AspectImageView image;
        final TextView author, when, title, category, stats, badge;
        final ImageButton heart;

        @SuppressLint("ClickableViewAccessibility")
        Post(View v) {
            super(v);
            avatar = v.findViewById(R.id.avatar);
            pop = v.findViewById(R.id.pop);
            image = v.findViewById(R.id.image);
            author = v.findViewById(R.id.author);
            when = v.findViewById(R.id.when);
            title = v.findViewById(R.id.title);
            category = v.findViewById(R.id.category);
            stats = v.findViewById(R.id.stats);
            badge = v.findViewById(R.id.badge);
            heart = v.findViewById(R.id.heart);
            v.findViewById(R.id.who).setOnClickListener(x -> {
                Art a = current();
                if (a != null) artist(a);
            });
            heart.setOnClickListener(x -> toggle(false));
            v.findViewById(R.id.share).setOnClickListener(x -> {
                Art a = current();
                if (a != null) Saver.shareImage(act, a);
            });
            v.findViewById(R.id.download).setOnClickListener(x -> {
                Art a = current();
                if (a != null) Saver.download(act, a);
            });
            v.findViewById(R.id.comments).setOnClickListener(x -> {
                Art a = current();
                if (a != null) WebActivity.open(act, a.link + "#comments");
            });
            GestureDetector g = new GestureDetector(act, new GestureDetector.SimpleOnGestureListener() {
                @Override
                public boolean onDown(MotionEvent e) {
                    return true;
                }

                @Override
                public boolean onSingleTapConfirmed(MotionEvent e) {
                    open(getBindingAdapterPosition());
                    return true;
                }

                @Override
                public boolean onDoubleTap(MotionEvent e) {
                    toggle(true);
                    return true;
                }
            });
            image.setOnTouchListener((x, e) -> g.onTouchEvent(e));
        }

        Art current() {
            int p = getBindingAdapterPosition();
            return p >= 0 && p < items.size() ? items.get(p) : null;
        }

        void toggle(boolean onlyAdd) {
            Art a = current();
            if (a == null) return;
            if (onlyAdd && Store.isSaved(a)) {
                burst();
                return;
            }
            boolean now = Store.toggleSaved(a);
            paint(now);
            if (now) burst();
            else Ui.toast(act, R.string.unsaved_toast);
        }

        void burst() {
            pop.animate().cancel();
            pop.setScaleX(0.5f);
            pop.setScaleY(0.5f);
            pop.setAlpha(0.95f);
            pop.animate().scaleX(1.15f).scaleY(1.15f).setDuration(220).withEndAction(() ->
                    pop.animate().alpha(0f).scaleX(1.3f).scaleY(1.3f).setStartDelay(260).setDuration(240).start()).start();
        }

        void paint(boolean saved) {
            heart.setImageResource(saved ? R.drawable.ic_heart_fill : R.drawable.ic_heart);
            heart.setColorFilter(saved ? act.getColor(R.color.heart) : act.getColor(R.color.text));
        }

        void bind(Art a) {
            Ui.avatar(avatar, a.authorIcon);
            author.setText(a.author);
            String w = Ui.ago(a.time);
            when.setText(w);
            when.setVisibility(w.isEmpty() ? View.GONE : View.VISIBLE);
            badge.setVisibility(a.mature ? View.VISIBLE : View.GONE);
            title.setText(a.title);
            title.setVisibility(a.title.isEmpty() ? View.GONE : View.VISIBLE);
            category.setText(a.category);
            category.setVisibility(a.category.isEmpty() ? View.GONE : View.VISIBLE);
            StringBuilder s = new StringBuilder();
            if (a.favs >= 0) s.append("♥ ").append(Ui.count(a.favs));
            if (a.comments > 0) s.append("   💬 ").append(Ui.count(a.comments));
            stats.setText(s);
            paint(Store.isSaved(a));
            pop.setAlpha(0f);
            image.setRatio(a.ratio());
            String thumb = a.preview;
            String main = a.best(Store.light());
            int w0 = act.getResources().getDisplayMetrics().widthPixels;
            var req = Glide.with(image).load(main).override(w0, Math.round(w0 * a.ratio()))
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .transition(DrawableTransitionOptions.withCrossFade(200));
            if (!thumb.isEmpty() && !thumb.equals(main)) req = req.thumbnail(Glide.with(image).load(thumb));
            req.into(image);
        }
    }

    private static final class Foot extends RecyclerView.ViewHolder {
        final View spin;
        final TextView end;

        Foot(View v) {
            super(v);
            spin = v.findViewById(R.id.spin);
            end = v.findViewById(R.id.end);
        }
    }
}
