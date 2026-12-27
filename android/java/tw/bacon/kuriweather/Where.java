package tw.bacon.kuriweather;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Looper;
import android.util.Log;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;

/** 自動選地點：看手機離學校近還是離冬山近。只在手機裡比，座標不存檔、不上網。 */
final class Where {
    static boolean ok(Context c) { return c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED; }
    /** App 沒打開時也能看位置嗎 */
    static boolean always(Context c) { return ok(c) && (Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED); }

    /** 現在該看哪裡的天氣。會等位置，不能在主執行緒叫；找不到位置就維持原來的。 */
    static String place(Context c) {
        JSONObject s = Store.state(c);
        String old = Logic.place(s);
        if (!Logic.auto(s) || !ok(c)) return old;
        Location l = find(c);
        if (l == null) return old;
        Store.change(c, q -> q.put("seenAt", System.currentTimeMillis()));
        return Logic.nearest(old, l.getLatitude(), l.getLongitude());
    }

    private static Location find(Context c) {
        LocationManager m = c.getSystemService(LocationManager.class);
        String[] all = {"fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER};
        Location best = null;
        for (String p : all) try { Location l = m.getLastKnownLocation(p); if (l != null && (best == null || l.getTime() > best.getTime())) best = l; } catch (SecurityException | IllegalArgumentException ignored) { }
        // 10 分鐘內別的 App 看過位置，就直接用，省電
        if (best != null && Math.abs(System.currentTimeMillis() - best.getTime()) < 10 * Logic.MIN) return best;
        for (String p : all) {
            try {
                if (p.equals(LocationManager.PASSIVE_PROVIDER) || !m.getAllProviders().contains(p) || !m.isProviderEnabled(p)) continue;
                Location l = ask(m, p);
                if (l != null) return l;
            } catch (SecurityException | IllegalArgumentException e) { Log.i("Kuri", "這個定位方式不能用：" + p); }
        }
        return null;
    }
    private static Location ask(LocationManager m, String p) {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Location> got = new AtomicReference<>();
        CancellationSignal stop = new CancellationSignal();
        LocationListener old = new LocationListener() {
            @Override public void onLocationChanged(Location l) { got.set(l); done.countDown(); }
            @Override public void onStatusChanged(String a, int b, Bundle d) { }
            @Override public void onProviderEnabled(String a) { }
            @Override public void onProviderDisabled(String a) { done.countDown(); }
        };
        if (Build.VERSION.SDK_INT >= 30) m.getCurrentLocation(p, stop, Runnable::run, l -> { got.set(l); done.countDown(); });
        else m.requestSingleUpdate(p, old, Looper.getMainLooper());
        try { done.await(12, TimeUnit.SECONDS); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        if (Build.VERSION.SDK_INT >= 30) stop.cancel(); else m.removeUpdates(old);
        return got.get();
    }
}
