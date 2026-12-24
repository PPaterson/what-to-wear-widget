package app.whattowear;

import android.graphics.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the absolute SVG commands M L H V Q C Z into a Path. */
final class Svg {
    private static final Pattern TOKEN = Pattern.compile("[A-Z]|-?(?:\\d+\\.?\\d*|\\.\\d+)");

    static Path path(String d) {
        Path p = new Path();
        Matcher m = TOKEN.matcher(d);
        char cmd = 'M';
        float[] a = new float[6];
        int n = 0;
        float x = 0, y = 0, sx = 0, sy = 0;
        while (m.find()) {
            String t = m.group();
            char c = t.charAt(0);
            if (c >= 'A' && c <= 'Z') {
                cmd = c;
                n = 0;
                if (cmd == 'Z') { p.close(); x = sx; y = sy; }
                continue;
            }
            a[n++] = Float.parseFloat(t);
            int need = cmd == 'H' || cmd == 'V' ? 1 : cmd == 'Q' ? 4 : cmd == 'C' ? 6 : 2;
            if (n < need) continue;
            n = 0;
            switch (cmd) {
                case 'M': x = sx = a[0]; y = sy = a[1]; p.moveTo(x, y); cmd = 'L'; break;
                case 'L': x = a[0]; y = a[1]; p.lineTo(x, y); break;
                case 'H': x = a[0]; p.lineTo(x, y); break;
                case 'V': y = a[0]; p.lineTo(x, y); break;
                case 'Q': x = a[2]; y = a[3]; p.quadTo(a[0], a[1], x, y); break;
                case 'C': x = a[4]; y = a[5]; p.cubicTo(a[0], a[1], a[2], a[3], x, y); break;
                default: throw new IllegalArgumentException("Path command " + cmd);
            }
        }
        return p;
    }
    private Svg() {}
}
