package tw.bacon.kuriweather;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 所有規則都在這裡：天氣怎麼解讀、栗子在做什麼、說什麼。不碰手機功能，可以單獨測試。 */
final class Logic {
    static final long MIN = 60000L, HOUR = 60 * MIN, SLOT = 20 * MIN;
    static final ZoneId HOME = ZoneId.of("Asia/Taipei");
    static final String[] PLACES = {"冬山鄉", "大同鄉"};

    static double[] spot(String place) { return "大同鄉".equals(place) ? new double[] {24.57, 121.48} : new double[] {24.63, 121.79}; }
    static String page(String place) { return "https://www.cwa.gov.tw/V8/C/W/Town/Town.html?TID=" + ("大同鄉".equals(place) ? "1000211" : "1000208"); }
    static String place(JSONObject s) { return "大同鄉".equals(s.optString("place")) ? "大同鄉" : "冬山鄉"; }

    // ---- 天氣 ----
    static String word(int c) { return c <= 1 ? "晴" : c == 2 ? "多雲時晴" : c == 3 ? "陰天" : c <= 48 ? "有霧" : c <= 57 ? "毛毛雨" : c == 65 ? "大雨" : c <= 67 ? "下雨" : c <= 77 ? "下雪" : c <= 81 ? "陣雨" : c == 82 ? "大陣雨" : c <= 86 ? "陣雪" : "雷雨"; }
    static String kind(int c) { return c <= 1 ? "clear" : c == 2 ? "partly" : c == 3 ? "cloud" : c <= 48 ? "fog" : c <= 57 ? "drizzle" : c <= 67 ? "rain" : c <= 77 ? "snow" : c <= 82 ? "rain" : c <= 86 ? "snow" : "storm"; }
    /** 圖案和降雨機率要一致：機率不到 30% 就不畫雨，當作陰天。prob 是 -1 表示沒有資料。 */
    static int agreed(int code, int prob) { return code >= 51 && prob >= 0 && prob < 30 ? 3 : code; }

    /** Open-Meteo 的回覆 → {hours:[[時間,氣溫,代碼,機率]], days:[{day,hi,lo,code,prob}]} */
    static JSONObject fromOpenMeteo(JSONObject d) throws JSONException {
        JSONObject h = d.getJSONObject("hourly"), y = d.getJSONObject("daily");
        JSONArray t = h.getJSONArray("time"), hours = new JSONArray(), days = new JSONArray(), yt = y.getJSONArray("time");
        // 雨的資料記在每小時的結束，往前移一格，變成「從這個時間起的 1 小時」
        for (int i = 0; i + 1 < t.length(); i++) {
            double temp = h.getJSONArray("temperature_2m").optDouble(i);
            int code = h.getJSONArray("weather_code").optInt(i + 1, -1);
            if (!Double.isNaN(temp) && code >= 0) hours.put(new JSONArray().put(t.getLong(i) * 1000).put(temp).put(code).put(opt(h, "precipitation_probability", i + 1)));
        }
        for (int i = 0; i < yt.length(); i++) {
            double hi = y.getJSONArray("temperature_2m_max").optDouble(i), lo = y.getJSONArray("temperature_2m_min").optDouble(i);
            int code = y.getJSONArray("weather_code").optInt(i, -1);
            if (!Double.isNaN(hi) && !Double.isNaN(lo) && code >= 0) days.put(new JSONObject().put("day", day(yt.getLong(i) * 1000, HOME)).put("hi", hi).put("lo", lo).put("code", code).put("prob", opt(y, "precipitation_probability_max", i)));
        }
        if (hours.length() == 0) throw new JSONException("空的預報");
        return new JSONObject().put("hours", hours).put("days", days);
    }
    private static int opt(JSONObject o, String k, int i) { JSONArray a = o.optJSONArray(k); return a == null ? -1 : a.optInt(i, -1); }

