package tw.bacon.kuriweather;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONException;
import org.json.JSONObject;

/** 抓天氣：約 30 分鐘一次，有網路才抓；抓不到就留著舊的預報。 */
public class Weather extends JobService {
    private static final Object ONE = new Object();
    static final long FRESH = 30 * Logic.MIN;

    @Override public boolean onStartJob(JobParameters p) {
        new Thread(() -> { boolean ok = fetch(this, false); jobFinished(p, !ok); }).start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }

    static boolean stale(Context c, long now) { return stale(c, now, Logic.place(Store.state(c))); }
    private static boolean stale(Context c, long now, String place) {
        JSONObject w = Store.weather(c);
        return w == null || !place.equals(w.optString("place")) || Math.abs(now - w.optLong("at")) >= FRESH;
    }
    /** 排好定時更新；資料舊了就再排一次馬上抓。 */
    static void plan(Context c, long now) {
        JobScheduler j = c.getSystemService(JobScheduler.class);
        ComponentName n = new ComponentName(c, Weather.class);
        if (j.getPendingJob(1) == null) j.schedule(new JobInfo.Builder(1, n).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(FRESH).setPersisted(true).build());
        if (stale(c, now) && j.getPendingJob(2) == null) j.schedule(new JobInfo.Builder(2, n).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setBackoffCriteria(60000, JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());
    }

    static boolean fetch(Context c, boolean force) {
        synchronized (ONE) {
            String place = Where.place(c);
            if (!force && !stale(c, System.currentTimeMillis(), place)) return true;
            double[] q = Logic.spot(place);
            JSONObject w = null;
            try {
                w = Logic.fromOpenMeteo(get("https://api.open-meteo.com/v1/forecast?latitude=" + q[0] + "&longitude=" + q[1] + "&hourly=temperature_2m,weather_code,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=Asia%2FTaipei&timeformat=unixtime&forecast_days=5")).put("src", "Open-Meteo");
            } catch (IOException | JSONException | RuntimeException e) {
                Log.w("Kuri", "主要來源抓不到", e);
                try { w = Logic.fromMet(get("https://api.met.no/weatherapi/locationforecast/2.0/compact?lat=" + q[0] + "&lon=" + q[1])).put("src", "挪威氣象局"); } catch (IOException | JSONException | RuntimeException f) { Log.w("Kuri", "備用來源也抓不到", f); }
            }
            if (w == null) return false;
            try { w.put("place", place).put("at", System.currentTimeMillis()); } catch (JSONException e) { return false; }
            // 抓到新地方的天氣才換過去；沒網路時就留著原來的，不會變空白
            Store.change(c, s -> { if (Logic.auto(s)) s.put("place", place); });
            Store.weather(c, w);
        }
        new Handler(Looper.getMainLooper()).post(() -> { Events.refresh(c.getApplicationContext()); MainActivity.changed(); });
        return true;
    }

    private static JSONObject get(String url) throws IOException, JSONException {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        h.setConnectTimeout(15000); h.setReadTimeout(20000);
        h.setRequestProperty("User-Agent", "kuri-weather/1 github.com/bacon-sys/kuri-weather");
        try {
            if (h.getResponseCode() != 200) throw new IOException("HTTP " + h.getResponseCode());
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            try (InputStream in = h.getInputStream()) { byte[] b = new byte[16384]; for (int n; (n = in.read(b)) > 0 && o.size() < 4 << 20; ) o.write(b, 0, n); }
            return new JSONObject(o.toString("UTF-8"));
        } finally { h.disconnect(); }
    }
}
