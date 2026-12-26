package tw.bacon.kuriweather;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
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
import org.json.JSONException;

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
        super.onResume(); front = true; web.onResume(); js("window.kuriReload&&kuriReload()");
        if (Weather.stale(this, System.currentTimeMillis())) load(false);
    }
    @Override protected void onPause() { front = false; web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { if (now.get() == this) now = new WeakReference<>(null); WebView w = web; web = null; w.destroy(); super.onDestroy(); }

    private void load(boolean force) { new Thread(() -> { boolean ok = Weather.fetch(getApplicationContext(), force); js("window.kuriFetched&&kuriFetched(" + ok + ")"); }).start(); }

    /** 網頁那邊叫得到的手機功能。 */
    private final class Bridge {
        @JavascriptInterface public String view() { return Store.view(MainActivity.this, System.currentTimeMillis()).toString(); }
        @JavascriptInterface public String act(String what) {
            Events.act(MainActivity.this, "head".equals(what) ? Events.HEAD : "belly".equals(what) ? Events.BELLY : "feed".equals(what) ? Events.FEED : Events.HUSH);
            runOnUiThread(() -> Events.refresh(MainActivity.this));
            return view();
        }
        @JavascriptInterface public void place(String p) {
            Store.change(MainActivity.this, s -> { try { s.put("place", p); } catch (JSONException ignored) { } });
            runOnUiThread(() -> Events.refresh(MainActivity.this));
            load(false);
        }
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
