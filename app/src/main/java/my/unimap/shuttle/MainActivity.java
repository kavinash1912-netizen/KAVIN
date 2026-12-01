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
    private Button manualButton, autoButton;
    private boolean automatic;
    private final android.os.Handler timer = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable demoPickup = new Runnable() {
        public void run() {
            if (!automatic) return;
            stored = Math.min(30, stored + 1);
            update();
            if (stored == 30) {
                stop();
                motion.setText("Demo bin full · stopped");
            } else {
                motion.setText("Auto drive · searching for next shuttlecock");
                timer.postDelayed(this, 3000);
            }
        }
    };
    private void startAuto() {
        stop();
        if (stored == 30) { motion.setText("Empty the demo bin to resume"); return; }
        automatic = true;
        autoButton.setEnabled(false);
        motion.setText("Auto drive · simulated collection");
        timer.postDelayed(demoPickup, 3000);
    }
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
        b.setTextSize(15);
        b.setTextColor(android.graphics.Color.WHITE);
        android.graphics.drawable.GradientDrawable face = new android.graphics.drawable.GradientDrawable();
        face.setCornerRadius(dp(14));
        face.setColor(text.equals("Stop") ? 0xff963f35 : green);
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x55ffffff),face,null));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(52), 1);
        params.setMargins(dp(3),dp(3),dp(3),dp(3));
        row.addView(b, params);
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
        automatic = false;
        timer.removeCallbacks(demoPickup);
        if (autoButton != null) autoButton.setEnabled(true);
        held = null;
        if (motion != null) motion.setText("Stopped");
    }

    private void direction(LinearLayout row, String name) {
        Button b = button(row, name);
        b.setOnTouchListener((v,e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    if (held == null) { stop(); held = v; motion.setText("Demo drive · " + name); }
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
        label("Drive mode", 20);
        LinearLayout modes = row();
        manualButton = button(modes, "Manual drive");
        autoButton = button(modes, "Auto drive");
        manualButton.setOnClickListener(v -> stop());
        autoButton.setOnClickListener(v -> startAuto());
        label("Hold a direction for manual control", 15);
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
        LinearLayout live = new LinearLayout(this);
        live.setOrientation(LinearLayout.VERTICAL);
        TextView mode = new TextView(this);
        mode.setPadding(dp(16),dp(8),dp(16),dp(8));
        mode.setText("Manual drive  ·  Auto drive requires robot navigation firmware");
        live.addView(mode);
        live.addView(robot, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(live);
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
        ((android.view.ViewGroup)old.getParent()).removeView(old);
        dashboard();
        old.destroy();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("stored",stored);
        state.putInt("charge",charge);
    }
}
