package app.whattowear;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

/** Gets the forecast as soon as the phone is online, then draws the widgets again. */
public final class RefreshJob extends JobService {
    private static final int ID = 1;
    private volatile boolean stopped;

    static void run(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        s.schedule(new JobInfo.Builder(ID, new ComponentName(c, RefreshJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setBackoffCriteria(60_000, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
            .build());
    }

    @Override public boolean onStartJob(JobParameters job) {
        new Thread(() -> {
            boolean ok = load(getApplicationContext());
            if (!stopped) jobFinished(job, !ok);
        }).start();
        return true;
    }

    /** Not on the main thread. */
    static boolean load(Context c) {
        Store store = new Store(c);
        int choice = store.choice();
        Place place = store.place();
        Forecast old = store.forecast();
        if (store.following()) {
            Place here = Here.find(c);
            // Unknown: stay with the last place. Within some 10 km it is the same weather
            if (here != null && (!Here.NAME.equals(place.name) || Math.abs(here.lat - place.lat) > 0.1 || Math.abs(here.lon - place.lon) > 0.1)) { place = here; old = null; }
        }
        try {
            store.save(choice, place, Forecast.fetch(place, old), System.currentTimeMillis());
            WearWidget.drawAll(c);
            return true;
        } catch (Exception e) {
            Log.w("WhatToWear", "No forecast", e);
            return false;
        }
    }

    @Override public boolean onStopJob(JobParameters job) { stopped = true; return true; }
}
