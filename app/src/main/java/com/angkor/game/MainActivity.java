package com.angkor.game;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Entry host Activity displaying HomeFragment and persistent bottom navigation.
 */
public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;
    private SettingsManager settings;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        settings = new SettingsManager(this);
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main_root);
        bottomNav = findViewById(R.id.bottom_nav);

        NavHelper.applyEdgeToEdgeInsets(root, null, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_home);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.home_container, new HomeFragment())
                    .commit();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    public SettingsManager getSettings() {
        return settings;
    }
}