    static int metCode(String s) { return s.contains("thunder") ? 95 : s.contains("snow") || s.contains("sleet") ? 73 : s.contains("heavyrain") ? 65 : s.contains("showers") ? 80 : s.contains("lightrain") ? 61 : s.contains("rain") ? 63 : s.contains("fog") ? 45 : s.contains("partlycloudy") ? 2 : s.contains("cloudy") ? 3 : s.contains("fair") ? 1 : 0; }
    /** 備用來源：挪威氣象局，沒有降雨機率 */
    static JSONObject fromMet(JSONObject d) throws JSONException {
        JSONArray list = d.getJSONObject("properties").getJSONArray("timeseries"), hours = new JSONArray(), days = new JSONArray();
        JSONObject cur = null;
        for (int i = 0; i < list.length(); i++) {
            JSONObject o = list.getJSONObject(i), data = o.getJSONObject("data"), n = data.optJSONObject("next_1_hours");
            if (n == null) n = data.optJSONObject("next_6_hours");
            double temp = data.getJSONObject("instant").getJSONObject("details").optDouble("air_temperature");
            if (n == null || Double.isNaN(temp)) continue;
            int code = metCode(n.getJSONObject("summary").optString("symbol_code"));
            long at = Instant.parse(o.getString("time")).toEpochMilli(), dd = day(at, HOME);
            hours.put(new JSONArray().put(at).put(temp).put(code).put(-1));
            if (cur == null || cur.getLong("day") != dd) { cur = new JSONObject().put("day", dd).put("hi", temp).put("lo", temp).put("code", code).put("prob", -1); if (days.length() < 5) days.put(cur); }
            cur.put("hi", Math.max(cur.getDouble("hi"), temp)).put("lo", Math.min(cur.getDouble("lo"), temp)).put("code", Math.max(cur.getInt("code"), code));
        }
        if (hours.length() == 0) throw new JSONException("空的預報");
        return new JSONObject().put("hours", hours).put("days", days);
    }

    // ---- 時間 ----
    static long day(long at, ZoneId z) { return Instant.ofEpochMilli(at).atZone(z).toLocalDate().toEpochDay(); }
    static String tod(int h) { return h >= 21 || h < 6 ? "night" : h >= 17 ? "dusk" : "day"; }
    /** 白天的小睡：12:30–13:30、15:30–16:00；晚上都在睡 */
    static boolean napping(int h, int m) { int t = h * 60 + m; return tod(h).equals("night") || t >= 750 && t < 810 || t >= 930 && t < 960; }
    private static String week(LocalDate d) { return "週" + "一二三四五六日".charAt(d.getDayOfWeek().getValue() - 1); }
    static String date(long now, ZoneId z) { LocalDate d = Instant.ofEpochMilli(now).atZone(z).toLocalDate(); return d.getMonthValue() + "月" + d.getDayOfMonth() + "日 " + week(d); }

    /** 小工具下一次要換樣子的時間 */
    static long nextLook(JSONObject s, long now, ZoneId z) {
        JSONObject p = pet(s);
        long best = (now / HOUR + 1) * HOUR;
        List<Long> a = new ArrayList<>();
        a.add(p.optLong("awakeUntil")); a.add(p.optLong("dozeUntil")); a.add(p.optLong("touchedAt") + MIN); a.add((now / SLOT + 1) * SLOT);
        if (p.optInt("fed") > 0) { a.add(p.optLong("fedAt") + MIN); a.add(p.optLong("fedAt") + 6 * MIN); }
        ZonedDateTime d0 = Instant.ofEpochMilli(now).atZone(z).toLocalDate().atStartOfDay(z);
        for (int m : new int[] {360, 750, 810, 930, 960, 1020, 1260}) a.add(d0.withHour(m / 60).withMinute(m % 60).toInstant().toEpochMilli());
        a.add(d0.plusDays(1).toInstant().toEpochMilli());
        for (long t : a) if (t > now && t < best) best = t;
        return best;
    }

