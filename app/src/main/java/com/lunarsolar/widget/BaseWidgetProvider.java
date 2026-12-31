package com.lunarsolar.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.widget.RemoteViews;

/**
 * Shared AppWidgetProvider base class for Horizontal (2x4) and Vertical (4x2)
 * widgets with battery-safe deduplication:
 *   - Ignores unrelated CONFIGURATION_CHANGED broadcasts (rotation, locale, font)
 *     and only redraws when the OS Light/Dark night-mode bit actually flips.
 *   - Throttles non-forced background redraws within a 12-minute window for the
 *     same settings key.
 */
public abstract class BaseWidgetProvider extends AppWidgetProvider {

    public static final String ACTION_REFRESH = "com.lunarsolar.widget.ACTION_REFRESH";
    private static final long MIN_BACKGROUND_REFRESH_MS = 12L * 60L * 1000L;

    protected abstract WidgetRenderer.LayoutMode getLayoutMode();

    @Override
    public void onEnabled(Context context) {
        super.onEnabled(context);
        WidgetRefreshJobService.schedule(context);
    }

    @Override
    public void onDisabled(Context context) {
        super.onDisabled(context);
        if (!hasAnyWidgets(context)) {
            WidgetRefreshJobService.cancel(context);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        WidgetRefreshJobService.schedule(context);
        for (int id : appWidgetIds) {
            updateWidget(context, mgr, id, getLayoutMode());
        }
        Prefs.markRendered(context, Prefs.buildSettingsKey(context), System.currentTimeMillis());
        Prefs.setLastNightMask(context,
                context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager mgr,
                                          int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, mgr, appWidgetId, newOptions);
        updateWidget(context, mgr, appWidgetId, getLayoutMode());
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (Intent.ACTION_CONFIGURATION_CHANGED.equals(action)) {
            // Only redraw if OS Light/Dark mode ACTUALLY changed (ignore rotations, keyboard, font!)
            int nightMask = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            if (nightMask == Prefs.getLastNightMask(context)) {
                return;
            }
            Prefs.setLastNightMask(context, nightMask);
            if (Prefs.getAppearanceMode(context) == Prefs.AppearanceMode.AUTO) {
                refreshAll(context, true);
            }
            return;
        }
        if (ACTION_REFRESH.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)) {
            WidgetRefreshJobService.schedule(context);
            refreshAll(context, true);
            if (ACTION_REFRESH.equals(action)) {
                android.widget.Toast.makeText(context, "Synced", android.widget.Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static boolean hasAnyWidgets(Context context) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        int[] h = mgr.getAppWidgetIds(new ComponentName(context, HorizontalWidgetProvider.class));
        int[] v = mgr.getAppWidgetIds(new ComponentName(context, VerticalWidgetProvider.class));
        return (h != null && h.length > 0) || (v != null && v.length > 0);
    }

    public static void refreshAll(Context context) {
        refreshAll(context, true);
    }

    public static void refreshAll(Context context, boolean force) {
        long now = System.currentTimeMillis();
        String key = Prefs.buildSettingsKey(context);
        if (!force
                && key.equals(Prefs.getLastRenderKey(context))
                && (now - Prefs.getLastRenderMs(context)) < MIN_BACKGROUND_REFRESH_MS) {
            return; // skip redundant background redraw
        }

        AppWidgetManager mgr = AppWidgetManager.getInstance(context);
        boolean renderedAny = false;

        int[] hIds = mgr.getAppWidgetIds(new ComponentName(context, HorizontalWidgetProvider.class));
        if (hIds != null) {
            for (int id : hIds) {
                updateWidget(context, mgr, id, WidgetRenderer.LayoutMode.HORIZONTAL);
                renderedAny = true;
            }
        }
        int[] vIds = mgr.getAppWidgetIds(new ComponentName(context, VerticalWidgetProvider.class));
        if (vIds != null) {
            for (int id : vIds) {
                updateWidget(context, mgr, id, WidgetRenderer.LayoutMode.VERTICAL);
                renderedAny = true;
            }
        }

        if (renderedAny) {
            Prefs.markRendered(context, key, now);
            Prefs.setLastNightMask(context,
                    context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK);
        }
    }

    public static void updateWidget(Context context, AppWidgetManager mgr,
                                    int appWidgetId, WidgetRenderer.LayoutMode mode) {
        DisplayMetrics dm = context.getResources().getDisplayMetrics();
        Bundle opts = mgr.getAppWidgetOptions(appWidgetId);

        float wDp = (mode == WidgetRenderer.LayoutMode.HORIZONTAL) ? 360f : 184f;
        float hDp = (mode == WidgetRenderer.LayoutMode.HORIZONTAL) ? 176f : 352f;
        if (opts != null) {
            int minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0);
            int maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0);
            if (minW > 0) wDp = minW;
            if (maxH > 0) hDp = maxH;
        }

        int targetW = Math.round(wDp * dm.density);
        int targetH = Math.round(hDp * dm.density);
        if (mode == WidgetRenderer.LayoutMode.HORIZONTAL) {
            if (targetW < 900) targetW = 1080;
            if (targetW > 1200) targetW = 1200;
            if (targetH < 440) targetH = Math.round(targetW * 0.48f);
            if (targetH > 620) targetH = 620;
        } else {
            if (targetW < 540) targetW = 640;
            if (targetW > 720) targetW = 720;
            if (targetH < 960) targetH = Math.round(targetW * 1.88f);
            if (targetH > 1320) targetH = 1320;
        }

        long maxPx = 950000L;
        if ((long) targetW * targetH > maxPx) {
            double k = Math.sqrt((double) maxPx / ((double) targetW * targetH));
            targetW = Math.max(480, (int) Math.round(targetW * k));
            targetH = Math.max(360, (int) Math.round(targetH * k));
        }

        AstronomyEngine.CelestialSnapshot snap = AstronomyEngine.compute(
                System.currentTimeMillis(),
                Prefs.getLat(context),
                Prefs.getLon(context),
                Prefs.getTimeZone(context),
                Prefs.getLocationName(context),
                Prefs.isUse24h(context),
                Prefs.isSiderealMode(context)
        );

        boolean isDark = Prefs.resolveIsDark(context);
        Prefs.ThemeStyle style = Prefs.getThemeStyle(context);

        Bitmap bmp = WidgetRenderer.render(context, snap, mode, targetW, targetH, isDark, style);
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_lunar_solar);
        views.setImageViewBitmap(R.id.widget_image, bmp);

        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

        Intent openApp = new Intent(context, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(context, appWidgetId, openApp, flags);
        views.setOnClickPendingIntent(R.id.widget_root, openPi);
        views.setOnClickPendingIntent(R.id.widget_image, openPi);

        Intent refreshIntent = new Intent(context,
                mode == WidgetRenderer.LayoutMode.HORIZONTAL
                        ? HorizontalWidgetProvider.class
                        : VerticalWidgetProvider.class);
        refreshIntent.setAction(ACTION_REFRESH);
        PendingIntent refreshPi = PendingIntent.getBroadcast(
                context, appWidgetId + 10000, refreshIntent, flags);
        views.setOnClickPendingIntent(R.id.widget_refresh_hit, refreshPi);

        mgr.updateAppWidget(appWidgetId, views);
    }
}
