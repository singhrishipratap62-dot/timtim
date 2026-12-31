package app.glow.pretend;

import android.app.Activity;
import android.app.PictureInPictureParams;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.glow.test.R;

/**
 * A stand-in for a short-video app, laid out like the real ones: a feed that fills the space above a tab bar.
 * In Java because the test APK's own process has no Kotlin library.
 * Modes: pip (a small floating video), feed, shelf (a row of short videos), waiting (the feed is ready, off screen), renamed (the app changed its ids).
 */
public class PretendVideos extends Activity {
    private String mode;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        String m = getIntent().getStringExtra("mode");
        show(m == null ? "home" : m);
    }

    @Override protected void onPostResume() {
        super.onPostResume();
        if (!mode.equals("pip") || isInPictureInPictureMode()) return;
        getWindow().getDecorView().post(new Runnable() {
            @Override public void run() { enterPictureInPictureMode(new PictureInPictureParams.Builder().build()); }
        });
    }

    private void show(String m) {
        mode = m;
        int h = getResources().getDisplayMetrics().heightPixels, w = getResources().getDisplayMetrics().widthPixels;
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Color.WHITE);
        page.setFitsSystemWindows(true);

        FrameLayout top = new FrameLayout(this);
        TextView home = text("Pretend home page", Color.BLACK);
        top.addView(home, new FrameLayout.LayoutParams(-1, -1));
        if (!m.equals("home") && !m.equals("pip")) {
            TextView feed = text("Pretend short video", Color.WHITE);
            feed.setBackgroundColor(Color.rgb(150, 30, 60));
            if (!m.equals("renamed")) feed.setId(R.id.reel_recycler);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(-1, m.equals("shelf") ? h / 4 : -1);
            if (m.equals("shelf")) p.gravity = Gravity.CENTER_VERTICAL;
            top.addView(feed, p);
            if (m.equals("waiting")) feed.setTranslationX(w);
        }
        page.addView(top, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout tabs = new LinearLayout(this);
        boolean onFeed = m.equals("feed") || m.equals("renamed");
        tabs.addView(tab("Home", !onFeed, "home"), new LinearLayout.LayoutParams(0, h / 13, 1f));
        tabs.addView(tab("Shorts", onFeed, "feed"), new LinearLayout.LayoutParams(0, h / 13, 1f));
        tabs.addView(tab("Messages", false, "home"), new LinearLayout.LayoutParams(0, h / 13, 1f));
        page.addView(tabs, new LinearLayout.LayoutParams(-1, -2));
        setContentView(page);
    }

    private TextView text(String s, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextColor(color);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private View tab(String name, boolean selected, final String opens) {
        TextView t = text(name, selected ? Color.BLACK : Color.GRAY);
        t.setTextSize(14);
        t.setContentDescription(name);
        t.setSelected(selected);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { show(opens); }
        });
        return t;
    }

    @Override public void onBackPressed() {
        if (mode.equals("home")) super.onBackPressed(); else show("home");
    }
}
