# 在電腦的瀏覽器看 App 畫面：python3 tests/preview.py 輸出資料夾
import json, sys, time, threading, http.server, functools
from playwright.sync_api import sync_playwright
out = sys.argv[1]; H = functools.partial(http.server.SimpleHTTPRequestHandler, directory='web'); H.log_message = lambda *a: None
s = http.server.ThreadingHTTPServer(('127.0.0.1', 8123), type('Q', (http.server.SimpleHTTPRequestHandler,), {'log_message': lambda *a: None, '__init__': lambda self, *a, **k: http.server.SimpleHTTPRequestHandler.__init__(self, *a, directory='web', **k)})); threading.Thread(target=s.serve_forever, daemon=True).start()
def view(**k):
    hours = [dict(h=(14 + i) % 24, kind=['partly', 'partly', 'cloud', 'rain', 'drizzle'][i % 5], word='多雲時晴', night=(14 + i) % 24 >= 21 or (14 + i) % 24 < 6, temp=22 - i % 7, prob=[0, 10, 20, 70, 40][i % 5]) for i in range(24)]
    days = [dict(name=n, date='', kind=q, word=w, lo=16, hi=23, prob=p) for n, q, w, p in [('今天', 'partly', '多雲時晴', 10), ('明天', 'rain', '下雨', 80), ('週二', 'drizzle', '毛毛雨', 45), ('週三', 'cloud', '陰天', 20), ('週四', 'clear', '晴', 0)]]
    return dict(dict(place='冬山鄉', tod='day', date='12月27日 週日', asleep=False, pose=4, talk=True, web='', seeds=4, hours=hours, days=days, word='多雲時晴', temp='22°C', rain='降雨 10%', cold=False, chill=False, hot=False, kind='partly', at=int(time.time() * 1000) - 600000, src='Open-Meteo', say='風景正好', does='揮手', ev=dict(state='ok'), side='weather', agenda=[dict(when='25 分鐘後 14:00', title='教務會議', id=1, begin=1, end=2), dict(when='明天 整天', title='課程發展委員會期末資料繳交截止', id=2, begin=1, end=2), dict(when='週二 16:00', title='課程討論', id=3, begin=1, end=2)], auto=True, locOk=True, always=False, seenAt=5, names=True, lead=30, rainOn=True, canNotify=True, cals=[dict(id='1', name='Bacon', **{'from': 'bacon@example.com'}, on=True), dict(id='2', name='台灣的節慶假日', **{'from': ''}, on=False)]), **k)
CASES = {'day': view(), 'dusk': view(tod='dusk', kind='clear', word='晴', pose=0, talk=False), 'night': view(tod='night', kind='rain', word='下雨', temp='12°C', cold=True, asleep=True, pose=0, talk=False), 'empty': view(kind='', word='天氣還沒來', temp='–', rain='', hours=[], days=[], at=0, src='', talk=False, ev=dict(state='off'), agenda=[], cals=[], rainOn=False, auto=False)}
with sync_playwright() as p:
    b = p.chromium.launch(); err = []
    for n, v in CASES.items():
        g = b.new_page(viewport={'width': 360, 'height': 780}, device_scale_factor=2); g.on('pageerror', lambda e: err.append(str(e))); g.on('console', lambda m: m.type == 'error' and err.append(m.text))
        g.add_init_script('const V=' + json.dumps(v) + ';window.KuriNative={view:()=>JSON.stringify(V),act:()=>JSON.stringify(V),place(){},fetch(){},web(){},pinned:()=>false,pin:()=>false,bars(){},to:()=>"",askCalendar(){},names(){},lead(){},rain(){},sample(){},calendar(){},open(){},settings(){},auto(){},askAlways(){}}')
        g.goto('http://127.0.0.1:8123/index.html'); g.wait_for_timeout(500); g.screenshot(path=f'{out}/app-{n}.png', full_page=True)
        w = g.evaluate('document.documentElement.scrollWidth'); print(n, '寬', w, '✗ 超出' if w > 360 else '✓')
    print('錯誤', err)
