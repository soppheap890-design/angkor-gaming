package com.angkor.game;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Centralized SharedPreferences manager for ANGKOR GAMING settings and library state.
 */
public class SettingsManager {

    private static final String PREF_NAME = "angkor_gaming_prefs";

    private static final String KEY_DARK_THEME = "dark_theme";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_FPS_HUD = "fps_hud_enabled";
    private static final String KEY_TEMP_HUD = "temp_hud_enabled";
    private static final String KEY_HUD_SHOW_CPU_RAM = "hud_show_cpu_ram";
    private static final String KEY_HUD_COMPACT = "hud_compact";
    private static final String KEY_HUD_POSITION = "hud_position"; // 0=TL, 1=TR, 2=BL, 3=BR
    private static final String KEY_HUD_OPACITY = "hud_opacity";   // 40..100
    private static final String KEY_HUD_SIZE = "hud_size";         // 0=Small, 1=Normal, 2=Large
    private static final String KEY_HUD_COLOR = "hud_color";       // "red" or "white"
    private static final String KEY_ANIMATIONS = "animations_enabled";
    private static final String KEY_SOUND_FX = "sound_fx_enabled";
    private static final String KEY_LAST_BOOST_MS = "last_boost_ms";
    private static final String KEY_FAVORITES = "favorite_packages";
    private static final String KEY_MANUAL_GAMES = "manual_game_packages";
    private static final String KEY_RECENT_LIST = "recent_game_packages";

    public static final int HUD_TOP_LEFT = 0;
    public static final int HUD_TOP_RIGHT = 1;
    public static final int HUD_BOTTOM_LEFT = 2;
    public static final int HUD_BOTTOM_RIGHT = 3;

    public static final int HUD_SIZE_SMALL = 0;
    public static final int HUD_SIZE_NORMAL = 1;
    public static final int HUD_SIZE_LARGE = 2;

    private final SharedPreferences prefs;

    public SettingsManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isDarkTheme() {
        return prefs.getBoolean(KEY_DARK_THEME, true);
    }

    public void setDarkTheme(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply();
    }

    public String getLanguage() {
        return prefs.getString(KEY_LANGUAGE, "en");
    }

    public void setLanguage(String langCode) {
        prefs.edit().putString(KEY_LANGUAGE, "km".equals(langCode) ? "km" : "en").apply();
    }

    public boolean isFpsHudEnabled() {
        return prefs.getBoolean(KEY_FPS_HUD, false);
    }

    public void setFpsHudEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_FPS_HUD, enabled).apply();
    }

    public boolean isTempHudEnabled() {
        return prefs.getBoolean(KEY_TEMP_HUD, true);
    }

    public void setTempHudEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TEMP_HUD, enabled).apply();
    }

    public boolean isHudShowCpuRam() {
        return prefs.getBoolean(KEY_HUD_SHOW_CPU_RAM, true);
    }

    public void setHudShowCpuRam(boolean enabled) {
        prefs.edit().putBoolean(KEY_HUD_SHOW_CPU_RAM, enabled).apply();
    }

    public boolean isHudCompact() {
        return prefs.getBoolean(KEY_HUD_COMPACT, false);
    }

    public void setHudCompact(boolean compact) {
        prefs.edit().putBoolean(KEY_HUD_COMPACT, compact).apply();
    }

    public int getHudPosition() {
        return prefs.getInt(KEY_HUD_POSITION, HUD_TOP_LEFT);
    }

    public void setHudPosition(int position) {
        prefs.edit().putInt(KEY_HUD_POSITION, position).apply();
    }

    public int getHudOpacity() {
        return prefs.getInt(KEY_HUD_OPACITY, 88);
    }

    public void setHudOpacity(int opacityPercent) {
        int clamped = Math.max(40, Math.min(100, opacityPercent));
        prefs.edit().putInt(KEY_HUD_OPACITY, clamped).apply();
    }

    public int getHudSize() {
        return prefs.getInt(KEY_HUD_SIZE, HUD_SIZE_NORMAL);
    }

    public void setHudSize(int size) {
        prefs.edit().putInt(KEY_HUD_SIZE, size).apply();
    }

    public String getHudColor() {
        return prefs.getString(KEY_HUD_COLOR, "red");
    }

    public void setHudColor(String color) {
        prefs.edit().putString(KEY_HUD_COLOR, "white".equals(color) ? "white" : "red").apply();
    }

    public boolean isAnimationsEnabled() {
        return prefs.getBoolean(KEY_ANIMATIONS, true);
    }

    public void setAnimationsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ANIMATIONS, enabled).apply();
    }

    public boolean isSoundFxEnabled() {
        return prefs.getBoolean(KEY_SOUND_FX, true);
    }

    public void setSoundFxEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND_FX, enabled).apply();
    }

    public long getLastBoostMs() {
        return prefs.getLong(KEY_LAST_BOOST_MS, 0L);
    }

    public void setLastBoostMs(long timestampMs) {
        prefs.edit().putLong(KEY_LAST_BOOST_MS, timestampMs).apply();
    }

    public Set<String> getFavorites() {
        return new HashSet<>(prefs.getStringSet(KEY_FAVORITES, new HashSet<String>()));
    }

    public boolean isFavorite(String packageName) {
        return getFavorites().contains(packageName);
    }

    public boolean toggleFavorite(String packageName) {
        Set<String> favs = getFavorites();
        boolean nowFav;
        if (favs.contains(packageName)) {
            favs.remove(packageName);
            nowFav = false;
        } else {
            favs.add(packageName);
            nowFav = true;
        }
        prefs.edit().putStringSet(KEY_FAVORITES, favs).apply();
        return nowFav;
    }

    public Set<String> getManualGames() {
        return new HashSet<>(prefs.getStringSet(KEY_MANUAL_GAMES, new HashSet<String>()));
    }

    public void addManualGame(String packageName) {
        Set<String> manual = getManualGames();
        manual.add(packageName);
        prefs.edit().putStringSet(KEY_MANUAL_GAMES, manual).apply();
    }

    public void removeManualGame(String packageName) {
        Set<String> manual = getManualGames();
        manual.remove(packageName);
        prefs.edit().putStringSet(KEY_MANUAL_GAMES, manual).apply();
    }

    public List<String> getRecentGames() {
        String raw = prefs.getString(KEY_RECENT_LIST, "");
        List<String> list = new ArrayList<>();
        if (!TextUtils.isEmpty(raw)) {
            String[] parts = raw.split(",");
            for (String p : parts) {
                if (!TextUtils.isEmpty(p.trim())) {
                    list.add(p.trim());
                }
            }
        }
        return list;
    }

    public void recordRecentGame(String packageName) {
        List<String> list = getRecentGames();
        list.remove(packageName);
        list.add(0, packageName);
        while (list.size() > 10) {
            list.remove(list.size() - 1);
        }
        prefs.edit().putString(KEY_RECENT_LIST, TextUtils.join(",", list)).apply();
    }

    public void resetAllSettings() {
        Set<String> favs = getFavorites();
        Set<String> manual = getManualGames();
        String recent = prefs.getString(KEY_RECENT_LIST, "");
        prefs.edit().clear().apply();
        prefs.edit()
                .putStringSet(KEY_FAVORITES, favs)
                .putStringSet(KEY_MANUAL_GAMES, manual)
                .putString(KEY_RECENT_LIST, recent)
                .apply();
    }
}
