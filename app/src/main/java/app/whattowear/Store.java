package app.whattowear;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.LocalDate;
import java.time.ZoneId;
import org.json.JSONException;

/** What the phone keeps: the place and its last forecast. Nothing leaves the phone but the place's rounded position. */
final class Store {
    private static final long FRESH = 2 * 3600_000L;
    private final SharedPreferences p;

    Store(Context c) { p = c.getSharedPreferences("wear", Context.MODE_PRIVATE); }

    Place place() {
        if (!p.contains("name")) return Place.DEFAULT;
        return new Place(p.getString("name", ""), p.getString("region", ""), Double.parseDouble(p.getString("lat", "0")), Double.parseDouble(p.getString("lon", "0")), following() ? ZoneId.systemDefault().getId() : p.getString("zone", "Australia/Sydney"));
    }
    /** The place is wherever the phone is. */
    boolean following() { return p.getBoolean("follow", false); }
    void follow() { p.edit().putBoolean("follow", true).putInt("choice", choice() + 1).apply(); }
    /** Goes up each time that the person chooses, so that a forecast that comes late cannot undo a choice. */
    int choice() { return p.getInt("choice", 0); }
    boolean chosen() { return following() || choice() > 0; }

    void setPlace(Place n) {
        p.edit().putString("name", n.name).putString("region", n.region).putString("lat", "" + n.lat).putString("lon", "" + n.lon).putString("zone", n.zone)
            .putBoolean("follow", false).putInt("choice", choice() + 1).remove("forecast").remove("at").apply();
    }

    Forecast forecast() {
        try {
            String s = p.getString("forecast", null);
            return s == null ? null : Forecast.load(s);
        } catch (JSONException e) { return null; }
    }

    /** Saves a forecast with its place, unless the person has chosen anew since. */
    boolean save(int choice, Place of, Forecast f, long now) {
        if (choice != choice()) return false;
        try {
            p.edit().putString("name", of.name).putString("region", of.region).putString("lat", "" + of.lat).putString("lon", "" + of.lon).putString("zone", of.zone)
                .putString("forecast", f.save()).putLong("at", now).apply();
            return true;
        } catch (JSONException e) { return false; }
    }

    Look look(long now) {
        Place at = place();
        Forecast f = forecast();
        LocalDate today = java.time.Instant.ofEpochMilli(now).atZone(ZoneId.of(at.zone)).toLocalDate();
        boolean fresh = now - p.getLong("at", 0) < FRESH;
        return Look.of(at.name, f == null ? null : f.on(today), f == null ? null : f.on(today.plusDays(1)), f != null && fresh ? f.nowC : Double.NaN);
    }
}
