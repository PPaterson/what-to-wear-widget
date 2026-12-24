package app.whattowear;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.SizeF;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The home screen widget. The phone calls onUpdate about every 30 minutes. */
public final class WearWidget extends AppWidgetProvider {
    private static final String NEW_DAY = "app.whattowear.NEW_DAY";

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) draw(c, m, id);
        atMidnight(c);
        RefreshJob.run(c);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle options) { draw(c, m, id); }

    @Override public void onReceive(Context c, Intent i) {
        boolean landed = Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction()); // often the first sign of a trip
        if (NEW_DAY.equals(i.getAction()) || landed) {
            if (AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, WearWidget.class)).length == 0) return;
            drawAll(c);
            atMidnight(c);
            RefreshJob.run(c);
        } else super.onReceive(c, i);
    }

    @Override public void onDisabled(Context c) { c.getSystemService(AlarmManager.class).cancel(newDay(c)); }

    private static PendingIntent newDay(Context c) {
        return PendingIntent.getBroadcast(c, 0, new Intent(c, WearWidget.class).setAction(NEW_DAY), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    /** Moves tomorrow into today's place soon after midnight there. */
    private static void atMidnight(Context c) {
        ZoneId zone = ZoneId.of(new Store(c).place().zone);
        long next = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() + 5000;
        c.getSystemService(AlarmManager.class).set(AlarmManager.RTC, next, newDay(c));
    }

    static void drawAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, WearWidget.class))) draw(c, m, id);
    }

    private static void draw(Context c, AppWidgetManager m, int id) {
        Bundle o = m.getAppWidgetOptions(id);
        Look look = new Store(c).look(System.currentTimeMillis());
        List<SizeF> sizes = sizes(o);
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        // All pictures of a widget may take 1.5 screens of memory. Stay under 1
        float area = 0;
        for (SizeF s : sizes) area += s.getWidth() * s.getHeight();
        float scale = (float) Math.min(dm.density, Math.sqrt(0.9 * dm.widthPixels * dm.heightPixels / area));
        if (Build.VERSION.SDK_INT >= 31) {
            Map<SizeF, RemoteViews> all = new HashMap<>();
            for (SizeF s : sizes) all.put(s, views(c, look, s, scale));
            m.updateAppWidget(id, new RemoteViews(all));
        } else m.updateAppWidget(id, views(c, look, sizes.get(0), scale));
    }

    @SuppressWarnings("deprecation")
    private static List<SizeF> sizes(Bundle o) {
        List<SizeF> all = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= 31) {
            ArrayList<SizeF> given = o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES);
            if (given != null) for (SizeF s : given) if (s.getWidth() > 0 && s.getHeight() > 0 && !all.contains(s) && all.size() < 4) all.add(s);
        }
        if (all.isEmpty()) { // upright: the least width goes with the most height
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            all.add(new SizeF(w > 0 ? w : 340, h > 0 ? h : 180));
        }
        return all;
    }

    private static RemoteViews views(Context c, Look look, SizeF s, float scale) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setImageViewBitmap(R.id.art, Art.draw(look, s.getWidth(), s.getHeight(), scale, corner(c)));
        v.setContentDescription(R.id.art, look.spoken());
        v.setOnClickPendingIntent(R.id.root, PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return v;
    }

    static float corner(Context c) {
        if (Build.VERSION.SDK_INT < 31) return 20;
        return c.getResources().getDimension(android.R.dimen.system_app_widget_background_radius) / c.getResources().getDisplayMetrics().density;
    }
}
