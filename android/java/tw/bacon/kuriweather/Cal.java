package tw.bacon.kuriweather;

import android.Manifest;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Instances;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 讀手機日曆（Google 日曆會同步到這裡）。只讀不寫；日曆一改，手機會叫醒這裡重畫小工具。 */
public class Cal extends JobService {
    @Override public boolean onStartJob(JobParameters p) {
        Events.refresh(this);
        MainActivity.changed();
        jobFinished(p, false);
        // 這種工作叫一次就沒了，結束後再排下一次
        Context c = getApplicationContext();
        new Handler(Looper.getMainLooper()).postDelayed(() -> plan(c), 500);
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return false; }

    static boolean ok(Context c) { return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED; }

    static void plan(Context c) {
        JobScheduler j = c.getSystemService(JobScheduler.class);
        if (!ok(c) || j.getPendingJob(3) != null) return;
        j.schedule(new JobInfo.Builder(3, new ComponentName(c, Cal.class)).addTriggerContentUri(new JobInfo.TriggerContentUri(CalendarContract.CONTENT_URI, JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS)).setTriggerContentUpdateDelay(1500).setTriggerContentMaxDelay(20000).build());
    }

    /** 接下來 7 天的行程；null 表示還沒允許。拒絕掉的、取消的、在日曆裡關掉的都不算。 */
    static JSONArray list(Context c, JSONObject s, long now) {
        if (!ok(c)) return null;
        JSONArray a = new JSONArray(), off = s.optJSONArray("off");
        String skip = off == null ? "" : off.toString();
        Uri.Builder u = Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(u, now - Logic.AFTER); ContentUris.appendId(u, now + 7 * 24 * Logic.HOUR);
        try (Cursor q = c.getContentResolver().query(u.build(), new String[] {Instances.EVENT_ID, Instances.BEGIN, Instances.END, Instances.TITLE, Instances.ALL_DAY, Instances.CALENDAR_ID, Instances.STATUS, Instances.SELF_ATTENDEE_STATUS}, Instances.VISIBLE + "=1", null, Instances.BEGIN + " ASC, " + Instances.END + " ASC")) {
            while (q != null && q.moveToNext() && a.length() < 60) {
                if (q.getInt(6) == Instances.STATUS_CANCELED || q.getInt(7) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED || skip.contains("\"" + q.getLong(5) + "\"")) continue;
                a.put(new JSONObject().put("id", q.getLong(0)).put("begin", q.getLong(1)).put("end", q.getLong(2)).put("title", q.getString(3) == null ? "" : q.getString(3)).put("allday", q.getInt(4) == 1));
            }
        } catch (JSONException | RuntimeException e) { Log.w("Kuri", "讀不到日曆", e); }
        return a;
    }

    /** 手機裡有哪些日曆，給 App 勾選 */
    static JSONArray calendars(Context c) {
        JSONArray a = new JSONArray(), off = Store.state(c).optJSONArray("off");
        if (!ok(c)) return a;
        String skip = off == null ? "" : off.toString();
        try (Cursor q = c.getContentResolver().query(Calendars.CONTENT_URI, new String[] {Calendars._ID, Calendars.CALENDAR_DISPLAY_NAME, Calendars.ACCOUNT_NAME}, Calendars.VISIBLE + "=1", null, Calendars.IS_PRIMARY + " DESC, " + Calendars.CALENDAR_DISPLAY_NAME)) {
            while (q != null && q.moveToNext()) { String id = "" + q.getLong(0), n = q.getString(1), m = q.getString(2); a.put(new JSONObject().put("id", id).put("name", n == null ? "日曆" : n).put("from", m == null || m.equals(n) ? "" : m).put("on", !skip.contains("\"" + id + "\""))); }
        } catch (JSONException | RuntimeException e) { Log.w("Kuri", "讀不到日曆清單", e); }
        return a;
    }

    /** 打開手機日曆：有行程就開那一筆，沒有就開今天 */
    static Intent open(JSONObject e) {
        if (!e.optString("state").equals("ok")) return new Intent(Intent.ACTION_VIEW, Uri.parse("content://com.android.calendar/time/" + System.currentTimeMillis()));
        return new Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, e.optLong("id"))).putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.optLong("begin")).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, e.optLong("end"));
    }
}