    // ---- 栗子的心情：剛吃東西 → 剛被摸 → 睡覺時間 → 自己找事做 ----
    private static final int Z = -1;
    private static final int[] HEAD = {10, 4, 9, 0, 6, 2, 11, 5}, BELLY = {1, 7, 8, 1, 6, 10}, IDLE = {0, 6, 11, 4, Z, 2, 7, 0, 8, Z, 4, 9};
    private static final String[][] MOVES = {null, {"翻肚肚給你看", "哈哈，好癢喔", "再搔一下"}, {"等我洗個臉", "臉洗乾淨了"}, null, null, {"嘴巴塞滿滿", "我都存起來了"}, {"站起來看看", "你在忙什麼？", "我有變高嗎？"}, {"看我的屁屁", "哼，轉過去"}, {"躲貓貓！", "你找不到我"}, {"伸個懶腰", "啊，好舒服"}, {"好舒服喔", "再摸一下嘛"}, {"趴著休息一下", "陪你發呆"}};
    private static final String[] DOES = {"坐著", "翻肚肚", "洗臉", "吃瓜子", "揮手", "鼓著臉頰", "站著", "背對你", "躲在木屑裡", "伸懶腰", "開心", "趴著"};
    private static final String[] THANKS = {"謝謝，好好吃", "還有嗎？", "這顆好大顆", "喀滋喀滋"};
    private static String[] says(String kind, String tod) {
        switch (kind) {
            case "clear": return tod.equals("night") ? new String[] {"看得到星星嗎", "月亮出來了", "夜空好乾淨"} : tod.equals("dusk") ? new String[] {"夕陽好漂亮", "天空變橘色了", "天氣真好，走走吧"} : new String[] {"出太陽，戴墨鏡", "曬太陽，好暖和", "天氣真好，走走吧", "天空好乾淨"};
            case "partly": return tod.equals("night") ? new String[] {"雲在散步喔", "月亮躲貓貓"} : new String[] {"太陽出來再戴墨鏡", "雲在散步喔", "一下雲一下晴", "風景正好"};
            case "cloud": return new String[] {"雲厚厚的一層", "今天灰灰的", "山被雲蓋住了"};
            case "fog": return new String[] {"霧濛濛，慢慢開", "我把頭燈打開了", "山路小心霧", "什麼都看不清"};
            case "drizzle": return new String[] {"飄著毛毛雨", "小雨也要撐傘", "外套有帽子嗎", "地有點濕喔"};
            case "rain": return new String[] {"下雨了，記得帶傘", "我有傘，你呢？", "路滑，慢慢開", "雨聲好好聽"};
            case "storm": return new String[] {"打雷了，躲一下", "先別出門喔", "轟隆隆，我不怕"};
            default: return new String[] {"下雪了，好冷", "毛帽戴好囉", "路面結冰要小心"};
        }
    }
    private static String[] plain(String tod) { return tod.equals("day") ? new String[] {"我在這裡陪你", "你忙，我看著你", "深呼吸，慢慢來", "木屑好軟喔"} : tod.equals("dusk") ? new String[] {"今天也辛苦了", "坐下來歇一會", "收工囉", "今天過得好嗎？"} : new String[] {"睡不著嗎？陪你", "被你發現了", "別太晚睡喔", "夜裡好安靜喔"}; }

    static JSONObject pet(JSONObject s) { JSONObject p = s.optJSONObject("pet"); if (p == null) { p = new JSONObject(); try { s.put("pet", p); } catch (JSONException ignored) { } } return p; }
    private static int mix(long k) { int i = (int) k; return (((i ^ (i >>> 7)) * 0x9E3779B1) >>> 9) % IDLE.length; }
    private static int idle(long now) { long k = now / SLOT; int a = mix(k); return IDLE[a == mix(k - 1) ? (a + 5) % IDLE.length : a]; }

    static final class Mood { boolean asleep, first; int pose; String say; long n; Mood(boolean asleep, int pose, String say, long n) { this.asleep = asleep; this.pose = pose; this.say = say; this.n = n; } }
    static Mood mood(JSONObject s, long now, ZoneId z) {
        JSONObject p = pet(s);
        ZonedDateTime t = Instant.ofEpochMilli(now).atZone(z);
        int fed = p.optInt("fed"), taps = p.optInt("taps"), pose = p.optInt("pose", 4);
        long ate = now - p.optLong("fedAt"), slot = now / SLOT;
        if (p.optLong("dozeUntil") > now) return new Mood(true, 1, "被摸到睡著了", 0);
        if (fed > 0 && ate < MIN) return new Mood(false, pose, THANKS[fed % THANKS.length], 0);
        if (fed > 0 && ate < 6 * MIN) return new Mood(false, 0, "吃飽了，謝謝", 0);
        if (p.optLong("awakeUntil") > now && taps > 0) return new Mood(false, pose, line(pose, taps), taps);
        if (napping(t.getHour(), t.getMinute())) return new Mood(true, slot % 4 == 3 ? 1 : 0, "噓，睡著了", 0);
        if (taps == 0 && fed == 0) { Mood m = new Mood(false, 4, null, 0); m.first = true; return m; }
        int i = idle(now);
        return i == Z ? new Mood(true, (int) (slot % 2), "呼，打個盹", 0) : new Mood(false, i, line(i, slot), slot);
    }
    private static String line(int pose, long n) { String[] a = MOVES[pose]; return a == null ? null : a[(int) (n % a.length)]; }
    /** 對話框只在摸牠或餵牠之後出現 1 分鐘，點一下就先收起來 */
    static boolean talking(JSONObject s, long now) { JSONObject p = pet(s); long at = p.optLong("touchedAt"); return at > 0 && now >= at && now - at < MIN && p.optLong("hushed") != at; }

