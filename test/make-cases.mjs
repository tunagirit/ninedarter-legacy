// Writes test/cases.txt: random matches and what the Rust version of ninedarter makes of them.
// node test/make-cases.mjs <nd-compare of the ninedarter repository>   (cargo build --release -p nd-core --features compare)
import { spawnSync } from 'node:child_process'; import fs from 'node:fs';
let seed = 4711; const rnd = () => { seed = (seed + 0x6d2b79f5) | 0; let t = Math.imul(seed ^ (seed >>> 15), 1 | seed); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return ((t ^ (t >>> 14)) >>> 0) / 4294967296; };
const int = (a, b) => a + Math.floor(rnd() * (b - a + 1)), one = (l) => l[int(0, l.length - 1)], RULE = ['straight', 'double', 'master'], SC = ['none', 'penalty', 'master'], T = [20, 19, 18, 17, 16, 15, 25];
const ask = (qs) => { const r = spawnSync(process.argv[2], { input: qs.map((q) => JSON.stringify(q)).join('\n') + '\n', encoding: 'utf8', maxBuffer: 1 << 30 }); if (r.status) throw new Error(r.stderr); return r.stdout.trim().split('\n').map((l) => JSON.parse(l)); };
const dart = () => { const r = rnd(); return r < 0.08 ? [0, 1] : r < 0.17 ? [25, int(1, 2)] : [rnd() < 0.6 ? int(15, 20) : int(1, 20), one([1, 1, 2, 3, 3])]; };
const out = [], q = [];
for (let o = 0; o < 3; o++) for (let rem = 1; rem <= 181; rem++) for (let left = 1; left <= 3; left++) q.push({ f: 'route', rem, left, out: RULE[o], o });
ask(q).forEach((a, i) => out.push(`r ${q[i].rem} ${q[i].left} ${q[i].o} = ${(a.route || []).map((d) => d.n * 4 + d.m).join(' ')} | ${a.min ?? 0} ${a.one ? 1 : 0}`));
// matches grow action by action, so that checkouts are tried where they are possible
let games = Array.from({ length: 700 }, (_, i) => ({ x: i % 5 < 3, n: int(1, 5), start: one([64, 101, 170, 301, 501]), in: one([0, 0, 1, 2]), out: one([1, 1, 0, 2]), legs: int(1, 3), sc: int(0, 2), first: int(0, 4), acts: [], last: null }));
const config = (g) => { const players = Array.from({ length: g.n }, (_, i) => ({ id: 'p' + i, name: 'P' + i })), first = g.first % g.n; return g.x ? { players, start: g.start, in: RULE[g.in], out: RULE[g.out], sets: false, setsToWin: 1, legsToWin: g.legs, rounds: 0, first } : { players, mode: 'cricket', scoring: SC[g.sc], selfScore: true, legsToWin: g.legs, rounds: 0, first }; };
const json = (a) => (a[0] ? { darts: a.slice(1).map((d) => ({ n: d >> 2, m: d & 3 })) } : { score: a[1], ...(a[2] ? { dartsUsed: a[2] } : {}), ...(a[3] >= 0 ? { dbl: a[3] } : {}) });
const say = (g) => ({ f: 'game', type: g.x ? 'x01' : 'cricket', config: config(g), actions: g.acts.map(json), steps: false });
for (let step = 0; step < 90; step++) {
  const run = games.filter((g) => !g.last?.finished), routes = ask(run.map((g) => ({ f: 'route', rem: g.x ? (g.last ? g.last.remaining[g.last.side] : g.start) : 2, left: 3, out: RULE[g.out] })));
  run.forEach((g, i) => { const rem = g.x ? (g.last ? g.last.remaining[g.last.side] : g.start) : 0, way = routes[i].route;
    if (g.x && way && rnd() < 0.45) g.acts.push(rnd() < 0.5 ? [1, ...way.map((d) => d.n * 4 + d.m)] : [0, rem, int(0, 3), int(-1, 3)]);
    else if (g.x && rnd() < 0.4) g.acts.push([0, rnd() < 0.9 ? int(0, 140) : 180, 0, int(-1, 2)]);
    else g.acts.push([1, ...Array.from({ length: g.x ? int(1, 3) : 3 }, () => { const [n, m] = !g.x && rnd() < 0.7 ? [one(T), int(1, 2)] : dart(); return n * 4 + m; })]); });
  ask(run.map(say)).forEach((a, i) => { run[i].last = a.states[0]; run[i].stats = a.stats; });
}
const num = (v) => (v === null || v === undefined || v === false ? -1 : v === true ? 1 : v);
for (const g of games) {
  const s = g.last, st = g.stats, head = g.x ? `x ${g.n} ${g.start} ${g.in} ${g.out} ${g.legs} ${g.first % g.n}` : `c ${g.n} ${g.sc} ${g.legs} ${g.first % g.n}`;
  const state = g.x ? [...s.remaining, ...s.opened.map(Number), ...s.legsWon, s.finished ? -1 : s.side, num(s.winner)] : [...(s.finished ? [] : s.marks.flatMap((m) => T.map((t) => m[t]))), ...(s.finished ? [] : s.points), ...s.legsWon, s.finished ? -1 : s.side, num(s.winner)];
  const stat = st.flatMap((x) => (g.x ? [x.points, x.darts, x.f9points, x.f9darts, x.t180, x.t140, x.t100, x.t60, x.high, x.hiCo, x.checkouts, x.dblDarts, num(x.bestLeg), x.legsWon, x.busts, x.visits] : [x.marks, x.darts, x.rounds, x.fivePlus, x.highMarks, x.legsWon]));
  out.push(`${head} : ${g.acts.map((a) => a.join(',')).join(' ')} = ${state.join(' ')} | ${stat.join(' ')}`);
}
fs.writeFileSync(new URL('cases.txt', import.meta.url), out.join('\n') + '\n'); console.log(out.length, 'cases;', games.filter((g) => g.x && g.last.finished).length, 'finished X01,', games.filter((g) => !g.x && g.last.finished).length, 'finished Cricket');
