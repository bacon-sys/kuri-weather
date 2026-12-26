package tw.bacon.kuriweather;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.ZoneId;

/** 小工具上的點選、換樣子的時間、開機，全部進到這裡。 */
public class Events extends BroadcastReceiver {
    static final String P = "tw.bacon.kuriweather.", HEAD = P + "HEAD", BELLY = P + "BELLY", FEED = P + "FEED", HUSH = P + "HUSH", LOOK = P + "LOOK";

    @Override public void onReceive(Context c, Intent i) {
        String a = i.getAction() == null ? "" : i.getAction();
        act(c, a);
        refresh(c);
        MainActivity.changed();
    }

    static void act(Context c, String a) {
        long now = System.currentTimeMillis();
        ZoneId z = ZoneId.systemDefault();
        if (a.equals(HEAD) || a.equals(BELLY)) Store.change(c, s -> Logic.touch(s, a.equals(BELLY) ? "belly" : "head", now, z));
        else if (a.equals(FEED)) Store.change(c, s -> Logic.feed(s, now, z));
        else if (a.equals(HUSH)) Store.change(c, Logic::hush);
    }

    /** 重畫小工具，排好下一次換樣子的時間，天氣舊了就去抓。 */
    static void refresh(Context c) {
        if (!Widget.any(c)) return;
        long now = System.currentTimeMillis();
        Widget.all(c);
        AlarmManager m = c.getSystemService(AlarmManager.class);
        PendingIntent p = broadcast(c, LOOK, 9);
        // RTC 不會叫醒手機：睡著時先記著，螢幕一亮就補上，不耗電
        long t = Logic.nextLook(Store.state(c), now, ZoneId.systemDefault()) + 300;
        if (Build.VERSION.SDK_INT < 31 || m.canScheduleExactAlarms()) m.setExact(AlarmManager.RTC, t, p); else m.set(AlarmManager.RTC, t, p);
        Weather.plan(c, now);
    }

    static PendingIntent broadcast(Context c, String action, int code) { return PendingIntent.getBroadcast(c, code, new Intent(action).setClass(c, Events.class).addFlags(Intent.FLAG_RECEIVER_FOREGROUND), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE); }
}