    /** at：head 摸頭、belly 搔肚子。15 秒內連摸 8 下會睡著；睡著時摸一下就醒 */
    static void touch(JSONObject s, String at, long now, ZoneId z) throws JSONException {
        JSONObject p = pet(s);
        Mood m = mood(s, now, z);
        if (p.optLong("dozeUntil") > now && now - p.optLong("touchedAt") < 3000) return;
        int row = now - p.optLong("touchedAt") < 15000 && !m.asleep ? p.optInt("row") + 1 : 1;
        p.put("touchedAt", now).put("taps", p.optInt("taps") % 996 + 1).put("fed", 0).put("dozeUntil", 0).put("awakeUntil", now + 10 * MIN).put("row", row);
        if (row >= 8) { p.put("row", 0).put("dozeUntil", now + 10 * MIN); return; }
        int[] list = "belly".equals(at) ? BELLY : HEAD;
        int turn = (p.optInt("turn", -1) + 1) % 24, i = turn % list.length;
        if (list[i] == m.pose) i = (i + 1) % list.length;
        p.put("turn", turn).put("pose", m.asleep ? 9 : list[i]);
    }
    static void feed(JSONObject s, long now, ZoneId z) throws JSONException {
        JSONObject p = pet(s), log = p.optJSONObject("log"), keep = new JSONObject();
        long d = day(now, z);
        if (log != null) for (Iterator<String> k = log.keys(); k.hasNext(); ) { String q = k.next(); try { if (Long.parseLong(q) > d - 14) keep.put(q, log.getInt(q)); } catch (NumberFormatException ignored) { } }
        int n = Math.min(999, keep.optInt("" + d) + 1);
        keep.put("" + d, n);
        p.put("log", keep).put("fed", p.optInt("fed") % 996 + 1).put("pose", n % 5 == 0 ? 5 : 3).put("fedAt", now).put("dozeUntil", 0).put("touchedAt", now).put("row", 0).put("awakeUntil", now + 10 * MIN);
    }
    static void hush(JSONObject s) throws JSONException { JSONObject p = pet(s); p.put("hushed", p.optLong("touchedAt")); }

    // ---- 畫面要的全部東西 ----
    static JSONObject view(JSONObject s, JSONObject w, long now, ZoneId z) throws JSONException {
        String place = place(s), tod = tod(Instant.ofEpochMilli(now).atZone(z).getHour());
        Mood m = mood(s, now, z);
        JSONArray hours = w == null || !place.equals(w.optString("place")) ? new JSONArray() : w.getJSONArray("hours"), days = hours.length() == 0 ? new JSONArray() : w.getJSONArray("days"), nextHours = new JSONArray(), nextDays = new JSONArray();
        JSONArray cur = null;
        int prob = -1;
        long today = day(now, HOME);
        for (int i = 0; i < hours.length(); i++) {
            JSONArray o = hours.getJSONArray(i);
            long at = o.getLong(0);
            if (at <= now && now - at < 6 * HOUR + 6 * MIN) cur = o;
            if (at + HOUR > now && day(at, HOME) == today) prob = Math.max(prob, o.getInt(3));
            if (at + HOUR > now && nextHours.length() < 24) { int c = agreed(o.getInt(2), o.getInt(3)); ZonedDateTime t = Instant.ofEpochMilli(at).atZone(HOME); nextHours.put(new JSONObject().put("h", t.getHour()).put("kind", kind(c)).put("word", word(c)).put("night", tod(t.getHour()).equals("night")).put("temp", Math.round(o.getDouble(1))).put("prob", o.getInt(3))); }
        }
        JSONObject v = new JSONObject().put("place", place).put("tod", tod).put("date", date(now, z)).put("asleep", m.asleep).put("pose", m.pose).put("talk", talking(s, now)).put("web", page(place));
        for (int i = 0; i < days.length(); i++) {
            JSONObject o = days.getJSONObject(i);
            long d = o.getLong("day");
            if (d < today) continue;
            LocalDate ld = LocalDate.ofEpochDay(d);
            int c = agreed(o.getInt("code"), o.getInt("prob"));
            nextDays.put(new JSONObject().put("name", d == today ? "今天" : d == today + 1 ? "明天" : week(ld)).put("date", ld.getMonthValue() + "/" + ld.getDayOfMonth()).put("kind", kind(c)).put("word", word(c)).put("lo", Math.round(o.getDouble("lo"))).put("hi", Math.round(o.getDouble("hi"))).put("prob", o.getInt("prob")));
        }
        int log = 0;
        JSONObject l = pet(s).optJSONObject("log");
        if (l != null) log = l.optInt("" + day(now, z));
        v.put("seeds", log).put("hours", nextHours).put("days", nextDays);
        String kind = "";
        long temp = 0;
        if (cur != null) {
            int code = agreed(cur.getInt(2), cur.getInt(3));
            kind = kind(code); temp = Math.round(cur.getDouble(1));
            v.put("word", word(code)).put("temp", temp + "°C").put("rain", prob < 0 ? "" : "降雨" + (prob < 100 ? " " : "") + prob + "%").put("cold", temp <= 14).put("chill", temp <= 10).put("hot", temp >= 30);
        } else v.put("word", "天氣還沒來").put("temp", "–").put("rain", "").put("cold", false).put("chill", false).put("hot", false);
        v.put("kind", kind).put("at", w == null || cur == null ? 0 : w.optLong("at")).put("src", w == null ? "" : w.optString("src"));
        List<String> about = new ArrayList<>();
        if (cur != null) {
            for (String q : says(kind, tod)) about.add(q);
            if (prob >= 50 && !kind.equals("rain") && !kind.equals("drizzle") && !kind.equals("storm")) { about.add("等等可能會下雨"); about.add("帶把傘比較安心"); }
            if (temp <= 10) { about.add("毛帽戴好囉"); about.add("好冷，多穿一件"); } else if (temp <= 14) { about.add("圍巾圍好囉"); about.add("手要不要暖一下"); } else if (temp >= 30) { about.add("好熱，多喝水"); about.add("西瓜分你一片"); }
        }
        String[] plain = plain(tod);
        int k = (int) ((m.n + 1) / 2 % 9973);
        String say = m.say != null ? m.say : m.first && cur == null ? "嗨，我是栗子" : !about.isEmpty() && m.n % 2 == 0 ? about.get(k % about.size()) : plain[k % plain.length];
        return v.put("say", say).put("does", m.asleep ? "睡著了" : DOES[m.pose]);
    }

