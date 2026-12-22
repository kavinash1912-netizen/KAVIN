package my.unimap.shuttle;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView dashboard, controller;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private boolean active;
    private final ExecutorService commands = Executors.newSingleThreadExecutor();

    private boolean valid(String ip) {
        return ip.matches("[0-9.]+") && android.util.Patterns.IP_ADDRESS.matcher(ip).matches();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff102f32);
        dashboard = new WebView(this);
        dashboard.getSettings().setJavaScriptEnabled(true);
        dashboard.getSettings().setAllowFileAccessFromFileURLs(false);
        dashboard.getSettings().setAllowUniversalAccessFromFileURLs(false);
        dashboard.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
        });
        dashboard.addJavascriptInterface(new DashboardApi(), "Robot");
        setContentView(dashboard);
        dashboard.loadUrl("file:///android_asset/dashboard.html");
    }

    public class DashboardApi {
        @JavascriptInterface public String savedAddress() {
            return getPreferences(MODE_PRIVATE).getString("robotAddress", "");
        }
        @JavascriptInterface public void saveAddress(String ip) {
            if (valid(ip)) getPreferences(MODE_PRIVATE).edit().putString("robotAddress", ip).apply();
        }
        @JavascriptInterface public void readCount(String ip, int request) {
            if (!valid(ip) || network.isShutdown()) return;
            network.execute(() -> {
                HttpURLConnection conn = null;
                String result = "null";
                try {
                    conn = (HttpURLConnection)new URL("http://" + ip + ":8765/count").openConnection();
                    conn.setConnectTimeout(1800);
                    conn.setReadTimeout(1800);
                    conn.setInstanceFollowRedirects(false);
                    conn.setUseCaches(false);
                    if (conn.getResponseCode() == 200) {
                        try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream(),"UTF-8"))) {
                            char[] buffer = new char[2048];
                            StringBuilder body = new StringBuilder();
                            int length;
                            while ((length=in.read(buffer)) != -1) {
                                if (body.length()+length > 4096) throw new IllegalArgumentException();
                                body.append(buffer,0,length);
                            }
                            JSONObject data = new JSONObject(body.toString());
                            int count = data.getInt("count");
                            if (data.getBoolean("healthy") && count >= 0)
                                result = "[" + count + "," + data.getBoolean("occupied") + "]";
                        }
                    }
                } catch (Exception ignored) {
                    // The dashboard shows unavailable and retries after a failed request.
                } finally { if (conn != null) conn.disconnect(); }
                final String script = "window.onCount(" + request + "," + result + ")";
                runOnUiThread(() -> { if (dashboard != null) dashboard.evaluateJavascript(script,null); });
            });
        }
        @JavascriptInterface public void command(String ip, int id, String action, String direction, int speed, boolean brush) {
            if (!valid(ip) || commands.isShutdown()) return;
            if (!action.matches("manual|state|stop_all") || !direction.matches("stop|forward|reverse|left|right")) return;
            commands.execute(() -> {
                boolean ok = false;
                HttpURLConnection c = null;
                try {
                    c = (HttpURLConnection)new URL("http://" + ip + ":8765/control").openConnection();
                    c.setRequestMethod("POST"); c.setDoOutput(true);
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(500); c.setReadTimeout(500);
                    c.setRequestProperty("Content-Type", "application/json");
                    JSONObject data = new JSONObject();
                    data.put("action",action); data.put("direction",direction);
                    data.put("speed",Math.max(0,Math.min(100,speed))); data.put("brush",brush);
                    try (java.io.OutputStream out = c.getOutputStream()) { out.write(data.toString().getBytes("UTF-8")); }
                    if(c.getResponseCode()==200) {
                        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))) {
                            String line=in.readLine(); if(line!=null && line.length()<4096) ok=new JSONObject(line).optBoolean("ok",false);
                        }
                    }
                } catch(Exception ignored) {} finally { if(c!=null)c.disconnect(); }
                final String script="window.onCommand("+id+","+ok+",'"+action+"')";
                runOnUiThread(() -> { if(dashboard!=null) dashboard.evaluateJavascript(script,null); });
            });
        }
        @JavascriptInterface public void openController(String ip) {
            if (valid(ip)) runOnUiThread(() -> { if (active && controller == null) showController(ip); });
        }
    }
    private void showController(String ip) {
        dashboard.evaluateJavascript("window.suspendDashboard()",null);
        LinearLayout pane = new LinearLayout(this);
        pane.setOrientation(LinearLayout.VERTICAL);
        Button back = new Button(this);
        back.setText("Back to dashboard");
        back.setOnClickListener(v -> onBackPressed());
        pane.addView(back);
        controller = new WebView(this);
        controller.setWebViewClient(new WebViewClient());
        controller.getSettings().setAllowFileAccess(false);
        controller.getSettings().setJavaScriptEnabled(true);
        pane.addView(controller,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(pane);
        controller.loadUrl("http://" + ip + ":8765/drive");
    }
    @Override public void onBackPressed() {
        if (controller == null) { dashboard.evaluateJavascript("window.dashboardBack && window.dashboardBack()", value -> { if (!"true".equals(value)) super.onBackPressed(); }); return; }
        controller.evaluateJavascript("if(typeof stop==='function')stop()",null);
        ((LinearLayout)controller.getParent()).removeView(controller);
        controller.destroy();
        controller=null;
        setContentView(dashboard);
        dashboard.evaluateJavascript("window.resumeDashboard()",null);
    }
    @Override protected void onPause() {
        active=false;
        dashboard.evaluateJavascript("window.suspendDashboard && window.suspendDashboard()",null);
        if(controller != null) controller.evaluateJavascript("if(typeof stop==='function')stop()",null);
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume(); active=true;
        if(controller == null) dashboard.evaluateJavascript("window.resumeDashboard && window.resumeDashboard()",null);
    }
    @Override protected void onDestroy() {
        network.shutdownNow();
        commands.shutdown();
        if(controller != null) controller.destroy();
        dashboard.removeJavascriptInterface("Robot");
        dashboard.destroy(); dashboard=null;
        super.onDestroy();
    }
}
