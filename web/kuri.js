// 栗子的畫法。App 畫面直接用它畫，小工具用的去背圖也由它產生（tools/sprites.cjs）。
// 座標：一格 180×185 的舞台，栗子坐在正中間。外觀照家裡的栗子：淺棕杏色、灰耳朵、粉紅鼻子，沒有白色。
(function (root) {
const INK = '#3B2514';
const RAMP = [[128, 82, 46], [172, 118, 72], [208, 157, 106], [230, 189, 141], [241, 209, 167], [248, 224, 188]];
const clamp = (v, a = 0, b = 1) => Math.max(a, Math.min(b, v));
const ramp = t => { const p = clamp(t) * (RAMP.length - 1), i = Math.min(RAMP.length - 2, Math.floor(p)), f = p - i; return 'rgb(' + RAMP[i].map((v, k) => Math.round(v + (RAMP[i + 1][k] - v) * f)).join(',') + ')'; };
const ell = (c, x, y, a, b, r = 0) => { c.beginPath(); c.ellipse(x, y, a, b, r, 0, 7); };
const rad = (c, a, ...stops) => grad(c.createRadialGradient(...a), ...stops), lin = (c, a, ...stops) => grad(c.createLinearGradient(...a), ...stops);
const grad = (g, ...stops) => { stops.forEach(([at, col]) => g.addColorStop(at, col)); return g; };

function fur(c, { x, y, rx, ry, rot = 0, n, len = 8, lift = 0, dir, lw = 1.1, fluff = 1.02 }) {
 c.save(); c.translate(x, y); c.rotate(rot);
 c.fillStyle = rad(c, [-rx * .35, -ry * .5, 2, 0, 0, Math.max(rx, ry) * 1.15], [0, ramp(.86 + lift)], [.55, ramp(.68 + lift)], [1, ramp(.4 + lift)]);
 ell(c, 0, 0, rx, ry); c.fill();
 const T = 12, tones = Array.from({ length: T }, () => new Path2D());
 for (let i = 0; i < n; i++) {
  const a = c.random() * 6.2832, r = Math.sqrt(c.random()) * fluff, u = Math.cos(a) * r, v = Math.sin(a) * r;
  const l = .7 - .13 * u - .2 * v - .3 * r ** 5 + lift + (c.random() - .5) * .3;
  const g = dir(u, v) + (c.random() - .5) * .55, k = len * (.65 + c.random() * .7), px = u * rx, py = v * ry, b = (c.random() - .5) * 2.4;
  const p = tones[Math.floor(clamp(l, 0, .999) * T)];
  p.moveTo(px, py); p.quadraticCurveTo(px + Math.cos(g) * k * .5 - Math.sin(g) * b, py + Math.sin(g) * k * .5 + Math.cos(g) * b, px + Math.cos(g) * k, py + Math.sin(g) * k);
 }
 c.lineCap = 'round'; c.lineWidth = lw; c.globalAlpha = .8;
 tones.forEach((p, i) => { c.strokeStyle = ramp((i + .5) / T); c.stroke(p); });
 c.restore();
}
const out = (u, v) => Math.atan2(v + .25, u), down = (u, v) => 1.57 - u * .7;

function ear(c, x, y, r, side) {
 c.save(); c.translate(x, y); c.rotate(side * .42);
 c.fillStyle = lin(c, [0, -r, 0, r], [0, '#A79C98'], [1, '#7D716D']); ell(c, 0, 0, r * .92, r * 1.08); c.fill();
 c.fillStyle = rad(c, [0, r * .2, 1, 0, r * .2, r], [0, '#B98F86'], [.7, '#A9908A'], [1, '#8E827E']); ell(c, side * -1, r * .16, r * .62, r * .78); c.fill();
 c.strokeStyle = 'rgba(196,182,174,.7)'; c.lineWidth = 1.2; c.beginPath(); c.arc(0, 0, r * .9, 3.6, 5.6); c.stroke();
 c.restore();
}
function eye(c, x, y, r) {
 c.fillStyle = 'rgba(120,76,42,.55)'; ell(c, x, y + .6, r * 1.24, r * 1.2); c.fill();
 c.fillStyle = rad(c, [x - r * .2, y + r * .45, 0, x, y, r], [0, '#5A3522'], [.55, '#23130C'], [1, '#120906']); ell(c, x, y, r, r * 1.03); c.fill();
 c.fillStyle = '#FBEBD2'; ell(c, x - r * .34, y - r * .4, r * .3, r * .26); c.fill();
 c.fillStyle = 'rgba(251,235,210,.45)'; ell(c, x + r * .36, y + r * .42, r * .15, r * .13); c.fill();
}
function shut(c, x, y, r, up) {
 c.strokeStyle = '#3A2114'; c.lineWidth = 2.6; c.lineCap = 'round'; c.beginPath();
 if (up) c.arc(x, y + r * .5, r, 3.5, 5.92); else c.arc(x, y - r * .5, r, .36, 2.78);
 c.stroke();
}
function hand(c, x, y, r, a) {
 c.save(); c.translate(x, y); c.rotate(a);
 c.fillStyle = '#D98F80'; for (let i = 0; i < 4; i++) { ell(c, (i - 1.5) * r * .5, r * .72, r * .23, r * .5, (1.5 - i) * .16); c.fill(); }
 c.fillStyle = rad(c, [-r * .3, -r * .3, 0, 0, 0, r * 1.1], [0, '#F4BFAF'], [1, '#DE9A8A']); ell(c, 0, 0, r, r * .78); c.fill();
 c.restore();
}
function seed(c, x, y, s, a) {
 c.save(); c.translate(x, y); c.rotate(a); c.scale(s, s);
 const p = new Path2D('M0 -11 C5 -5 6.4 3 4.4 7.6 C3 11 -3 11 -4.4 7.6 C-6.4 3 -5 -5 0 -11 Z');
 c.fillStyle = '#3B332E'; c.fill(p); c.save(); c.clip(p);
 c.strokeStyle = '#E8DCC4'; c.lineWidth = 1.3; c.beginPath(); c.moveTo(0, -11); c.quadraticCurveTo(-5.5, 0, -3, 11); c.moveTo(0, -11); c.lineTo(.4, 11); c.moveTo(0, -11); c.quadraticCurveTo(5.8, 0, 3.6, 11); c.stroke();
 c.restore(); c.strokeStyle = 'rgba(30,20,12,.6)'; c.lineWidth = .7; c.stroke(p); c.restore();
}
function whiskers(c) {
 c.strokeStyle = 'rgba(112,78,50,.55)'; c.lineWidth = .9; c.beginPath();
 for (const s of [-1, 1]) for (let i = 0; i < 4; i++) { c.moveTo(s * 15, 6 + i * 3); c.quadraticCurveTo(s * 44, -2 + i * 7, s * (68 - i * 3), 4 + i * 11); }
 c.stroke();
}
function muzzle(c, chew) {
 fur(c, { x: 0, y: 11, rx: 24, ry: 15, n: 240, len: 6, lift: .2, dir: (u, v) => Math.atan2(v + .5, u * 1.4) });
 c.strokeStyle = '#7C4A33'; c.lineWidth = 1.9; c.lineCap = 'round'; c.beginPath(); c.moveTo(0, 6); c.lineTo(0, 12); c.moveTo(-9, 14); c.quadraticCurveTo(-4, 18, 0, 12); c.quadraticCurveTo(4, 18, 9, 14); c.stroke();
 if (chew) { c.fillStyle = '#8C4A40'; ell(c, 0, 18, 4, 3); c.fill(); }
 c.fillStyle = rad(c, [-1.5, -1, 0, 0, 1, 8], [0, '#F9B9B2'], [.6, '#E98D8A'], [1, '#C66A68']);
 c.beginPath(); c.moveTo(-6.5, -1); c.quadraticCurveTo(0, -5, 6.5, -1); c.quadraticCurveTo(5, 5, 0, 7); c.quadraticCurveTo(-5, 5, -6.5, -1); c.fill();
 whiskers(c);
}
// What it wears goes by the weather: umbrella, sunglasses, scarf, wool hat, head lamp
const gearOf = d => { const sun = d.tod !== 'night'; return { umbrella: ['drizzle', 'rain', 'storm'].includes(d.kind), shades: d.kind === 'clear' && sun, raised: d.kind === 'partly' && sun, hat: d.kind === 'snow' || !!d.chill, lamp: d.kind === 'fog', scarf: !!d.cold || d.kind === 'snow', hot: !!d.hot, afraid: d.kind === 'storm' && !d.asleep }; };
function shades(c) {
 c.save(); c.lineCap = 'round'; c.strokeStyle = '#1C1F24'; c.lineWidth = 4;
 c.beginPath(); c.moveTo(-47, -15); c.lineTo(-57, -20); c.moveTo(47, -15); c.lineTo(57, -20); c.stroke();
 c.lineWidth = 4.4; c.beginPath(); c.moveTo(-9, -13); c.quadraticCurveTo(0, -18, 9, -13); c.stroke();
 for (const k of [-1, 1]) {
  c.save(); c.scale(k, 1); const lens = new Path2D('M7 -19 C18 -23 38 -23 49 -19 C51 -6 45 9 30 9 C15 9 7 -2 7 -19 Z');
  c.fillStyle = lin(c, [0, -22, 0, 10], [0, '#15181D'], [1, '#4A5563']); c.fill(lens); c.strokeStyle = '#101216'; c.lineWidth = 2.6; c.stroke(lens); c.restore();
  c.save(); c.translate(k * 28, -7); c.strokeStyle = 'rgba(226,238,246,.75)'; c.lineWidth = 3.2; c.beginPath(); c.moveTo(-12, 2); c.lineTo(-3, -9); c.stroke(); c.lineWidth = 1.8; c.beginPath(); c.moveTo(-5, 3); c.lineTo(2, -6); c.stroke(); c.restore();
 }
 c.restore();
}
function hat(c) {
 const dome = new Path2D('M-37 -38 C-38 -66 -20 -80 0 -80 C20 -80 38 -66 37 -38 Z'); c.fillStyle = lin(c, [-37, 0, 37, 0], [0, '#C9503C'], [.4, '#D2604A'], [1, '#93301F']); c.fill(dome);
 c.save(); c.clip(dome); c.strokeStyle = 'rgba(110,30,18,.4)'; c.lineWidth = 1.6; c.beginPath(); for (let i = -4; i < 5; i++) { c.moveTo(i * 9, -38); c.quadraticCurveTo(i * 8, -64, i * 2, -82); } c.stroke(); c.fillStyle = '#F2DDB4'; c.fillRect(-40, -58, 80, 5); c.restore();
 c.fillStyle = '#F2DDB4'; c.beginPath(); c.roundRect(-41, -46, 82, 13, 6); c.fill(); c.strokeStyle = 'rgba(150,110,60,.5)'; c.lineWidth = 1.4; c.beginPath(); for (let i = -7; i < 8; i++) { c.moveTo(i * 5.4, -45); c.lineTo(i * 5.4, -34); } c.stroke();
 fur(c, { x: 0, y: -85, rx: 10, ry: 10, n: 110, len: 5, lift: .25, dir: out });
}
function lamp(c) {
 c.strokeStyle = '#3E6A8C'; c.lineWidth = 8; c.beginPath(); c.moveTo(-52, -28); c.quadraticCurveTo(0, -52, 52, -28); c.stroke(); c.strokeStyle = 'rgba(220,236,246,.6)'; c.lineWidth = 1.4; c.beginPath(); c.moveTo(-52, -29); c.quadraticCurveTo(0, -53, 52, -29); c.stroke();
 c.fillStyle = rad(c, [0, -43, 4, 0, -43, 33], [0, 'rgba(255,240,176,.85)'], [.4, 'rgba(255,236,170,.34)'], [1, 'rgba(255,236,170,0)']); ell(c, 0, -43, 33, 33); c.fill();
 c.fillStyle = '#2C3138'; ell(c, 0, -43, 13, 12); c.fill(); c.fillStyle = rad(c, [-2, -45, 1, 0, -43, 9.5], [0, '#FFFBE4'], [1, '#FFD968']); ell(c, 0, -43, 9.5, 9); c.fill();
}
function scarf(c) {
 const RED = '#B4432F', band = new Path2D('M-57 -86 C-40 -62 40 -62 57 -86 C62 -74 60 -66 54 -62 C34 -44 -34 -44 -54 -62 C-60 -66 -62 -74 -57 -86 Z');
 const tail = new Path2D('M-34 -60 L-14 -55 L-19 -20 L-41 -24 Z');
 for (const q of [band, tail]) { c.fillStyle = RED; c.fill(q); c.save(); c.clip(q); c.strokeStyle = '#F0D6A6'; c.lineWidth = 5; c.beginPath(); if (q === band) for (let i = -3; i < 4; i++) { c.moveTo(i * 17 - 3, -92); c.lineTo(i * 15 + 3, -40); } else { c.moveTo(-44, -45); c.lineTo(-10, -39); c.moveTo(-44, -33); c.lineTo(-10, -27); } c.stroke(); c.strokeStyle = 'rgba(80,20,10,.28)'; c.lineWidth = 1; c.beginPath(); for (let i = 0; i < 9; i++) { c.moveTo(-60, -90 + i * 8); c.lineTo(60, -86 + i * 8); } c.stroke(); c.restore(); c.strokeStyle = 'rgba(90,28,14,.55)'; c.lineWidth = 1.3; c.stroke(q); }
 c.strokeStyle = '#F0D6A6'; c.lineWidth = 1.8; c.lineCap = 'round'; c.beginPath(); for (let i = 0; i < 6; i++) { c.moveTo(-40 + i * 4, -23 + i * .7); c.lineTo(-41 + i * 4, -16 + i * .7); } c.stroke();
}
// The umbrella in 2 parts, so that the head stands between them. (x, y) is its tip, r its lean, l the length of the stick.
function stick(c, x, y, r, l, hook) {
 c.save(); c.translate(x, y); c.rotate(r); c.lineCap = 'round'; const path = () => { c.beginPath(); c.moveTo(0, 0); c.lineTo(0, l); if (hook) c.arc(-8, l, 8, 0, 3.0); };
 c.strokeStyle = '#4A2C16'; c.lineWidth = 6; path(); c.stroke(); c.strokeStyle = '#A9713F'; c.lineWidth = 3.2; path(); c.stroke(); c.restore();
}
function canopy(c, x, y, r) {
 c.save(); c.translate(x, y); c.rotate(r);
 const X = [-92, -58, -20, 20, 58, 92], Y = [56, 60, 62, 62, 60, 56], C = ['#D9951C', '#EDB02F', '#F8CC58', '#EDB02F', '#C98312'];
 c.fillStyle = '#7E4F12'; c.beginPath(); c.ellipse(0, 55, 90, 9, 0, 0, 7); c.fill();
 for (let i = 0; i < 5; i++) { const a = X[i], b = X[i + 1]; c.fillStyle = C[i]; c.beginPath(); c.moveTo(0, 0); c.quadraticCurveTo(a * .86, 6, a, Y[i]); c.quadraticCurveTo((a + b) / 2, Math.min(Y[i], Y[i + 1]) - 13, b, Y[i + 1]); c.quadraticCurveTo(b * .86, 6, 0, 0); c.fill(); }
 c.strokeStyle = 'rgba(120,70,10,.5)'; c.lineWidth = 1.4; c.beginPath(); for (let i = 0; i < 6; i++) { c.moveTo(0, 0); c.quadraticCurveTo(X[i] * .86, 6, X[i], Y[i]); } c.stroke();
 c.strokeStyle = 'rgba(255,244,206,.7)'; c.lineWidth = 3; c.lineCap = 'round'; c.beginPath(); c.moveTo(-52, 21); c.quadraticCurveTo(-36, 10, -18, 7); c.stroke();
 c.strokeStyle = '#4A2C16'; c.lineWidth = 4.5; c.beginPath(); c.moveTo(0, 1); c.lineTo(0, -8); c.stroke();
 c.fillStyle = '#6FA3CC'; for (const [dx, dy] of [[-70, 12], [-38, -9], [30, -10], [66, 8]]) { ell(c, dx, dy, 1.9, 3.1, dx * .01); c.fill(); }
 for (const i of [0, 2, 5]) { ell(c, X[i], Y[i] + 8, 2.2, 3.6); c.fill(); }
 c.restore();
}
function blanket(c) {
 const q = new Path2D('M4 -98 C44 -106 88 -86 98 -50 C104 -28 100 -10 92 0 L30 0 C16 -14 8 -28 10 -46 C12 -64 0 -80 4 -98 Z');
 c.fillStyle = '#B4432F'; c.fill(q); c.save(); c.clip(q); c.strokeStyle = 'rgba(240,214,166,.9)'; c.lineWidth = 5; c.beginPath(); for (let i = 0; i < 5; i++) { c.moveTo(12 + i * 22, -110); c.quadraticCurveTo(30 + i * 22, -50, 24 + i * 20, 6); } c.stroke(); c.strokeStyle = 'rgba(240,214,166,.55)'; c.beginPath(); for (let i = 0; i < 4; i++) { c.moveTo(-4, -80 + i * 25); c.quadraticCurveTo(50, -94 + i * 25, 108, -62 + i * 25); } c.stroke();
 c.fillStyle = lin(c, [0, -100, 0, 0], [0, 'rgba(60,16,8,0)'], [1, 'rgba(60,16,8,.4)']); c.fillRect(-10, -110, 130, 115); c.restore(); c.strokeStyle = 'rgba(90,28,14,.6)'; c.lineWidth = 1.5; c.stroke(q);
}
function head(c, d, puff, happy, shutEyes) {
 const g = gearOf(d);
 ear(c, -44, -44, 18, -1); ear(c, 44, -44, 18, 1);
 fur(c, { x: 0, y: -8, rx: 59, ry: 47, n: 1150, len: 9, dir: out });
 for (const s of [-1, 1]) fur(c, { x: s * 35 * (1 + (puff - 1) * .5), y: 14, rx: 27 * puff, ry: 25 * puff, n: Math.round(360 * puff), len: 8, lift: .1, dir: (u, v) => Math.atan2(v + .5, u + s * .5) });
 // The darker blaze between the ears, soft
 c.fillStyle = rad(c, [0, -48, 2, 0, -44, 30], [0, 'rgba(176,118,68,.42)'], [1, 'rgba(176,118,68,0)']); ell(c, 0, -42, 30, 18); c.fill();
 for (const s of [-1, 1]) shutEyes ? shut(c, s * 28, -8, 9, happy) : eye(c, s * 28, -9, 9.6);
 muzzle(c, d.pose === 3 && !d.asleep);
 if (d.pose === 9 && !d.asleep) { c.fillStyle = '#7A2F2A'; ell(c, 0, 22, 10, 12); c.fill(); c.fillStyle = '#E58F8D'; ell(c, 0, 28, 7, 5.5); c.fill(); c.fillStyle = '#F7E6C4'; c.fillRect(-3.6, 10, 3.2, 5.5); c.fillRect(.4, 10, 3.2, 5.5); }
 if (g.hat) hat(c); if (g.lamp) lamp(c); if (g.shades) shades(c);
 if (g.afraid) { // worried brows and a drop of sweat
  c.strokeStyle = '#6B4023'; c.lineWidth = 3; c.lineCap = 'round'; c.beginPath(); for (const k of [-1, 1]) { c.moveTo(k * 39, -22); c.quadraticCurveTo(k * 30, -29, k * 20, -30); } c.stroke();
  c.fillStyle = '#8FC4E4'; c.fill(new Path2D('M50 -14 C56 -5 57 2 50 3 C43 2 44 -5 50 -14 Z')); c.fillStyle = 'rgba(255,255,255,.75)'; ell(c, 48, -2, 1.5, 2.4); c.fill();
 }
 if (g.raised) { c.save(); c.translate(0, g.hat ? -42 : -30); c.scale(.86, .86); shades(c); c.restore(); }
}
// Poses: 0 sit, 1 belly up, 2 wash, 3 eat, 4 wave, 5 cheeks, 6 stand, 7 back, 8 peek, 9 yawn, 10 happy, 11 lie. In the rain some hold the umbrella, else it stands in the heap.
const lies = d => (d.asleep && d.pose !== 1) || d.pose === 11, holds = d => gearOf(d).umbrella && !d.asleep && [0, 2, 3, 4, 5, 10].includes(d.pose);
const PLANT = { 1: [-24, -236, .06], 6: [0, -272, 0], 7: [6, -232, -.04], 8: [14, -192, -.1], 9: [0, -252, 0] };
const chin = (c, y, a = 62) => { c.fillStyle = rad(c, [0, y - 6, 8, 0, y - 6, a], [0, 'rgba(176,104,52,.5)'], [1, 'rgba(190,120,66,0)']); ell(c, 0, y, a, 28); c.fill(); };
const heart = (c, x, y, k, a) => { c.save(); c.translate(x, y); c.rotate(a); c.scale(k, k); c.fillStyle = '#E8736B'; c.fill(new Path2D('M0 8 C-14 -2 -9 -12 0 -5 C9 -12 14 -2 0 8 Z')); c.fillStyle = 'rgba(255,240,225,.7)'; ell(c, -4, -4, 1.8, 1.4); c.fill(); c.restore(); };
function awake(c, d) {
 const g = gearOf(d), p = d.pose, plant = g.umbrella && !holds(d) && PLANT[p];
 if (plant) stick(c, ...plant, -plant[1] - 12);
 if (p === 8) { c.save(); c.translate(0, -40); head(c, d, 1.05, true, false); c.restore(); hand(c, -44, -20, 10, .2); hand(c, 44, -20, 10, -.2); }
 else if (p === 7) behind(c, d); else if (p === 6) stand(c, d); else if (g.afraid && holds(d)) { c.save(); c.scale(1.05, .93); sit(c, d); c.restore(); } else sit(c, d);
 if (plant) canopy(c, ...plant);
}
function stand(c, d) {
 for (const s of [-1, 1]) { fur(c, { x: s * 29, y: -27, rx: 30, ry: 27, n: 330, len: 8, dir: down }); hand(c, s * 27, -5, 14, s * -.2); }
 fur(c, { x: 0, y: -86, rx: 49, ry: 76, n: 1400, len: 8, lift: -.04, dir: down }); fur(c, { x: 0, y: -78, rx: 30, ry: 58, n: 560, len: 7, lift: .14, dir: down }); chin(c, -144, 50);
 if (gearOf(d).scarf) { c.save(); c.translate(0, -76); c.scale(.86, .86); scarf(c); c.restore(); }
 c.save(); c.translate(0, -178); c.scale(.92, .92); head(c, d, 1, true, false); c.restore();
 for (const s of [-1, 1]) { fur(c, { x: s * 25, y: -122, rx: 9, ry: 17, rot: s * .4, n: 120, len: 6, lift: .03, dir: () => 1.6 }); hand(c, s * 17, -107, 8.5, s * .15); }
}
function behind(c, d) {
 for (const s of [-1, 1]) hand(c, s * 38, -3, 11, s * -.5);
 fur(c, { x: 0, y: -58, rx: 69, ry: 57, n: 1500, len: 9, lift: -.07, dir: down }); for (const s of [-1, 1]) fur(c, { x: s * 38, y: -32, rx: 38, ry: 31, n: 420, len: 9, lift: .02, dir: down });
 chin(c, -84, 56); if (gearOf(d).scarf) scarf(c);
 c.save(); c.translate(0, -112); for (const s of [-1, 1]) { c.fillStyle = '#8A7E7A'; ell(c, s * 44, -46, 16, 19, s * .42); c.fill(); }
 for (const s of [-1, 1]) fur(c, { x: s * 42, y: 14, rx: 22, ry: 22, n: 240, len: 7, dir: out }); fur(c, { x: 0, y: -6, rx: 58, ry: 48, n: 1150, len: 9, lift: -.05, dir: (u, v) => 1.57 - u * .9 });
 if (gearOf(d).hat) hat(c); c.restore();
 c.save(); c.translate(0, -98); c.scale(.3, 1); c.fillStyle = rad(c, [0, 0, 4, 0, 0, 66], [0, 'rgba(150,92,48,.45)'], [1, 'rgba(150,92,48,0)']); ell(c, 0, 0, 66, 66); c.fill(); c.restore();
 c.fillStyle = '#EBA898'; c.beginPath(); c.moveTo(-6, -22); c.quadraticCurveTo(0, -30, 6, -22); c.quadraticCurveTo(5, -8, 1, -4); c.quadraticCurveTo(-5, -8, -6, -22); c.fill();
}
function sit(c, d) {
 const g = { ...gearOf(d), umbrella: holds(d) }, p = d.pose, belly = p === 1, tip = g.afraid ? -212 : -228;
 if (belly) { c.translate(16, 0); c.rotate(-.16); }
 fur(c, { x: 0, y: -58, rx: 68, ry: 57, n: 1400, len: 8, lift: -.05, dir: down });
 for (const s of [-1, 1]) fur(c, { x: s * 46, y: -28, rx: 31, ry: 27, n: 330, len: 9, dir: down });
 fur(c, { x: 0, y: -46, rx: belly ? 52 : 41, ry: 42, n: 620, len: 8, lift: .14, dir: down });
 for (const s of [-1, 1]) if (belly) { hand(c, s * 38, -20, 13, 3.14 + s * .5); } else hand(c, s * 32, -5, 12, s * -.25);
 chin(c, -80);
 if (g.scarf) scarf(c);
 if (g.umbrella) stick(c, 0, tip, -.15, -tip - 38, true);
 c.save(); c.translate(0, -112); c.rotate(g.umbrella ? 0 : p === 4 ? .17 : p === 1 ? -.06 : p === 2 ? -.07 : 0);
 head(c, d, p === 5 ? 1.34 : p === 3 ? 1.1 : 1 + Math.min(d.seeds, 10) * .008, !d.asleep && p !== 2 && p !== 9, d.asleep || [1, 2, 9, 10].includes(p));
 if (p === 2) { hand(c, -25, 14, 10, 2.6); if (!g.umbrella) hand(c, 25, 14, 10, -2.6); }
 c.restore();
 const arm = (x, y, a) => fur(c, { x, y, rx: 10, ry: 17, rot: a, n: 130, len: 6, lift: .03, dir: () => 1.6 });
 if (g.umbrella) {
  canopy(c, 0, tip, -.15); arm(36, -62, .6); hand(c, 25, -58, 9.5, .9);
  if (p === 3) { arm(-24, -68, -.7); seed(c, -4, -80, 1.6, .2); hand(c, -13, -74, 8.5, -.9); }
  else if (p === 4) { arm(-60, -82, .9); hand(c, -72, -95, 9.5, -3.5); }
  else if (p !== 2) { if (p === 10) { heart(c, -88, -128, 1.5, -.25); heart(c, 92, -104, 1.2, .3); } arm(-20, -58, -.8); hand(c, 13, -46, 9, -1.1); }
  return;
 }
 if (g.hot && (p === 0 || p === 4)) { arm(-24, -62, -.5); hand(c, -15, -52, 8.5, -.3); fan(c, 53, -44, .5); arm(43, -56, -.3); hand(c, 52, -44, 9.5, .3); return; }
 if (p === 3) { arm(-24, -68, -.7); arm(24, -68, .7); seed(c, 0, -80, 1.7, .12); hand(c, -11, -74, 8, -1); hand(c, 11, -74, 8, 1); }
 else if (p === 4) { arm(-24, -62, -.5); hand(c, -15, -52, 8.5, -.3); arm(58, -86, -.9); hand(c, 70, -100, 9.5, 3.5); }
 else if (p === 5) { arm(-26, -66, -.8); arm(26, -66, .8); hand(c, -12, -72, 8.5, 2.7); hand(c, 12, -72, 8.5, -2.7); }
 else if (p === 1) { hand(c, -24, -76, 9.5, .5); hand(c, 24, -76, 9.5, -.5); }
 else if (p === 9) for (const s of [-1, 1]) { arm(s * 62, -116, s * -.5 + 3.14); hand(c, s * 71, -136, 9.5, 3.14 + s * .3); }
 else if (p === 0 || p === 10) { if (p === 10) { heart(c, -76, -156, 1.5, -.25); heart(c, 80, -146, 1.3, .3); heart(c, -88, -128, 1, .1); } arm(-23, -62, -.45); arm(23, -62, .45); hand(c, -13, -50, 8.5, -.2); hand(c, 13, -50, 8.5, .2); }
}
// For the heat: a round paper fan, (x, y) is the hand, and a slice of watermelon
function fan(c, x, y, a) {
 c.save(); c.translate(x, y); c.rotate(a); c.scale(.86, .86); c.lineCap = 'round'; c.strokeStyle = '#8A5A2C'; c.lineWidth = 5; c.beginPath(); c.moveTo(0, 14); c.lineTo(0, -28); c.stroke();
 c.fillStyle = lin(c, [-26, -76, 26, -24], [0, '#E3F3F6'], [1, '#A9D3E0']); ell(c, 0, -48, 28, 26); c.fill();
 c.save(); ell(c, 0, -48, 28, 26); c.clip(); c.strokeStyle = 'rgba(62,124,166,.35)'; c.lineWidth = 1.3; c.beginPath(); for (let i = -4; i < 5; i++) { c.moveTo(0, -20); c.lineTo(i * 13, -80); } c.stroke();
 c.strokeStyle = '#3E7CA6'; c.lineWidth = 3; for (const [q, y0] of [[-3, -44], [2, -53]]) { c.beginPath(); c.moveTo(-20 + q, y0); c.bezierCurveTo(-10 + q, y0 - 7, -4 + q, y0 + 6, 5 + q, y0); c.bezierCurveTo(11 + q, y0 - 5, 15 + q, y0 + 3, 20 + q, y0); c.stroke(); } c.restore();
 c.strokeStyle = '#3E7CA6'; c.lineWidth = 2.6; ell(c, 0, -48, 28, 26); c.stroke(); c.restore();
}
function melon(c, x, y, k, a) {
 c.save(); c.translate(x, y); c.rotate(a); c.scale(k, k);
 for (const [q, col] of [[27, '#2F7A3E'], [24.5, '#CFE8B0'], [22, '#E5484A']]) { c.fillStyle = col; c.beginPath(); c.moveTo(-q, -4); c.arc(0, -4, q, Math.PI, 0, true); c.closePath(); c.fill(); }
 c.fillStyle = 'rgba(255,190,170,.45)'; c.fillRect(-20, -4, 40, 2.4); c.fillStyle = '#3A1A14'; for (const [u, v, t] of [[-12, 2, .4], [0, 4, 0], [12, 2, -.4], [-6, 10, .2], [6, 10, -.2]]) { ell(c, u, v, 1.5, 2.6, t); c.fill(); }
 c.restore();
}
function asleep(c, d) {
 const g = gearOf(d);
 if (g.umbrella) stick(c, -14, -196, -.1, 190);
 fur(c, { x: 18, y: -48, rx: 78, ry: 49, n: 1500, len: 10, dir: (u, v) => .35 + v * .7 });
 fur(c, { x: 62, y: -30, rx: 34, ry: 29, n: 340, len: 9, lift: .02, dir: (u, v) => .8 + v * .5 });
 hand(c, 34, -7, 11, .9);
 if (g.scarf && d.asleep) blanket(c);
 ear(c, -66, -76, 16, -1); ear(c, -12, -84, 16, 1);
 c.fillStyle = rad(c, [-30, -36, 34, -30, -36, 62], [0, 'rgba(150,88,42,.5)'], [1, 'rgba(170,104,56,0)']); ell(c, -30, -40, 62, 44); c.fill();
 c.save(); c.translate(-38, -44); c.rotate(-.12);
 fur(c, { x: 0, y: 0, rx: 49, ry: 38, n: 950, len: 9, dir: out });
 for (const s of [-1, 1]) { fur(c, { x: s * 25, y: 15, rx: 22, ry: 18, n: 260, len: 7, lift: .1, dir: (u, v) => Math.atan2(v + .4, u + s * .5) }); d.asleep ? shut(c, s * 22, -1, 8, false) : eye(c, s * 22, -4, 8.4); }
 c.save(); c.translate(0, 6); c.scale(.86, .86); muzzle(c); c.restore();
 if (g.shades || g.raised) { c.save(); c.translate(0, 6); c.scale(.8, .8); shades(c); c.restore(); }
 if (g.hat) { c.save(); c.scale(.82, .82); hat(c); c.restore(); }
 c.restore();
 hand(c, -46, -8, 10, .1); hand(c, -26, -7, 10, -.1);
 if (g.umbrella) canopy(c, -14, -196, -.1);
}
function shavings(c, x0, x1, fit, n) {
 const tones = [['#F1D6A4', '#B98A52'], ['#E6C28A', '#A67642'], ['#D7AC70', '#946536'], ['#F6E2B8', '#C39A62']].map(([a, b]) => ({ a, b, face: new Path2D(), edge: new Path2D() }));
 for (const wave of [0, 1, 2]) {
  for (let i = 0; i < n / 3; i++) {
   const o = tones[Math.floor(c.random() * 4)], x = x0 + c.random() * (x1 - x0), [ya, yb] = fit(x + 8), yy = ya + (yb - ya) * (wave + c.random()) / 3, len = 11 + c.random() * 15, a = (c.random() - .5) * 1.5, k = 2.4 + c.random() * 3, b = (c.random() < .5 ? -1 : 1) * (4 + c.random() * 7);
   const ux = Math.cos(a), uy = Math.sin(a), P = (t, s) => [x + ux * t - uy * s, yy + uy * t + ux * s];
   o.face.moveTo(...P(0, 0)); o.face.quadraticCurveTo(...P(len / 2, b), ...P(len, 0)); o.face.lineTo(...P(len - 1, k)); o.face.quadraticCurveTo(...P(len / 2, b + k * 1.2), ...P(1, k)); o.face.closePath();
   o.edge.moveTo(...P(1, k)); o.edge.quadraticCurveTo(...P(len / 2, b + k * 1.2), ...P(len - 1, k));
   if (c.random() < .16) { const q = P(len, k / 2); o.edge.moveTo(q[0] + 4, q[1]); o.edge.arc(q[0], q[1], 4, 0, 5); }
  }
  for (const o of tones) { c.fillStyle = o.a; c.fill(o.face); c.strokeStyle = o.b; c.lineWidth = .9; c.stroke(o.edge); o.face = new Path2D(); o.edge = new Path2D(); }
 }
}
const isWet = d => ['drizzle', 'rain', 'storm', 'snow'].includes(d.kind), isGrey = d => isWet(d) || d.kind === 'cloud' || d.kind === 'fog';
function puff(c, x, y, s, col) {
 for (const [dx, dy, r] of [[-26, 5, 15], [-9, -4, 20], [13, -1, 18], [30, 6, 13], [3, 9, 20]]) { c.fillStyle = rad(c, [x + dx * s, y + dy * s - r * s * .3, 1, x + dx * s, y + dy * s, r * s * 1.25], [0, `rgba(${col},.75)`], [.6, `rgba(${col},.5)`], [1, `rgba(${col},0)`]); ell(c, x + dx * s, y + dy * s, r * s * 1.25, r * s * 1.1); c.fill(); }
}
// A dome of shavings from y0 down to y1
function heap(c, x, half, y0, y1, n, over) {
 const top = q => y1 - (y1 - y0) * Math.max(0, 1 - Math.abs((q - x) / half) ** 2.6);
 if (!over) {
  c.beginPath(); c.moveTo(x - half, y1); for (let q = -half; q <= half; q += half / 14) c.lineTo(x + q, top(x + q)); c.quadraticCurveTo(x, y1 + 5, x - half, y1); c.closePath();
  c.save(); c.shadowColor = 'rgba(20,28,30,.4)'; c.shadowBlur = 7; c.shadowOffsetY = 2; c.fillStyle = lin(c, [0, y0, 0, y1], [0, '#D2A76C'], [1, '#8C6036']); c.fill(); c.restore();
 }
 shavings(c, x - half + 2, x + half - 22, q => { const t = top(q); return over ? [Math.max(t, over), y1 - 8] : [t - 3, y1 - 8]; }, n);
}
const drop = (c, y = 2, b = 5) => { c.shadowColor = 'rgba(40,20,6,.38)'; c.shadowBlur = b; c.shadowOffsetY = y; };
const F = (size, weight = 700) => `${weight} ${size}px sans-serif`;

const drops = new Path2D('M5.5 15 L4.3 18.6 M10 15 L8.8 18.6 M14.5 15 L13.3 18.6');
function wx(c, kind, x, y, s, night) {
 c.save(); c.translate(x, y); c.scale(s / 20, s / 20); c.lineCap = 'round';
 const wet = ['drizzle', 'rain', 'storm', 'snow', 'fog'].includes(kind), up = wet ? -3 : 1;
 if (kind === 'clear' || kind === 'partly') {
  const [sx, sy, r] = kind === 'clear' ? [10, 10, 5] : [13.2, 6.6, 3.9];
  if (night) { c.fillStyle = '#5B4A8C'; c.beginPath(); c.arc(sx, sy, r * 1.25, 1.05, 4.2); c.arc(sx + r * .5, sy - r * .2, r * 1.05, 3.9, 1.35, true); c.fill(); }
  else { c.fillStyle = '#C8500F'; ell(c, sx, sy, r, r); c.fill(); c.strokeStyle = '#C8500F'; c.lineWidth = 1.8; c.beginPath(); for (let i = 0; i < 8; i++) { const a = i * .7854, k = r + 1.9; c.moveTo(sx + Math.cos(a) * k, sy + Math.sin(a) * k); c.lineTo(sx + Math.cos(a) * (k + 1.9), sy + Math.sin(a) * (k + 1.9)); } c.stroke(); }
 }
 if (kind !== 'clear') {
  c.fillStyle = '#5E6E7C'; for (const [a, b, r] of [[5.4, 12.2, 3.6], [9.6, 9.8, 4.7], [14, 11.8, 3.9]]) { ell(c, a, b + up, r, r); c.fill(); } c.fillRect(5.4, 11 + up, 8.8, 4.75);
  if (kind === 'rain' || kind === 'drizzle' || kind === 'storm') { c.strokeStyle = '#1F5F9E'; c.lineWidth = kind === 'drizzle' ? 1.2 : 2; c.stroke(drops); }
  if (kind === 'storm') { c.fillStyle = '#C8500F'; c.fill(new Path2D('M10.8 10.5 L7 15.6 L9.8 15.6 L8.8 19.6 L13.4 13.8 L10.6 13.8 Z')); }
  if (kind === 'snow') { c.fillStyle = '#1F5F9E'; for (const [a, b] of [[5.4, 15.6], [10, 18], [14.4, 15.6]]) { ell(c, a, b, 1.2, 1.2); c.fill(); } }
  if (kind === 'fog') { c.strokeStyle = '#5E6E7C'; c.lineWidth = 1.7; c.beginPath(); c.moveTo(4, 15.4); c.lineTo(15, 15.4); c.moveTo(6, 18.6); c.lineTo(17, 18.6); c.stroke(); }
 }
 c.restore();
}
function dish(c, x, y, w, h, d) {
 const cx = x + w / 2, ty = y + h * .42;
 c.save(); drop(c, 3, 6); c.fillStyle = lin(c, [x, 0, x + w, 0], [0, '#A34A33'], [.3, '#AE523A'], [1, '#83361F']); c.beginPath(); c.moveTo(x, ty); c.quadraticCurveTo(x + 2, y + h, x + w * .22, y + h); c.lineTo(x + w * .78, y + h); c.quadraticCurveTo(x + w - 2, y + h, x + w, ty); c.closePath(); c.fill(); c.restore();
 c.fillStyle = '#8E3E2C'; ell(c, cx, ty, w / 2, 6.5); c.fill(); c.fillStyle = '#5E2A1D'; ell(c, cx, ty + 1, w / 2 - 3, 4.8); c.fill();
 for (let i = 0; i < 13; i++) seed(c, cx + (i - 6) * w * .058, ty - 2 - (i % 3) * 3 - (3 - Math.abs(i - 6) * .5), .68, i * 2.3);
 c.strokeStyle = '#EDA184'; c.lineWidth = 1.6; c.beginPath(); c.ellipse(cx, ty, w / 2 - 1, 6.5, 0, .15, 2.99); c.stroke();
 c.font = F(13); c.textAlign = 'center'; c.textBaseline = 'middle'; c.fillStyle = '#FFF3DC'; c.fillText(d.feed, cx, y + h * .76, w - 6);
}

// ---- 舞台 ----
const W = 180, H = 185, X = 90;
// 栗子身後的光暈：中間色、外圈色、濃度。白天亮、傍晚橘、晚上深藍，陰雨時收斂一點
const HALO = {
 day: { clear: [[255, 250, 230], [255, 236, 196], .97], partly: [[255, 246, 208], [196, 228, 236], .8], cloud: [[214, 226, 228], [186, 204, 210], .55], fog: [[232, 238, 236], [208, 220, 220], .7], drizzle: [[176, 198, 208], [140, 166, 180], .55], rain: [[150, 176, 190], [108, 136, 152], .6], storm: [[96, 108, 130], [62, 74, 96], .75], snow: [[236, 242, 248], [204, 220, 232], .75] },
 dusk: { clear: [[255, 196, 112], [240, 132, 84], .95], partly: [[255, 192, 120], [226, 130, 100], .88], cloud: [[246, 176, 118], [204, 128, 104], .78], fog: [[240, 194, 150], [206, 154, 128], .75], drizzle: [[222, 154, 112], [168, 112, 104], .75], rain: [[196, 132, 104], [130, 92, 98], .78], storm: [[140, 96, 100], [82, 64, 86], .85], snow: [[246, 206, 172], [206, 164, 156], .75] },
 night: { clear: [[52, 72, 124], [24, 36, 76], .92], partly: [[54, 72, 118], [28, 40, 76], .9], cloud: [[52, 66, 98], [30, 42, 68], .86], fog: [[84, 98, 124], [54, 68, 92], .8], drizzle: [[46, 60, 92], [26, 38, 64], .88], rain: [[38, 52, 82], [20, 30, 54], .9], storm: [[36, 42, 72], [16, 22, 44], .92], snow: [[82, 98, 136], [44, 58, 92], .86] },
};
const mixc = (a, b, t) => a.map((v, i) => Math.round(v + (b[i] - v) * t)).join(',');
function halo(c, d) {
 const [a, b, k] = HALO[d.tod][d.kind] ?? HALO[d.tod].cloud, stops = [];
 for (let i = 0; i <= 12; i++) { const t = i / 12, q = clamp((1 - t) / .62); stops.push([t, `rgba(${mixc(a, b, clamp(t * 1.25))},${(k * q * q * (3 - 2 * q)).toFixed(3)})`]); }
 c.save(); c.translate(X, 94); c.scale(.89, .91); c.fillStyle = rad(c, [0, 0, 0, 0, 0, 100], ...stops); ell(c, 0, 0, 100, 100); c.fill(); c.restore();
}
// 太陽、月亮、雲、雨
function sun(c, x, y, r, low) {
 const hot = low ? '255,150,70' : '255,226,120';
 c.fillStyle = rad(c, [x, y, r * .5, x, y, r * 2.7], [0, `rgba(${hot},.85)`], [.35, `rgba(${hot},.34)`], [1, `rgba(${hot},0)`]); ell(c, x, y, r * 2.7, r * 2.7); c.fill();
 if (!low) { c.save(); c.translate(x, y); for (let i = 0; i < 14; i++) { c.rotate(6.2832 / 14); const l = i % 2 ? 22 : 28; c.fillStyle = lin(c, [r, 0, l, 0], [0, 'rgba(255,236,150,.8)'], [1, 'rgba(255,236,150,0)']); c.beginPath(); c.moveTo(r + 2, -1.6); c.lineTo(l, -3); c.lineTo(l, 3); c.lineTo(r + 2, 1.6); c.fill(); } c.restore(); }
 c.fillStyle = rad(c, [x - r * .3, y - r * .3, 1, x, y, r], [0, low ? '#FFE0A0' : '#FFF6C8'], [1, low ? '#F58A3C' : '#FFC83C']); ell(c, x, y, r, r); c.fill();
}
function sky(c, d) {
 const night = d.tod === 'night', grey = isGrey(d), cy = 92, rx = 89, ry = 90;
 if (!night && (d.kind === 'clear' || d.kind === 'partly')) d.tod === 'dusk' ? sun(c, 28, 76, 10, true) : sun(c, 29, 30, 10);
 if (night) {
  const mx = X - rx * .5, my = cy - ry * .52, mr = 9; c.globalAlpha = grey ? .4 : 1;
  c.fillStyle = '#F8E3AE'; c.beginPath(); c.arc(mx, my, mr, 1.05, 4.2); c.arc(mx + mr * .42, my - mr * .16, mr * .86, 3.9, 1.35, true); c.fill(); c.globalAlpha = 1;
  if (!grey) { c.fillStyle = 'rgba(250,233,190,.9)'; for (let i = 0; i < 18; i++) { const a = 3.3 + c.random() * 2.8, k = .3 + c.random() * .55, z = .7 + c.random() * .8; ell(c, X + Math.cos(a) * rx * k, cy + Math.sin(a) * ry * k, z, z); c.fill(); } }
 }
 if (d.kind !== 'clear') { const tone = night ? '124,138,172' : grey ? '176,190,196' : '255,252,242'; for (const [dx, dy, k] of d.kind === 'partly' ? [[rx * .44, 24, .66]] : [[-rx * .46, 26, .7], [rx * .46, 22, .68]]) puff(c, X + dx, cy - ry + dy, k, tone); }
 if (d.kind === 'fog') for (let i = 0; i < 5; i++) { const y = cy - ry * .5 + i * ry * .26; c.strokeStyle = lin(c, [X - rx, 0, X + rx, 0], [0, 'rgba(238,242,240,0)'], [.5, `rgba(238,242,240,${night ? .28 : .5})`], [1, 'rgba(238,242,240,0)']); c.lineWidth = 8; c.beginPath(); c.moveTo(X - rx, y); c.bezierCurveTo(X - rx * .3, y - 8, X + rx * .3, y + 8, X + rx, y); c.stroke(); }
 if (d.kind === 'storm') for (const [dx, y0, k] of [[-rx * .8, 34, 1], [rx * .8, 28, .82]]) {
  c.save(); c.translate(X + dx, cy - ry + y0); c.scale(dx < 0 ? k : -k, k); const bolt = new Path2D('M3 0 L-9 25 L-1 24 L-7 48 L11 18 L3 19 L11 0 Z');
  c.fillStyle = rad(c, [0, 22, 2, 0, 22, 26], [0, 'rgba(255,232,140,.6)'], [1, 'rgba(255,232,140,0)']); ell(c, 0, 22, 26, 26); c.fill(); c.fillStyle = '#FFDE6B'; c.fill(bolt); c.strokeStyle = '#F2A72E'; c.lineWidth = 1.4; c.lineJoin = 'round'; c.stroke(bolt); c.restore();
 }
 if (isWet(d)) {
  const snow = d.kind === 'snow', light = d.kind === 'drizzle', n = Math.round(W * H / (light ? 900 : 560)), len = light ? 6 : 10; c.lineCap = 'round'; c.lineWidth = 1.4;
  c.strokeStyle = night ? 'rgba(186,208,238,.6)' : 'rgba(236,246,252,.8)'; c.fillStyle = 'rgba(250,252,252,.95)'; c.beginPath();
  for (let i = 0; i < n; i++) { const q = 10 + c.random() * (W - 18), y = 9 + c.random() * (H - 34); if (snow) { c.moveTo(q + 1.6, y); c.arc(q, y, 1.6, 0, 6.3); } else { c.moveTo(q, y); c.lineTo(q - len * .28, y + len); } }
  snow ? c.fill() : c.stroke();
 }
}
const TINT = { day: null, dusk: 'rgba(230,120,50,.05)', night: 'rgba(58,46,96,.17)' };
const tinted = (c, d, draw) => c.layer(() => { draw(); if (TINT[d.tod]) { c.globalCompositeOperation = 'source-atop'; c.fillStyle = TINT[d.tod]; c.fillRect(-60, -60, W + 120, H + 120); } });
const DISH = [13, 123, 52, 49], S0 = (H - 36) / 178;
// 一層一層畫。only 給層名就只畫那一層，產生去背圖時用
function scene(c, d, only) {
 const on = k => !only || only === k, up = !lies(d), low = up ? 0 : 30, g = gearOf(d), covered = g.umbrella, floor = 155 - low, y = 162 - low, base = DISH[1] + DISH[3] + 1, half = 83;
 const s = S0 * (up && d.pose === 6 ? (covered ? .65 : g.hat ? .7 : .75) : covered ? (up && d.pose === 9 ? .7 : .75) : g.hat && up ? .88 : 1);
 c.save();
 if (on('halo')) halo(c, d);
 if (on('sky')) sky(c, d);
 if (on('back')) tinted(c, d, () => heap(c, X, half, floor - 9, base, half * 1.5));
 if (on('pet')) {
  c.fillStyle = rad(c, [X, y - 4, 4, X, y - 4, 80 * s], [0, 'rgba(50,26,10,.6)'], [1, 'rgba(50,26,10,0)']); ell(c, X, y - 4, 80 * s, 16 * s); c.fill();
  tinted(c, d, () => { c.save(); c.translate(X, y); c.scale(s, s); up ? awake(c, d) : asleep(c, d); c.restore(); });
 }
 const hide = d.pose === 8 && up;
 if (on('front')) tinted(c, d, () => heap(c, X, half, floor - 9, base, half * (hide ? 1.5 : .62), hide ? floor - 5 : floor + 7));
 if (on('seeds')) tinted(c, d, () => { for (let i = 0; i < Math.min(d.seeds, 9); i++) seed(c, X + (i % 2 ? 1 : -1) * (13 + i * 6.4) * S0, Math.min(floor + 9 + (i * 7 % 10), base - 7), .72, i * 1.9); });
 if (on('melon') && d.hot) melon(c, X + 62 * S0, floor + 1, .72 * Math.max(.6, S0 / .79), -.14);
 if (on('zzz') && d.asleep && !covered) { c.fillStyle = d.tod === 'night' ? 'rgba(255,240,208,.95)' : 'rgba(255,248,226,.95)'; for (const [i, z] of [15, 11, 8].entries()) { c.font = `italic 700 ${z}px serif`; c.fillText('z', X + (up ? 58 : -20) * S0 + (2 - i) * 9, Math.max(z + 3, y - (up ? 150 : 112) * S0 - (2 - i) * 9)); } }
 if (on('dish')) dish(c, ...DISH, { feed: '餵瓜子' });
 c.restore();
}
// 平常的畫布少了三樣東西：固定的亂數（毛流每次一樣）、暫存的一層、字型
function pen(ctx, make, font) {
 let now = ctx, seedNo = 7;
 const own = {
  random() { seedNo = (seedNo + 0x6D2B79F5) | 0; let t = Math.imul(seedNo ^ (seedNo >>> 15), 1 | seedNo); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; },
  layer(draw) { const up = now, t = make(up.canvas.width, up.canvas.height), n = t.getContext('2d'); n.setTransform(up.getTransform()); now = n; draw(); now = up; up.save(); up.setTransform(1, 0, 0, 1, 0, 0); up.drawImage(t, 0, 0); up.restore(); },
 };
 return new Proxy({}, { get: (_, k) => own[k] ?? (typeof now[k] === 'function' ? now[k].bind(now) : now[k]), set: (_, k, v) => { now[k] = k === 'font' ? v.replace('sans-serif', font) : v; return true; } });
}
root.Kuri = { W, H, scene, wx, pen, gearOf, lies };
})(typeof module !== 'undefined' ? module.exports : window);
