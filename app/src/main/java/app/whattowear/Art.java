package app.whattowear;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** The widget's picture: a woven size label set as a poster, with the day's top where the size goes. Sizes are in dp of the frame. */
final class Art {
    static final int INK = 0xFF131418, SOFT = 0xFF555662, GREY = 0xFFBEBFC5, RED = 0xFFD11F2A, YELLOW = 0xFFFFD60A, LIME = 0xFFB9E61C, WHITE = 0xFFFFFFFF, THREAD = 0xFF5C7A00;
    private static final int RIB_W = 0x0B131418, RIB_R = 0x2B5A0008, RIB_Y = 0x26965F00, RIB_L = 0x29325500;
    private static final float GAP = 34;

    private static final Map<String, String> SIGNS = new HashMap<>();
    static {
        SIGNS.put("dress", "M8 2V6L9 11L4 22H20L15 11L16 6V2M8 6Q12 9 16 6M9 11H15");
        SIGNS.put("tee", "M8 3L2 7L5 12L7 11V21H17V11L19 12L22 7L16 3Q12 8 8 3Z");
        SIGNS.put("knit", "M8 3L4 5L1 19H5L7 11V21H17V11L19 19H23L20 5L16 3Q12 7 8 3ZM7 17.5H17");
        SIGNS.put("coat", "M8 2L4 4L2 17H6V22H18V17H22L20 4L16 2L12 9ZM12 9V22M6 17V9M18 17V9");
        SIGNS.put("sandals", "M2 18H22V21H2ZM5 18Q6 9 13 9Q17 12 19 18M9 18L13 9");
        SIGNS.put("sneakers", "M2 7V20H22V16L14 13L10 7L7 9ZM2 16.5H22M11 13L13 11.5");
        SIGNS.put("boots", "M6 2V21H21V16L14 13V2ZM6 6H14M6 18H21");
        SIGNS.put("sun", "M12 7C9.24 7 7 9.24 7 12C7 14.76 9.24 17 12 17C14.76 17 17 14.76 17 12C17 9.24 14.76 7 12 7ZM12 1V4M12 20V23M1 12H4M20 12H23M4.2 4.2L6.3 6.3M17.7 17.7L19.8 19.8M4.2 19.8L6.3 17.7M17.7 6.3L19.8 4.2");
        SIGNS.put("umbrella", "M2 12C2 7.03 6.48 3 12 3C17.52 3 22 7.03 22 12ZM12 1V3M12 12V20Q12 22.5 9.5 22.5Q7 22.5 7 20");
        SIGNS.put("scarf", "M4 3H20V8H4ZM8 8V22H14V8M10 19V22M12 19V22");
    }

