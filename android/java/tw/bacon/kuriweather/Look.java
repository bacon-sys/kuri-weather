package tw.bacon.kuriweather;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import org.json.JSONObject;

/** 小工具的底圖：栗子、日曆紙、木牌、對話框。字由手機自己寫在上面，時間才會自己走。單位都是 dp。 */
final class Look {
    /** 木牌右邊小牌子的寬 */
    static final float SWITCH = 42;
    /** 每樣東西放哪裡，一律 {左, 上, 寬, 高} */
    static final class Plan {
        final float w, h, k, sx, sy, big, small; final float[] clock, sign;
        Plan(float w, float h) {
            this.w = w; this.h = h;
            float band = Math.min(h, 205), top = (h - band) / 2;
            k = Math.min(band / 185, w * .5f / 178);
            sx = 0; sy = top + band - 185 * k;
            float x = 174 * k, bw = w - x - 13, low = Math.max(46, Math.min(66, band * .325f)), y = top + band * .07f, ch = band - low - band * .07f - band * .06f - 6;
            clock = new float[] {x, y, bw, ch};
            sign = new float[] {x, y + ch + 6, bw, low};
            big = Math.min(56, Math.min((ch - 27) / 1.2f, (bw - 14) / 2.62f));
            small = Math.min(18, Math.max(13, ch * .185f));
        }
        float[] stage(float x, float y, float a, float b) { return new float[] {sx + x * k, sy + y * k, a * k, b * k}; }
    }
    static final class Paper { final int page, page2, bar, ink, sub; Paper(int page, int page2, int bar, int ink, int sub) { this.page = page; this.page2 = page2; this.bar = bar; this.ink = ink; this.sub = sub; } }
    static Paper paper(String k) {
        switch (k) {
            case "sunny": return new Paper(0xFFFFFDF2, 0xFFFFF0BE, 0xFF7FA84C, 0xFF3B2514, 0xFF8A3510);
            case "dusk": return new Paper(0xFFFDD595, 0xFFF6AC68, 0xFFB8532A, 0xFF3B1D0C, 0xFF6A200A);
            case "night": return new Paper(0xFF2B3E6C, 0xFF1C2A50, 0xFF111C3A, 0xFFFFF3D6, 0xFFF6D48E);
            default: return new Paper(0xFFFFF8E6, 0xFFFBEFD4, 0xFF5F7F55, 0xFF3B2514, 0xFF7A2E12);
        }
    }

    private final Context c; private final Canvas g; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private Look(Context c, Canvas g) { this.c = c; this.g = g; }

    static Bitmap draw(Context c, JSONObject v, Plan q, float scale) {
        Bitmap b = Bitmap.createBitmap(Math.round(q.w * scale), Math.round(q.h * scale), Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(b);
        g.scale(scale, scale);
        Look l = new Look(c, g);
        String tod = v.optString("tod");
        RectF at = new RectF(q.sx, q.sy, q.sx + 180 * q.k, q.sy + 185 * q.k);
        int tint = tod.equals("night") ? 0x2B3A2E60 : tod.equals("dusk") ? 0x0DE67832 : 0;
        for (String n : Logic.layers(v)) l.pic(n, at, n.startsWith("k_") || n.startsWith("back") || n.startsWith("front") || n.startsWith("seeds") ? tint : 0);
        l.clock(q.clock, paper(Logic.paper(v)), Logic.paper(v));
        if (v.optBoolean("talk")) l.bubble(q.sign); else l.sign(q.sign, v);
        return b;
    }

    private void pic(String name, RectF at, int tint) {
        int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
        if (id == 0) return;
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        Bitmap b = BitmapFactory.decodeResource(c.getResources(), id, o);
        p.reset(); p.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        if (tint != 0) p.setColorFilter(new PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_ATOP));
        g.drawBitmap(b, null, at, p);
        b.recycle();
    }
    private void fill(int color) { p.reset(); p.setFlags(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG); p.setColor(color); }
    private void line(int color, float w) { fill(color); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeJoin(Paint.Join.ROUND); }
    private void shadow(float x, float y, float w, float h, float r) { fill(0x5C281406); p.setMaskFilter(new BlurMaskFilter(3, BlurMaskFilter.Blur.NORMAL)); g.drawRoundRect(x, y + 2, x + w, y + h + 2, r, r, p); }

