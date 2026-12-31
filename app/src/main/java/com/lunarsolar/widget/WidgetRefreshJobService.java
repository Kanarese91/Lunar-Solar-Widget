package com.lunarsolar.widget;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.PowerManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Battery-first Doze-aware periodic updater using Android's native JobScheduler.
 *   - Runs every 30 min (10 min flex) as the SINGLE background timer
 *     (widget XML updatePeriodMillis is 0 to prevent duplicate wakeups).
 *   - Skips rendering entirely while the screen is off or Battery Saver is active.
 *   - Runs Canvas rendering off the main thread on a single reusable executor.
 */
public class WidgetRefreshJobService extends JobService {

    private static final int JOB_ID = 42001;
    private static final long INTERVAL_MS = 30L * 60L * 1000L; // 30 min
    private static final long FLEX_MS = 10L * 60L * 1000L;     // 10 min batching flex
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();

    private volatile boolean cancelled = false;

    @Override
    public boolean onStartJob(final JobParameters params) {
        cancelled = false;
        final Context appCtx = getApplicationContext();

        if (!BaseWidgetProvider.hasAnyWidgets(appCtx)) {
            cancel(appCtx);
            return false;
        }

        // Skip background work completely when screen is off or Battery Saver is enabled
        PowerManager pm = (PowerManager) appCtx.getSystemService(Context.POWER_SERVICE);
        if (pm != null && (!pm.isInteractive() || pm.isPowerSaveMode())) {
            return false;
        }

        WORKER.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!cancelled) {
                        BaseWidgetProvider.refreshAll(appCtx, false);
                    }
                } finally {
                    jobFinished(params, false);
                }
            }
        });
        return true; // work running asynchronously
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        cancelled = true;
        return false; // wait for next scheduled window rather than spinning retries
    }

    public static void schedule(Context context) {
        JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js == null) return;
        for (JobInfo info : js.getAllPendingJobs()) {
            if (info.getId() == JOB_ID
                    && info.getIntervalMillis() == INTERVAL_MS
                    && info.isRequireBatteryNotLow()) {
                return; // already scheduled with correct battery-friendly constraints
            }
        }
        ComponentName cn = new ComponentName(context, WidgetRefreshJobService.class);
        JobInfo job = new JobInfo.Builder(JOB_ID, cn)
                .setPeriodic(INTERVAL_MS, FLEX_MS)
                .setRequiresBatteryNotLow(true)
                .setPersisted(true)
                .build();
        js.schedule(job);
    }

    public static void cancel(Context context) {
        JobScheduler js = (JobScheduler) context.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        if (js != null) {
            js.cancel(JOB_ID);
        }
    }
}
