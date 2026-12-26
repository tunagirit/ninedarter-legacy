package com.renstek.ninedarter.legacy;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Vibrator;
import android.text.InputFilter;
import android.view.KeyEvent;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** The pages of the app. Everything stays on the phone: no network, no account. */
public final class Main extends Activity implements Panel.Pages {
  static final String VERSION = "0.1.2";
  private static final int HOME = 0, SETUP = 1, GAME = 2, RESULT = 3, HISTORY = 4, SETTINGS = 5, STATS = 6;
  private static final int F = Panel.FIXED, B = Panel.BOLD, L = Panel.LEFT;
  private static final int KEEP = 60, MOST = 6;

  private Panel v; private SharedPreferences store; private final Handler clock = new Handler();
  private int page = HOME; private Match match, shown; private JSONObject set; private JSONArray people, history; private Match draft;
  private String typed = ""; private final int[] darts = new int[3]; private int thrown, times = 1; private boolean waiting;
  private JSONArray earlier; private float place; private boolean listed; // the history before the match that just ended; the way back to the list
  private Object speech; private String[] ask; private Runnable[] answers; private String question;

  // ---------- start and end ----------
  @Override public void onCreate(Bundle b) {
    super.onCreate(b); requestWindowFeature(Window.FEATURE_NO_TITLE);
    store = getSharedPreferences("ninedarter", 0); set = object("settings"); people = array("people"); history = array("history");
    try { match = store.contains("match") ? Match.load(new JSONObject(text("match", ""))) : null; } catch (Exception e) { match = null; }
    if (match != null && match.finished()) match = null;
    look(); v = new Panel(this, this); setContentView(v); v.requestFocus(); voice();
  }
  @Override protected void onResume() { super.onResume(); if (page == GAME) bots(); }
  @Override protected void onPause() { super.onPause(); clock.removeCallbacks(bot); waiting = false; }
  @Override protected void onDestroy() { super.onDestroy(); if (speech != null) Voice.close(speech); }
  @SuppressWarnings("deprecation") private void voice() {
    if (speech == null && set.optBoolean("voice", true) && Integer.parseInt(Build.VERSION.SDK) >= 4) try { speech = Voice.open(this); } catch (Throwable e) { speech = null; }
  }
  private void say(String t) { if (speech != null && set.optBoolean("voice", true)) Voice.say(speech, t, turkish() ? "tr" : "en"); }
  private void buzz(int ms) { if (set.optBoolean("buzz", true)) try { ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(ms); } catch (Exception e) { /* no motor */ } }

  private JSONObject object(String k) { try { return new JSONObject(text(k, "{}")); } catch (JSONException e) { return new JSONObject(); } }
  private JSONArray array(String k) { try { return new JSONArray(text(k, "[]")); } catch (JSONException e) { return new JSONArray(); } }
  /** Android 1.1 doubles the quotation marks of what it stores and cannot read it again, so everything is written without signs like that. */
  @SuppressWarnings("deprecation") private String text(String k, String none) { return store.contains(k) ? URLDecoder.decode(store.getString(k, "")) : none; }
  @SuppressWarnings("deprecation") private void save(String k, String text) { SharedPreferences.Editor e = store.edit(); if (text == null) e.remove(k); else e.putString(k, URLEncoder.encode(text)); e.commit(); }
  private void option(String k, Object x) { try { set.put(k, x); } catch (JSONException e) { return; } save("settings", set.toString()); look(); v.refresh(); }
  private void saveMatch() { try { save("match", match == null ? null : match.save().toString()); } catch (JSONException e) { /* only numbers and names */ } }
  private void look() { Look.set(set.optInt("hue", 50), set.optBoolean("dark", true)); }
  private boolean turkish() { return set.optString("lang", Locale.getDefault().getLanguage()).equals("tr"); }
  private String t(String tr, String en) { return turkish() ? tr : en; }
  static String one(double x) { long n = Math.round(x * 10); return n / 10 + "." + n % 10; }

  private void go(int p) {
    page = p; question = null; clock.removeCallbacks(bot); waiting = false; typed = ""; thrown = 0; times = 1;
    if (p == GAME) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    v.toTop(); if (p == GAME) bots();
  }
  @Override public boolean onKeyDown(int code, KeyEvent e) { return code == KeyEvent.KEYCODE_BACK && back() || super.onKeyDown(code, e); }
  public boolean back() {
    if (question != null) { question = null; v.unfocus(); v.refresh(); return true; }
    if (page == HOME) return false;
    if (page == RESULT && listed) { go(HISTORY); v.scroll = place; return true; }
    go(page == STATS ? GAME : HOME); return true;
  }
  /** A question on top of the page */
  private void ask(String q, String[] labels, Runnable[] acts) { question = q; ask = labels; answers = acts; v.unfocus(); v.refresh(); }

  // ---------- pages ----------
  public void build(float w, float h) {
    v.cover = 0;
    switch (page) { case SETUP: setup(w, h); break; case GAME: if (match.type == 0) x01(w, h); else cricket(w, h); break; case RESULT: case STATS: result(w, h); break; case HISTORY: history(w, h); break; case SETTINGS: settings(w, h); break; default: home(w, h); }
    if (question != null) question(w, h);
  }
  private void bar(float w, String title) {
    v.top = 48; v.add(0, 0, w, 48, "", 0, Look.surface, 0, F, null).radius = 0;
    v.add(6, 5, 38, 38, "", 0, Look.high, Look.on, F | Panel.BACK, () -> back()).radius = 19;
    v.add(54, 5, w - 60, 38, title, 19, 0, Look.on, F | L | B, null);
  }
  private void question(float w, float h) {
    v.cover = v.boxes.size();
    v.add(0, 0, w, h, "", 0, 0xb0000000, 0, F, null).radius = 0;
    int n = ask.length; float bw = Math.min(w - 24, 320), rh = Math.min(46, (h - 70) / n - 6), bh = 58 + n * (rh + 6), x = (w - bw) / 2, y = (h - bh) / 2;
    v.add(x, y, bw, bh, "", 0, Look.low, 0, F, null); v.add(x + 14, y + 8, bw - 28, 38, question, 17, 0, Look.on, F | B, null);
    for (int i = 0; i < n; i++) { final Runnable r = answers[i]; v.add(x + 12, y + 50 + i * (rh + 6), bw - 24, rh, ask[i], 16, i == 0 ? Look.primary : Look.highest, i == 0 ? Look.onPrimary : Look.on, F | B, () -> { question = null; v.unfocus(); v.refresh(); if (r != null) r.run(); }); }
  }

