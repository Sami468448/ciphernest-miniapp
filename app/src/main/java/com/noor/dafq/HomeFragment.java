package com.noor.dafq;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {
    private final List<String> specs = new ArrayList<>();
    private final List<String> names = new ArrayList<>();
    private ViewPager2 pager;
    private TabLayout tabs;
    private ImageButton mode;
    private String signature = "";
    private TabLayoutMediator mediator;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inf, @Nullable ViewGroup parent, @Nullable Bundle saved) {
        View v = inf.inflate(R.layout.fragment_home, parent, false);
        pager = v.findViewById(R.id.pager);
        tabs = v.findViewById(R.id.tabs);
        mode = v.findViewById(R.id.mode);
        pager.setOffscreenPageLimit(1);
        mode.setOnClickListener(x -> {
            Store.setGrid(!Store.grid());
            paintMode();
            for (Fragment f : getChildFragmentManager().getFragments()) if (f.isResumed()) f.onResume();
        });
        v.findViewById(R.id.search).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).goExplore();
        });
        paintMode();
        build();
        return v;
    }

    private void paintMode() {
        mode.setImageResource(Store.grid() ? R.drawable.ic_stream : R.drawable.ic_grid);
    }

    private String sign() {
        StringBuilder b = new StringBuilder(Feed.popular()).append(Feed.daily()).append(Feed.following());
        for (String t : Store.tags()) b.append('|').append(t);
        return b.toString();
    }

    private void build() {
        signature = sign();
        specs.clear();
        names.clear();
        specs.add(Feed.popular());
        names.add(getString(R.string.popular));
        specs.add(Feed.newest());
        names.add(getString(R.string.newest));
        specs.add(Feed.daily());
        names.add(getString(R.string.daily));
        specs.add(Feed.following());
        names.add(getString(R.string.following));
        for (String t : Store.tags()) {
            specs.add(Feed.tag(t));
            names.add("#" + t);
        }
        if (mediator != null) mediator.detach();
        pager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                return FeedFragment.of(specs.get(position), "auto");
            }

            @Override
            public int getItemCount() {
                return specs.size();
            }

            @Override
            public long getItemId(int position) {
                return (signature + "#" + specs.get(position)).hashCode();
            }

            @Override
            public boolean containsItem(long id) {
                for (String s : specs) if ((signature + "#" + s).hashCode() == id) return true;
                return false;
            }
        });
        mediator = new TabLayoutMediator(tabs, pager, (tab, pos) -> tab.setText(names.get(pos)));
        mediator.attach();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (pager != null && !signature.equals(sign())) {
            int keep = pager.getCurrentItem();
            build();
            pager.setCurrentItem(Math.min(keep, specs.size() - 1), false);
        }
        if (mode != null) paintMode();
    }

    void scrollTop() {
        if (pager == null || pager.getAdapter() == null) return;
        Fragment f = getChildFragmentManager().findFragmentByTag("f" + pager.getAdapter().getItemId(pager.getCurrentItem()));
        if (f instanceof FeedFragment) ((FeedFragment) f).scrollTop();
    }
}
