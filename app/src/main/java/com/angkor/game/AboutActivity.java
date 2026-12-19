package com.angkor.game;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * About screen displaying ANGKOR GAMING branding, developer info, social links, and privacy policy.
 */
public class AboutActivity extends AppCompatActivity {

    // Replace these placeholders with your official channels before release:
    private static final String TELEGRAM_URL = "[YOUR TELEGRAM URL]";
    private static final String YOUTUBE_URL = "[YOUR YOUTUBE URL]";

    private SettingsManager settings;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_about);

        settings = new SettingsManager(this);

        View root = findViewById(R.id.about_root);
        View header = findViewById(R.id.about_header);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavHelper.applyEdgeToEdgeInsets(root, header, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_about);

        findViewById(R.id.btn_telegram).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                openLink(TELEGRAM_URL);
            }
        });

        findViewById(R.id.btn_youtube).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                openLink(YOUTUBE_URL);
            }
        });
    }

    private void openLink(String url) {
        if (url == null || url.startsWith("[")) {
            Toast.makeText(this, R.string.about_link_placeholder, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "No app found to open link", Toast.LENGTH_SHORT).show();
        }
    }
}
