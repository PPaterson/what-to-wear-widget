package app.whattowear;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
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
    private LinearLayout found;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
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

        TextView label = text("SUBURB OR CITY", 13, 700, Art.INK);
        label.setLetterSpacing(0.05f);
        page.addView(label, below(20));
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
        where.setText("Weather for " + store.place().name);
        note.setText(look.empty ? "Getting the forecast." : store.chosen() ? store.place().region : "Not where you are? Type your suburb below.");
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