  private void home(float w, float h) {
    boolean wide = w > h && w > 420; float m = Math.max(12, (w - 700) / 2), cw = w - 2 * m, lw = wide ? cw * 0.38f : cw;
    float logo = wide ? Math.min(120, h * 0.34f) : Math.min(84, h * 0.17f), y = wide ? Math.max(10, h * 0.2f) : 12;
    v.add(m + (lw - logo) / 2, y, logo, logo, "", 0, 0, 0, Panel.LOGO, null); y += logo + 2;
    v.add(m, y, lw, 34, "ninedarter", 26, 0, Look.on, B, null); v.add(m, y + 30, lw, 18, "legacy", 13, 0, Look.muted, 0, null); y += 56;
    float x = m; if (wide) { x = m + lw + 14; cw -= lw + 14; y = Math.max(12, (h - (match != null ? 268 : 206)) / 2); }
    if (match != null) { v.add(x, y, cw, 54, t("Devam et", "Continue"), 18, Look.tertiaryC, Look.onTertiaryC, B, () -> go(GAME)).sub = match.title() + " · " + names(match); y += 62; }
    float half = (cw - 8) / 2;
    v.add(x, y, half, 84, "501", 28, Look.primaryC, Look.onPrimaryC, B, () -> start(0)).sub = "301 · 501 · 701"; v.add(x + half + 8, y, half, 84, "Cricket", 24, Look.secondaryC, Look.onSecondaryC, B, () -> start(1)).sub = "20 – 15 · Bull"; y += 92;
    v.add(x, y, cw, 48, t("Geçmiş ve istatistik", "History and statistics"), 16, Look.high, Look.on, 0, () -> go(HISTORY)); y += 56;
    v.add(x, y, cw, 48, t("Ayarlar", "Settings"), 16, Look.high, Look.on, 0, () -> go(SETTINGS));
  }
  private static String names(Match m) { StringBuffer s = new StringBuffer(); for (int i = 0; i < m.count(); i++) s.append(i > 0 ? ", " : "").append(m.name(i)); return s.toString(); }

