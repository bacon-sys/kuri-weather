// 把栗子畫成去背圖，放進 android/res/drawable-nodpi。用法：npm i @napi-rs/canvas，再 node tools/sprites.cjs 字型檔
// 栗子的圖名：k_動作_配件_冷熱；小工具照 Look.java 的規則挑圖。
const { createCanvas, Path2D, GlobalFonts } = require('@napi-rs/canvas'), fs = require('fs'), path = require('path');
globalThis.Path2D = Path2D;
if (!GlobalFonts.registerFromPath(process.argv[2], 'KuriTC')) throw Error('字型');
const { Kuri } = require('../web/kuri.js'), out = path.join(__dirname, '../android/res/drawable-nodpi'), K = 3;
fs.rmSync(out, { recursive: true, force: true }); fs.mkdirSync(out, { recursive: true });
let n = 0, size = 0;
const save = (name, cv, q = 80) => { const b = cv.toBuffer('image/webp', q); fs.writeFileSync(`${out}/${name}.webp`, b); n++; size += b.length; };
const layer = (name, only, d, k = K, q) => { const cv = createCanvas(Kuri.W * k, Kuri.H * k), c = Kuri.pen(cv.getContext('2d'), createCanvas, 'KuriTC'); c.scale(k, k); Kuri.scene(c, { tod: 'day', pose: 0, seeds: 0, ...d }, only); save(name, cv, q); };
const KINDS = ['clear', 'partly', 'cloud', 'fog', 'drizzle', 'rain', 'storm', 'snow'], GEAR = { plain: 'cloud', shades: 'clear', raised: 'partly', lamp: 'fog', umb: 'rain', afraid: 'storm' }, TEMP = { n: {}, c: { cold: true }, h: { cold: true, chill: true } };
for (const [g, kind] of Object.entries(GEAR)) for (const [t, o] of Object.entries(TEMP)) for (let p = 0; p < 12; p++) layer(`k_${p}_${g}_${t}`, 'pet', { kind, pose: p, ...o });
for (const g of ['plain', 'shades', 'raised', 'lamp']) for (const p of [0, 4]) layer(`k_${p}_${g}_f`, 'pet', { kind: GEAR[g], pose: p, hot: true });
for (const g of ['plain', 'shades', 'raised', 'umb']) for (const [t, o] of Object.entries(TEMP)) for (const p of [0, 1]) layer(`k_z${p}_${g}_${t}`, 'pet', { kind: GEAR[g], tod: 'day', asleep: true, pose: p, ...o });
const up = { kind: 'cloud', pose: 0 }, low = { kind: 'cloud', pose: 11 };
layer('back_up', 'back', up); layer('back_low', 'back', low); layer('front_up', 'front', up); layer('front_low', 'front', low); layer('front_hide', 'front', { kind: 'cloud', pose: 8 });
for (let i = 1; i < 10; i++) { layer(`seeds_up_${i}`, 'seeds', { ...up, seeds: i }); layer(`seeds_low_${i}`, 'seeds', { ...low, seeds: i }); }
layer('melon_up', 'melon', { ...up, hot: true }); layer('melon_low', 'melon', { ...low, hot: true });
layer('zzz_up', 'zzz', { ...up, asleep: true, pose: 1 }); layer('zzz_low', 'zzz', { ...low, asleep: true });
layer('dish', 'dish', up, K, 90);
for (const tod of ['day', 'dusk', 'night']) for (const kind of KINDS) { layer(`halo_${tod}_${kind}`, 'halo', { kind, tod }, 1.5, 92); layer(`sky_${tod}_${kind}`, 'sky', { kind, tod }, K, 88); }
for (const kind of KINDS) for (const night of [false, true]) { const cv = createCanvas(80, 80), c = Kuri.pen(cv.getContext('2d'), createCanvas, 'KuriTC'); c.scale(3.6, 3.6); c.translate(1.1, 1.1); Kuri.wx(c, kind, 0, 0, 20, night); save(`wx_${kind}_${night ? 'night' : 'day'}`, cv, 92); }
{ const cv = createCanvas(432, 432), c = Kuri.pen(cv.getContext('2d'), createCanvas, 'KuriTC'); c.translate(216, 222); c.scale(2.05, 2.05); c.translate(-90, -88); for (const l of ['back', 'pet', 'front']) Kuri.scene(c, { kind: 'partly', tod: 'day', pose: 0, seeds: 0 }, l); save('icon_kuri', cv, 88); }
console.log(n, '張，共', Math.round(size / 1024), 'KB');
