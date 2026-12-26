package com.renstek.ninedarter.legacy;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.HashSet;
import java.util.Random;
import org.json.JSONArray;
import org.json.JSONObject;

/** Uses the real pages like a person, on the small Android of test/fake. Every test is a fault that was found by hand once. */
public final class Pages {
  private static int bad; private static Main app; private static Panel v; private static Canvas seen;
  private static void ok(String what, boolean good, Object more) { System.out.println((good ? "ok   " : "FAIL ") + what + (good ? "" : "  [" + more + "]")); if (!good) bad++; }

  // ---------- a person ----------
  private static void open() { app = new Main(); app.onCreate(null); app.onResume(); v = (Panel) app.content; draw(); }
  private static void fresh() { Context.stored.clear(); Context.stored.put("settings", URLEncoder.encode("{\"lang\":\"en\"}")); View.width = 320; View.height = 455; open(); }
  private static void draw() { seen = new Canvas(); v.onDraw(seen); }
  private static Panel.Box find(String text) { Panel.Box last = null; for (Panel.Box b : v.boxes) if (b.act != null && b.text.equals(text)) last = b; return last; } // a question lies on top
  /** Without drawing in between: a finger that is faster than the phone. */
  private static void fast(Panel.Box b) {
    boolean fixed = (b.flags & Panel.FIXED) != 0; if (!fixed) { if (b.y - v.scroll < v.top) v.scroll = b.y - v.top; if (b.y + b.h - v.scroll > v.bottom) v.scroll = b.y + b.h - v.bottom; }
    float x = (b.x + b.w / 2) * v.u, y = (b.y + b.h / 2 - (fixed ? 0 : v.scroll)) * v.u; v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x, y)); v.onTouchEvent(new MotionEvent(MotionEvent.ACTION_UP, x, y));
  }
  private static void tap(String... texts) { for (String t : texts) { draw(); Panel.Box b = find(t); if (b == null) { ok("there is a button " + t, false, seen.texts); continue; } fast(b); } draw(); }
  /** The choices of "Finish" come before those of "Start with". */
  private static void finish(String how) { draw(); for (Panel.Box b : v.boxes) if (b.act != null && b.text.equals(how)) { fast(b); break; } draw(); }
  private static void type(int s) { for (char c : String.valueOf(s).toCharArray()) tap(String.valueOf(c)); tap("OK"); }
  private static void backKey() { app.onKeyDown(KeyEvent.KEYCODE_BACK, null); draw(); }
  private static boolean has(String t) { draw(); for (String s : seen.texts) if (s.contains(t)) return true; return false; }
  private static void name(String n) { AlertDialog.field.setText(n); AlertDialog.yes.onClick(null, 0); draw(); }
  private static void add(String n) { tap("+ Player"); if (find("New player") != null) tap("New player"); name(n); }
  private static String text(String k) { return Context.stored.containsKey(k) ? URLDecoder.decode(Context.stored.get(k)) : null; }
  private static JSONArray actions() throws Exception { return text("match") == null ? new JSONArray() : new JSONObject(text("match")).getJSONArray("actions"); }
  private static JSONArray drafted() throws Exception { tap("Start"); JSONArray l = new JSONObject(text("match")).getJSONArray("players"); return l; }
  /** The cell of a row on the result page. */
  private static String cell(String row, int player) { draw(); for (int i = 0; i < v.boxes.size(); i++) if (v.boxes.get(i).text.equals(row)) return v.boxes.get(i + 1 + player).text; return null; }
  /** 101, one leg, straight out: 100 and 1 */
  private static void quick() { tap("501", "101", "1"); finish("Straight"); tap("Start"); type(61); type(40); tap("1st dart"); }

  public static void main(String[] args) throws Exception {
    // 1. a rematch from the history
    fresh(); quick(); ok("a match is finished", has("Winner"), seen.texts); tap("Home", "501", "Start"); type(100); backKey(); tap("History and statistics"); draw();
    for (Panel.Box b : v.boxes) if (b.act != null && b.text.startsWith("101 ")) { fast(b); break; } tap("Rematch");
    ok("a rematch asks before it drops the running match", has("Drop the running match?") && actions().length() == 1, seen.texts); if (find("Cancel") != null) tap("Cancel"); ok("... and Cancel keeps it", actions().length() == 1, text("match"));
    if (find("Rematch") != null) { tap("Rematch", "Drop it, start new"); } ok("... and yes starts the new one", actions().length() == 0 && text("match").contains("\"start\":101"), text("match"));

    // 2. one point left
    fresh(); tap("501", "101", "1"); finish("Straight"); tap("Start"); type(100); type(1); if (find("1st dart") != null) tap("1st dart"); ok("one point left can be finished straight out", has("Winner"), seen.texts);
    final Random r = new Random(5); Bot.chance = new Bot.Chance() { double next() { return r.nextDouble(); } }; int most = 0;
    for (int k = 0; k < 300; k++) { X01 g = new X01(1, 101, 0, Darts.STRAIGHT, 1, 0); g.apply(new int[] { 0, 100, 0, -1 }); int n = 0; while (!g.finished && n++ < 5000) g.apply(Bot.x01(g, 11)); most = Math.max(most, n); }
    ok("the best bot finishes one point too", most < 100, most + " visits");

    // 3. the share of doubles is only known for the bot
    fresh(); tap("501", "101", "1", "Start"); type(61); type(0); type(0); type(40); tap("1st dart"); ok("no checkout % that nobody counted", cell("Checkout %", 0) == null, cell("Checkout %", 0));
    fresh(); tap("501", "101", "1", "+ Bot"); draw(); for (Panel.Box b : v.boxes) if (b.act != null && b.text.startsWith("Bot 11")) { fast(b); break; } tap("Start"); for (int i = 0; i < 400 && !has("Winner"); i++) { if (find("OK") != null && find("7") != null) type(0); Handler.pass(); }
    ok("the bot keeps its checkout %", "-".equals(cell("Checkout %", 0)) && cell("Checkout %", 1) != null && !"-".equals(cell("Checkout %", 1)), cell("Checkout %", 0) + " " + cell("Checkout %", 1));

    // 4. undo after the end
    fresh(); quick(); int kept = new JSONArray(text("history")).length(); tap("Undo"); ok("the last score can be taken back after the end", kept == 1 && (text("history") == null || new JSONArray(text("history")).length() == 0) && actions().length() == 1, text("history") + " " + text("match"));
    type(20); ok("... and the match goes on", actions().length() == 2, text("match")); type(20); tap("1st dart"); ok("... to its end, once in the history", new JSONArray(text("history")).length() == 1, text("history"));
    tap("Home", "History and statistics"); draw(); for (Panel.Box b : v.boxes) if (b.act != null && b.text.startsWith("101 ")) { fast(b); break; } draw(); ok("no undo on an old match", find("Undo") == null, seen.texts);
    backKey(); ok("back from an old match leads to the list", find("Delete the history") != null, seen.texts);

    // 5. undo while typing
    fresh(); tap("501"); add("Ada"); tap("Start"); type(100); type(60); tap("4", "5", "Undo"); ok("undo first takes the typed number", actions().length() == 2 && has("Type the score"), text("match")); tap("Undo"); ok("... then the last visit", actions().length() == 1, text("match"));

    // 6. fingers that are faster than the phone
    fresh(); tap("501", "Start"); draw(); Panel.Box one = find("1"), eight = find("8"), zero = find("0"); fast(one); fast(eight); fast(zero); ok("1 8 0 typed very fast", has("180"), seen.texts);
    fresh(); tap("Cricket", "Start"); draw(); Panel.Box twenty = find("20"); fast(twenty); fast(twenty); fast(twenty); ok("three fast 20s", actions().length() == 1 && actions().getJSONArray(0).toString().equals("[1,81,81,81]"), actions());
    fresh(); draw(); Panel.Box start = find("501"); fast(start); fast(start); draw(); ok("a page that was not seen yet is not pressed", find("Start") != null && find("+ Player") != null, seen.texts);

    // 7. small ones
    fresh(); tap("501", "Start"); type(100); tap("\u2022\u2022\u2022", "Drop the match"); ok("dropping a match asks", actions().length() == 1, text("match")); if (find("Drop it") != null) tap("Drop it"); ok("... and then drops it", text("match") == null, text("match"));
    fresh(); tap("501", "Double", "Start"); type(180); ok("double in: 180 is not possible first", actions().length() == 0, text("match")); if (has("not possible")) tap("OK"); type(170); ok("... but 170 is", actions().length() == 1, text("match")); type(180); ok("... and 180 later", actions().length() == 2, text("match"));
    { X01 g; do { g = new X01(1, 101, 0, Darts.DOUBLE, 1, 0); g.apply(new int[] { 0, 99, 0, -1 }); g.apply(Bot.x01(g, 1)); } while (g.last(0) == null || !g.last(0).bust); ok("a bust of the bot counts three darts", g.last(0).used == 3 && g.remaining[0] == g.last(0).before, g.last(0).used); }
    fresh(); tap("501", "+ Bot", "Bot 5  (~54)", "Bot 5", "Bot 5  (~54)"); ok("the same level again keeps the name", find("Bot 5") != null && find("Bot 5 #2") == null, seen.texts);
    fresh(); tap("501"); add("Ada"); add("ada"); ok("a name that is taken is said", has("already"), seen.texts); if (find("OK") != null) tap("OK"); ok("... and not added", drafted().length() == 2, text("match"));
    fresh(); tap("501"); add("Ada"); add("Can"); finish("\u00d7"); add("Ece"); tap("+ Bot", "Bot 5  (~54)", "+ Bot", "Bot 5  (~54)"); { JSONArray l = drafted(); HashSet<Integer> hues = new HashSet<Integer>(); for (int i = 0; i < l.length(); i++) hues.add(l.getJSONObject(i).getInt("hue")); ok("every player has an own colour", hues.size() == l.length(), l); }
    fresh(); View.width = 240; View.height = 301; open(); tap("501", "101"); add("A"); add("B"); add("C"); add("D"); add("E"); tap("Start"); ok("six players on a small screen see a way to finish", has("T17") && has("Bull"), seen.texts);
    fresh(); tap("501", "Start"); type(100); app.onPause(); open(); tap("Continue"); ok("the match goes on after a new start", actions().length() == 1 && has("401"), seen.texts);
    System.out.println(bad == 0 ? "ok   pages" : "FAIL pages: " + bad); System.exit(bad == 0 ? 0 : 1);
  }
}