    // ---- 挑圖 ----
    private static boolean wet(String k) { return k.equals("drizzle") || k.equals("rain") || k.equals("storm"); }
    static boolean low(JSONObject v) { return v.optBoolean("asleep") && v.optInt("pose") != 1 || v.optInt("pose") == 11; }
    static String petPic(JSONObject v) {
        String k = v.optString("kind");
        boolean sun = !v.optString("tod").equals("night"), z = v.optBoolean("asleep"), umb = wet(k);
        String g = umb ? k.equals("storm") && !z ? "afraid" : "umb" : k.equals("clear") && sun ? "shades" : k.equals("partly") && sun ? "raised" : k.equals("fog") && !z ? "lamp" : "plain";
        String t = v.optBoolean("chill") || k.equals("snow") ? "h" : v.optBoolean("cold") ? "c" : "n";
        int p = v.optInt("pose");
        if (z) return "k_z" + (p == 1 ? 1 : 0) + "_" + g + "_" + t;
        return "k_" + p + "_" + g + "_" + (v.optBoolean("hot") && !umb && (p == 0 || p == 4) ? "f" : t);
    }
    /** 由下往上疊的圖 */
    static List<String> layers(JSONObject v) {
        List<String> a = new ArrayList<>();
        String tod = v.optString("tod"), k = v.optString("kind"), at = low(v) ? "low" : "up";
        boolean hide = !v.optBoolean("asleep") && v.optInt("pose") == 8;
        a.add("halo_" + tod + "_" + (k.isEmpty() ? "cloud" : k));
        if (!k.isEmpty()) a.add("sky_" + tod + "_" + k);
        a.add("back_" + at); a.add(petPic(v)); a.add(hide ? "front_hide" : "front_" + at);
        if (v.optInt("seeds") > 0) a.add("seeds_" + at + "_" + Math.min(9, v.optInt("seeds")));
        if (v.optBoolean("hot")) a.add("melon_" + at);
        if (v.optBoolean("asleep") && !wet(k)) a.add("zzz_" + at);
        a.add("dish");
        return a;
    }
    /** 日曆紙：晚上深藍、傍晚橘黃、白天有太陽時亮亮的 */
    static String paper(JSONObject v) { String t = v.optString("tod"), k = v.optString("kind"); return !t.equals("day") ? t : k.equals("clear") || k.equals("partly") ? "sunny" : "day"; }
}
