package com.angkor.game;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Discovers installed launchable games and user-added apps using public PackageManager APIs.
 */
public class GameManager {

    public static class GameItem {
        public final String packageName;
        public final String name;
        public final Drawable icon;
        public final boolean isDetectedGame;
        public final boolean isManual;
        public boolean isFavorite;
        public int recentRank; // -1 if not recent

        public GameItem(String packageName, String name, Drawable icon,
                        boolean isDetectedGame, boolean isManual, boolean isFavorite, int recentRank) {
            this.packageName = packageName;
            this.name = name;
            this.icon = icon;
            this.isDetectedGame = isDetectedGame;
            this.isManual = isManual;
            this.isFavorite = isFavorite;
            this.recentRank = recentRank;
        }
    }

    private static final String[] GAME_KEYWORDS = new String[]{
            "game", "pubg", "freefire", "dts.freefire", "mobile.legends", "mobilelegends",
            "codm", "callofduty", "genshin", "minecraft", "roblox", "clash", "brawl",
            "arena", "honkai", "efootball", "fifa", "asphalt", "valorant", "fortnite",
            "stumble", "subwaysurf", "amongus", "wildrift", "leagueoflegends", "chess",
            "shadowfight", "standoff", "bloodstrike", "deltaforce", "hok"
    };

    private final Context appContext;
    private final PackageManager pm;
    private final SettingsManager settings;

    public GameManager(Context context) {
        this.appContext = context.getApplicationContext();
        this.pm = appContext.getPackageManager();
        this.settings = new SettingsManager(appContext);
    }

    public List<GameItem> loadGameLibrary() {
        Set<String> favorites = settings.getFavorites();
        Set<String> manuals = settings.getManualGames();
        List<String> recent = settings.getRecentGames();
        Map<String, Integer> recentMap = new HashMap<>();
        for (int i = 0; i < recent.size(); i++) {
            recentMap.put(recent.get(i), i);
        }

        List<GameItem> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String myPkg = appContext.getPackageName();

        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(launcherIntent, 0);

        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null || ri.activityInfo.applicationInfo == null) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String pkg = ai.packageName;
            if (pkg.equals(myPkg) || seen.contains(pkg)) continue;

            boolean isGame = isGameApplication(ai);
            boolean isManual = manuals.contains(pkg);
            boolean isFav = favorites.contains(pkg);

            if (isGame || isManual || isFav) {
                seen.add(pkg);
                String label = ri.loadLabel(pm).toString();
                Drawable icon = ri.loadIcon(pm);
                int rank = recentMap.containsKey(pkg) ? recentMap.get(pkg) : -1;
                result.add(new GameItem(pkg, label, icon, isGame, isManual, isFav, rank));
            }
        }

        Collections.sort(result, new Comparator<GameItem>() {
            @Override
            public int compare(GameItem a, GameItem b) {
                if (a.isFavorite != b.isFavorite) return a.isFavorite ? -1 : 1;
                if (a.recentRank != b.recentRank) {
                    if (a.recentRank < 0) return 1;
                    if (b.recentRank < 0) return -1;
                    return Integer.compare(a.recentRank, b.recentRank);
                }
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return result;
    }

    public List<GameItem> loadAllLaunchableApps() {
        Set<String> favorites = settings.getFavorites();
        Set<String> manuals = settings.getManualGames();
        List<GameItem> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        String myPkg = appContext.getPackageName();

        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(launcherIntent, 0);

        for (ResolveInfo ri : resolved) {
            if (ri.activityInfo == null || ri.activityInfo.applicationInfo == null) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String pkg = ai.packageName;
            if (pkg.equals(myPkg) || seen.contains(pkg)) continue;
            seen.add(pkg);
            String label = ri.loadLabel(pm).toString();
            Drawable icon = ri.loadIcon(pm);
            result.add(new GameItem(pkg, label, icon, isGameApplication(ai),
                    manuals.contains(pkg), favorites.contains(pkg), -1));
        }

        Collections.sort(result, new Comparator<GameItem>() {
            @Override
            public int compare(GameItem a, GameItem b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return result;
    }

    public boolean launchGame(String packageName) {
        try {
            Intent launch = pm.getLaunchIntentForPackage(packageName);
            if (launch == null) return false;
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            appContext.startActivity(launch);
            settings.recordRecentGame(packageName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean toggleFavorite(String packageName) {
        return settings.toggleFavorite(packageName);
    }

    public void addManualGame(String packageName) {
        settings.addManualGame(packageName);
    }

    public void removeManualGame(String packageName) {
        settings.removeManualGame(packageName);
    }

    @SuppressWarnings("deprecation")
    private boolean isGameApplication(ApplicationInfo ai) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (ai.category == ApplicationInfo.CATEGORY_GAME) {
                return true;
            }
        }
        if ((ai.flags & ApplicationInfo.FLAG_IS_GAME) != 0) {
            return true;
        }
        String lowerPkg = ai.packageName.toLowerCase(Locale.US);
        for (String kw : GAME_KEYWORDS) {
            if (lowerPkg.contains(kw)) {
                return true;
            }
        }
        return false;
    }
}
