package app.whattowear;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** One screen: the picture, the suburb, and a button that puts the widget on the home screen. */
public final class MainActivity extends Activity {
    private final ExecutorService work = Executors.newSingleThreadExecutor();
    private ImageView art;
    private TextView where, note;
    private EditText box;
    private LinearLayout found, follow;
    private long asked;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFocusableInTouchMode(true); // takes the focus, so that the keyboard stays away until the box is tapped
        page.setPadding(dp(20), dp(24), dp(20), dp(32));

        TextView title = text("What to wear", 40, 700, Art.INK);
        title.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        title.setLetterSpacing(-0.02f);
        page.addView(title);

        art = new ImageView(this);
        art.setAdjustViewBounds(true);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
        page.addView(art, below(16));

        if (AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported()) {
            Button add = button("Add to home screen", Art.RED, Color.WHITE);
            add.setOnClickListener(v -> AppWidgetManager.getInstance(this).requestPinAppWidget(new ComponentName(this, WearWidget.class), null, null));
            page.addView(add, below(20));
        }

        where = text("", 20, 700, Art.INK);
        page.addView(where, below(32));
        note = text("", 15, 400, Art.SOFT);
        page.addView(note, below(4));

        follow = new LinearLayout(this);
        follow.setOrientation(LinearLayout.VERTICAL);
        page.addView(follow, below(20));

        TextView label = text("OR PICK A SUBURB OR CITY", 13, 700, Art.INK);
        label.setLetterSpacing(0.05f);
        page.addView(label, below(28));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        box = new EditText(this);
        box.setId(View.generateViewId());
        box.setSingleLine(true);
        box.setTextSize(18);
        box.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        box.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        box.setOnEditorActionListener((v, a, e) -> { find(); return true; });
        label.setLabelFor(box.getId());
        row.addView(box, new LinearLayout.LayoutParams(0, dp(56), 1));
        Button go = button("Find", Art.INK, Color.WHITE);
        go.setOnClickListener(v -> find());
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(52));
        at.setMarginStart(dp(12));
        row.addView(go, at);
        page.addView(row, below(0));

        found = new LinearLayout(this);
        found.setOrientation(LinearLayout.VERTICAL);
        page.addView(found, below(8));

        page.addView(text("Weather: Open-Meteo.com (CC BY 4.0) and MET Norway. Checked about every 30 minutes.", 13, 400, Art.SOFT), below(32));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.WHITE);
        scroll.addView(page);
        setContentView(scroll);
    }

    @Override protected void onResume() { super.onResume(); show(); load(); }
    @Override protected void onDestroy() { work.shutdownNow(); super.onDestroy(); }

    private void show() {
        Store store = new Store(this);
        Look look = store.look(System.currentTimeMillis());
        float w = Math.min(getResources().getConfiguration().screenWidthDp - 40, 420);
        art.setImageBitmap(Art.draw(look, w, w * 0.52f, getResources().getDisplayMetrics().density, 0));
        art.setContentDescription(look.spoken());
        boolean here = store.following();
        where.setText("Weather for " + (store.place().name.equals(Here.NAME) ? "your location" : store.place().name));
        note.setText(look.empty ? "Getting the forecast." : here ? "Uses your rough area, not your exact spot." : store.chosen() ? store.place().region : "Not where you are? Change it here.");
        if (box.getText().length() == 0) ((View) follow.getParent()).requestFocus();
        follow.removeAllViews();
        if (!here) {
            follow.addView(action("Use my location", Art.INK, Color.WHITE, () -> { if (Here.allowed(this)) startFollowing(); else ask(Manifest.permission.ACCESS_COARSE_LOCATION); }), below(0));
            follow.addView(text("The widget then changes by itself when you travel.", 15, 400, Art.SOFT), below(8));
        } else if (!Here.allowed(this)) {
            follow.addView(text("Location isn't allowed, so the place stays as it is.", 15, 400, Art.INK));
            follow.addView(action("Allow location", Art.LIME, Art.INK, () -> ask(Manifest.permission.ACCESS_COARSE_LOCATION)), below(8));
        } else if (!Here.allowedAlways(this)) {
            follow.addView(text("One more step. The widget updates while this app is closed, so it needs location all the time. On the next screen, choose \"Allow all the time\".", 15, 400, Art.INK));
            follow.addView(action("Continue", Art.LIME, Art.INK, () -> ask(Manifest.permission.ACCESS_BACKGROUND_LOCATION)), below(8));
        } else follow.addView(text("The widget changes by itself when you travel.", 15, 700, Art.INK));
    }

    private void startFollowing() {
        new Store(this).follow();
        show();
        load();
    }

    private void ask(String permission) {
        asked = SystemClock.elapsedRealtime();
        requestPermissions(new String[]{permission}, 1);
    }

    @Override public void onRequestPermissionsResult(int code, String[] what, int[] answer) {
        if (answer.length == 0) return;
        boolean yes = answer[0] == android.content.pm.PackageManager.PERMISSION_GRANTED;
        if (yes && Manifest.permission.ACCESS_COARSE_LOCATION.equals(what[0])) startFollowing();
        // Android answers no at once, with nothing shown, after 2 refusals. Then only its settings can change it
        else if (!yes && SystemClock.elapsedRealtime() - asked < 400) startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
        else show();
    }

    private void load() {
        Context app = getApplicationContext();
        work.execute(() -> {
            boolean ok = RefreshJob.load(app);
            runOnUiThread(() -> {
                if (isDestroyed()) return;
                show();
                if (!ok) note.setText("No forecast right now. Check the internet connection, then open this again.");
            });
        });
    }

    private void find() {
        String name = box.getText().toString().trim();
        if (name.length() < 2) return;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(box.getWindowToken(), 0);
        found.removeAllViews();
        found.addView(text("Looking for " + name, 15, 400, Art.SOFT));
        work.execute(() -> {
            List<Place> all = null;
            try { all = Forecast.search(name); } catch (Exception e) { /* all stays null */ }
            List<Place> got = all;
            runOnUiThread(() -> { if (!isDestroyed()) list(name, got); });
        });
    }

    private void list(String name, List<Place> all) {
        found.removeAllViews();
        if (all == null) { found.addView(text("Can't search right now. Check the internet connection and try again.", 15, 400, Art.SOFT)); return; }
        if (all.isEmpty()) { found.addView(text("No place called " + name + ". Try a bigger suburb nearby.", 15, 400, Art.SOFT)); return; }
        for (Place p : all) {
            Button b = button(p.region.isEmpty() ? p.name : p.name + ", " + p.region, Art.LIME, Art.INK);
            b.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            b.setOnClickListener(v -> {
                new Store(this).setPlace(p);
                found.removeAllViews();
                box.setText("");
                show();
                WearWidget.drawAll(this);
                load();
            });
            found.addView(b, below(8));
        }
    }

    // ---- small helpers

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout.LayoutParams below(int gap) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(gap);
        return p;
    }

    private TextView text(String s, float size, int weight, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(Typeface.SANS_SERIF, weight, false));
        return t;
    }

    private Button action(String s, int ground, int ink, Runnable what) {
        Button b = button(s, ground, ink);
        b.setOnClickListener(v -> what.run());
        return b;
    }

    private Button button(String s, int ground, int ink) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(ink);
        b.setTypeface(Typeface.create(Typeface.SANS_SERIF, 700, false));
        b.setBackgroundColor(ground);
        b.setStateListAnimator(null);
        b.setMinHeight(dp(52));
        b.setPadding(dp(16), dp(8), dp(16), dp(8));
        return b;
    }
}