  // ---------- a new match ----------
  private void start(int type) {
    draft = new Match(); draft.type = type; JSONObject o = set.optJSONObject("last" + type);
    if (o != null) { draft.start = o.optInt("start", 501); draft.in = o.optInt("in"); draft.out = o.optInt("out", 1); draft.legs = o.optInt("legs", 2); draft.scoring = o.optInt("scoring", 1); if (o.optJSONArray("players") != null) try { draft.players = Match.copy(o.optJSONArray("players")); } catch (JSONException e) { /* starts with one player */ } }
    if (draft.count() == 0) draft.players.put(person(t("Oyuncu 1", "Player 1"), 50, 0)); go(SETUP);
  }
  private static JSONObject person(String name, int hue, int bot) { try { return new JSONObject().put("name", name).put("hue", hue).put("bot", bot); } catch (JSONException e) { throw new RuntimeException(e.toString()); } }
  private interface Pick { void take(int i); }
  /** A row of choices */
  private float choice(float x, float y, float w, String title, String[] names, int now, final Pick p) {
    v.add(x, y, w, 20, title, 13, 0, Look.muted, L, null); y += 22; float cw = (w - (names.length - 1) * 6) / names.length;
    for (int i = 0; i < names.length; i++) { final int k = i; v.add(x + i * (cw + 6), y, cw, 40, names[i], 15, i == now ? Look.primary : Look.high, i == now ? Look.onPrimary : Look.on, i == now ? B : 0, () -> { p.take(k); v.refresh(); }); }
    return y + 50;
  }
  private void setup(float w, float h) {
    bar(w, draft.type == 0 ? "X01" : "Cricket"); boolean wide = w > 560; float m = Math.max(12, (w - 760) / 2), cw = wide ? (w - 2 * m - 16) / 2 : w - 2 * m, y = 54; v.bottom = h - 60;
    v.add(m, y, cw, 20, t("Oyuncular", "Players"), 13, 0, Look.muted, L, null); y += 22;
    for (int i = 0; i < draft.count(); i++) {
      final int k = i; int hue = draft.hue(i);
      v.add(m, y, 40, 40, draft.bot(i) > 0 ? "B" + draft.bot(i) : first(draft.name(i)), 17, Look.player(hue), Look.onPlayer(hue), Panel.SHAPE | B, null);
      v.add(m + 46, y, cw - 46 - (draft.count() > 1 ? 88 : 0), 40, draft.name(i), 16, Look.low, Look.on, L, draft.bot(i) > 0 ? () -> level(k) : () -> name(k));
      if (draft.count() > 1) { v.add(m + cw - 82, y, 38, 40, "", 0, Look.high, Look.on, Panel.UP, () -> swap(k)); v.add(m + cw - 40, y, 40, 40, "\u00d7", 20, Look.high, Look.error, 0, () -> remove(k)); }
      y += 46;
    }
    if (draft.count() < MOST) { float half = (cw - 8) / 2; v.add(m, y, half, 42, t("+ Oyuncu", "+ Player"), 15, Look.secondaryC, Look.onSecondaryC, B, () -> choose()); v.add(m + half + 8, y, half, 42, "+ Bot", 15, Look.secondaryC, Look.onSecondaryC, B, () -> level(-1)); y += 52; }
    float x = m; if (wide) { x = m + cw + 16; y = 54; }
    if (draft.type == 0) {
      final int[] st = { 101, 301, 501, 701, 1001 }; y = choice(x, y, cw, t("Başlangıç", "Start"), new String[] { "101", "301", "501", "701", "1001" }, find(st, draft.start), i -> draft.start = st[i]);
      y = choice(x, y, cw, t("Bitiş", "Finish"), new String[] { t("Düz", "Straight"), t("Çift", "Double"), "Master" }, draft.out, i -> draft.out = i);
      y = choice(x, y, cw, t("Giriş", "Start with"), new String[] { t("Düz", "Straight"), t("Çift", "Double"), "Master" }, draft.in, i -> draft.in = i);
    } else y = choice(x, y, cw, t("Puanlama", "Scoring"), new String[] { t("Puansız", "No points"), t("Puanlı", "Points"), t("Yalnız çift/üçlü", "Only D/T") }, draft.scoring, i -> draft.scoring = i);
    final int[] legs = { 1, 2, 3, 4, 5 }; choice(x, y, cw, t("Kazanmak için leg", "Legs to win"), new String[] { "1", "2", "3", "4", "5" }, find(legs, draft.legs), i -> draft.legs = legs[i]);
    v.add(m, h - 54, w - 2 * m, 48, t("Başla", "Start"), 19, Look.primary, Look.onPrimary, F | B, () -> begin());
  }
  private static int find(int[] l, int x) { for (int i = 0; i < l.length; i++) if (l[i] == x) return i; return -1; }
  private static String first(String s) { return s.length() == 0 ? "?" : s.substring(0, 1).toUpperCase(); }
  private void players(JSONArray l) { draft.players = l; v.refresh(); }
  private void remove(int k) { JSONArray l = new JSONArray(); for (int i = 0; i < draft.count(); i++) if (i != k) l.put(draft.player(i)); players(l); }
  private void swap(int k) { int n = draft.count(), to = (k + n - 1) % n; JSONArray l = new JSONArray(); for (int i = 0; i < n; i++) l.put(draft.player(i == k ? to : i == to ? k : i)); players(l); }
  private int freeHue() { return freeHue(Look.HUES[0], -1); }
  /** This colour, or the first that no other player has. */
  private int freeHue(int hue, int but) { for (int i = 0; ; i++) { boolean used = false; for (int j = 0; j < draft.count(); j++) used |= j != but && draft.hue(j) == hue; if (!used || i == Look.HUES.length) return hue; hue = Look.HUES[i]; } }
  private boolean playing(String name) { return playing(name, -1); }
  private boolean playing(String name, int but) { for (int i = 0; i < draft.count(); i++) if (i != but && draft.name(i).equalsIgnoreCase(name)) return true; return false; }
  /** Known players first, or a new one */
  private void choose() {
    final String[] all = new String[5]; int n = 0; for (int i = 0; i < people.length() && n < 5; i++) if (!playing(people.optString(i))) all[n++] = people.optString(i);
    if (n == 0) { name(-1); return; }
    String[] l = new String[n + 1]; Runnable[] r = new Runnable[n + 1];
    for (int i = 0; i < n; i++) { final String s = all[i]; l[i + 1] = s; r[i + 1] = () -> { draft.players.put(person(s, freeHue(), 0)); v.refresh(); }; }
    l[0] = t("Yeni oyuncu", "New player"); r[0] = () -> name(-1); ask(t("Oyuncu ekle", "Add a player"), l, r);
  }
  private void name(final int k) {
    final EditText e = new EditText(this); e.setSingleLine(true); e.setFilters(new InputFilter[] { new InputFilter.LengthFilter(16) }); if (k >= 0) { e.setText(draft.name(k)); e.selectAll(); }
    final Runnable done = () -> {
      String s = e.getText().toString().trim(); if (s.length() == 0) return;
      for (int i = 0; i < people.length(); i++) if (people.optString(i).equalsIgnoreCase(s) && k < 0) s = people.optString(i); // "ada" is Ada
      if (playing(s, k)) { ask(t(s + " zaten oynuyor", s + " is already playing"), new String[] { "OK" }, new Runnable[] { null }); return; }
      if (k < 0) draft.players.put(person(s, freeHue(), 0)); else try { draft.player(k).put("name", s); } catch (JSONException x) { return; }
      v.refresh();
    };
    final AlertDialog d = new AlertDialog.Builder(this).setTitle(t("Oyuncunun adı", "Name of the player")).setView(e).setNegativeButton(t("Vazgeç", "Cancel"), null).setPositiveButton(t("Tamam", "OK"), (x, i) -> done.run()).show();
    e.setOnKeyListener((x, code, event) -> { if (code != KeyEvent.KEYCODE_ENTER) return false; if (event.getAction() == KeyEvent.ACTION_DOWN) { d.dismiss(); done.run(); } return true; });
    clock.postDelayed(() -> e.requestFocus(), 250); // Android 3 and 4.0 start on a button, once the window is there
  }
  private void level(final int k) {
    final int[] lv = { 1, 3, 5, 7, 9, 11 }; String[] l = new String[6]; Runnable[] r = new Runnable[6];
    for (int i = 0; i < 6; i++) { final int b = lv[i]; l[i] = "Bot " + b + "  (~" + Bot.AVG[b - 1] + ")"; r[i] = () -> { String s = "Bot " + b; for (int j = 2; playing(s, k); j++) s = "Bot " + b + " #" + j; JSONObject p = person(s, freeHue(200 + b * 8, k), b); if (k < 0) draft.players.put(p); else { JSONArray a = new JSONArray(); for (int j = 0; j < draft.count(); j++) a.put(j == k ? p : draft.player(j)); draft.players = a; } v.refresh(); }; }
    ask(t("Botun seviyesi", "Level of the bot"), l, r);
  }
  /** Asks before a running match is lost; true: wait for the answer. */
  private boolean running(final Runnable then) {
    if (match == null || match.actions.size() == 0) return false;
    ask(t("Süren maç silinsin mi?", "Drop the running match?"), new String[] { t("Sil, yenisini başlat", "Drop it, start new"), t("Vazgeç", "Cancel") }, new Runnable[] { () -> { match = null; then.run(); }, null }); return true;
  }
  private void begin() {
    if (running(() -> begin())) return;
    try { set.put("last" + draft.type, draft.save()); } catch (JSONException e) { return; }
    save("settings", set.toString());
    JSONArray l = new JSONArray(); for (int i = 0; i < draft.count(); i++) if (draft.bot(i) == 0) l.put(draft.name(i)); for (int i = 0; i < people.length() && l.length() < 30; i++) if (!playing(people.optString(i))) l.put(people.optString(i)); people = l; save("people", l.toString());
    try { match = Match.load(draft.save()); } catch (JSONException e) { return; }
    match.actions.clear(); match.date = System.currentTimeMillis(); match.replay(); saveMatch(); go(GAME);
  }

