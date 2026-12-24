package app.whattowear;

/** The forecast of one calendar day, in Celsius. NaN: the source did not say. */
final class Day {
    final String date; // 2026-12-25, in the place's own time zone
    final double max, min, feels, rain, uv;

    Day(String date, double max, double min, double feels, double rain, double uv) {
        this.date = date; this.max = max; this.min = min; this.feels = feels; this.rain = rain; this.uv = uv;
    }
}
