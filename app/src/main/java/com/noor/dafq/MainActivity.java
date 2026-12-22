package com.noor.dafq;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {
    private BottomNavigationView nav;
    private int current = R.id.nav_home;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(R.layout.activity_main);
        nav = findViewById(R.id.nav);
        if (b != null) current = b.getInt("tab", R.id.nav_home);
        nav.setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        nav.setOnItemReselectedListener(item -> {
            Fragment f = getSupportFragmentManager().findFragmentByTag(String.valueOf(item.getItemId()));
            if (f instanceof HomeFragment) ((HomeFragment) f).scrollTop();
            else if (f instanceof SavedFragment) ((SavedFragment) f).scrollTop();
        });
        nav.getMenu().findItem(current).setChecked(true);
        show(current);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (current != R.id.nav_home) nav.setSelectedItemId(R.id.nav_home);
                else finish();
            }
        });
    }

    void goExplore() {
        nav.setSelectedItemId(R.id.nav_explore);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", current);
    }

    private void show(int id) {
        current = id;
        FragmentManager fm = getSupportFragmentManager();
        var tx = fm.beginTransaction().setReorderingAllowed(true);
        for (int other : new int[]{R.id.nav_home, R.id.nav_explore, R.id.nav_saved, R.id.nav_me}) {
            Fragment f = fm.findFragmentByTag(String.valueOf(other));
            if (f != null && other != id) tx.hide(f);
        }
        Fragment target = fm.findFragmentByTag(String.valueOf(id));
        if (target == null) {
            if (id == R.id.nav_explore) target = new ExploreFragment();
            else if (id == R.id.nav_saved) target = new SavedFragment();
            else if (id == R.id.nav_me) target = new MeFragment();
            else target = new HomeFragment();
            tx.add(R.id.content, target, String.valueOf(id));
        } else {
            tx.show(target);
            if (target instanceof SavedFragment || target instanceof MeFragment || target instanceof ExploreFragment) target.onResume();
        }
        tx.commitNow();
    }
}