  // ---------- the match ----------
  private final Runnable bot = () -> { waiting = false; if (page != GAME || match == null || match.finished() || match.bot(match.side()) == 0) return; int l = match.bot(match.side()); push(match.type == 0 ? Bot.x01(match.x, l) : Bot.cricket(match.c, l)); };
  private void bots() { if (match != null && !match.finished() && match.bot(match.side()) > 0 && !waiting) { waiting = true; clock.postDelayed(bot, 1100); } }
  private void push(int[] a) {
    int p = match.side(); match.push(a); typed = ""; thrown = 0; times = 1;
    if (match.type == 0) { X01 x = match.x; X01.Visit last = x.legEnded ? x.legs.get(x.legs.size() - 1).visits.get(x.legs.get(x.legs.size() - 1).visits.size() - 1) : x.last(p);
      if (last.bust) say("Bust"); else if (x.legEnded) say(x.finished ? t("Oyun bitti, kazanan " + match.name(x.winner), "Game shot and the match, " + match.name(x.winner)) : t("Leg " + match.name(p), "Game shot, " + match.name(p))); else say(turkish() && last.score == 180 ? "Yüz seksen!" : last.score == 0 ? t("Sıfır", "No score") : String.valueOf(last.score));
    } else if (match.legEnded()) say(t("Leg ", "Game shot, ") + match.name(p));
    if (match.finished()) { over(); return; }
    saveMatch(); v.update(); bots();
  }
  private void over() {
    buzz(300); earlier = history; JSONArray l = new JSONArray(); try { l.put(match.save()); } catch (JSONException e) { /* only numbers and names */ } for (int i = 0; i < history.length() && i < KEEP - 1; i++) l.put(history.opt(i)); history = l; save("history", l.toString());
    shown = match; match = null; saveMatch(); listed = false; go(RESULT);
  }
  /** The last score was wrong: out of the history again, and the match goes on. */
  private void reopen() { history = earlier; save("history", history.toString()); match = shown; match.undo(); buzz(15); saveMatch(); go(GAME); }
  private void undo() {
    if (thrown > 0) { thrown--; buzz(15); v.update(); return; }
    if (typed.length() > 0) { typed = ""; buzz(15); v.update(); return; }
    clock.removeCallbacks(bot); waiting = false; if (match.undo()) { buzz(15); saveMatch(); } v.update(); bots();
  }
  private void more() {
    ask(match.title(), new String[] { t("Maça dön", "Back to the match"), t("İstatistik", "Statistics"), t("Sonra devam et", "Continue later"), t("Maçı sil", "Drop the match") }, new Runnable[] { null, () -> { shown = match; go(STATS); }, () -> go(HOME), () -> { if (match.actions.size() == 0) { drop(); return; } ask(t("Maç silinsin mi?", "Drop this match?"), new String[] { t("Vazgeç", "Cancel"), t("Sil", "Drop it") }, new Runnable[] { null, () -> drop() }); } });
  }
  private void drop() { match = null; saveMatch(); go(HOME); }
  private void gameBar(float w) {
    int leg = 1; for (int i = 0; i < match.count(); i++) leg += match.type == 0 ? match.x.legsWon[i] : match.c.legsWon[i];
    v.add(5, 4, 36, 34, "", 0, Look.high, Look.on, F | Panel.BACK, () -> back()).radius = 17; v.add(46, 4, w - 46 - 126, 34, match.title() + " · Leg " + leg, 15, 0, Look.on, F | L | B, null);
    v.add(w - 122, 4, 66, 34, t("Geri al", "Undo"), 13, Look.secondaryC, Look.onSecondaryC, F, () -> undo()); v.add(w - 51, 4, 46, 34, "\u2022\u2022\u2022", 15, Look.high, Look.on, F, () -> more());
  }
  private boolean mine() { return match.bot(match.side()) == 0; }

