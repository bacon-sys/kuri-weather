package tw.bacon.kuriweather;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.SizeF;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;

/** 主畫面小工具 */
public class Widget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) { Events.refresh(c); }
    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { m.updateAppWidget(id, views(c, o, Store.view(c, System.currentTimeMillis()))); }

    private static int[] ids(Context c) { return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, Widget.class)); }
    static boolean any(Context c) { return ids(c).length > 0; }
    static void all(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        JSONObject v = Store.view(c, System.currentTimeMillis());
        for (int id : ids(c)) m.updateAppWidget(id, views(c, m.getAppWidgetOptions(id), v));
    }

    /** 桌面說它會用哪些大小，就照那些大小各畫一張 */
    private static RemoteViews views(Context c, Bundle o, JSONObject v) {
        List<SizeF> sizes = Build.VERSION.SDK_INT >= 31 ? o.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES) : null;
        if (sizes == null || sizes.isEmpty()) {
            int w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH), h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            sizes = new ArrayList<>();
            sizes.add(new SizeF(w > 0 ? w : 340, h > 0 ? h : 180));
        }
        // 圖太大桌面會拒收，先算好總共可以用多大
        float area = 0, d = c.getResources().getDisplayMetrics().density;
        for (SizeF s : sizes) area += s.getWidth() * s.getHeight();
        float px = c.getResources().getDisplayMetrics().widthPixels * (float) c.getResources().getDisplayMetrics().heightPixels, scale = Math.min(Math.min(d, 3), (float) Math.sqrt(px * 1.1f / area));
        if (Build.VERSION.SDK_INT < 31) return one(c, v, sizes.get(0), scale, d);
        Map<SizeF, RemoteViews> all = new LinkedHashMap<>();
        for (SizeF s : sizes) if (all.size() < 8) all.put(s, one(c, v, s, scale, d));
        return new RemoteViews(all);
    }

    private static RemoteViews one(Context c, JSONObject v, SizeF size, float scale, float d) {
        Look.Plan q = new Look.Plan(Math.max(200, size.getWidth()), Math.max(90, size.getHeight()));
        // 桌面給的空間比最小版面還小時，整張縮小
        float fit = Math.min(size.getWidth() / q.w, size.getHeight() / q.h) * d;
        RemoteViews r = new RemoteViews(c.getPackageName(), R.layout.w);
        r.setImageViewBitmap(R.id.art, Look.draw(c, v, q, scale));
        Look.Paper k = Look.paper(Logic.paper(v));
        boolean talk = v.optBoolean("talk");
        float[] a = q.clock, b = q.sign;
        float inner = a[3] - 16, gap = (inner - q.big * .72f - q.small * .92f) / 3, ty = a[1] + 11 + gap + q.big * .36f, dy = a[1] + a[3] - 6 - gap - q.small * .5f;
        text(r, R.id.b_time, R.id.time, q, fit, new float[] {a[0] + 2, ty - q.big * .7f, a[2] - 4, q.big * 1.4f}, q.big, k.ink);
        text(r, R.id.b_date, R.id.date, q, fit, new float[] {a[0] + 4, dy - q.small, a[2] - 8, q.small * 2}, q.small, k.sub);
        r.setTextViewText(R.id.date, v.optString("date"));
        float t1 = Math.min(14, b[3] * .235f), t2 = Math.min(22, b[3] * .35f), t3 = Math.min(15, b[3] * .25f), y1 = b[1] + b[3] * .29f, y2 = b[1] + b[3] * .7f;
        boolean has = !v.optString("kind").isEmpty();
        for (int id : new int[] {R.id.b_place, R.id.b_temp, R.id.b_rain}) r.setViewVisibility(id, talk ? View.GONE : View.VISIBLE);
        r.setViewVisibility(R.id.b_say, talk ? View.VISIBLE : View.GONE);
        text(r, R.id.b_place, R.id.place, q, fit, new float[] {b[0] + 13, y1 - t1, b[2] - 36, t1 * 2}, t1, 0xFF7A2E12);
        text(r, R.id.b_temp, R.id.temp, q, fit, new float[] {b[0] + (has ? 13 + Math.min(26, b[3] * .42f) : 13), y2 - t2, b[2] - 48, t2 * 2}, has ? t2 : t1 + 2, 0xFF3B2514);
        text(r, R.id.b_rain, R.id.rain, q, fit, new float[] {b[0] + 40, y2 - t3 + 1, b[2] - 52, t3 * 2}, t3, 0xFF123A68);
        text(r, R.id.b_say, R.id.say, q, fit, new float[] {b[0] + 8, b[1], b[2] - 16, b[3]}, Math.min(18, b[3] * .3f), 0xFF3B2514);
        r.setTextViewText(R.id.place, has ? v.optString("place") + " · " + v.optString("word") : v.optString("place"));
        r.setTextViewText(R.id.temp, has ? v.optString("temp") : v.optString("word"));
        r.setTextViewText(R.id.rain, v.optString("rain"));
        r.setTextViewText(R.id.say, v.optString("say").replaceFirst("([，！？])(?=.)", "$1\n").replace("，\n", "\n"));
        tap(r, R.id.b_head, R.id.head, q, fit, q.stage(8, 6, 164, 104), "摸栗子的頭。栗子" + v.optString("does"), Events.broadcast(c, Events.HEAD, 1));
        tap(r, R.id.b_belly, R.id.belly, q, fit, q.stage(66, 110, 106, 70), "搔栗子的肚子", Events.broadcast(c, Events.BELLY, 2));
        tap(r, R.id.b_feed, R.id.feed, q, fit, q.stage(6, 112, 60, 68), "餵栗子一顆瓜子，今天吃了 " + v.optInt("seeds") + " 顆", Events.broadcast(c, Events.FEED, 3));
        int f = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        tap(r, R.id.b_clock, R.id.clock, q, fit, a, "打開栗子天氣", PendingIntent.getActivity(c, 4, new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), f));
        tap(r, R.id.b_sign, R.id.sign, q, fit, b, talk ? "收起對話，看天氣" : "看" + v.optString("place") + "的氣象署預報", talk ? Events.broadcast(c, Events.HUSH, 5) : PendingIntent.getActivity(c, 6, new Intent(Intent.ACTION_VIEW, Uri.parse(v.optString("web"))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), f));
        return r;
    }

    /** 用外框的留白把裡面的東西推到定位，舊手機也能用 */
    private static void place(RemoteViews r, int box, Look.Plan q, float d, float[] a) { r.setViewPadding(box, Math.round(a[0] * d), Math.round(a[1] * d), Math.max(0, Math.round((q.w - a[0] - a[2]) * d)), Math.max(0, Math.round((q.h - a[1] - a[3]) * d))); }
    private static void text(RemoteViews r, int box, int id, Look.Plan q, float d, float[] a, float size, int color) { place(r, box, q, d, a); r.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, size * d); r.setTextColor(id, color); }
    private static void tap(RemoteViews r, int box, int id, Look.Plan q, float d, float[] a, String says, PendingIntent p) { place(r, box, q, d, a); r.setContentDescription(id, says); r.setOnClickPendingIntent(id, p); }
}
