package com.angkor.game;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 2-column Game Library with automatic game discovery, manual add dialog,
 * search filtering, favorites, and recently played strip.
 */
public class GameLibraryActivity extends AppCompatActivity {

    private GameManager gameManager;
    private SettingsManager settings;
    private GameAdapter adapter;

    private List<GameManager.GameItem> allGames = new ArrayList<>();
    private boolean favoritesOnly = false;
    private String searchQuery = "";

    private TextView tvCount;
    private View layoutEmpty;
    private RecyclerView rvGames;
    private View layoutRecent;
    private LinearLayout containerRecent;
    private TextView chipAll;
    private TextView chipFav;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_game_library);

        gameManager = new GameManager(this);
        settings = new SettingsManager(this);

        View root = findViewById(R.id.games_root);
        View header = findViewById(R.id.games_header);
        BottomNavigationView bottomNav = findViewById(R.id.bottom_nav);
        NavHelper.applyEdgeToEdgeInsets(root, header, bottomNav);
        NavHelper.setupBottomNav(this, bottomNav, R.id.nav_games);

        tvCount = findViewById(R.id.tv_games_count);
        layoutEmpty = findViewById(R.id.layout_games_empty);
        rvGames = findViewById(R.id.rv_games);
        layoutRecent = findViewById(R.id.layout_recent_section);
        containerRecent = findViewById(R.id.container_recent_games);
        chipAll = findViewById(R.id.chip_all_games);
        chipFav = findViewById(R.id.chip_fav_games);

        rvGames.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new GameAdapter(new GameAdapter.OnGameActionListener() {
            @Override
            public void onPlay(GameManager.GameItem item) {
                if (!gameManager.launchGame(item.packageName)) {
                    Toast.makeText(GameLibraryActivity.this, R.string.games_launch_error, Toast.LENGTH_SHORT).show();
                } else {
                    reloadLibrary();
                }
            }

            @Override
            public void onToggleFavorite(GameManager.GameItem item, int position) {
                NavHelper.triggerFeedback(rvGames, settings);
                item.isFavorite = gameManager.toggleFavorite(item.packageName);
                applyFilters();
            }

            @Override
            public void onLongPress(final GameManager.GameItem item) {
                if (!item.isManual) return;
                new AlertDialog.Builder(GameLibraryActivity.this, R.style.AngkorDialogTheme)
                        .setTitle(item.name)
                        .setMessage("Remove this manually added app from your library?")
                        .setPositiveButton("REMOVE", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                gameManager.removeManualGame(item.packageName);
                                Toast.makeText(GameLibraryActivity.this, R.string.games_removed, Toast.LENGTH_SHORT).show();
                                reloadLibrary();
                            }
                        })
                        .setNegativeButton(R.string.btn_cancel, null)
                        .show();
            }
        });
        rvGames.setAdapter(adapter);

        EditText etSearch = findViewById(R.id.et_game_search);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString().trim().toLowerCase(Locale.US) : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        chipAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                favoritesOnly = false;
                updateChips();
                applyFilters();
            }
        });
        chipFav.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                favoritesOnly = true;
                updateChips();
                applyFilters();
            }
        });

        findViewById(R.id.btn_add_game).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                NavHelper.triggerFeedback(v, settings);
                showAddGameDialog();
            }
        });

        reloadLibrary();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reloadLibrary();
    }

    private void reloadLibrary() {
        allGames = gameManager.loadGameLibrary();
        populateRecentStrip();
        applyFilters();
    }

    private void populateRecentStrip() {
        containerRecent.removeAllViews();
        int added = 0;
        for (final GameManager.GameItem item : allGames) {
            if (item.recentRank >= 0 && added < 6) {
                LinearLayout pill = new LinearLayout(this);
                pill.setOrientation(LinearLayout.HORIZONTAL);
                pill.setGravity(android.view.Gravity.CENTER_VERTICAL);
                pill.setBackgroundResource(R.drawable.bg_glass_subtle);
                int pad = NavHelper.dpToPx(pill, 8);
                pill.setPadding(pad, pad / 2, pad + 4, pad / 2);

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        NavHelper.dpToPx(pill, 44));
                lp.setMarginEnd(NavHelper.dpToPx(pill, 8));
                pill.setLayoutParams(lp);

                ImageView iv = new ImageView(this);
                int iconSize = NavHelper.dpToPx(pill, 26);
                iv.setLayoutParams(new LinearLayout.LayoutParams(iconSize, iconSize));
                iv.setImageDrawable(item.icon);
                pill.addView(iv);

                TextView tv = new TextView(this);
                tv.setText(item.name);
                tv.setTextColor(0xFFFFFFFF);
                tv.setTextSize(12f);
                tv.setMaxLines(1);
                tv.setPadding(NavHelper.dpToPx(pill, 6), 0, 0, 0);
                pill.addView(tv);

                pill.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        gameManager.launchGame(item.packageName);
                    }
                });
                containerRecent.addView(pill);
                added++;
            }
        }
        layoutRecent.setVisibility(added > 0 ? View.VISIBLE : View.GONE);
    }

    private void updateChips() {
        if (favoritesOnly) {
            chipFav.setBackgroundResource(R.drawable.bg_status_pill);
            chipFav.setTextColor(0xFFFFFFFF);
            chipAll.setBackgroundResource(R.drawable.bg_glass_subtle);
            chipAll.setTextColor(0xFFB0B0B0);
        } else {
            chipAll.setBackgroundResource(R.drawable.bg_status_pill);
            chipAll.setTextColor(0xFFFFFFFF);
            chipFav.setBackgroundResource(R.drawable.bg_glass_subtle);
            chipFav.setTextColor(0xFFB0B0B0);
        }
    }

    private void applyFilters() {
        List<GameManager.GameItem> filtered = new ArrayList<>();
        for (GameManager.GameItem item : allGames) {
            if (favoritesOnly && !item.isFavorite) continue;
            if (!searchQuery.isEmpty() && !item.name.toLowerCase(Locale.US).contains(searchQuery)) {
                continue;
            }
            filtered.add(item);
        }
        adapter.submitList(filtered);
        tvCount.setText(getString(R.string.games_count_format, filtered.size()));
        boolean empty = filtered.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvGames.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showAddGameDialog() {
        final List<GameManager.GameItem> allApps = gameManager.loadAllLaunchableApps();
        if (allApps.isEmpty()) {
            Toast.makeText(this, "No launchable apps found", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[allApps.size()];
        for (int i = 0; i < allApps.size(); i++) {
            labels[i] = allApps.get(i).name;
        }

        new AlertDialog.Builder(this, R.style.AngkorDialogTheme)
                .setTitle(R.string.games_add_title)
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        GameManager.GameItem picked = allApps.get(which);
                        gameManager.addManualGame(picked.packageName);
                        Toast.makeText(GameLibraryActivity.this,
                                picked.name + " • " + getString(R.string.games_added),
                                Toast.LENGTH_SHORT).show();
                        reloadLibrary();
                    }
                })
                .setNegativeButton(R.string.btn_cancel, null)
                .show();
    }
}