  private void x01(float w, float h) {
    gameBar(w); boolean wide = w > h; X01 x = match.x; int n = match.count(); float kw = wide ? Math.min(w * 0.5f, 420) : w, kx = w - kw, ky = 42, kh = h - 42;
    if (!wide) { kh = Math.min(h * 0.56f, 330); ky = h - kh; }
    // cards
    float ax = 5, ay = 42, aw = (wide ? kx : w) - 10, ah = (wide ? h : ky) - 47; int cols = n <= 1 ? 1 : aw > 480 && n > 2 ? 3 : 2, rows = (n + cols - 1) / cols; if (wide && n <= 3 && ah / n > 70) { cols = 1; rows = n; }
    float cw = (aw - (cols - 1) * 5) / cols, ch = (ah - (rows - 1) * 5) / rows;
    int[] way = !mine() || x.remaining[x.side] > 180 || !x.opened[x.side] ? null : Darts.route(x.remaining[x.side], 3, x.out); // small cards have no room for it
    for (int i = 0; i < n; i++) {
      float cx = ax + i % cols * (cw + 5), cy = ay + i / cols * (ch + 5); boolean on = i == x.side; int hue = match.hue(i), bg = on ? Look.player(hue) : Look.low, fg = on ? Look.onPlayer(hue) : Look.on; X01.Visit l = x.last(i);
      Panel.Box b = v.add(cx, cy, cw, ch, "", 0, bg, fg, F | (on ? Panel.RING : 0), null); b.radius = Math.min(18, ch / 3);
      if (ch < 54) { // many players on a small screen: the name beside the score
        v.add(cx + 8, cy + 2, cw * 0.5f, ch * 0.54f, match.name(i), 13, 0, fg, F | L | B, null); v.add(cx + 8, cy + ch * 0.52f, cw * 0.5f, ch * 0.4f, "Leg " + x.legsWon[i], 10, 0, fg, F | L, null);
        v.add(cx + cw * 0.54f, cy, cw * 0.44f, ch, String.valueOf(x.remaining[i]), Math.min(30, ch * 0.66f), 0, fg, F | B, null); continue;
      }
      float s = Math.min(ch * (ch > 62 ? ch < 90 ? 0.4f : 0.42f : 0.5f), Math.min(cw * 0.36f, 92)), nh = Math.min(22, ch * 0.28f);
      v.add(cx + 9, cy + 3, cw - 46, nh, match.name(i), Math.min(14, nh * 0.8f), 0, fg, F | L | B, null); v.add(cx + cw - 38, cy + 3, 30, nh, String.valueOf(x.legsWon[i]), Math.min(15, nh * 0.85f), 0, fg, F | B, null);
      boolean foot = ch > 62; v.add(cx + 4, cy + nh, cw - 8, ch - nh - (foot ? 22 : 2), String.valueOf(x.remaining[i]), s, 0, fg, F | B, null);
      if (foot) { int[] route = on && x.remaining[i] <= 180 && x.opened[i] ? Darts.route(x.remaining[i], 3, x.out) : null; String f = route == null ? "" : labels(route); if (route == null) f = "\u00d8 " + one(X01.avg(x.stats(i))) + (l == null ? "" : "  ·  " + (l.bust ? "Bust" : String.valueOf(l.score))); v.add(cx + 6, cy + ch - 23, cw - 12, 19, f, 13, 0, route != null ? Look.primary : fg, F | (route != null ? B : 0), null); }
    }
    // keys
    float g = 5, dh = Math.min(44, kh * 0.17f), bh = (kh - dh - 6 * g) / 5, bw = (kw - 10 - 2 * g) / 3; boolean me = mine(); String tx = me ? typed : t("Bot atıyor", "The bot throws");
    v.add(kx + 5, ky + g, kw - 10 - (me ? 0 : 0), dh, tx.length() == 0 ? way != null && ch <= 62 ? labels(way) : t("Skoru yaz", "Type the score") : tx, tx.length() == 0 || !me ? 15 : 24, Look.low, tx.length() == 0 || !me ? Look.muted : Look.on, F | B, null);
    int[] fast = { 26, 41, 45, 60, 85, 100 }; float fy = ky + dh + 2 * g, fw = (kw - 10 - 5 * 4) / 6;
    for (int i = 0; i < 6; i++) { final int f = fast[i]; v.add(kx + 5 + i * (fw + 4), fy, fw, bh * 0.8f, String.valueOf(f), 14, Look.secondaryC, Look.onSecondaryC, F, me ? () -> score(f) : null); }
    fy += bh * 0.8f + g; bh = (ky + kh - fy - 4 * g) / 4; float ts = Math.min(24, bh * 0.55f);
    for (int i = 0; i < 12; i++) {
      final int d = i < 9 ? i + 1 : i == 9 ? -1 : i == 10 ? 0 : -2; boolean ok = d == -2;
      v.add(kx + 5 + i % 3 * (bw + g), fy + i / 3 * (bh + g), bw, bh, ok ? "OK" : String.valueOf(d), ts, ok ? Look.primary : d == -1 ? Look.highest : Look.high, ok ? Look.onPrimary : Look.on, F | B | (d == -1 ? Panel.BACK : 0), me ? () -> key(d) : null);
    }
  }
  private static String labels(int[] r) { StringBuffer s = new StringBuffer(); for (int i = 0; i < r.length; i++) s.append(i > 0 ? "  " : "").append(Darts.label(r[i])); return s.toString(); }
  /** A digit, -1: take the last one away, -2: enter */
  public void key(int d) {
    if (d == -2 && question != null) { Runnable r = answers[0]; question = null; v.refresh(); if (r != null) r.run(); return; }
    if (d == -2 && page != GAME) { if (page == HOME) { if (match != null) go(GAME); else start(0); } else if (page == SETUP) begin(); else if (page == RESULT) go(HOME); return; }
    if (d == -2 && page == GAME && match.type == 1 && mine() && question == null) { enter(); return; }
    if (page != GAME || question != null || match == null || match.type != 0 || !mine()) return;
    buzz(12); if (d == -2) { score(typed.length() == 0 ? 0 : Integer.parseInt(typed)); return; }
    if (d == -1) typed = typed.length() > 0 ? typed.substring(0, typed.length() - 1) : ""; else { String s = typed.equals("0") ? "" + d : typed + d; if (Integer.parseInt(s) <= 180) typed = s; }
    v.update();
  }
  private void score(final int s) {
    X01 x = match.x; final int rem = x.remaining[x.side]; boolean open = x.opened[x.side]; int least = open ? Darts.minDarts(rem, x.out) : Darts.opening(rem, x.in, x.out, true);
    if (!Darts.possible(s) || !open && s > 0 && s != rem && Darts.opening(s, x.in, x.out, false) == 0 || s == rem && least == 0) { typed = ""; buzz(120); ask(s == rem ? t(s + " ile bitirilemez", s + " cannot be finished") : t(s + " üç okla atılamaz", s + " is not possible"), new String[] { "OK" }, new Runnable[] { null }); return; }
    if (s != rem || least == 3) { push(new int[] { 0, s, 0, -1 }); return; }
    final int n = 4 - least; String[] l = new String[n]; Runnable[] r = new Runnable[n]; for (int i = 0; i < n; i++) { final int u = 3 - i; l[i] = u + t(". okla", u == 1 ? "st dart" : u == 2 ? "nd dart" : "rd dart"); r[i] = () -> push(new int[] { 0, s, u, -1 }); }
    ask(t("Kaçıncı okla bitti?", "Finished with which dart?"), l, r);
  }

