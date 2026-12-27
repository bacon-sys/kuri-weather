// App 畫面。規則都在 Logic.java，這裡只把 KuriNative.view() 給的東西畫出來。
const N = window.KuriNative, $ = q => document.querySelector(q), GREY = ['cloud', 'fog', 'drizzle', 'rain', 'storm', 'snow'];
let v = null, drawn = '';
const make = (w, h) => Object.assign(document.createElement('canvas'), { width: w, height: h });
function paint() {
  const key = JSON.stringify([v.kind, v.tod, v.pose, v.asleep, Math.min(9, v.seeds), v.cold, v.chill, v.hot]); if (key === drawn) return; drawn = key;
  const cv = $('#kuri'), k = Math.min(3, (window.devicePixelRatio || 2) * cv.clientWidth / Kuri.W) || 3; cv.width = Kuri.W * k; cv.height = Kuri.H * k;
  const c = Kuri.pen(cv.getContext('2d'), make, 'sans-serif'); c.scale(k, k);
  for (const layer of ['sky', 'back', 'pet', 'front', 'seeds', 'melon', 'zzz', 'dish']) if (v.kind || layer !== 'sky') Kuri.scene(c, { ...v, kind: v.kind || 'cloud' }, layer);
  cv.setAttribute('aria-label', '栗子' + v.does);
}
const icon = (kind, night) => { const cv = make(108, 108), c = Kuri.pen(cv.getContext('2d'), make, 'sans-serif'); c.scale(4.9, 4.9); c.translate(1, 1); Kuri.wx(c, kind, 0, 0, 20, night); return cv; };
const el = (tag, text, cls) => { const e = document.createElement(tag); if (text != null) e.textContent = text; if (cls) e.className = cls; return e; };
const ago = at => { const m = Math.round((Date.now() - at) / 60000); return m < 1 ? '剛剛更新' : m < 60 ? `${m} 分鐘前更新` : m < 1440 ? `${Math.floor(m / 60)} 小時前更新` : '超過一天沒更新'; };
function show(next) {
  v = next;
  const grey = GREY.includes(v.kind), hero = $('#hero'); hero.className = v.tod + (grey ? ' grey' : '');
  N.bars({ day: grey ? '#b7c8cd' : '#bfe3ee', dusk: grey ? '#c08d7c' : '#e99a72', night: '#1b2850' }[v.tod], v.tod !== 'night');
  $('#date').textContent = v.date; $('#temp').textContent = v.kind ? v.temp : '–'; $('#where').textContent = `${v.place} · ${v.word}`;
  const today = v.days.find(d => d.name === '今天'); $('#range').textContent = [today && `${today.lo}–${today.hi}°`, v.rain].filter(Boolean).join('　');
  $('#say').hidden = !v.talk; $('#say').textContent = v.say; paint();
  $('#hoursBox').hidden = $('#daysBox').hidden = !v.kind;
  $('#hours').replaceChildren(...v.hours.map((o, i) => { const li = el('li', i ? `${o.h} 點` : '現在'); const cv = icon(o.kind, o.night); cv.setAttribute('role', 'img'); cv.setAttribute('aria-label', o.word); li.append(cv, el('b', o.temp + '°'), el('span', o.prob < 0 ? '' : o.prob + '%', o.prob >= 30 ? 'wet' : '')); return li; }));
  $('#days').replaceChildren(...v.days.map(o => { const li = el('li'), r = el('span', `${o.lo}–${o.hi}°`, 'r'); if (o.prob >= 0) r.append(el('small', `雨 ${o.prob}%`, o.prob >= 30 ? 'wet' : '')); li.append(el('b', o.name), icon(o.kind, false), el('span', o.word), r); return li; }));
  document.querySelectorAll('[data-place]').forEach(b => b.setAttribute('aria-checked', !v.auto && b.dataset.place === v.place));
  $('#fresh').textContent = v.at ? `${ago(v.at)}，來源 ${v.src}` : '還沒有抓到天氣，請確認手機有連上網路';
  setup();
  const on = N.pinned(); $('#pin').hidden = on; $('#pinNote').textContent = on ? '栗子已經在主畫面了' : '也可以長按主畫面 → 小工具 → 栗子天氣';
}
const ask = { cal: false, rain: false, loc: false, always: false }; // 被手機擋下來時，改成帶去手機設定
function setup() {
  const off = v.ev.state === 'off';
  $('#askCal').hidden = !off; $('#askCal').textContent = ask.cal ? '到手機設定打開「日曆」權限' : '讓栗子看行程'; $('#calSet').hidden = off;
  $('#agendaNote').textContent = off ? '栗子只會看手機日曆，不會改，也不會傳到別的地方。Google 日曆要先同步到這支手機。' : v.agenda.length ? '' : '接下來 7 天沒有行程。'; $('#agendaNote').hidden = !$('#agendaNote').textContent;
  $('#agenda').replaceChildren(...v.agenda.map(o => { const li = el('li'), b = el('button'); b.append(el('i', o.when), el('span', o.title)); b.onclick = () => N.open('' + o.id, '' + o.begin, '' + o.end); li.append(b); return li; }));
  $('#names').checked = v.names; document.querySelectorAll('[data-lead]').forEach(b => b.setAttribute('aria-checked', +b.dataset.lead === v.lead));
  $('#auto').setAttribute('aria-checked', v.auto); $('#always').hidden = !v.auto || (v.locOk && v.always);
  $('#always').textContent = v.locOk && !ask.always ? '讓主畫面也能自動換' : '到手機設定打開「位置」權限';
  $('#autoNote').textContent = v.auto ? !v.locOk ? '位置權限被關掉了，先顯示' + v.place + '。' : `現在顯示${v.place}。` + (v.seenAt ? '' : '還沒找到手機的位置，請確認手機的「位置」有打開。') + (v.always ? '主畫面大約每半小時看一次位置。' : '目前要打開 App 才會換。按下面的按鈕，選「一律允許」，主畫面就會自己換。') : ask.loc ? '位置權限被手機擋住了。再按一次「自動」，會帶你到手機設定打開。' : '選「自動」時，位置只在手機裡比對，不會傳出去。';
  const cals = JSON.stringify(v.cals); if ($('#cals').dataset.now !== cals) { $('#cals').dataset.now = cals; $('#cals').replaceChildren(...v.cals.map(o => { const l = el('label', null, 'row'), s = el('span', o.name), i = el('input'); if (o.from) s.append(el('small', o.from)); i.type = 'checkbox'; i.setAttribute('role', 'switch'); i.checked = o.on; i.onchange = () => { N.calendar(o.id, i.checked); reload(); }; l.append(s, i); return l; })); if (!v.cals.length) $('#cals').append(el('p', '手機裡還沒有日曆。', 'note')); }
  $('#rain').checked = v.rainOn && v.canNotify; $('#sample').hidden = !$('#rain').checked;
  $('#rainNote').textContent = ask.rain ? '通知被手機擋住了。請到手機設定 → 應用程式 → 栗子天氣 → 通知，打開後再試一次。' : '手機省電時可能會晚一點通知，出門前還是看一下天氣。';
}
window.kuriAnswer = (what, ok) => { ask[what] = !ok; setup(); if (what === 'rain' && !ok) N.settings(); };
$('#auto').onclick = () => ask.loc && !v.locOk ? N.settings() : N.auto();
$('#always').onclick = () => !v.locOk || ask.always ? N.settings() : N.askAlways();
$('#askCal').onclick = () => ask.cal ? N.settings() : N.askCalendar();
$('#names').onchange = e => { N.names(e.target.checked); reload(); };
document.querySelectorAll('[data-lead]').forEach(b => b.onclick = () => { N.lead(+b.dataset.lead); reload(); });
$('#rain').onchange = e => { N.rain(e.target.checked); if (!e.target.checked) reload(); };
$('#sample').onclick = () => N.sample();
const reload = () => show(JSON.parse(N.view()));
window.kuriReload = reload;
window.kuriFetched = ok => { $('#fetch').textContent = '現在更新'; reload(); if (!ok) $('#fresh').textContent = '抓不到天氣，請確認手機有連上網路。' + (v.at ? '畫面上是' + ago(v.at).replace('更新', '') + '的預報。' : ''); };
for (const what of ['head', 'belly', 'feed']) $('#' + what).onclick = () => show(JSON.parse(N.act(what)));
$('#say').onclick = () => show(JSON.parse(N.act('hush')));
document.querySelectorAll('[data-place]').forEach(b => b.onclick = () => { if (v.auto || b.dataset.place !== v.place) { N.place(b.dataset.place); reload(); $('#fresh').textContent = '正在抓天氣…'; } });
$('#fetch').onclick = () => { $('#fetch').textContent = '更新中…'; N.fetch(); };
$('#cwa').onclick = () => N.web();
$('#pin').onclick = () => { if (!N.pin()) $('#pinNote').textContent = '這支手機不能從這裡加。請長按主畫面 → 小工具 → 栗子天氣'; };
setInterval(reload, 15000);
reload();
const jump = () => { const t = N.to(); if (t) requestAnimationFrame(() => document.getElementById(t)?.scrollIntoView()); };
jump(); document.addEventListener('visibilitychange', () => document.hidden || jump());
