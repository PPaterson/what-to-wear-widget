package app.whattowear;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import java.io.File;
import java.io.FileOutputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class WearTest {
    private static final double NO = Double.NaN;
    private static Day day(double max, double feels, double rain, double uv) { return new Day("2026-12-25", max, max - 8, feels, rain, uv); }

    @Test public void outfits() {
        assertEquals("[Summer dress, Sandals, Sunscreen]", java.util.Arrays.toString(Outfit.of(day(30, 31, 5, 11)).wear));
        assertEquals("[Summer dress, Sneakers, Umbrella]", java.util.Arrays.toString(Outfit.of(day(28, 29, 90, 6)).wear));
        assertEquals("[T-shirt, jeans, Sneakers, Sunscreen]", java.util.Arrays.toString(Outfit.of(day(23, 23, 10, 7)).wear));
        assertEquals("[Light knit, Sneakers, Umbrella]", java.util.Arrays.toString(Outfit.of(day(19, 17.2, 96, 3)).wear));
        assertEquals("[Warm coat, Boots, Scarf]", java.util.Arrays.toString(Outfit.of(day(12, 9, 10, 4)).wear));
        assertEquals("[Warm coat, Boots, Sunscreen]", java.util.Arrays.toString(Outfit.of(day(17, 15, 0, 3)).wear));
        assertEquals("Knit, umbrella", Outfit.of(day(18, NO, 80, NO)).brief);
    }

    private static final String OPEN_METEO = "{\"current\":{\"temperature_2m\":14.7},\"daily\":{\"time\":[\"2026-12-24\",\"2026-12-25\",\"2026-12-26\"],\"temperature_2m_max\":[19.6,18.8,null],\"temperature_2m_min\":[14.5,14.4,null],\"apparent_temperature_max\":[18.1,17.2,null],\"precipitation_probability_max\":[85,96,null],\"uv_index_max\":[4.2,null,null]}}";

    @Test public void readsOpenMeteoAndSaves() throws Exception {
        Forecast f = Forecast.load(Forecast.openMeteo(OPEN_METEO).save());
        assertEquals(2, f.days.size());
        assertEquals(14.7, f.nowC, 0.001);
        assertTrue(Double.isNaN(f.days.get(1).uv));
        Look k = Look.of("Sydney", f.on(LocalDate.of(2026, 12, 24)), f.on(LocalDate.of(2026, 12, 25)), f.nowC);
        assertEquals("20", k.top);
        assertEquals("19", k.tomorrow);
        assertEquals("Now 15°", k.now);
    }

    @Test public void readsMetNorwayInLocalDays() throws Exception {
        String h = "{\"time\":\"%s\",\"data\":{\"instant\":{\"details\":{\"air_temperature\":%s}},\"next_1_hours\":{\"details\":{\"precipitation_amount\":%s}}}}";
        String json = "{\"properties\":{\"timeseries\":[" + String.format(h, "2026-12-24T12:00:00Z", "15.0", "0.2") + "," + String.format(h, "2026-12-24T13:00:00Z", "15.3", "0.5")
            + "," + String.format(h, "2026-12-25T03:00:00Z", "18.8", "1.7") + "]}}";
        Forecast old = Forecast.openMeteo(OPEN_METEO);
        Forecast f = Forecast.metNorway(json, ZoneId.of("Australia/Sydney"), Instant.parse("2026-12-24T12:10:00Z"), old);
        assertEquals(19.6, f.on(LocalDate.of(2026, 12, 24)).max, 0.001); // kept from before
        assertEquals(18.8, f.on(LocalDate.of(2026, 12, 25)).max, 0.001); // 13:00Z is midnight in Sydney
        assertEquals(15.3, f.on(LocalDate.of(2026, 12, 25)).min, 0.001);
        assertEquals("Umbrella", Outfit.of(f.on(LocalDate.of(2026, 12, 25))).wear[2]);
    }

    @Test public void putsAustraliaFirst() throws Exception {
        String one = "{\"name\":\"Victoria\",\"latitude\":%s,\"longitude\":%s,\"country_code\":\"%s\",\"country\":\"%s\",\"admin1\":\"%s\",\"admin2\":\"%s\",\"feature_code\":\"%s\",\"timezone\":\"%s\"}";
        String canada = String.format(one, "48.4", "-123.3", "CA", "Canada", "British Columbia", "Capital", "PPLA", "America/Vancouver");
        String suburb = String.format(one, "-31.0", "151.0", "AU", "Australia", "New South Wales", "Some Shire", "PPLX", "Australia/Sydney");
        String airport = String.format(one, "-30.0", "150.0", "AU", "Australia", "New South Wales", "Some Shire", "AIRP", "Australia/Sydney");
        List<Place> p = Forecast.places("{\"results\":[" + airport + "," + suburb + "]}", "{\"results\":[" + canada + "," + suburb + "]}");
        assertEquals(2, p.size());
        assertEquals("Some Shire, New South Wales", p.get(0).region);
        assertEquals("British Columbia, Canada", p.get(1).region);
        assertEquals(0, Forecast.places("{\"generationtime_ms\":1}", "{}").size());
    }

    @Test public void followsUntilAPlaceIsPicked() throws Exception {
        Store s = new Store(org.robolectric.RuntimeEnvironment.getApplication());
        Forecast f = Forecast.openMeteo(OPEN_METEO);
        s.follow();
        int choice = s.choice();
        assertTrue(s.save(choice, new Place(Here.NAME, "", 51.51, -0.13, "Europe/London"), f, 1));
        assertEquals(51.51, s.place().lat, 0.001);
        assertEquals(ZoneId.systemDefault().getId(), s.place().zone);
        s.setPlace(new Place("Hobart", "Tasmania", -42.88, 147.33, "Australia/Hobart"));
        assertTrue(!s.following());
        assertTrue(!s.save(choice, new Place(Here.NAME, "", 1.29, 103.85, "Asia/Singapore"), f, 2)); // came too late
        assertEquals("Hobart", s.place().name);
        assertEquals("Australia/Hobart", s.place().zone);
    }

    @Test public void screenOpens() { assertNotNull(Robolectric.buildActivity(MainActivity.class).setup().get()); }

    /** Draws each size to build/pictures, to look at. */
    @Test public void pictures() throws Exception {
        Look mild = Look.of("Sydney", new Day("a", 27, 18, 28, 5, 9), new Day("b", 24, 16, 23, 5, 8), 22), wet = Look.of("Sydney", new Day("a", 19.6, 14.5, 18, 85, 4), new Day("b", 18.8, 14.4, 17, 96, 3), 15),
            hot = Look.of("Mount Druitt", new Day("a", 42, 27, 44, 0, 12), new Day("b", 38, 24, 40, 0, 12), 41), cold = Look.of("Thredbo Village", new Day("a", -3, -11, -9, 0, 2), new Day("b", -2, -10, -8, 80, 2), -9), none = new Look();
        Object[][] all = {{"mild", mild}, {"wet", wet}, {"hot", hot}, {"cold", cold}, {"none", none}};
        float[][] sizes = {{358, 183}, {170, 183}, {358, 382}, {170, 382}, {358, 90}, {130, 150}, {264, 183}, {500, 200}};
        File dir = new File("build/pictures");
        dir.mkdirs();
        for (Object[] one : all) for (float[] s : sizes) {
            Bitmap b = Art.draw((Look) one[1], s[0], s[1], 2, 24);
            try (FileOutputStream out = new FileOutputStream(new File(dir, one[0] + "-" + (int) s[0] + "x" + (int) s[1] + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
        }
    }
}
