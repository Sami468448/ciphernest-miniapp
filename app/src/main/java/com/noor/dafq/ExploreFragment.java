package com.noor.dafq;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.Map;

public class ExploreFragment extends Fragment {
    private static final String[][] IDEAS = {
            {"anime", "أنمي"}, {"fantasy", "فانتازيا"}, {"digitalpainting", "رسم رقمي"},
            {"conceptart", "فن تصوري"}, {"characterdesign", "تصميم شخصيات"}, {"landscape", "مناظر"},
            {"portrait", "بورتريه"}, {"traditionalart", "رسم تقليدي"}, {"watercolor", "ألوان مائية"},
            {"oilpainting", "زيتي"}, {"sketch", "اسكتش"}, {"pixelart", "بكسل آرت"},
            {"scifi", "خيال علمي"}, {"photography", "تصوير"}, {"surreal", "سريالي"},
            {"darkart", "فن قاتم"}, {"manga", "مانغا"}, {"environment", "بيئات"},
            {"creature", "مخلوقات"}, {"illustration", "رسوم توضيحية"}, {"cyberpunk", "سايبربانك"},
            {"architecture", "عمارة"}, {"fanart", "فن المعجبين"}, {"3d", "ثلاثي الأبعاد"}
    };
    private EditText query;
    private ChipGroup myTags, ideas;
    private LinearLayout artists;
    private TextView tagsTitle, artistsTitle;
    private int seen = -1;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle saved) {
        View v = inf.inflate(R.layout.fragment_explore, parent, false);
        query = v.findViewById(R.id.query);
        myTags = v.findViewById(R.id.my_tags);
        ideas = v.findViewById(R.id.ideas);
        artists = v.findViewById(R.id.artists);
        tagsTitle = v.findViewById(R.id.my_tags_title);
        artistsTitle = v.findViewById(R.id.artists_title);
        query.setOnEditorActionListener((tv, action, ev) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                search();
                return true;
            }
            return false;
        });
        v.findViewById(R.id.as_tag).setOnClickListener(x -> {
            String q = text();
            if (!q.isEmpty()) TagActivity.tag(requireActivity(), q.replace("#", "").replace(" ", ""));
        });
        v.findViewById(R.id.as_artist).setOnClickListener(x -> {
            String q = text();
            if (!q.isEmpty()) ArtistActivity.open(requireActivity(), q.replace("@", "").replace(" ", ""), "");
        });
        for (String[] idea : IDEAS) {
            Chip c = chip(idea[1]);
            c.setOnClickListener(x -> TagActivity.tag(requireActivity(), idea[0]));
            ideas.addView(c);
        }
        fill();
        return v;
    }

    private String text() {
        return query.getText().toString().trim();
    }

    private void search() {
        String q = text();
        if (q.isEmpty()) return;
        if (q.startsWith("#")) TagActivity.tag(requireActivity(), q.substring(1).replace(" ", ""));
        else if (q.startsWith("@")) ArtistActivity.open(requireActivity(), q.substring(1).trim(), "");
        else TagActivity.search(requireActivity(), q);
    }

    private Chip chip(String label) {
        Chip c = new Chip(requireContext());
        c.setText(label);
        c.setChipBackgroundColorResource(R.color.surface2);
        c.setTextColor(requireContext().getColor(R.color.text));
        c.setChipStrokeWidth(0);
        return c;
    }

    private void fill() {
        seen = Store.changes;
        myTags.removeAllViews();
        for (String t : Store.tags()) {
            Chip c = chip("#" + t);
            c.setOnClickListener(x -> TagActivity.tag(requireActivity(), t));
            myTags.addView(c);
        }
        boolean noTags = Store.tags().isEmpty();
        tagsTitle.setText(noTags ? "تابع وسمًا من صفحته ليظهر تبويبًا في البث" : "وسومك في البث");
        artists.removeAllViews();
        Map<String, String> people = Store.artists();
        artistsTitle.setText(people.isEmpty() ? "لم تتابع فنانين بعد" : "فنانون تتابعهم (" + people.size() + ")");
        LayoutInflater inf = LayoutInflater.from(requireContext());
        for (Map.Entry<String, String> e : people.entrySet()) {
            View row = inf.inflate(R.layout.item_artist, artists, false);
            ((TextView) row.findViewById(R.id.name)).setText(e.getKey());
            Ui.avatar((ImageView) row.findViewById(R.id.avatar), e.getValue());
            row.setOnClickListener(x -> ArtistActivity.open(requireActivity(), e.getKey(), e.getValue()));
            artists.addView(row);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (query != null && seen != Store.changes) fill();
    }
}
