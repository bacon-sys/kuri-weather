package tw.bacon.kuriweather;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 畫面本體是 assets/web 裡的網頁，這裡只負責開它，和手機功能接起來。 */
public class MainActivity extends Activity {
    private static final String HOME = "https://kuri.invalid/";
    private static WeakReference<MainActivity> now = new WeakReference<>(null);
    private WebView web;
    private boolean front;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        now = new WeakReference<>(this);
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.sky));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setTextZoom(100);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.addJavascriptInterface(new Bridge(), "KuriNative");
        web.setWebViewClient(new WebViewClient() {
            // 網頁只讀 App 裡面的檔案，不上網
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) { return asset(r.getUrl()); }
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return true; }
            @Override public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) { recreate(); return true; }
        });
        setContentView(web);
        web.loadUrl(HOME + "index.html");
        Events.refresh(this);
        to = getIntent().getStringExtra("to");
    }
    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); to = i.getStringExtra("to"); }

    private String to;
    private void ask(String permission, int code) { if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) answered(code, true); else requestPermissions(new String[] {permission}, code); }
    @Override public void onRequestPermissionsResult(int code, String[] p, int[] r) { super.onRequestPermissionsResult(code, p, r); if (r.length > 0) answered(code, r[0] == PackageManager.PERMISSION_GRANTED); }
    private void answered(int code, boolean ok) {
        if (code == 2) Store.change(this, s -> s.put("rain", ok));
        if (code == 3 && ok) { Store.change(this, s -> s.put("auto", true)); load(false); }
        Events.refresh(this);
        js("window.kuriReload&&kuriReload();window.kuriAnswer&&kuriAnswer('" + new String[] {"", "cal", "rain", "loc", "always"}[code] + "'," + ok + ")");
    }

    private WebResourceResponse asset(Uri u) {
        String p = u.getPath() == null ? "" : u.getPath().substring(1);
        String type = p.endsWith(".html") ? "text/html" : p.endsWith(".css") ? "text/css" : p.endsWith(".js") ? "text/javascript" : "application/octet-stream";
        try { if ("kuri.invalid".equals(u.getHost()) && !p.contains("..")) return new WebResourceResponse(type, "utf-8", getAssets().open("web/" + p)); } catch (IOException ignored) { }
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null, new ByteArrayInputStream(new byte[0]));
    }

    private void js(String code) { runOnUiThread(() -> { if (web != null) web.evaluateJavascript(code, null); }); }
    static void changed() { MainActivity a = now.get(); if (a != null && a.front) a.js("window.kuriReload&&kuriReload()"); }

    @Override protected void onResume() {
        super.onResume(); front = true; web.onResume(); js("window.kuriReload&&kuriReload()"); Events.refresh(this);
        if (Logic.auto(Store.state(this)) || Weather.stale(this, System.currentTimeMillis())) load(false);
    }
    @Override protected void onPause() { front = false; web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if (now.get() == this) now = new WeakReference<>(null); WebView w = web; web = null; w.destroy(); super.onDestroy(); }

    private void load(boolean force) { new Thread(() -> { boolean ok = Weather.fetch(getApplicationContext(), force); js("window.kuriFetched&&kuriFetched(" + ok + ")"); }).start(); }

    /** 網頁那邊叫得到的手機功能。 */
    private final class Bridge {
        @JavascriptInterface public String view() {
            JSONObject v = Store.view(MainActivity.this, System.currentTimeMillis());
            try { v.put("cals", Cal.calendars(MainActivity.this)).put("canNotify", Rain.can(MainActivity.this)).put("locOk", Where.ok(MainActivity.this)).put("always", Where.always(MainActivity.this)); } catch (JSONException ignored) { }
            return v.toString();
        }
        /** 從小工具點進來時，要捲到哪一段；只用一次 */
        @JavascriptInterface public String to() { String t = to; to = null; return t == null ? "" : t; }
        @JavascriptInterface public void askCalendar() { runOnUiThread(() -> ask(Manifest.permission.READ_CALENDAR, 1)); }
        @JavascriptInterface public void names(boolean on) { save("names", on); }
        @JavascriptInterface public void lead(int minutes) { save("lead", minutes); }
        @JavascriptInterface public void rain(boolean on) {
            if (!on) { save("rain", false); return; }
            runOnUiThread(() -> { if (Build.VERSION.SDK_INT >= 33) ask(Manifest.permission.POST_NOTIFICATIONS, 2); else answered(2, Rain.can(MainActivity.this)); });
        }
        @JavascriptInterface public void sample() { Rain.sample(MainActivity.this); }
        @JavascriptInterface public void calendar(String id, boolean on) {
            Store.change(MainActivity.this, s -> {
                JSONArray old = s.optJSONArray("off"), off = new JSONArray();
                for (int i = 0; old != null && i < old.length(); i++) if (!old.optString(i).equals(id)) off.put(old.optString(i));
                if (!on) off.put(id);
                s.put("off", off);
            });
            runOnUiThread(() -> Events.refresh(MainActivity.this));
        }
        @JavascriptInterface public void open(String id, String begin, String end) { try { go(Cal.open(new JSONObject().put("state", "ok").put("id", Long.parseLong(id)).put("begin", Long.parseLong(begin)).put("end", Long.parseLong(end)))); } catch (JSONException | NumberFormatException ignored) { } }
        @JavascriptInterface public void settings() { go(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        private void save(String key, Object value) { Store.change(MainActivity.this, s -> s.put(key, value)); runOnUiThread(() -> Events.refresh(MainActivity.this)); }
        private void go(Intent i) { runOnUiThread(() -> { try { startActivity(i); } catch (ActivityNotFoundException | SecurityException ignored) { } }); }
        @JavascriptInterface public String act(String what) {
            Events.act(MainActivity.this, "head".equals(what) ? Events.HEAD : "belly".equals(what) ? Events.BELLY : "feed".equals(what) ? Events.FEED : Events.HUSH);
            runOnUiThread(() -> Events.refresh(MainActivity.this));
            return view();
        }
        @JavascriptInterface public void place(String p) {
            Store.change(MainActivity.this, s -> s.put("place", p).put("auto", false));
            runOnUiThread(() -> Events.refresh(MainActivity.this));
            load(false);
        }
        /** 自動選地點：先要大概的位置；想在 App 沒打開時也換，再另外要「一律允許」 */
        @JavascriptInterface public void auto() { runOnUiThread(() -> ask(Manifest.permission.ACCESS_COARSE_LOCATION, 3)); }
        @JavascriptInterface public void askAlways() { runOnUiThread(() -> { if (Build.VERSION.SDK_INT >= 29) ask(Manifest.permission.ACCESS_BACKGROUND_LOCATION, 4); }); }
        @JavascriptInterface public void fetch() { load(true); }
        @JavascriptInterface public void web() { runOnUiThread(() -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(Logic.page(Logic.place(Store.state(MainActivity.this)))))); } catch (ActivityNotFoundException ignored) { } }); }
        @JavascriptInterface public boolean pinned() { return Widget.any(MainActivity.this); }
        @JavascriptInterface public boolean pin() { AppWidgetManager m = AppWidgetManager.getInstance(MainActivity.this); return m.isRequestPinAppWidgetSupported() && m.requestPinAppWidget(new ComponentName(MainActivity.this, Widget.class), null, null); }
        @JavascriptInterface public void bars(String top, boolean light) {
            runOnUiThread(() -> {
                try { getWindow().setStatusBarColor(Color.parseColor(top)); } catch (IllegalArgumentException e) { return; }
                getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | (light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0));
            });
        }
    }
}
