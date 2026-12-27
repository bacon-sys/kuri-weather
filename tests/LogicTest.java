package tw.bacon.kuriweather;

import java.io.File;
import java.time.*;
import java.util.*;
import org.json.*;

public class LogicTest {
    static int ok, all;
    static void T(String n, boolean c) { all++; if (c) ok++; else System.out.println("✗ " + n); }
    static long at(String s) { return LocalDateTime.parse(s).atZone(Logic.HOME).toInstant().toEpochMilli(); }
    static JSONObject reply(String day, double[] t, int[] code, int[] prob) throws Exception {
        JSONArray time = new JSONArray(), a = new JSONArray(), b = new JSONArray(), c = new JSONArray();
        for (int i = 0; i < 48; i++) { time.put(at(day + "T00:00") / 1000 + i * 3600L); a.put(t[i % t.length]); b.put(code[i % code.length]); c.put(prob[i % prob.length]); }
        JSONObject d = new JSONObject().put("time", new JSONArray().put(at(day + "T00:00") / 1000).put(at(day + "T00:00") / 1000 + 86400)).put("temperature_2m_max", new JSONArray().put(24.4).put(20)).put("temperature_2m_min", new JSONArray().put(15.6).put(12)).put("weather_code", new JSONArray().put(61).put(2)).put("precipitation_probability_max", new JSONArray().put(10).put(80));
        return new JSONObject().put("hourly", new JSONObject().put("time", time).put("temperature_2m", a).put("weather_code", b).put("precipitation_probability", c)).put("daily", d);
    }
    static JSONObject w(JSONObject r) throws Exception { return Logic.fromOpenMeteo(r).put("place", "冬山鄉").put("at", 1).put("src", "x"); }
    static JSONObject E(int id, long b, int min, String t) throws Exception { return new JSONObject().put("id", id).put("begin", b).put("end", b + min * 60000L).put("title", t).put("allday", false); }
    static JSONObject A(int id, String d, int days, String t) throws Exception { long b = LocalDate.parse(d).toEpochDay() * 86400000L; return new JSONObject().put("id", id).put("begin", b).put("end", b + days * 86400000L).put("title", t).put("allday", true); }
    static String side(JSONObject s, JSONArray ev, String t, ZoneId z) throws Exception { JSONObject v = Logic.view(s, null, ev, at(t), z), e = v.getJSONObject("ev"); return v.getString("side") + "|" + e.getString("l1") + "|" + e.getString("l2"); }
    public static void main(String[] x) throws Exception {
        ZoneId z = Logic.HOME;
        T("日期", Logic.date(at("2026-12-26T10:00"), z).equals("12月26日 週六") && Logic.date(at("2026-12-27T00:00"), z).equals("12月27日 週日") && Logic.date(at("2026-12-28T00:00"), z).equals("12月28日 週一"));
        T("時段", Logic.tod(5).equals("night") && Logic.tod(6).equals("day") && Logic.tod(16).equals("day") && Logic.tod(17).equals("dusk") && Logic.tod(21).equals("night"));
        T("小睡", !Logic.napping(12, 29) && Logic.napping(12, 30) && !Logic.napping(13, 30) && Logic.napping(15, 45) && !Logic.napping(16, 0) && Logic.napping(3, 0));
        T("氣象署網址", Logic.page("冬山鄉").endsWith("TID=1000208") && Logic.page("大同鄉").endsWith("TID=1000211"));
        // 下雨卻寫 0% 的舊毛病
        T("機率低不畫雨", Logic.agreed(61, 29) == 3 && Logic.agreed(61, 30) == 61 && Logic.agreed(61, -1) == 61 && Logic.agreed(2, 0) == 2);
        int[] code = new int[48], prob = new int[48]; Arrays.fill(code, 3);
        code[15] = 63; prob[15] = 70; prob[10] = 95; // 14–15 點下雨；10 點那筆已經過去
        JSONObject r = w(reply("2026-12-28", new double[] {21.6}, code, prob)), s = new JSONObject();
        JSONObject v = Logic.view(s, r, at("2026-12-28T14:20"), z);
        T("雨量往前移一格", v.getString("kind").equals("rain") && v.getString("rain").equals("降雨 70%") && v.getString("temp").equals("22°C"));
        T("過去的機率不算", Logic.view(s, r, at("2026-12-28T15:20"), z).getString("rain").equals("降雨 0%") && Logic.view(s, r, at("2026-12-28T11:20"), z).getString("rain").equals("降雨 70%"));
        T("每日也一致", v.getJSONArray("days").getJSONObject(0).getString("word").equals("陰天") && v.getJSONArray("days").getJSONObject(1).getString("name").equals("明天"));
        T("沒天氣也有畫面", Logic.view(s, null, at("2026-12-28T10:00"), z).getString("say").equals("嗨，我是栗子"));
        T("換地點不顯示舊的", Logic.view(new JSONObject().put("place", "大同鄉"), r, at("2026-12-28T14:20"), z).getString("kind").isEmpty());
        for (double[] q : new double[][] {{14.4, 1, 0, 0}, {14.6, 0, 0, 0}, {10.4, 1, 1, 0}, {29.5, 0, 0, 1}, {29.4, 0, 0, 0}}) { JSONObject u = Logic.view(s, w(reply("2026-12-28", new double[] {q[0]}, new int[] {0}, new int[] {0})), at("2026-12-28T10:00"), z); T("冷熱 " + q[0], u.getBoolean("cold") == q[1] > 0 && u.getBoolean("chill") == q[2] > 0 && u.getBoolean("hot") == q[3] > 0); }
        // 互動
        long t = at("2026-12-28T10:00");
        Logic.touch(s, "head", t, z); T("摸了會說話", Logic.talking(s, t + 1000) && !Logic.talking(s, t + 60000)); T("一分鐘後要重畫", Logic.nextLook(s, t + 1000, z) == t + 60000);
        Logic.hush(s); T("點對話框收起", !Logic.talking(s, t + 1000));
        s = new JSONObject(); for (int i = 0; i < 8; i++) Logic.touch(s, "belly", t + i * 900, z); T("連摸八下睡著", Logic.mood(s, t + 8000, z).asleep && Logic.mood(s, t + 8000, z).pose == 1);
        Logic.touch(s, "head", t + 8200, z); T("剛睡著不會馬上被吵醒", Logic.mood(s, t + 8300, z).asleep); Logic.touch(s, "head", t + 20000, z); T("再摸就醒", !Logic.mood(s, t + 20001, z).asleep && Logic.mood(s, t + 20001, z).pose == 9);
        s = new JSONObject(); long n = at("2026-12-28T23:00"); T("晚上在睡", Logic.mood(s, n, z).asleep); Logic.touch(s, "head", n, z); T("晚上點了會醒", !Logic.mood(s, n + 1, z).asleep && Logic.mood(s, n + 11 * Logic.MIN, z).asleep);
        s = new JSONObject(); for (int i = 0; i < 5; i++) Logic.feed(s, t + i, z); T("餵五顆鼓臉頰", Logic.mood(s, t + 10, z).pose == 5 && Logic.view(s, null, t + 10, z).getInt("seeds") == 5); T("隔天歸零", Logic.view(s, null, t + 86400000L, z).getInt("seeds") == 0);
        T("半夜要換日期", Logic.nextLook(new JSONObject(), at("2026-12-28T23:59"), z) == at("2026-12-29T00:00"));
        // 自動選地點
        T("在學校", Logic.nearest("冬山鄉", 24.5748, 121.4784).equals("大同鄉") && Logic.nearest("大同鄉", 24.5748, 121.4784).equals("大同鄉"));
        T("在冬山、羅東、宜蘭市", Logic.nearest("大同鄉", 24.634, 121.793).equals("冬山鄉") && Logic.nearest("大同鄉", 24.677, 121.767).equals("冬山鄉") && Logic.nearest("大同鄉", 24.752, 121.758).equals("冬山鄉"));
        T("中間不會跳來跳去", Logic.nearest("冬山鄉", 24.60, 121.635).equals("冬山鄉") && Logic.nearest("大同鄉", 24.60, 121.635).equals("大同鄉"));
        T("去很遠就不換", Logic.nearest("大同鄉", 22.63, 120.30).equals("大同鄉") && Logic.nearest("冬山鄉", 35.17, 136.9).equals("冬山鄉"));
        T("預設是手動", !Logic.auto(new JSONObject()));
        // 行程
        long d0 = at("2026-12-28T00:00"); s = new JSONObject();
        JSONArray ev = new JSONArray().put(E(1, at("2026-12-28T14:00"), 60, "教務會議")).put(E(2, at("2026-12-28T14:20"), 30, "接電話")).put(E(3, at("2026-12-29T09:10"), 45, "")).put(A(4, "2026-12-28", 1, "繳交截止")).put(A(5, "2026-12-20", 30, "很長的假"));
        T("平常看天氣", Logic.view(s, r, ev, at("2026-12-28T13:29"), z).getString("side").equals("weather"));
        T("前 30 分鐘換成行程", side(s, ev, "2026-12-28T13:30", z).equals("event|30 分鐘後 14:00|教務會議") && Logic.nextLook(s, ev, at("2026-12-28T13:20"), z) == at("2026-12-28T13:30"));
        T("每分鐘倒數", side(s, ev, "2026-12-28T13:48", z).startsWith("event|12 分鐘後") && Logic.nextLook(s, ev, at("2026-12-28T13:48"), z) == at("2026-12-28T13:49"));
        T("開始後留 10 分鐘", side(s, ev, "2026-12-28T14:09", z).startsWith("event|已經開始 14:00") && side(s, ev, "2026-12-28T14:10", z).equals("event|10 分鐘後 14:20|接電話"));
        Logic.flip(s, ev, at("2026-12-28T13:40"), z); T("切回天氣後不再跳出", side(s, ev, "2026-12-28T13:41", z).startsWith("weather") && side(s, ev, "2026-12-28T13:49", z).startsWith("weather"));
        T("下一個行程還是會提醒", side(s, ev, "2026-12-28T13:51", z).equals("event|29 分鐘後 14:20|接電話"));
        s = new JSONObject(); Logic.flip(s, ev, at("2026-12-28T10:00"), z); T("點了看行程", side(s, ev, "2026-12-28T10:00", z).equals("event|今天 14:00|教務會議") && Logic.nextLook(s, ev, at("2026-12-28T10:00"), z) == at("2026-12-28T10:01") && side(s, ev, "2026-12-28T10:01", z).startsWith("weather"));
        Logic.flip(s, ev, at("2026-12-28T10:05"), z); Logic.flip(s, ev, at("2026-12-28T10:05") + 5000, z); T("再點就回天氣", side(s, ev, "2026-12-28T10:05", z).startsWith("weather"));
        Logic.flip(s, ev, at("2026-12-28T15:00"), z); T("整天的排在後面", side(s, ev, "2026-12-28T15:00", z).equals("event|今天 整天|繳交截止")); s = new JSONObject(); Logic.flip(s, ev, at("2026-12-29T07:00"), z); T("長假不佔位置、沒名稱", side(s, ev, "2026-12-29T07:00", z).equals("event|今天 09:10|沒寫名稱的行程"));
        s.put("names", false).put("lead", 60); T("關掉名稱、改一小時", side(s, ev, "2026-12-28T13:05", z).equals("event|55 分鐘後 14:00|有行程")); s.put("lead", 0); T("不自動換", side(s, ev, "2026-12-28T13:55", z).startsWith("weather"));
        T("沒允許、沒行程", Logic.view(s, r, null, d0, z).getJSONObject("ev").getString("state").equals("off") && Logic.view(s, r, new JSONArray(), d0, z).getJSONObject("ev").getString("state").equals("none"));
        T("清單", Logic.view(s, r, ev, at("2026-12-28T10:00"), z).getJSONArray("agenda").length() == 5);
        // 下雨通知：14–15 點下雨
        r.put("at", at("2026-12-28T12:10")); s = new JSONObject(); T("沒開不通知", Logic.rainSoon(s, r, at("2026-12-28T12:20"), z) == null); s.put("rain", true);
        T("兩小時內才說", Logic.rainSoon(s, r, at("2026-12-28T11:50"), z) == null && Logic.rainSoon(s, r, at("2026-12-28T12:20"), z).getString("title").equals("大約下午 2 點可能會下雨") && Logic.rainSoon(s, r, at("2026-12-28T12:20"), z).getString("text").equals("冬山鄉 · 降雨機率 70%，記得帶傘"));
        T("正在下就不說", Logic.rainSoon(s, r, at("2026-12-28T14:20"), z) == null); s.put("rained", at("2026-12-28T12:20")); T("說過就不再說", Logic.rainSoon(s, r, at("2026-12-28T12:50"), z) == null);
        T("時間說法", Logic.hour(0).equals("凌晨 0 點") && Logic.hour(12).equals("中午 12 點") && Logic.hour(18).equals("晚上 6 點"));
        // 任何組合都找得到圖
        Set<String> have = new HashSet<>(), miss = new TreeSet<>(); for (String f : new File("android/res/drawable-nodpi").list()) have.add(f.replace(".webp", ""));
        for (String k : "clear partly cloud fog drizzle rain storm snow ".split(" ", -1)) for (String tod : new String[] {"day", "dusk", "night"}) for (int p = 0; p < 12; p++) for (int m = 0; m < 4; m++) for (boolean a : new boolean[] {false, true}) if (!a || p < 2)
            for (String l : Logic.layers(new JSONObject().put("kind", k).put("tod", tod).put("pose", p).put("cold", m == 1 || m == 2).put("chill", m == 2).put("hot", m == 3).put("asleep", a).put("seeds", p + m * 3))) if (!have.contains(l)) miss.add(l);
        for (String k : "clear partly cloud fog drizzle rain storm snow".split(" ")) if (!have.contains("wx_" + k + "_day") || !have.contains("wx_" + k + "_night")) miss.add(k);
        T("缺圖 " + miss, miss.isEmpty());
        // 一整週每分鐘都畫得出來，動作不會超出範圍
        boolean fine = true; s = new JSONObject(); Logic.touch(s, "head", t, z); for (long q = t; q < t + 7 * 86400000L; q += 7 * Logic.MIN) { JSONObject u = Logic.view(s, r, q, z); fine &= u.getString("say").length() > 0 && u.getString("say").length() < 12 && u.getInt("pose") >= 0 && u.getInt("pose") < 12 && Logic.nextLook(s, q, z) > q; } T("一週都正常", fine);
        // 備用來源
        JSONObject met = new JSONObject().put("properties", new JSONObject().put("timeseries", new JSONArray().put(new JSONObject().put("time", "2026-12-28T06:00:00Z").put("data", new JSONObject().put("instant", new JSONObject().put("details", new JSONObject().put("air_temperature", 18.2))).put("next_1_hours", new JSONObject().put("summary", new JSONObject().put("symbol_code", "lightrain")))))));
        v = Logic.view(new JSONObject(), Logic.fromMet(met).put("place", "冬山鄉"), at("2026-12-28T14:30"), z); T("備用來源", v.getString("kind").equals("rain") && v.getString("rain").isEmpty() && v.getString("temp").equals("18°C"));
        System.out.println(ok + "/" + all + " 規則通過"); if (ok < all) System.exit(1);
    }
}
