// What the app has saved after the test: node saved.mjs ninedarter.xml, or after one step of it: node saved.mjs ninedarter.xml step
import fs from 'node:fs';
const xml = fs.readFileSync(process.argv[2], 'utf8'), get = (k) => { const m = new RegExp(`<string name="${k}">([^<]*)<`).exec(xml); return m && JSON.parse(decodeURIComponent(m[1].replace(/\+/g, ' ')).replace(/&quot;/g, '"').replace(/&#(\d+);/g, (_, n) => String.fromCharCode(n)).replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&apos;/g, "'").replace(/&amp;/g, '&')); };
let bad = 0; const ok = (n, v, more = '') => { console.log(`${v ? 'ok  ' : 'FAIL'} ${n} ${more}`); if (!v) bad++; };
const step = process.argv[3];
if (step) {
  const m = get('match'), a = m ? m.actions : [], people = m ? m.players.map((p) => p.name) : [], more = m ? JSON.stringify([people, m.legs, a]).slice(0, 160) : 'no match';
  const steps = {
    thrown: ['a visit and the answer of the bot are saved', () => a.length === 2 && a[0][0] === 0 && a[0][1] === 180 && a[1][0] === 1],
    undone: ['undo takes the visit of the bot and the own one back', () => m && a.length === 0],
    name: ['a player with a typed name plays', () => people.length === 3 && people[2].toLowerCase() === 'ada'],
    swipe: ['swipe and tap: three legs were picked', () => m && m.legs === 3],
    tap: ['tap: a score of 100, then the bot', () => a.length === 2 && a[0][0] === 0 && a[0][1] === 100 && a[1][0] === 1],
    killed: ['the match goes on after the app was killed', () => a.length === 3 && a[0][1] === 100 && a[2][0] === 0 && a[2][1] === 60],
    cricket: ['tap: T20 D19 Bull', () => m && m.type === 1 && JSON.stringify(a[0]) === '[1,83,78,102]'],
  };
  ok(steps[step][0], steps[step][1](), more); process.exit(bad ? 1 : 0);
}
const h = get('history') || [], m = get('match'), s = get('settings') || {}, x = h[0];
ok('an X01 match against a bot was played to the end', x && x.type === 0 && x.players.length === 2 && x.players[1].bot === 1 && x.actions.some((a) => a[0] === 1) && x.actions.filter((a) => a[0] === 0 && a[1] === 180).length === 4, x && JSON.stringify(x.actions).slice(0, 160));
ok('a Cricket match against a bot is running', m && m.type === 1 && m.players.length === 2 && m.actions.length >= 3, m && JSON.stringify(m.actions).slice(0, 120));
ok('settings are kept', s.lang === 'tr' && s.dark === false, JSON.stringify({ lang: s.lang, dark: s.dark }));
process.exit(bad ? 1 : 0);
