package com.lunarsolar.widget;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.TimeZone;

public final class Prefs {
    public enum ThemeStyle {
        SOLID,
        FROST,
        TRANSPARENT
    }

    public enum AppearanceMode {
        AUTO,  // Follow OS Light / Dark setting
        DARK,
        LIGHT
    }

    private static final String PREF_NAME = "lunar_solar_nothing_prefs";
    private static final String KEY_CITY_INDEX = "city_index";
    private static final String KEY_USE_CUSTOM = "use_custom_loc";
    private static final String KEY_CUSTOM_LAT = "custom_lat";
    private static final String KEY_CUSTOM_LON = "custom_lon";
    private static final String KEY_CUSTOM_NAME = "custom_name";
    private static final String KEY_USE_24H = "use_24h";
    private static final String KEY_SIDEREAL = "sidereal_mode";
    private static final String KEY_THEME_STYLE = "theme_style";
    private static final String KEY_APPEARANCE = "appearance_mode";
    private static final String KEY_LAST_RENDER_MS = "last_render_ms";
    private static final String KEY_LAST_RENDER_KEY = "last_render_key";
    private static final String KEY_LAST_NIGHT_MASK = "last_night_mask";

    private Prefs() {}

    private static SharedPreferences sp(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /** Defaults to Bengaluru, Karnataka, India (index 0, 12.9716° N, 77.5946° E, Asia/Kolkata). */
    public static int getCityIndex(Context ctx) {
        int idx = sp(ctx).getInt(KEY_CITY_INDEX, 0);
        if (idx < 0 || idx >= AstronomyEngine.PRESET_CITIES.length) return 0;
        return idx;
    }

    public static void setCityIndex(Context ctx, int idx) {
        sp(ctx).edit()
                .putInt(KEY_CITY_INDEX, idx)
                .putBoolean(KEY_USE_CUSTOM, false)
                .apply();
    }

    public static void setCustomLocation(Context ctx, String name, double lat, double lon) {
        sp(ctx).edit()
                .putBoolean(KEY_USE_CUSTOM, true)
                .putString(KEY_CUSTOM_NAME, name)
                .putFloat(KEY_CUSTOM_LAT, (float) lat)
                .putFloat(KEY_CUSTOM_LON, (float) lon)
                .apply();
    }

    public static boolean isUsingCustomLocation(Context ctx) {
        return sp(ctx).getBoolean(KEY_USE_CUSTOM, false);
    }

    public static double getLat(Context ctx) {
        if (isUsingCustomLocation(ctx)) {
            return sp(ctx).getFloat(KEY_CUSTOM_LAT, (float) AstronomyEngine.DEFAULT_LAT);
        }
        return AstronomyEngine.PRESET_CITIES[getCityIndex(ctx)].lat;
    }

    public static double getLon(Context ctx) {
        if (isUsingCustomLocation(ctx)) {
            return sp(ctx).getFloat(KEY_CUSTOM_LON, (float) AstronomyEngine.DEFAULT_LON);
        }
        return AstronomyEngine.PRESET_CITIES[getCityIndex(ctx)].lon;
    }

    public static String getLocationName(Context ctx) {
        if (isUsingCustomLocation(ctx)) {
            return sp(ctx).getString(KEY_CUSTOM_NAME, "Custom Location");
        }
        return AstronomyEngine.PRESET_CITIES[getCityIndex(ctx)].name;
    }

    public static TimeZone getTimeZone(Context ctx) {
        if (isUsingCustomLocation(ctx)) {
            return TimeZone.getTimeZone(AstronomyEngine.DEFAULT_TZ);
        }
        return TimeZone.getTimeZone(AstronomyEngine.PRESET_CITIES[getCityIndex(ctx)].tzId);
    }

    public static boolean isUse24h(Context ctx) {
        return sp(ctx).getBoolean(KEY_USE_24H, false);
    }

    public static void setUse24h(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean(KEY_USE_24H, v).apply();
    }

    /** Defaults to TRUE: Nirayana / Sidereal Panchanga Ayana (Makara Sankranti -> Karkataka Sankranti). */
    public static boolean isSiderealMode(Context ctx) {
        return sp(ctx).getBoolean(KEY_SIDEREAL, true);
    }

    public static void setSiderealMode(Context ctx, boolean v) {
        sp(ctx).edit().putBoolean(KEY_SIDEREAL, v).apply();
    }

    public static ThemeStyle getThemeStyle(Context ctx) {
        String s = sp(ctx).getString(KEY_THEME_STYLE, ThemeStyle.SOLID.name());
        try {
            return ThemeStyle.valueOf(s);
        } catch (Exception e) {
            return ThemeStyle.SOLID;
        }
    }

    public static void setThemeStyle(Context ctx, ThemeStyle style) {
        sp(ctx).edit().putString(KEY_THEME_STYLE, style.name()).apply();
    }

    /** Defaults to AUTO so widget and app follow Nothing OS Light / Dark setting automatically. */
    public static AppearanceMode getAppearanceMode(Context ctx) {
        String s = sp(ctx).getString(KEY_APPEARANCE, AppearanceMode.AUTO.name());
        try {
            return AppearanceMode.valueOf(s);
        } catch (Exception e) {
            return AppearanceMode.AUTO;
        }
    }

    public static void setAppearanceMode(Context ctx, AppearanceMode mode) {
        sp(ctx).edit().putString(KEY_APPEARANCE, mode.name()).apply();
    }

    public static boolean isSystemDark(Context ctx) {
        int mask = ctx.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mask == Configuration.UI_MODE_NIGHT_YES;
    }

    public static boolean resolveIsDark(Context ctx) {
        AppearanceMode mode = getAppearanceMode(ctx);
        if (mode == AppearanceMode.DARK) return true;
        if (mode == AppearanceMode.LIGHT) return false;
        return isSystemDark(ctx);
    }

    public static int getLastNightMask(Context ctx) {
        return sp(ctx).getInt(KEY_LAST_NIGHT_MASK, -1);
    }

    public static void setLastNightMask(Context ctx, int mask) {
        sp(ctx).edit().putInt(KEY_LAST_NIGHT_MASK, mask).apply();
    }

    public static long getLastRenderMs(Context ctx) {
        return sp(ctx).getLong(KEY_LAST_RENDER_MS, 0L);
    }

    public static String getLastRenderKey(Context ctx) {
        return sp(ctx).getString(KEY_LAST_RENDER_KEY, "");
    }

    public static void markRendered(Context ctx, String key, long nowMs) {
        sp(ctx).edit()
                .putString(KEY_LAST_RENDER_KEY, key)
                .putLong(KEY_LAST_RENDER_MS, nowMs)
                .apply();
    }

    /** Returns a compact key representing settings that affect rendered pixels. */
    public static String buildSettingsKey(Context ctx) {
        return (resolveIsDark(ctx) ? "D" : "L")
                + "|" + getThemeStyle(ctx).name()
                + "|" + Math.round(getLat(ctx) * 100.0)
                + "|" + Math.round(getLon(ctx) * 100.0)
                + "|" + (isUse24h(ctx) ? "24" : "12")
                + "|" + (isSiderealMode(ctx) ? "S" : "T");
    }
}
