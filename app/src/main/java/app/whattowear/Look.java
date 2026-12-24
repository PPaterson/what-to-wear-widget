package app.whattowear;

/** The words and numbers of one picture. */
final class Look {
    String place = "", top = "–", now = "Now –", low = "Low –", tomorrow = "–", tomorrowWear = "–";
    double warmth = 0.4;
    Outfit outfit = Outfit.none();
    boolean empty = true;

    static Look of(String place, Day today, Day next, double nowC) {
        Look k = new Look();
        k.place = place;
        if (today != null) {
            k.empty = false;
            k.top = deg(today.max);
            k.low = "Low " + deg(today.min) + "°";
            k.now = (Double.isNaN(nowC) ? "Top " + deg(today.max) : "Now " + deg(nowC)) + "°";
            k.warmth = Math.max(0, Math.min(1, (today.max - 8) / 27));
            k.outfit = Outfit.of(today);
        }
        if (next != null) { k.tomorrow = deg(next.max); k.tomorrowWear = Outfit.of(next).wear[0]; }
        return k;
    }
    static String deg(double c) { return Double.isNaN(c) ? "–" : String.valueOf(Math.round(c)).replace('-', '−'); }

    /** For TalkBack: the picture has no text of its own. */
    String spoken() {
        if (empty) return "What to wear. Waiting for the forecast";
        return "Today " + top + " degrees in " + (place.equals(Here.NAME) ? "your location" : place) + ". Wear: " + String.join(", ", outfit.wear) + ". Tomorrow " + tomorrow + " degrees, " + tomorrowWear + ". " + now + ", " + low;
    }
}
