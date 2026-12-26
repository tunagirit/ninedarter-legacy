// Where a button is on the screen of a test phone, in pixels: node where.mjs width height dpi tablet(0|1) name turned(0|1). The sums are those of Panel.java and Main.java.
const [, , W0, H0, D, tab, name, turned] = process.argv, [W, H] = +turned ? [H0, W0] : [W0, H0], d = D / 160, up = +tab ? 0 : 25 * d, vh = H - (+tab ? 48 : 25) * d; // the bar of Android: on top, on Android 3 tablets below
const u = d * Math.max(0.7, Math.min(1.7, Math.min(+W, vh * 1.12) / d / 320)), w = W / u, h = vh / u, wide = w > h;
const m = Math.max(12, (w - 760) / 2), two = w > 560, cw = two ? (w - 2 * m - 16) / 2 : w - 2 * m;
const x01 = () => { const kh = wide ? h - 42 : Math.min(h * 0.56, 330), dh = Math.min(44, kh * 0.17); return h - kh + dh + 10 + (kh - dh - 30) / 5 * 0.4; };
const cricket = (col, row) => { const kw = wide ? Math.min(w * 0.48, 400) : w, kh = wide ? h - 42 : Math.min(h * 0.42, 260), dh = Math.min(38, kh * 0.17); let bh = (kh - dh - 30) / 4; if (wide) bh = Math.min(bh, 74); const tw = (kw - 20) / 3; return [w - kw + 5 + col * (tw + 5) + tw / 2, h - kh + 10 + dh + row * (bh + 5) + bh / 2]; };
const [x, y] = {
  low: () => [w / 2, h - 100], high: () => [w / 2, 80], // from here to there: a swipe
  legs3: () => two ? [m + cw + 16 + cw / 2, 54 + 3 * 72 + 42] : [w / 2, h - 92], // on one column only there after a swipe to the end
  start: () => [w / 2, h - 30], undo: () => [w - 89, 21], hundred: () => [w - 20, x01()], ok: () => [w - 40, h - 20],
  treble: () => cricket(2, 0), double: () => cricket(1, 0), n20: () => cricket(0, 1), n19: () => cricket(1, 1), bull: () => cricket(1, 3),
}[name]();
const px = Math.round(x * u), py = Math.round(y * u + up); // turned: the app stands upright on a wide screen, its top is at the right
console.log(...(+turned ? [W0 - py, px] : [px, py]));