    private final Canvas c;
    private final Look d;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), type = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);

    private Art(Canvas c, Look d) {
        this.c = c; this.d = d;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeJoin(Paint.Join.MITER);
        line.setStrokeCap(Paint.Cap.BUTT);
    }

    /** W and H: the widget in dp. scale: pixels for 1 dp. radius: its corner in dp. */
    static Bitmap draw(Look d, float W, float H, float scale, float radius) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, Math.round(W * scale)), Math.max(1, Math.round(H * scale)), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.scale(scale, scale);
        Path edge = new Path();
        edge.addRoundRect(new RectF(0, 0, W, H), radius, radius, Path.Direction.CW);
        // The ground is an antialiased shape, the art is drawn in it
        int layer = c.saveLayer(null, null);
        boolean low = H < 135, broad = W >= (W > 1.6f * H ? 250 : 285);
        String frame = low ? "flat" : broad ? (H > 0.72f * W ? "large" : "wide") : (H > 1.5f * W ? "tall" : "small");
        float base = low ? 260 : broad ? 340 : 170, least = low ? 88 : frame.equals("large") || frame.equals("tall") ? 280 : broad ? 172 : 155;
        float k = Math.min(W / base, H / least), w = W / k, h = H / k;
        c.scale(k, k);
        Art a = new Art(c, d);
        switch (frame) {
            case "flat": a.flat(w, h); break;
            case "wide": a.wide(w, h); break;
            case "large": a.large(w, h); break;
            case "tall": a.tall(w, h); break;
            default: a.small(w, h);
        }
        c.scale(1 / k, 1 / k);
        Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        cut.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.DST_IN));
        int mask = c.saveLayer(null, cut);
        Paint solid = new Paint(Paint.ANTI_ALIAS_FLAG);
        solid.setColor(INK);
        c.drawPath(edge, solid);
        c.restoreToCount(mask);
        c.restoreToCount(layer);
        return b;
    }

    // ---- parts

    private void sign(String kind, float x, float y, float s, int color) {
        c.save();
        c.translate(x, y);
        c.scale(s / 24, s / 24);
        line.setColor(color); line.setStrokeWidth(2);
        c.drawPath(Svg.path(SIGNS.get(kind)), line);
        c.restore();
    }

    private void cloth(float x, float y, float x2, float y2, int color, int rib) {
        fill.setColor(color);
        c.drawRect(x, y, x2, y2, fill);
        line.setColor(rib); line.setStrokeWidth(0.6f);
        for (float i = y + 1.5f; i < y2; i += 3) c.drawLine(x, i, x2, i, line);
    }

    private void stitch(float x1, float y1, float x2, float y2, int color) {
        line.setColor(color); line.setStrokeWidth(1.6f);
        line.setPathEffect(new DashPathEffect(new float[]{6, 4}, 0));
        Path p = new Path();
        p.moveTo(x1, y1); p.lineTo(x2, y2);
        c.drawPath(p, line);
        line.setPathEffect(null);
    }

    private static float glyph(char ch) { return ch >= '0' && ch <= '9' ? Digits.WIDTH[ch - '0'] : 300; }
    private static float units(String s) {
        float n = -GAP;
        for (char ch : s.toCharArray()) n += glyph(ch) + GAP;
        return n;
    }

    /** Gives {right edge, top edge}. */
    private float[] numeral(String s, float x, float base, float high, float maxW, int color) {
        float k = Math.min(high / 700, maxW / units(s));
        c.save();
        c.translate(x, base);
        c.scale(k, k);
        fill.setColor(color);
        for (char ch : s.toCharArray()) {
            if (ch >= '0' && ch <= '9') c.drawPath(Svg.path(Digits.PATH[ch - '0']), fill);
            else c.drawRect(0, -330, 300, -220, fill);
            c.translate(glyph(ch) + GAP, 0);
        }
        c.restore();
        return new float[]{x + units(s) * k, base - 700 * k};
    }

    private void word(String s, float x, float y, float size, int weight, int color, float maxW, float min, float spacing, boolean right) {
        type.setTypeface(Typeface.create(Typeface.SANS_SERIF, weight, false));
        type.setColor(color);
        type.setTextScaleX(1);
        float z = size, wide;
        for (;;) {
            type.setTextSize(z);
            type.setLetterSpacing(spacing / z);
            wide = type.measureText(s);
            if (wide <= maxW || z <= min) break;
            z -= 0.5f;
        }
        if (wide > maxW) { type.setTextScaleX(maxW / wide); wide = type.measureText(s); }
        c.drawText(s, right ? x - wide : x, y, type);
    }
    private void word(String s, float x, float y, float size, int weight, int color, float maxW) { word(s, x, y, size, weight, color, maxW, Math.min(size, 13), 0, false); }
    private void caps(String s, float x, float y, float maxW, float size) { word(s.toUpperCase(Locale.ENGLISH), x, y, size, 700, INK, maxW, 12, 0.8f, false); }

    /** The degree is the day's sun: full and big when hot, a small red ring when cold. */
    private void degree(float x, float top, float size) {
        float r = size * (0.24f + 0.2f * (float) d.warmth), m = size * 0.44f;
        boolean warm = d.warmth > 0.25;
        if (warm) { fill.setColor(YELLOW); c.drawCircle(x + m, top + m, r, fill); }
        line.setColor(warm ? INK : RED); line.setStrokeWidth(Math.max(1.6f, size * 0.07f));
        c.drawCircle(x + m, top + m, r, line);
        word("C", x + m * 2 + size * 0.12f, top + size * 0.86f, size * 1.12f, 700, INK, 60);
    }

    private void figure(String s, float x, float base, float high, float maxW) {
        float z = high * 0.5f, r = z * 0.2f;
        float[] n = numeral(s, x, base, high, maxW - z * 0.6f, INK);
        line.setColor(INK); line.setStrokeWidth(Math.max(1.5f, z * 0.11f));
        c.drawCircle(n[0] + r + 4, n[1] + r + 1, r, line);
    }

    // ---- frames

    private void large(float w, float h) {
        float red = Math.round(h * 0.58f), bar = Math.round(h * 0.18f), yel = red + bar, tab = w - 122, tabTop = red + Math.round(bar * 0.5f);
        cloth(0, 0, w, red, WHITE, RIB_W);
        stitch(0, 9, w, 9, GREY);
        cloth(0, red, w, yel, RED, RIB_R);
        cloth(0, yel, w, h, YELLOW, RIB_Y);
        caps("Today", 20, 34, 120, 13);
        word(d.place, w - 20, 34, 13, 600, SOFT, w - 130, 12, 0, true);
        float[] n = numeral(d.top, 18, red + 12, red - 34, w - 128, INK);
        float rx = Math.max(n[0] + 14, 214);
        degree(rx, n[1] + 6, 30);
        word(d.now, rx, red - 34, 15, 700, INK, w - rx - 16);
        word(d.low, rx, red - 14, 15, 500, SOFT, w - rx - 16);
        sign(d.outfit.signs[0], 20, red + bar / 2 - 9, 30, WHITE);
        word(d.outfit.wear[0], 62, red + bar / 2 + 15, 27, 800, WHITE, tab - 72, 17, 0, false);
        float step = (h - yel - 12) / 2;
        for (int i = 1; i < 3; i++) {
            float y = yel + 2 + step * (i - 0.5f);
            sign(d.outfit.signs[i], 24, y - 11, 22, INK);
            word(d.outfit.wear[i], 62, y + 5.5f, 16, 600, INK, tab - 72);
        }
        cloth(tab, tabTop, w, h, LIME, RIB_L);
        stitch(tab + 5, tabTop + 5, w, tabTop + 5, THREAD);
        caps("Tomorrow", tab + 14, tabTop + 25, 90, 12.5f);
        float th = Math.min(44, h - tabTop - 76);
        figure(d.tomorrow, tab + 13, tabTop + 33 + th, th, 96);
        word(d.tomorrowWear, tab + 14, h - 20, 13, 600, INK, 88, 12, 0, false);
    }

    private void wide(float w, float h) {
        float red = Math.round(h * 0.64f), tab = w - 122;
        cloth(0, 0, tab, red, WHITE, RIB_W);
        stitch(0, 8, tab, 8, GREY);
        cloth(0, red, tab, h, RED, RIB_R);
        cloth(tab, 0, w, red - 10, LIME, RIB_L);
        cloth(tab, red - 10, w, h, YELLOW, RIB_Y);
        stitch(tab + 5, 0, tab + 5, red - 10, THREAD);
        caps("Today", 18, 29, 100, 13);
        float[] n = numeral(d.top, 16, red + 7, red - 29, tab - 94, INK);
        float rx = Math.max(n[0] + 10, 138);
        degree(rx, Math.min(n[1] + 2, 38), 23);
        word(d.now, rx, red - 27, 14, 700, INK, tab - rx - 8);
        word(d.low, rx, red - 10, 14, 500, SOFT, tab - rx - 8);
        float mid = red + (h - red) / 2;
        sign(d.outfit.signs[0], 18, mid - 10, 26, WHITE);
        word(d.outfit.wear[0], 54, mid + 10, 22, 800, WHITE, tab - 64, 15, 0, false);
        caps("Tomorrow", tab + 16, 29, 94, 13);
        float th = Math.min(44, red - 72);
        figure(d.tomorrow, tab + 15, 38 + th, th, 94);
        word(d.tomorrowWear, tab + 16, red - 17, 13, 600, INK, 94);
        float g = (h - red) / 2;
        for (int i = 1; i < 3; i++) {
            float y = red - 10 + g * (i - 0.5f) + (i == 1 ? 3 : -2);
            sign(d.outfit.signs[i], tab + 14, y - 8, 16, INK);
            word(d.outfit.wear[i], tab + 37, y + 5, 13, 600, INK, 73);
        }
    }

    /** The bands of the narrow frames. yel: 0 for none. */
    private void bands(float w, float h, float red, float yel, float lime) {
        cloth(0, 0, w, red, WHITE, RIB_W);
        stitch(0, 7, w, 7, GREY);
        cloth(0, red, w, yel > 0 ? yel : lime, RED, RIB_R);
        if (yel > 0) cloth(0, yel, w, lime, YELLOW, RIB_Y);
        cloth(0, lime, w, h, LIME, RIB_L);
        float mid = (lime + h) / 2 - 5, ratio = units(d.tomorrow) / 700 + 0.4f, high = Math.min(Math.min(26, h - lime - 20), (w - 129) / ratio), u = high * ratio;
        word("Tomorrow", 22, mid + 4, 14, 700, INK, 72);
        figure(d.tomorrow, w - 29 - u, mid + high / 2, high, 90);
    }

    private void small(float w, float h) {
        float lime = h - Math.round(h * 0.24f), red = lime - Math.round(h * 0.225f);
        bands(w, h, red, 0, lime);
        float[] n = numeral(d.top, 14, red + 5, red - 12, w - 82, INK);
        caps("Today", w - 64, 30, 46, 13);
        degree(Math.max(n[0] + 8, w - 64), 40, 21);
        float m = (red + lime) / 2 + 2;
        sign(d.outfit.signs[0], 16, m - 9, 20, WHITE);
        word(d.outfit.brief, 42, m + 6, 17, 800, WHITE, w - 66);
    }

    private void tall(float w, float h) {
        float lime = h - Math.round(h * 0.15f), yel = lime - Math.round(h * 0.19f), red = yel - Math.round(h * 0.155f);
        bands(w, h, red, yel, lime);
        caps("Today", 16, 32, 80, 13);
        numeral(d.top, 14, red - 32, red - 78, w - 34, INK);
        degree(w - 62, 17, 21);
        word(d.now, 16, red - 11, 13, 700, INK, 66);
        word(d.low, w - 16, red - 11, 13, 600, SOFT, 62, 12, 0, true);
        float m = (red + yel) / 2, g = (lime - yel) / 2;
        sign(d.outfit.signs[0], 16, m - 11, 21, WHITE);
        word(d.outfit.wear[0], 45, m + 6, 17, 800, WHITE, w - 62);
        for (int i = 1; i < 3; i++) {
            float y = yel + g * (i - 0.5f) + (i == 1 ? 3 : -3);
            sign(d.outfit.signs[i], 17, y - 9, 18, INK);
            word(d.outfit.wear[i], 45, y + 5, 14, 600, INK, w - 60);
        }
    }

    private void flat(float w, float h) {
        float x = 122, m = Math.round(h * 0.52f);
        cloth(0, 0, x, h, WHITE, RIB_W);
        cloth(x, 0, w, m, RED, RIB_R);
        cloth(x, m, w, h, LIME, RIB_L);
        caps("Today", 16, 27, 80, 13);
        float[] n = numeral(d.top, 15, h - 14, h - 50, 62, INK);
        degree(n[0] + 5, n[1], 17);
        word(d.outfit.brief, x + 12, m / 2 + 8, 17, 800, WHITE, w - x - 28);
        float y = (m + h) / 2, u = units(d.tomorrow) * 20 / 700 + 8;
        word("Tomorrow", x + 12, y + 3, 13, 700, INK, 66);
        figure(d.tomorrow, w - 20 - u, y + 8, 20, 80);
    }
}