  private void cricket(float w, float h) {
    gameBar(w); boolean wide = w > h, me = mine(); Cricket c = match.c.preview(darts, thrown); int n = match.count(); float kw = wide ? Math.min(w * 0.48f, 400) : w, kx = w - kw, kh = wide ? h - 42 : Math.min(h * 0.42f, 260), ky = h - kh;
    // the board: the first half of the players left of the numbers, the others right
    float aw = (wide ? kx : w) - 10, ah = (wide ? h : ky) - 46, hh = Math.min(52, ah * 0.22f), rh = (ah - hh) / 7, nw = Math.min(54, aw / (n + 1)), pw = (aw - nw) / n; int left = Math.max(1, n / 2); float nx = 5 + left * pw;
    for (int i = 0; i < n; i++) {
      float cx = i < left ? 5 + i * pw : nx + nw + (i - left) * pw; boolean on = i == match.c.side; int hue = match.hue(i);
      Panel.Box b = v.add(cx + 1, 42, pw - 2, ah, "", 0, on ? Look.player(hue) : Look.low, 0, F | (on ? Panel.RING : 0), null); b.radius = 14; int fg = on ? Look.onPlayer(hue) : Look.on;
      boolean slim = pw < 66; String who = !slim ? match.name(i) : match.bot(i) > 0 ? "B" + match.bot(i) : match.name(i).substring(0, Math.min(pw < 44 ? 3 : 4, match.name(i).length())); float side = slim ? 0 : 5;
      v.add(cx + side, 43, pw - 2 * side, hh * 0.42f, who + (match.legs > 1 ? "  " + match.c.legsWon[i] : ""), Math.min(13, hh * 0.32f), 0, fg, F, null); v.add(cx + 5, 43 + hh * 0.38f, pw - 10, hh * 0.6f, match.scoring == Cricket.NONE ? closed(c, i) + "/7" : String.valueOf(c.points[i]), Math.min(24, hh * 0.5f), 0, fg, F | B, null);
      for (int k = 0; k < 7; k++) v.add(cx, 42 + hh + k * rh, pw, rh - 1, "", 0, 0, on ? Look.onPlayer(hue) : Look.primary, F | Panel.MARK, null).mark = c.marks[i][k];
    }
    for (int k = 0; k < 7; k++) { boolean dead = !c.someOpen(-1, k); v.add(nx + 2, 42 + hh + k * rh, nw - 4, rh - 1, k == 6 ? "Bull" : String.valueOf(Cricket.TARGETS[k]), Math.min(17, rh * 0.62f), 0, dead ? Look.outline : Look.on, F | B, null); }
    // keys: the kind, then the number
    float g = 5, y = ky + g, dh = Math.min(38, kh * 0.17f), bh = (kh - dh - 6 * g) / 4, dw = (kw - 10 - 3 * g) / 4; if (wide) bh = Math.min(bh, 74);
    for (int i = 0; i < 3; i++) v.add(kx + 5 + i * (dw + g), y, dw, dh, i < thrown ? Darts.label(darts[i]) : me ? String.valueOf(i + 1) : "\u2022", 15, i < thrown ? Look.tertiaryC : Look.low, i < thrown ? Look.onTertiaryC : Look.outline, F | (i < thrown ? B : 0), null);
    v.add(kx + 5 + 3 * (dw + g), y, dw, dh, me ? "OK" : "Bot", 16, me ? Look.primary : Look.low, me ? Look.onPrimary : Look.muted, F | B, me ? () -> enter() : null); y += dh + g;
    String[] kinds = { t("Tek", "Single"), t("Çift", "Double"), t("Üçlü", "Treble") }; float tw = (kw - 10 - 2 * g) / 3;
    for (int i = 0; i < 3; i++) { final int m = i + 1; v.add(kx + 5 + i * (tw + g), y, tw, bh, kinds[i], Math.min(16, bh * 0.45f), times == m ? Look.tertiaryC : Look.high, times == m ? Look.onTertiaryC : Look.on, F | (times == m ? B : 0), me ? () -> { times = m; v.update(); } : null); } y += bh + g;
    for (int i = 0; i < 6; i++) { final int k = Cricket.TARGETS[i]; v.add(kx + 5 + i % 3 * (tw + g), y + i / 3 * (bh + g), tw, bh, (times == 3 ? "T" : times == 2 ? "D" : "") + k, Math.min(22, bh * 0.52f), Look.secondaryC, Look.onSecondaryC, F | B, me ? () -> dart(Darts.dart(k, times)) : null); } y += 2 * (bh + g);
    v.add(kx + 5, y, tw, bh, "25", Math.min(20, bh * 0.5f), Look.secondaryC, Look.onSecondaryC, F | B, me ? () -> dart(Darts.dart(25, 1)) : null); v.add(kx + 5 + tw + g, y, tw, bh, "Bull", Math.min(20, bh * 0.5f), Look.secondaryC, Look.onSecondaryC, F | B, me ? () -> dart(Darts.dart(25, 2)) : null); v.add(kx + 5 + 2 * (tw + g), y, tw, bh, t("Iska", "Miss"), Math.min(17, bh * 0.45f), Look.highest, Look.on, F, me ? () -> dart(Darts.MISS) : null);
  }
  private static int closed(Cricket c, int p) { int n = 0; for (int k = 0; k < 7; k++) if (c.marks[p][k] >= 3) n++; return n; }
  private void dart(int d) { if (thrown > 2) return; buzz(15); darts[thrown++] = d; times = 1; if (thrown == 3 || match.c.preview(darts, thrown).legEnded) enter(); else v.update(); }
  /** Darts that were not entered missed */
  private void enter() { while (thrown < 3 && !match.c.preview(darts, thrown).legEnded) darts[thrown++] = Darts.MISS; push(Bot.action(darts, thrown)); }

