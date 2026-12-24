package il.shomer.app;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public class MainActivity extends Activity {
    private WebView web;
    private volatile boolean front, drawn;
    private android.widget.TextView plain; private android.widget.Button plainAsk;
    private final android.os.Handler h = new android.os.Handler();
    private boolean dark() { return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES; }
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        boolean d = dark();
        getWindow().setStatusBarColor(d ? 0xFF1B2A41 : 0xFFD3E3FD);
        getWindow().setNavigationBarColor(d ? 0xFF111418 : 0xFF202124);
        if (getIntent().getBooleanExtra("plain", false)) { plain(); return; }
        try { web = new WebView(this); } catch (RuntimeException e) { web = null; plain(); return; }
        web.setBackgroundColor(d ? 0xFF111418 : 0xFFF8FAFD);
        if (!d) web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setTextZoom(100);
        web.addJavascriptInterface(new Bridge(), "App");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        h.postDelayed(new Runnable() { public void run() { if (!drawn) plain(); } }, 8000);
    }
    /** If the phone's web component is broken, the normal screen stays empty. Asking to unlock must still be possible. */
    private void plain() {
        int d = Math.round(24 * getResources().getDisplayMetrics().density);
        boolean k = dark();
        android.widget.LinearLayout l = new android.widget.LinearLayout(this);
        l.setOrientation(android.widget.LinearLayout.VERTICAL); l.setGravity(android.view.Gravity.CENTER); l.setPadding(d, d, d, d); l.setBackgroundColor(k ? 0xFF111418 : 0xFFF8FAFD);
        plain = new android.widget.TextView(this); plain.setTextSize(22); plain.setGravity(android.view.Gravity.CENTER); plain.setTextColor(k ? 0xFFE6E8EB : 0xFF0B3D91); plain.setPadding(0, 0, 0, d);
        plainAsk = new android.widget.Button(this); plainAsk.setTextSize(20); plainAsk.setTextColor(0xFFFFFFFF); plainAsk.setPadding(d, d / 2, d, d / 2);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setColor(0xFF1A73E8); g.setCornerRadius(d * 2); plainAsk.setBackground(g);
        plainAsk.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
            if (Store.lock(MainActivity.this, 0).mode == Lock.LOCKED) { Store.lock(MainActivity.this, Store.ASK); tellService(); }
            else open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
        } });
        l.addView(plain); l.addView(plainAsk); setContentView(l);
        h.post(new Runnable() { public void run() {
            if (isFinishing()) return;
            Lock s = Store.lock(MainActivity.this, front ? Store.SEE : 0);
            long m = (s.left + 59999) / 60000;
            plain.setText(s.mode == Lock.LOCKED ? "השומר נעול" : s.mode == Lock.WAITING ? "ביקשת פתיחה. נשארו " + m / 60 + " שעות ו-" + m % 60 + " דקות" : "השומר לא נעול. אפשר לכבות או להסיר אותו.");
            plainAsk.setText(s.mode == Lock.LOCKED ? "בקשת פתיחה" : "כיבוי או הסרה");
            plainAsk.setVisibility(s.mode == Lock.WAITING ? View.GONE : View.VISIBLE);
            h.postDelayed(this, 1000);
        } });
    }
    private void tellService() { GuardService g = GuardService.live; if (g != null) g.relock(); }
    @Override protected void onResume() { super.onResume(); front = true; }
    @Override protected void onPause() { super.onPause(); front = false; if (web != null) web.evaluateJavascript("window.closeTest&&closeTest()", null); Store.testOpen = false; }
    @Override public void onBackPressed() {
        if (Store.testOpen && web != null) web.evaluateJavascript("closeTest()", null); else super.onBackPressed();
    }
    @Override protected void onDestroy() { h.removeCallbacksAndMessages(null); if (web != null) web.destroy(); super.onDestroy(); }

    private void open(final Intent i) {
        runOnUiThread(new Runnable() { public void run() { try { startActivity(i); } catch (RuntimeException e) { startActivity(new Intent(Settings.ACTION_SETTINGS)); } } });
    }
    final class Bridge {
        @JavascriptInterface public String state() {
            drawn = true;
            JSONObject o = new JSONObject();
            try {
                Context c = MainActivity.this;
                long left = Store.diagUntil - SystemClock.elapsedRealtime();
                JSONArray a = new JSONArray(), near = new JSONArray(), scr = new JSONArray();
                synchronized (Store.diag) { for (String s : Store.screens) scr.put(s); for (String s : Store.diag) { a.put(s); if (Labels.related(s)) near.put(s); } }
                Lock l = Store.lock(c, front ? Store.SEE : 0);
                o.put("sdk", android.os.Build.VERSION.SDK_INT).put("screens", scr).put("shot", Store.shot).put("why", Store.why).put("looks", Store.looks).put("sealed", Store.sealed).put("sealedB", Store.sealedBrowser).put("near", near).put("saw", Store.sawClaude).put("nodes", Store.nodes).put("win", Store.windows);
                o.put("lock", l.mode).put("full", l.full).put("passed", l.passed).put("wait", (l.left + 999) / 1000);
                o.put("on", Store.serviceOn).put("today", Store.today(c)).put("total", Store.total(c)).put("last", Store.last(c))
                 .put("dark", dark()).put("covered", Store.testCovered).put("left", Math.max(0, left / 1000)).put("diag", a);
            } catch (JSONException ignored) {}
            return o.toString();
        }
        @JavascriptInterface public void lock() { Store.lock(MainActivity.this, Store.LOCK); tell(); }
        @JavascriptInterface public void ask() { Store.lock(MainActivity.this, Store.ASK); tell(); }
        private void tell() { tellService(); }
        @JavascriptInterface public void access() { open(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        @JavascriptInterface public void info() { open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        @JavascriptInterface public void test(boolean on) { Store.testCovered = false; Store.testOpen = on; GuardService g = GuardService.live; if (on && g != null) g.look(); }
        @JavascriptInterface public void diag() {
            synchronized (Store.diag) { Store.diag.clear(); Store.screens.clear(); }
            Store.looks = Store.sealed = Store.sealedBrowser = 0;
            Store.diagUntil = SystemClock.elapsedRealtime() + 300000;
            Intent i = getPackageManager().getLaunchIntentForPackage("com.anthropic.claude");
            if (i != null) open(i);
        }
        @JavascriptInterface public void copy(final String t) {
            runOnUiThread(new Runnable() { public void run() {
                ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("shomer", t));
            } });
        }
    }
}
