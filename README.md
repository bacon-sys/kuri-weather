# 栗子天氣

倉鼠栗子住在 Android 主畫面：大大的時間和日期、今天的天氣，栗子隨天氣換裝、隨時間換光線，可以摸、可以餵瓜子。

- `android/`：App 本體。`Logic.java` 是所有規則，`Look.java` 畫小工具的底圖，`Weather.java` 抓天氣。
- `web/`：打開 App 看到的畫面。`kuri.js` 是栗子的畫法。
- `tools/sprites.cjs`：用 `web/kuri.js` 產生小工具要用的去背圖（`android/res/drawable-nodpi`）。改了畫法要重跑。
- `android/build.sh`：打包（不用 Gradle）。
- `tests/`：規則測試、模擬手機的測試。

推到 `main` 就會自動測試。設好 `KURI_WEATHER_KEY` 之後，會把安裝檔放到 Releases。

天氣資料來自 [Open-Meteo](https://open-meteo.com/)（CC BY 4.0），備用 [MET Norway](https://api.met.no/)（CC BY 4.0）。網路只用來抓天氣；選「自動」地點時，位置只在手機裡比對離學校近還是離冬山近，不存檔、不送出。