  // ---------- result, history, settings ----------
  private void result(float w, float h) {
    final Match m = shown; boolean done = m.finished(); bar(w, done ? t("Kazanan: ", "Winner: ") + m.name(m.winner()) : t("İstatistik", "Statistics")); if (done && page == RESULT) v.bottom = h - 60;
    if (done && page == RESULT && !listed) { v.boxes.get(v.boxes.size() - 1).w = w - 60 - 78; v.add(w - 77, 5, 72, 38, t("Geri al", "Undo"), 14, Look.secondaryC, Look.onSecondaryC, F, () -> reopen()); }
    int n = m.count(); float mx = Math.max(10, (w - 760) / 2), cw = w - 2 * mx, tw = Math.min(150, cw * 0.38f), pw = (cw - tw) / n, y = 54;
    for (int i = 0; i < n; i++) v.add(mx + tw + i * pw + 2, y, pw - 4, 36, m.name(i), 15, Look.player(m.hue(i)), Look.onPlayer(m.hue(i)), B | (done && i == m.winner() ? Panel.RING : 0), null); y += 42;
    String[] title = m.type == 0 ? new String[] { "Leg", t("Ortalama", "Average"), t("İlk 9 ok", "First 9"), "180", "140+", "100+", "60+", t("En yüksek", "Highest"), t("En iyi bitiş", "Best finish"), t("Bitiş %", "Checkout %"), t("En kısa leg", "Best leg"), t("Ok", "Darts") } : new String[] { "Leg", "MPR", t("İşaret", "Marks"), t("5+ işaret", "5+ marks"), t("En yüksek", "Highest"), t("Ok", "Darts") };
    boolean bots = false; for (int i = 0; i < n; i++) bots |= m.bot(i) > 0; int line = 0;
    for (int r = 0; r < title.length; r++) {
      if (m.type == 0 && r == 9 && !bots) continue; // nobody counted the darts at a double
      if (line++ % 2 == 0) v.add(mx, y, cw, 30, "", 0, Look.low, 0, 0, null).radius = 8; v.add(mx + 8, y, tw - 8, 30, title[r], 14, 0, Look.muted, L, null);
      for (int i = 0; i < n; i++) v.add(mx + tw + i * pw, y, pw, 30, m.type == 0 && r == 9 && m.bot(i) == 0 ? "-" : cell(m, m.stats(i), r), 15, 0, Look.on, r < 2 ? B : 0, null); y += 31;
    }
    if (done && page == RESULT) { float half = (w - 2 * mx - 8) / 2; v.add(mx, h - 54, half, 48, t("Rövanş", "Rematch"), 17, Look.primary, Look.onPrimary, F | B, () -> rematch(m)); v.add(mx + half + 8, h - 54, half, 48, t("Ana ekran", "Home"), 17, Look.high, Look.on, F, () -> go(HOME)); }
  }
  private static String cell(Match m, int[] s, int r) {
    if (m.type == 1) { switch (r) { case 0: return "" + s[Cricket.LEGS]; case 1: return Math.round(Cricket.mpr(s) * 100) / 100 + "." + two(Math.round(Cricket.mpr(s) * 100) % 100); case 2: return "" + s[Cricket.MARKS]; case 3: return "" + s[Cricket.FIVE]; case 4: return "" + s[Cricket.HIGH]; default: return "" + s[Cricket.DARTS]; } }
    switch (r) { case 0: return "" + s[X01.LEGS]; case 1: return one(X01.avg(s)); case 2: return one(s[X01.F9DARTS] == 0 ? 0 : s[X01.F9POINTS] * 3.0 / s[X01.F9DARTS]); case 3: return "" + s[X01.T180]; case 4: return "" + s[X01.T140]; case 5: return "" + s[X01.T100]; case 6: return "" + s[X01.T60]; case 7: return "" + s[X01.HIGH]; case 8: return s[X01.HICO] == 0 ? "-" : "" + s[X01.HICO]; case 9: return s[X01.DBL] == 0 ? "-" : one(s[X01.CHECKOUTS] * 100.0 / s[X01.DBL]); case 10: return s[X01.BEST] < 0 ? "-" : "" + s[X01.BEST]; default: return "" + s[X01.DARTS]; }
  }
  private static String two(long n) { return n < 10 ? "0" + n : "" + n; }
  private void rematch(final Match m) { if (running(() -> rematch(m))) return; try { match = Match.load(m.save()); } catch (JSONException e) { return; } match.actions.clear(); match.first = (match.first + 1) % match.count(); match.date = System.currentTimeMillis(); match.replay(); saveMatch(); go(GAME); }

