package com.angkor.game;

import android.app.Activity;
import android.content.Intent;
import android.view.HapticFeedbackConstants;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationBarView;

/**
 * Shared edge-to-edge inset handling, bottom navigation wiring, and haptic feedback helper.
 */
public class NavHelper {

    public static void applyEdgeToEdgeInsets(View root, final View topHeader, final View bottomBar) {
        ViewCompat.setOnApplyWindowInsetsListener(root, new OnApplyWindowInsetsListener() {
            @NonNull
            @Override
            public WindowInsetsCompat onApplyWindowInsets(@NonNull View v, @NonNull WindowInsetsCompat insets) {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                if (topHeader != null) {
                    topHeader.setPadding(
                            topHeader.getPaddingLeft(),
                            bars.top + dpToPx(v, 8),
                            topHeader.getPaddingRight(),
                            topHeader.getPaddingBottom()
                    );
                }
                if (bottomBar != null) {
                    bottomBar.setPadding(
                            bottomBar.getPaddingLeft(),
                            bottomBar.getPaddingTop(),
                            bottomBar.getPaddingRight(),
                            bars.bottom
                    );
                }
                return insets;
            }
        });
    }

    public static void setupBottomNav(final Activity activity, BottomNavigationView nav, final int currentItemId) {
        nav.setSelectedItemId(currentItemId);
        nav.setOnItemSelectedListener(new NavigationBarView.OnItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == currentItemId) return true;

                Intent intent = null;
                if (id == R.id.nav_home) {
                    intent = new Intent(activity, MainActivity.class);
                } else if (id == R.id.nav_games) {
                    intent = new Intent(activity, GameLibraryActivity.class);
                } else if (id == R.id.nav_monitor) {
                    intent = new Intent(activity, MonitorActivity.class);
                } else if (id == R.id.nav_tools) {
                    intent = new Intent(activity, ToolsActivity.class);
                } else if (id == R.id.nav_about) {
                    intent = new Intent(activity, AboutActivity.class);
                }

                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    activity.startActivity(intent);
                    activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                    if (!(activity instanceof MainActivity)) {
                        activity.finish();
                    }
                    return true;
                }
                return false;
            }
        });
    }

    public static void triggerFeedback(View view, SettingsManager settings) {
        if (view != null && settings != null && settings.isSoundFxEnabled()) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
    }

    public static int dpToPx(View v, int dp) {
        float density = v.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
