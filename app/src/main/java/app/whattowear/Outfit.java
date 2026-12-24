package app.whattowear;

/** What to wear, by how warm the day feels, the chance of rain (%) and the UV index. Change the words and limits here. */
final class Outfit {
    final String[] wear;  // main thing, shoes, extra
    final String[] signs; // the drawing of each
    final String brief;   // one line for the small sizes

    private Outfit(String[] wear, String[] signs, String brief) { this.wear = wear; this.signs = signs; this.brief = brief; }

    static Outfit none() { return new Outfit(new String[]{"–", "–", "–"}, new String[]{"dress", "sandals", "sun"}, "–"); }

    static Outfit of(Day d) {
        double f = Double.isNaN(d.feels) ? d.max : d.feels;
        boolean wet = d.rain >= 50; // false for NaN
        String main, sign, inRain;
        if (f >= 27) { main = "Summer dress"; sign = "dress"; inRain = "Dress, umbrella"; }
        else if (f >= 21) { main = "T-shirt, jeans"; sign = "tee"; inRain = "Tee, umbrella"; }
        else if (f >= 16) { main = "Light knit"; sign = "knit"; inRain = "Knit, umbrella"; }
        else { main = "Warm coat"; sign = "coat"; inRain = "Coat, umbrella"; }

        String shoes = f >= 27 && !wet ? "Sandals" : f >= 16 ? "Sneakers" : "Boots";
        String extra, extraSign;
        if (wet) { extra = "Umbrella"; extraSign = "umbrella"; }
        else if (f < 14) { extra = "Scarf"; extraSign = "scarf"; }
        else if (d.uv >= 3) { extra = "Sunscreen"; extraSign = "sun"; }
        else { extra = "Light jacket"; extraSign = "coat"; }
        return new Outfit(new String[]{main, shoes, extra}, new String[]{sign, shoes.toLowerCase(java.util.Locale.ROOT), extraSign}, wet ? inRain : main);
    }
}