    private void clock(float[] a, Paper k, String look) {
        float x = a[0], y = a[1], w = a[2], h = a[3];
        shadow(x, y + 2, w, h - 2, 7);
        fill(0xFF7A4A26); g.drawRoundRect(x, y + 2, x + w, y + h, 7, 7, p);
        RectF r = new RectF(x + 3, y + 5, x + w - 3, y + h - 4);
        fill(k.page); p.setShader(new LinearGradient(r.left, r.top, r.right, r.bottom, k.page, k.page2, Shader.TileMode.CLAMP)); g.drawRoundRect(r, 4, 4, p);
        g.save();
        Path clip = new Path(); clip.addRoundRect(r, 4, 4, Path.Direction.CW); g.clipPath(clip);
        if (look.equals("sunny")) {
            // 陽光從左上角灑進來
            float ox = r.left - 4, oy = r.top - 2, far = w * 1.15f;
            for (int i = 0; i < 5; i++) {
                double m = Math.toRadians(12 + i * 17.5), s = Math.toRadians(4.6);
                Path ray = new Path(); ray.moveTo(ox, oy); ray.lineTo(ox + far * (float) Math.cos(m - s), oy + far * (float) Math.sin(m - s)); ray.lineTo(ox + far * (float) Math.cos(m + s), oy + far * (float) Math.sin(m + s)); ray.close();
                fill(-1); p.setShader(new RadialGradient(ox, oy, far, new int[] {0x99FFD45A, 0x4DFFDC78, 0x00FFE696}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP)); g.drawPath(ray, p);
            }
            fill(-1); p.setShader(new RadialGradient(ox, oy, w * .5f, new int[] {0xB3FFE27A, 0x00FFE27A}, null, Shader.TileMode.CLAMP)); g.drawCircle(ox, oy, w * .5f, p);
        } else if (look.equals("dusk")) {
            fill(-1); p.setShader(new RadialGradient(r.left, r.bottom, w * .7f, new int[] {0x80FF8A4A, 0x00FF8A4A}, null, Shader.TileMode.CLAMP)); g.drawRect(r, p);
        } else if (look.equals("night")) {
            float[] s = {.05f, .3f, 1, .1f, .62f, .7f, .94f, .27f, 1.1f, .9f, .72f, .8f, .96f, .52f, .7f, .04f, .86f, .9f, .5f, .2f, .6f, .78f, .9f, .7f};
            fill(0xCCFAE9BE); for (int i = 0; i < s.length; i += 3) g.drawCircle(r.left + s[i] * r.width(), r.top + s[i + 1] * r.height(), s[i + 2], p);
        }
        g.restore();
        fill(k.bar); g.drawRoundRect(x + 3, y + 4, x + w - 3, y + 11, 3, 3, p);
        int n = Math.max(3, Math.round(w / 34));
        for (int i = 0; i < n; i++) { float q = x + (i + .5f) * w / n; line(0xFF4A3A2C, 2); g.drawLine(q, y - 1, q, y + 8, p); line(0xFFE3D2B4, .8f); g.drawLine(q - .5f, y, q - .5f, y + 6, p); }
    }

    private void sign(float[] a, JSONObject v) {
        float x = a[0], y = a[1], w = a[2], h = a[3];
        shadow(x, y, w, h, 6);
        fill(-1); p.setShader(new LinearGradient(0, y, 0, y + h, 0xFFEDCB94, 0xFFD3A263, Shader.TileMode.CLAMP)); g.drawRoundRect(x, y, x + w, y + h, 6, 6, p);
        g.save(); g.clipRect(x + 1, y, x + w - 1, y + h);
        line(0x338C5828, 1);
        for (int i = 1; i < h / 6; i++) { Path q = new Path(); q.moveTo(x, y + i * 6); q.cubicTo(x + w * .3f, y + i * 6 + 3, x + w * .7f, y + i * 6 - 3, x + w, y + i * 6 + 1); g.drawPath(q, p); }
        g.restore();
        line(0xCCFFEECC, 1); g.drawLine(x + 5, y + 1, x + w - 5, y + 1, p);
        for (float q : new float[] {x + 6, x + w - 6}) { fill(0xFF6B543E); g.drawCircle(q, y + 6, 2, p); fill(0xFFD9C3A0); g.drawCircle(q - .6f, y + 5.4f, .7f, p); }
        boolean event = v.optString("side").equals("event");
        String k = v.optString("kind"), wx = "wx_" + (k.isEmpty() ? "partly" : k) + (v.optString("tod").equals("night") ? "_night" : "_day");
        if (!event && !k.isEmpty()) { float s = Math.min(20, h * .33f), top = y + h * .29f - s / 2; pic(wx, new RectF(x + 9, top, x + 9 + s, top + s), 0); }
        // 右邊的小牌子：寫著點了會看到什麼
        float sx = x + w - SWITCH, bh = h - 12, cx = sx + 20.5f, s = Math.min(20, bh * .42f), top = y + 6 + bh * .1f;
        line(0x737A4A26, 1.2f); g.drawLine(sx, y + 7, sx, y + h - 7, p);
        fill(0xFFFFF3D8); g.drawRoundRect(sx + 4, y + 6, sx + 37, y + 6 + bh, 7, 7, p);
        line(0x597A4A26, 1); g.drawRoundRect(sx + 4, y + 6, sx + 37, y + 6 + bh, 7, 7, p);
        if (event) pic(wx, new RectF(cx - s / 2, top, cx + s / 2, top + s), 0);
        else {
            float a1 = cx - s * .44f, w1 = s * .88f, t1 = top + s * .1f, h1 = s * .82f;
            fill(0xFF7A2E12); g.drawRoundRect(a1, t1, a1 + w1, t1 + h1, s * .14f, s * .14f, p); g.drawRect(cx - s * .24f, t1 - s * .1f, cx - s * .14f, t1 + 1, p); g.drawRect(cx + s * .14f, t1 - s * .1f, cx + s * .24f, t1 + 1, p);
            fill(0xFFFFF6E2); g.drawRect(a1 + s * .1f, t1 + h1 * .32f, a1 + w1 - s * .1f, t1 + h1 * .9f, p);
            fill(0xFF7A2E12); for (int i = 0; i < 5; i++) { float qx = a1 + s * (.2f + i % 3 * .2f), qy = t1 + h1 * (.42f + i / 3 * .22f); g.drawRect(qx, qy, qx + s * .12f, qy + s * .11f, p); }
        }
        fill(0xFF7A2E12); p.setTypeface(Typeface.DEFAULT_BOLD); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Math.min(13, bh * .29f));
        g.drawText(event ? "天氣" : "行程", cx, y + 6 + bh * .87f, p);
    }

    private void bubble(float[] a) {
        float x = a[0], y = a[1], w = a[2], h = a[3];
        shadow(x, y, w, h, 17);
        fill(0xFFFFF7E6); g.drawRoundRect(x, y, x + w, y + h, 17, 17, p);
        Path t = new Path(); t.moveTo(x + 2, y + 13); t.quadTo(x - 10, y + 7, x - 25, y - 3); t.quadTo(x - 14, y + 16, x + 2, y + 30); t.close(); g.drawPath(t, p);
    }
}
