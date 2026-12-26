# 在模擬手機上實際操作：抓真的天氣、看各時段和天氣的樣子、摸栗子、換日、加到主畫面
import subprocess as sp, re, time, json, os, datetime as dt, xml.etree.ElementTree as ET
os.makedirs('shots', exist_ok=True); log = []; ok = all_ = 0; P = 'tw.bacon.kuriweather'
def sh(c, t=60):
    try: return sp.run(['adb', 'shell', c], capture_output=True, text=True, timeout=t).stdout.strip()
    except sp.TimeoutExpired: return ''
def say(*a): print(*a, flush=True); log.append(' '.join(map(str, a)))
def T(n, c, more=''):
    global ok, all_; all_ += 1; ok += bool(c); say('✓' if c else '✗', n, '' if c else more)
def shot(n, w=1.2): time.sleep(w); open(f'shots/{n}.png', 'wb').write(sp.run(['adb', 'exec-out', 'screencap', '-p'], capture_output=True, timeout=60).stdout)
def nodes():
    for _ in range(4):
        sh('uiautomator dump /sdcard/u.xml'); x = sp.run(['adb', 'exec-out', 'cat', '/sdcard/u.xml'], capture_output=True).stdout
        try: return list(ET.fromstring(x).iter('node'))
        except ET.ParseError: time.sleep(1)
    return []
def find(t, tries=6):
    for _ in range(tries):
        for n in nodes():
            if re.search(t, n.get('text') or '') or re.search(t, n.get('content-desc') or ''):
                a, b, c, d = map(int, re.findall(r'\d+', n.get('bounds')))
                if c > a and d > b: return (a + c) // 2, (b + d) // 2
        time.sleep(1)
def tap(t, tries=6):
    p = find(t, tries)
    if not p: say('  找不到', t); return False
    sh(f'input tap {p[0]} {p[1]}'); time.sleep(1); return True
def read(f):
    try: return json.loads(sh(f'cat /data/data/{P}/files/{f}.json'))
    except Exception: return {}
def pick(t):  # 捲到看得到的地方才按
    for _ in range(9):
        p = find(t, 1)
        if p and p[1] < 2150: sh(f'input tap {p[0]} {p[1]}'); time.sleep(1); return True
        sh('input swipe 500 1500 500 1000 400'); time.sleep(.7)
    return False
def setclock(t): sh(f"date {t:%m%d%H%M%Y.%S}"); time.sleep(1.5)
def widgets(): sh('am start -W -n t.host/.Main'); time.sleep(3)
def look(): sh(f'am broadcast -a {P}.LOOK -n {P}/.Events'); time.sleep(1.5)
def weather(day, code, temp, prob):
    t0 = int(dt.datetime(*day, tzinfo=dt.timezone(dt.timedelta(hours=8))).timestamp() * 1000)
    w = dict(place='冬山鄉', src='測試', at=int(sh('date +%s')) * 1000, hours=[[t0 + i * 3600000, temp, code, prob] for i in range(-3, 60)], days=[dict(day=int(t0 / 86400000 + 1 / 3) + i, hi=temp + 3, lo=temp - 4, code=code, prob=prob) for i in range(4)])
    open('w.json', 'w').write(json.dumps(w)); sp.run(['adb', 'push', 'w.json', '/data/local/tmp/w.json'], capture_output=True); sh(f'cat /data/local/tmp/w.json > /data/data/{P}/files/weather.json')

