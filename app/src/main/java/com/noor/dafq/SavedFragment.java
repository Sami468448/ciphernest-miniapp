package com.noor.dafq;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

public class SavedFragment extends Fragment {
    private TextView count;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle saved) {
        View v = inf.inflate(R.layout.fragment_saved, parent, false);
        count = v.findViewById(R.id.count);
        if (getChildFragmentManager().findFragmentById(R.id.holder) == null) {
            getChildFragmentManager().beginTransaction().replace(R.id.holder, FeedFragment.of("saved", "yes")).commitNow();
        }
        paint();
        return v;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (count != null) paint();
        Fragment f = getChildFragmentManager().findFragmentById(R.id.holder);
        if (f != null && f.isAdded()) f.onResume();
    }

    void scrollTop() {
        if (!isAdded()) return;
        Fragment f = getChildFragmentManager().findFragmentById(R.id.holder);
        if (f instanceof FeedFragment) ((FeedFragment) f).scrollTop();
    }

    private void paint() {
        int n = Store.savedList().size();
        count.setText(n == 0 ? "ما تحفظه يبقى على جهازك" : n + " عمل محفوظ على جهازك");
    }
}
