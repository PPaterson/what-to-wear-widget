package app.whattowear;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Looper;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** The phone's rough position. Never asks for the exact one. */
final class Here {
    static final String NAME = "Your location";
    private static final long OLD = 24 * 3600_000L;

    static boolean allowed(Context c) { return has(c, Manifest.permission.ACCESS_COARSE_LOCATION); }

    /** Also while the app is closed, which the widget needs. */
    static boolean allowedAlways(Context c) {
        return allowed(c) && (Build.VERSION.SDK_INT < 29 || has(c, Manifest.permission.ACCESS_BACKGROUND_LOCATION));
    }
    private static boolean has(Context c, String what) { return c.checkSelfPermission(what) == PackageManager.PERMISSION_GRANTED; }

    /** Not on the main thread: waits up to 20 s. Null if the phone does not know, or may not say. */
    @SuppressLint("MissingPermission")
    static Place find(Context c) {
        if (!allowed(c)) return null;
        LocationManager m = c.getSystemService(LocationManager.class);
        Location at = null;
        try { at = fresh(m); } catch (SecurityException | IllegalArgumentException e) { /* the last known one, then */ }
        if (at == null) {
            for (String p : m.getProviders(true)) {
                try {
                    Location last = m.getLastKnownLocation(p);
                    if (last != null && System.currentTimeMillis() - last.getTime() < OLD && (at == null || last.getTime() > at.getTime())) at = last;
                } catch (SecurityException e) { /* this one wants the exact position */ }
            }
        }
        // 2 decimals: about 1 km
        return at == null ? null : new Place(NAME, "", Math.round(at.getLatitude() * 100) / 100.0, Math.round(at.getLongitude() * 100) / 100.0, java.time.ZoneId.systemDefault().getId());
    }

    @SuppressLint("MissingPermission")
    @SuppressWarnings("deprecation")
    private static Location fresh(LocationManager m) {
        String provider = Build.VERSION.SDK_INT >= 31 && m.getProviders(true).contains(LocationManager.FUSED_PROVIDER) ? LocationManager.FUSED_PROVIDER : LocationManager.NETWORK_PROVIDER;
        if (!m.getProviders(true).contains(provider)) return null;
        AtomicReference<Location> got = new AtomicReference<>();
        CountDownLatch wait = new CountDownLatch(1);
        CancellationSignal stop = new CancellationSignal();
        LocationListener once = new LocationListener() {
            @Override public void onLocationChanged(Location l) { got.set(l); wait.countDown(); }
            @Override public void onStatusChanged(String p, int s, Bundle b) {}
            @Override public void onProviderEnabled(String p) {}
            @Override public void onProviderDisabled(String p) { wait.countDown(); }
        };
        if (Build.VERSION.SDK_INT >= 30) m.getCurrentLocation(provider, stop, Runnable::run, l -> { got.set(l); wait.countDown(); });
        else m.requestSingleUpdate(provider, once, Looper.getMainLooper());
        try { wait.await(20, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        stop.cancel();
        if (Build.VERSION.SDK_INT < 30) m.removeUpdates(once);
        return got.get();
    }
    private Here() {}
}