sp.run(['adb', 'root']); time.sleep(4); sp.run(['adb', 'wait-for-device'])
for c in ['setprop persist.sys.timezone Asia/Taipei', 'service call alarm 3 s16 Asia/Taipei', 'settings put global hide_error_dialogs 1', 'settings put global window_animation_scale 0', 'settings put global transition_animation_scale 0', 'settings put system time_12_24 24', 'settings put secure immersive_mode_confirmations confirmed']: sh(c)
time.sleep(75); sh('logcat -G 16M'); sh('logcat -b all -c')  # 剛開機時系統元件會重啟，等它安定
print(sp.run(['adb', 'install', '-r', 'android/out/kuri-weather.apk'], capture_output=True, text=True))
print(sp.run(['adb', 'install', '-r', 'tests/host/host.apk'], capture_output=True, text=True)); sh('appwidget grantbind --package t.host --user 0')
sh(f'am start -W -n {P}/.MainActivity'); time.sleep(10); w = read('weather'); T('抓到真的天氣', len(w.get('hours', [])) > 40, str(w)[:200]); say('  來源', w.get('src'), '現在', str(w.get('hours', [])[:2])); shot('01-app')
T('換成大同鄉', pick('^大同鄉')); time.sleep(6); w = read('weather'); T('大同鄉的天氣', w.get('place') == '大同鄉', w.get('place')); shot('02-place')
shot('03-app-more'); pick('^冬山鄉$'); time.sleep(5)
# 之後用固定的天氣，關掉網路
sh('svc wifi disable'); sh('svc data disable'); sh('settings put global auto_time 0'); time.sleep(3)
widgets(); T('小工具放得上去', find('摸栗子的頭', 4)); shot('04-widgets')
S = [('day-clear', (10, 30), 0, 24, 0), ('day-partly', (10, 30), 2, 22, 10), ('day-cloud', (10, 30), 3, 18, 20), ('day-rain', (10, 30), 63, 13, 80), ('day-hot', (10, 30), 0, 33, 0), ('dusk-clear', (17, 40), 0, 20, 0), ('dusk-cloud', (17, 40), 3, 17, 20), ('dusk-storm', (17, 40), 95, 21, 90), ('night-clear', (22, 15), 0, 9, 0), ('night-rain', (22, 15), 61, 12, 100)]
for i, (n, (h, m), code, temp, prob) in enumerate(S):
    setclock(dt.datetime(2026, 12, 28, h, m)); weather((2026, 12, 28), code, temp, prob); look(); T('畫面 ' + n, find(re.escape(f'{temp}°C'), 3)); shot(f'10-{i}-{n}')
# 互動
setclock(dt.datetime(2026, 12, 28, 10, 30)); weather((2026, 12, 28), 2, 22, 10); look()
T('摸頭', tap('摸栗子的頭')); T('出現對話框', find('收起對話', 3)); shot('20-talk'); T('點對話框收起', tap('收起對話') and find('看冬山鄉的氣象署預報', 3))
T('搔肚子', tap('搔栗子的肚子')); shot('21-belly'); T('餵瓜子', tap('餵栗子一顆瓜子') and find('今天吃了 1 顆', 3)); shot('22-feed')
p = find('摸栗子的頭'); [sh(f'input tap {p[0]} {p[1]}') for _ in range(9)]; T('連摸會睡著', find('栗子睡著了', 3), read('state').get('pet')); shot('23-doze')
time.sleep(62); T('一分鐘後自己變回天氣', find('看冬山鄉的氣象署預報', 3)); shot('24-back')
# 不碰它，自己換時段、換日
def drift(n, a, wait, want):
    setclock(a); weather((2026, 12, 28), 2, 20, 10); look(); time.sleep(wait); T(n, find(want, 4), [x.get('text') for x in nodes() if x.get('text')][:8]); shot('25-' + n)
drift('自己換到傍晚', dt.datetime(2026, 12, 28, 16, 59, 50), 14, '17:00'); drift('自己換日期', dt.datetime(2026, 12, 28, 23, 59, 50), 14, '12月29日 週二')
# 點木牌、點時鐘
setclock(dt.datetime(2026, 12, 29, 9, 10)); look(); widgets(); sh('logcat -c'); T('點木牌', tap('氣象署預報')); time.sleep(4); a = sh("logcat -d | grep -E 'START u0.*VIEW.*cwa' | head -3"); T('打開氣象署', 'cwa.gov.tw' in a, a); shot('30-cwa')
widgets(); T('點時鐘開 App', tap('打開栗子天氣')); time.sleep(3); T('App 在前面', P in sh('dumpsys activity activities | grep -m1 ResumedActivity')); shot('31-app')
# 加到真正的主畫面
sh(f'am force-stop t.host'); sh('pm uninstall t.host'); sh(f'am force-stop {P}'); sh(f'am start -W -n {P}/.MainActivity'); time.sleep(4)
T('按加到主畫面', pick('^把栗子放到主畫面$')); time.sleep(2); shot('32-pin'); T('確認加入', tap('Add to home|Add automatically|加到|新增', 4)); time.sleep(3); sh('input keyevent 3'); shot('33-home', 3)
sh('am broadcast -a android.intent.action.BOOT_COMPLETED -n %s/.Events' % P); time.sleep(2); T('重開機後排好更新', 'LOOK' in sh(f"dumpsys alarm | grep {P}") and P in sh('dumpsys jobscheduler | grep -m3 kuriweather'))
c = sh("logcat -d | grep -E 'Process: tw.bacon|ANR in tw.bacon|chromium.*(ERROR:CONSOLE|Uncaught)|E Kuri|maximum bitmap' | head -20"); T('沒有當機或錯誤訊息', not c, c); c = sh('logcat -b crash -d | grep -i bacon | head'); T('當機紀錄是空的', not c, c)
say(f'{ok}/{all_} 通過'); open('shots/log.txt', 'w').write('\n'.join(log))
