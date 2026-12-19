package com.angkor.game;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.R;

/**
 * Animated launch splash screen with Angkor Wat silhouette, neon glow pulse, and loading bar.
 */
public class SplashActivity extends AppCompatActivity {

    private static final long SPLASH_DURATION_MS = 1800L;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private ValueAnimator progressAnimator;
    private AnimatorSet introSet;
    private boolean navigated = false;

    private final Runnable launchRunnable = new Runnable() {
        @Override
        public void run() {
            navigateNext();
        }
    };

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        ImageView logo = findViewById(R.id.iv_splash_logo);
        TextView title = findViewById(R.id.tv_splash_title);
        final ProgressBar pb = findViewById(R.id.pb_splash_loading);
        final TextView tvStatus = findViewById(R.id.tv_splash_status);
        NeonParticleView particles = findViewById(R.id.splash_particles);

        SettingsManager settings = new SettingsManager(this);
        particles.setAnimationsEnabled(settings.isAnimationsEnabled());

        logo.setScaleX(0.72f);
        logo.setScaleY(0.72f);
        logo.setAlpha(0f);
        title.setAlpha(0f);
        title.setTranslationY(24f);

        ObjectAnimator sx = ObjectAnimator.ofFloat(logo, "scaleX", 0.72f, 1.0f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(logo, "scaleY", 0.72f, 1.0f);
        ObjectAnimator la = ObjectAnimator.ofFloat(logo, "alpha", 0f, 1f);
        ObjectAnimator ta = ObjectAnimator.ofFloat(title, "alpha", 0f, 1f);
        ObjectAnimator ty = ObjectAnimator.ofFloat(title, "translationY", 24f, 0f);

        introSet = new AnimatorSet();
        introSet.playTogether(sx, sy, la, ta, ty);
        introSet.setDuration(750);
        introSet.setInterpolator(new DecelerateInterpolator());
        introSet.start();

        progressAnimator = ValueAnimator.ofInt(0, 100);
        progressAnimator.setDuration(SPLASH_DURATION_MS - 120);
        progressAnimator.setInterpolator(new DecelerateInterpolator());
        progressAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                int p = (int) animation.getAnimatedValue();
                pb.setProgress(p);
                if (p < 35) {
                    tvStatus.setText("INITIALIZING TELEMETRY…");
                } else if (p < 75) {
                    tvStatus.setText("SCANNING DEVICE SENSORS…");
                } else {
                    tvStatus.setText("READY FOR BATTLE");
                }
            }
        });
        progressAnimator.start();

        handler.postDelayed(launchRunnable, SPLASH_DURATION_MS);
    }

    private void navigateNext() {
        if (navigated || isFinishing() || isDestroyed()) return;
        navigated = true;
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(launchRunnable);
        if (progressAnimator != null) progressAnimator.cancel();
        if (introSet != null) introSet.cancel();
    }
}
