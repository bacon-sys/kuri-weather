package tw.bacon.kuriweather;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import java.time.ZoneId;
import org.json.JSONException;
import org.json.JSONObject;

/** 快下雨的通知。預設關閉，在 App 裡打開。 */
final class Rain {
    static boolean can(Context c) { return c.getSystemService(NotificationManager.class).areNotificationsEnabled(); }

    static void check(Context c, long now) {
        try {
            JSONObject r = Logic.rainSoon(Store.state(c), Store.weather(c), now, ZoneId.systemDefault());
            if (r == null || !can(c)) return;
            Store.change(c, s -> s.put("rained", now));
            show(c, r.getString("title"), r.getString("text"));
        } catch (JSONException | RuntimeException e) { android.util.Log.w("Kuri", "下雨提醒", e); }
    }
    static void sample(Context c) { show(c, "大約下午 3 點可能會下雨", "這是試看的通知，不是真的預報"); }

    private static void show(Context c, String title, String text) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel("rain", "快下雨了", NotificationManager.IMPORTANCE_DEFAULT));
        BitmapFactory.Options o = new BitmapFactory.Options(); o.inSampleSize = 2;
        PendingIntent p = PendingIntent.getActivity(c, 11, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        m.notify(1, new Notification.Builder(c, "rain").setSmallIcon(R.drawable.umbrella).setColor(0xFF9A4F1C).setLargeIcon(Icon.createWithBitmap(BitmapFactory.decodeResource(c.getResources(), R.drawable.k_0_umb_n, o))).setContentTitle(title).setContentText(text).setContentIntent(p).setAutoCancel(true).setTimeoutAfter(4 * Logic.HOUR).build());
    }
}