  private Match old(int i) { try { Match m = Match.load(history.getJSONObject(i)); return m.finished() ? m : null; } catch (Exception e) { return null; } }
  private void history(float w, float h) {
    bar(w, t("Geçmiş", "History")); float m = Math.max(10, (w - 760) / 2), cw = w - 2 * m, y = 54;
    if (history.length() == 0) { v.add(m, y + 30, cw, 40, t("Henüz biten maç yok", "No finished match yet"), 16, 0, Look.muted, 0, null); return; }
    // the sums of the people, over the kept matches
    java.util.ArrayList<String> names = new java.util.ArrayList<String>(); java.util.ArrayList<int[]> sums = new java.util.ArrayList<int[]>(); // matches, won, points, darts, marks, rounds
    Match[] all = new Match[history.length()];
    for (int i = 0; i < all.length; i++) { Match x = all[i] = old(i); if (x == null) continue; for (int p = 0; p < x.count(); p++) { if (x.bot(p) > 0) continue; int k = names.size() - 1; while (k >= 0 && !names.get(k).equalsIgnoreCase(x.name(p))) k--; if (k < 0) { k = names.size(); names.add(x.name(p)); sums.add(new int[6]); } int[] s = sums.get(k), t = x.stats(p); s[0]++; if (x.winner() == p) s[1]++; if (x.type == 0) { s[2] += t[X01.POINTS]; s[3] += t[X01.DARTS]; } else { s[4] += t[Cricket.MARKS]; s[5] += t[Cricket.ROUNDS]; } } }
    for (int k = 0; k < names.size() && k < 8; k++) { int[] s = sums.get(k); v.add(m, y, cw, 46, names.get(k), 16, Look.secondaryC, Look.onSecondaryC, L | B, null).sub = s[0] + t(" maç · ", s[0] == 1 ? " match · " : " matches · ") + s[1] + t(" galibiyet", " won") + (s[3] > 0 ? " · \u00d8 " + one(s[2] * 3.0 / s[3]) : "") + (s[5] > 0 ? " · MPR " + one((double) s[4] / s[5]) : ""); y += 52; }
    y += 6; for (int i = 0; i < all.length; i++) { final Match x = all[i]; if (x == null) continue; v.add(m, y, cw, 46, x.title() + " · " + x.name(x.winner()), 15, Look.low, Look.on, L, () -> { shown = x; listed = true; place = v.scroll; go(RESULT); }).sub = new java.text.SimpleDateFormat("dd.MM.yyyy HH:mm").format(new java.util.Date(x.date)) + " · " + names(x); y += 52; }
    v.add(m, y + 6, cw, 42, t("Geçmişi sil", "Delete the history"), 15, Look.high, Look.error, 0, () -> ask(t("Bütün geçmiş silinsin mi?", "Delete the whole history?"), new String[] { t("Vazgeç", "Cancel"), t("Sil", "Delete") }, new Runnable[] { null, () -> { history = new JSONArray(); save("history", null); v.toTop(); } }));
  }
  private void settings(float w, float h) {
    bar(w, t("Ayarlar", "Settings")); float m = Math.max(12, (w - 520) / 2), cw = w - 2 * m, y = 54; String[] yes = { t("Açık", "On"), t("Kapalı", "Off") };
    y = choice(m, y, cw, t("Dil", "Language"), new String[] { "Türkçe", "English" }, turkish() ? 0 : 1, i -> option("lang", i == 0 ? "tr" : "en"));
    y = choice(m, y, cw, t("Görünüm", "Look"), new String[] { t("Koyu", "Dark"), t("Açık", "Light") }, Look.dark ? 0 : 1, i -> option("dark", i == 0 ? Boolean.TRUE : Boolean.FALSE));
    v.add(m, y, cw, 20, t("Renk", "Colour"), 13, 0, Look.muted, L, null); y += 22; int[] hs = { 50, 25, 350, 285, 250, 150 }; float s = Math.min(44, (cw - 30) / 6);
    for (int i = 0; i < 6; i++) { final int hue = hs[i]; v.add(m + i * (s + 6), y, s, s, "", 0, Look.ok(.65, .16, hue), 0, Panel.SHAPE | (hue == set.optInt("hue", 50) ? Panel.RING : 0), () -> option("hue", Integer.valueOf(hue))); } y += s + 12;
    if (Integer.parseInt(sdk()) >= 4) y = choice(m, y, cw, t("Sesli skor", "Spoken scores"), yes, set.optBoolean("voice", true) ? 0 : 1, i -> { option("voice", i == 0 ? Boolean.TRUE : Boolean.FALSE); voice(); });
    y = choice(m, y, cw, t("Titreşim", "Vibration"), yes, set.optBoolean("buzz", true) ? 0 : 1, i -> option("buzz", i == 0 ? Boolean.TRUE : Boolean.FALSE));
    v.add(m, y, cw, 40, "ninedarter legacy " + VERSION, 14, 0, Look.muted, 0, null).sub = "Renstek";
  }
  @SuppressWarnings("deprecation") private static String sdk() { return Build.VERSION.SDK; }
}
