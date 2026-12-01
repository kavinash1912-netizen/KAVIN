package my.unimap.shuttle;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.*;

public class MainActivity extends Activity {
    private LinearLayout page;
    private TextView battery, capacity, motion;
    private int stored, charge = 78;
    private View held;
    private WebView robot;
    private final int green = Color.rgb(19, 78, 59);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            stored = state.getInt("stored");
            charge = state.getInt("charge", 78);
        }
        dashboard();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private TextView label(String text, int size) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextColor(green);
        view.setTextSize(size);
        view.setPadding(0, dp(6), 0, dp(5));
        page.addView(view);
        return view;
    }

    private Button button(LinearLayout row, String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        row.addView(b, new LinearLayout.LayoutParams(0, dp(58), 1));
        return b;
    }

    private LinearLayout row() {
        LinearLayout row = new LinearLayout(this);
        page.addView(row);
        return row;
    }

    private void update() {
        battery.setText("Battery     " + charge + "%");
        capacity.setText("Shuttlecocks     " + stored + " / 30");
    }

    private void stop() {
        held = null;
        if (motion != null) motion.setText("Stopped");
    }

    private void direction(LinearLayout row, String name) {
        Button b = button(row, name);
        b.setOnTouchListener((v,e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (held == null) { held = v; motion.setText("Demo drive · " + name); }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (held == v) stop();
                    break;
            }
            return true;
        });
    }

    private void dashboard() {
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22), dp(16), dp(22), dp(24));
        page.setBackgroundColor(Color.rgb(242,245,237));
        scroll.addView(page);
        setContentView(scroll);
        label("GROUP 4  /  MSD", 14);
        label("Shuttle Control", 34);
        label("Demo mode · simulated readings", 16);
        battery = label("", 24);
        capacity = label("", 24);
        update();
        label("Manual drive", 20);
        direction(row(), "Forward");
        LinearLayout middle = row();
        direction(middle, "Left");
        button(middle, "Stop").setOnClickListener(v -> stop());
        direction(middle, "Right");
        direction(row(), "Reverse");
        motion = label("Stopped", 17);
        label("Demo controls", 19);
        SeekBar slider = new SeekBar(this);
        slider.setMax(100); slider.setProgress(charge);
        slider.setContentDescription("Demo battery percentage");
        page.addView(slider);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s,int value,boolean user) { charge=value; update(); }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        LinearLayout samples = row();
        button(samples,"Add shuttlecock").setOnClickListener(v -> { stored=Math.min(30,stored+1); update(); });
        button(samples,"Empty bin").setOnClickListener(v -> { stored=0; update(); });
        label("Robot connection", 20);
        EditText ip = new EditText(this);
        ip.setSingleLine();
        ip.setHint("Robot IPv4 address");
        page.addView(ip);
        button(row(),"Open live controller").setOnClickListener(v -> {
            String address=ip.getText().toString().trim();
            if (!android.util.Patterns.IP_ADDRESS.matcher(address).matches() || address.contains(":")) {
                ip.setError("Enter the robot IPv4 address"); return;
            }
            openRobot(address);
        });
    }

    private void openRobot(String address) {
        stop();
        robot = new WebView(this);
        robot.setWebViewClient(new WebViewClient());
        robot.getSettings().setJavaScriptEnabled(true);
        robot.getSettings().setAllowFileAccess(false);
        setContentView(robot);
        robot.loadUrl("http://" + address + ":8765/drive");
    }

    @Override protected void onPause() {
        stop();
        if (robot != null) {
            robot.evaluateJavascript("if(typeof stop==='function')stop()", null);
            robot.onPause();
        }
        super.onPause();
    }
    @Override protected void onResume() { super.onResume(); if(robot != null)robot.onResume(); }
    @Override public void onBackPressed() {
        if (robot == null) { super.onBackPressed(); return; }
        WebView old = robot;
        robot = null;
        dashboard();
        old.destroy();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("stored",stored);
        state.putInt("charge",charge);
    }
}
