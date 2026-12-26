package t.host;

import android.app.Activity;
import android.appwidget.*;
import android.content.ComponentName;
import android.os.Bundle;
import android.util.SizeF;
import android.view.ViewGroup;
import android.widget.*;
import java.util.*;

public class Main extends Activity {
    private AppWidgetHost host;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, new int[] {0xFF8FA3A8, 0xFF71868E, 0xFF4F6A5C})); l.setPadding(30, 30, 30, 30); setContentView(l);
        AppWidgetManager m = AppWidgetManager.getInstance(this); host = new AppWidgetHost(this, 7); host.deleteHost(); host = new AppWidgetHost(this, 7); host.startListening();
        float k = getResources().getDisplayMetrics().density; ComponentName n = new ComponentName("tw.bacon.kuriweather", "tw.bacon.kuriweather.Widget");
        for (int[] z : new int[][] {{358, 185}, {340, 160}, {320, 135}}) {
            int id = host.allocateAppWidgetId(); Bundle o = new Bundle();
            o.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, z[0]); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, z[0]); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, z[1]); o.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, z[1]);
            o.putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, new ArrayList<>(List.of(new SizeF(z[0], z[1]))));
            if (!m.bindAppWidgetIdIfAllowed(id, n, o)) { TextView t = new TextView(this); t.setText("bind failed"); l.addView(t); continue; }
            AppWidgetHostView v = host.createView(this, id, m.getAppWidgetInfo(id)); v.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams((int) (z[0] * k), (int) (z[1] * k)); p.bottomMargin = 24; l.addView(v, p);
        }
    }
}
