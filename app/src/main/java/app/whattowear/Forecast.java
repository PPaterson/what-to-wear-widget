package app.whattowear;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** A few days of weather for one place, and the two sources that it comes from. */
final class Forecast {
    static final String AGENT = "WhatToWearWidget/1.0 github.com/PPaterson/what-to-wear-widget";

    final List<Day> days;
    final double nowC;

    Forecast(List<Day> days, double nowC) { this.days = days; this.nowC = nowC; }

    Day on(LocalDate date) {
        for (Day d : days) if (d.date.equals(date.toString())) return d;
        return null;
    }

    /** Open-Meteo first. If that fails, MET Norway. old: the last forecast, or null. */
    static Forecast fetch(Place p, Forecast old) throws IOException, JSONException {
        String at = String.format(Locale.ROOT, "%.2f", p.lat), on = String.format(Locale.ROOT, "%.2f", p.lon);
        try {
            return openMeteo(get("https://api.open-meteo.com/v1/forecast?latitude=" + at + "&longitude=" + on
                + "&current=temperature_2m&daily=temperature_2m_max,temperature_2m_min,apparent_temperature_max,precipitation_probability_max,uv_index_max"
                + "&forecast_days=5&timezone=" + URLEncoder.encode(p.zone, "UTF-8")));
        } catch (IOException | JSONException first) {
            return metNorway(get("https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=" + at + "&lon=" + on), ZoneId.of(p.zone), Instant.now(), old);
        }
    }

    static Forecast openMeteo(String json) throws JSONException {
        JSONObject all = new JSONObject(json), y = all.getJSONObject("daily");
        JSONArray date = y.getJSONArray("time"), max = y.getJSONArray("temperature_2m_max"), min = y.getJSONArray("temperature_2m_min");
        List<Day> days = new ArrayList<>();
        for (int i = 0; i < date.length(); i++) {
            if (max.isNull(i) || min.isNull(i)) continue;
            days.add(new Day(date.getString(i), max.getDouble(i), min.getDouble(i), at(y, "apparent_temperature_max", i), at(y, "precipitation_probability_max", i), at(y, "uv_index_max", i)));
        }
        if (days.isEmpty()) throw new JSONException("no days");
        JSONObject now = all.optJSONObject("current");
        return new Forecast(days, now == null ? Double.NaN : now.optDouble("temperature_2m", Double.NaN));
    }

    private static double at(JSONObject o, String key, int i) {
        JSONArray a = o.optJSONArray(key);
        return a == null ? Double.NaN : a.optDouble(i, Double.NaN);
    }

    /** This source has hours from now on, so today keeps what an earlier forecast saw of it. */
    static Forecast metNorway(String json, ZoneId zone, Instant now, Forecast old) throws JSONException {
        JSONArray hours = new JSONObject(json).getJSONObject("properties").getJSONArray("timeseries");
        TreeMap<String, double[]> by = new TreeMap<>(); // max, min, mm
        double nowC = Double.NaN;
        for (int i = 0; i < hours.length(); i++) {
            JSONObject h = hours.getJSONObject(i), data = h.getJSONObject("data");
            double t = data.getJSONObject("instant").getJSONObject("details").getDouble("air_temperature");
            if (i == 0) nowC = t;
            JSONObject next = data.optJSONObject("next_1_hours");
            if (next == null) next = data.optJSONObject("next_6_hours");
            JSONObject details = next == null ? null : next.optJSONObject("details");
            double mm = details == null ? 0 : details.optDouble("precipitation_amount", 0);
            String day = Instant.parse(h.getString("time")).atZone(zone).toLocalDate().toString();
            double[] d = by.get(day);
            if (d == null) by.put(day, new double[]{t, t, mm});
            else { d[0] = Math.max(d[0], t); d[1] = Math.min(d[1], t); d[2] += mm; }
        }
        if (by.isEmpty()) throw new JSONException("no hours");
        LocalDate today = now.atZone(zone).toLocalDate();
        Day before = old == null ? null : old.on(today);
        double[] first = by.get(today.toString());
        if (before != null && first != null) { first[0] = Math.max(first[0], before.max); first[1] = Math.min(first[1], before.min); }
        List<Day> days = new ArrayList<>();
        by.forEach((day, d) -> { if (days.size() < 5) days.add(new Day(day, d[0], d[1], Double.NaN, d[2] >= 2 ? 80 : 0, d[0] >= 18 ? 5 : 1)); });
        return new Forecast(days, nowC);
    }

    // ---- places

    /** Up to 8 places by this name. Australia is asked on its own first: a suburb there can be missing from the world's list. */
    static List<Place> search(String name) throws IOException, JSONException {
        String url = "https://geocoding-api.open-meteo.com/v1/search?count=20&language=en&format=json&name=" + URLEncoder.encode(name.trim(), "UTF-8");
        String home = get(url + "&countryCode=AU"), world = "{}";
        try { world = get(url); } catch (IOException e) { /* home will do */ }
        return places(home, world);
    }

    static List<Place> places(String home, String world) throws JSONException {
        List<Place> all = new ArrayList<>();
        add(all, home, true, 6);
        add(all, world, false, 8);
        return all;
    }

    private static void add(List<Place> all, String json, boolean au, int most) throws JSONException {
        JSONArray found = new JSONObject(json).optJSONArray("results");
        for (int i = 0; found != null && i < found.length() && all.size() < most; i++) {
            JSONObject o = found.getJSONObject(i);
            // PPL: a town or a suburb, not a park or an airport
            if (o.optString("timezone").isEmpty() || !o.optString("feature_code", "PPL").startsWith("PPL") || au != "AU".equals(o.optString("country_code"))) continue;
            String area = o.optString("admin2"), state = o.optString("admin1"), country = o.optString("country");
            List<String> region = new ArrayList<>();
            for (String part : au ? new String[]{area, state} : new String[]{state, country}) if (!part.isEmpty() && !region.contains(part)) region.add(part);
            all.add(new Place(o.getString("name"), String.join(", ", region), o.getDouble("latitude"), o.getDouble("longitude"), o.getString("timezone")));
        }
    }

    // ---- saved form

    String save() throws JSONException {
        JSONArray a = new JSONArray();
        for (Day d : days) {
            JSONObject o = new JSONObject().put("date", d.date);
            put(o, "max", d.max); put(o, "min", d.min); put(o, "feels", d.feels); put(o, "rain", d.rain); put(o, "uv", d.uv);
            a.put(o);
        }
        JSONObject all = new JSONObject().put("days", a);
        put(all, "now", nowC);
        return all.toString();
    }
    private static void put(JSONObject o, String key, double v) throws JSONException { if (!Double.isNaN(v)) o.put(key, v); }

    static Forecast load(String saved) throws JSONException {
        JSONObject all = new JSONObject(saved);
        JSONArray a = all.getJSONArray("days");
        List<Day> days = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            days.add(new Day(o.getString("date"), o.optDouble("max"), o.optDouble("min"), o.optDouble("feels"), o.optDouble("rain"), o.optDouble("uv")));
        }
        return new Forecast(days, all.optDouble("now"));
    }

    private static String get(String url) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(15000);
        h.setRequestProperty("User-Agent", AGENT);
        try {
            int code = h.getResponseCode();
            if (code != 200 && code != 203) throw new IOException("HTTP " + code);
            try (InputStream in = h.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] part = new byte[8192];
                for (int n; (n = in.read(part)) > 0; ) {
                    out.write(part, 0, n);
                    if (out.size() > 2_000_000) throw new IOException("too large");
                }
                return out.toString("UTF-8");
            }
        } finally { h.disconnect(); }
    }
}
