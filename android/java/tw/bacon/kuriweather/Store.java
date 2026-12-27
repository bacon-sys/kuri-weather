package tw.bacon.kuriweather;

import android.content.Context;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 設定和天氣都存在手機裡：state.json 是栗子和設定，weather.json 是最近一次的天氣。 */
final class Store {
    private static final Object LOCK = new Object();
    interface Change { void on(JSONObject s) throws JSONException; }

    private static JSONObject read(Context c, String name) {
        try { return new JSONObject(new String(new AtomicFile(new File(c.getFilesDir(), name)).readFully(), StandardCharsets.UTF_8)); } catch (IOException | JSONException e) { return null; }
    }
    private static void write(Context c, String name, JSONObject o) {
        AtomicFile f = new AtomicFile(new File(c.getFilesDir(), name));
        FileOutputStream out = null;
        try { out = f.startWrite(); out.write(o.toString().getBytes(StandardCharsets.UTF_8)); f.finishWrite(out); } catch (IOException e) { if (out != null) f.failWrite(out); }
    }
    static JSONObject state(Context c) { synchronized (LOCK) { JSONObject s = read(c, "state.json"); return s == null ? new JSONObject() : s; } }
    static void change(Context c, Change how) {
        synchronized (LOCK) {
            JSONObject s = read(c, "state.json");
            if (s == null) s = new JSONObject();
            try { how.on(s); } catch (JSONException e) { return; }
            write(c, "state.json", s);
        }
    }
    static JSONObject weather(Context c) { synchronized (LOCK) { return read(c, "weather.json"); } }
    static void weather(Context c, JSONObject w) { synchronized (LOCK) { write(c, "weather.json", w); } }

    static JSONObject view(Context c, long now) {
        JSONObject s = state(c);
        JSONArray ev = Cal.list(c, s, now);
        try { return Logic.view(s, weather(c), ev, now, ZoneId.systemDefault()); }
        catch (JSONException | RuntimeException e) {
            try { return Logic.view(s, null, ev, now, ZoneId.systemDefault()); } catch (JSONException f) { throw new IllegalStateException(f); }
        }
    }
}
