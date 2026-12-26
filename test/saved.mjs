// What the app has saved after the test: node saved.mjs ninedarter.xml
import fs from 'node:fs';
const xml = fs.readFileSync(process.argv[2], 'utf8'), get = (k) => { const m = new RegExp(`<string name="${k}">([^<]*)<`).exec(xml); return m && JSON.parse(m[1].replace(/&quot;/g, '"').replace(/&#(\d+);/g, (_, n) => String.fromCharCode(n)).replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&apos;/g, "'").replace(/&amp;/g, '&')); };
let bad = 0; const ok = (n, v, more = '') => { console.log(`${v ? 'ok  ' : 'FAIL'} ${n} ${more}`); if (!v) bad++; };
const h = get('history') || [], m = get('match'), s = get('settings') || {}, x = h[0];
ok('an X01 match against a bot was played to the end', x && x.type === 0 && x.players.length === 2 && x.players[1].bot === 1 && x.actions.some((a) => a[0] === 1) && x.actions.filter((a) => a[0] === 0 && a[1] === 180).length === 4, x && JSON.stringify(x.actions).slice(0, 160));
ok('a Cricket match against a bot is running', m && m.type === 1 && m.players.length === 2 && m.actions.length >= 3, m && JSON.stringify(m.actions).slice(0, 120));
ok('settings are kept', s.lang === 'tr' && s.dark === false, JSON.stringify({ lang: s.lang, dark: s.dark }));
process.exit(bad ? 1 : 0);
