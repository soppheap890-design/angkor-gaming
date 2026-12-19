package com.angkor.game;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Dedicated HomeActivity wrapper hosting the HomeFragment dashboard.
 */
public class HomeActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        View root = findViewById(R.id.main_root);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavHelper.applyEdgeToEdgeInsets(root, null, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_home);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.home_container, new HomeFragment())
                    .commit();
        }
    }
}
