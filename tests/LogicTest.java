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
