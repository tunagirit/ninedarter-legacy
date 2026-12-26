package com.renstek.ninedarter.legacy;

import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** One match: who plays what, and every action so far. */
final class Match {
  int type, start = 501, in = Darts.STRAIGHT, out = Darts.DOUBLE, legs = 2, scoring = Cricket.POINTS, first; long date; // type 0: X01, 1: Cricket
  JSONArray players = new JSONArray(); // { id, name, hue, bot }
  final ArrayList<int[]> actions = new ArrayList<int[]>();
  X01 x; Cricket c;

  int count() { return players.length(); }
  JSONObject player(int i) { return players.optJSONObject(i); }
  String name(int i) { return player(i).optString("name"); }
  int hue(int i) { return player(i).optInt("hue", 50); }
  int bot(int i) { return player(i).optInt("bot"); }
  int side() { return type == 0 ? x.side : c.side; }
  boolean finished() { return type == 0 ? x.finished : c.finished; }
  int winner() { return type == 0 ? x.winner : c.winner; }
  boolean legEnded() { return type == 0 ? x.legEnded : c.legEnded; }
  int[] stats(int p) { return type == 0 ? x.stats(p) : c.stats(p); }

  void replay() {
    x = null; c = null;
    if (type == 0) x = new X01(count(), start, in, out, legs, first); else c = new Cricket(count(), scoring, legs, first);
    for (int i = 0; i < actions.size(); i++) apply(actions.get(i));
  }
  private void apply(int[] a) { if (type == 0) x.apply(a); else c.apply(a); }
  void push(int[] a) { actions.add(a); apply(a); }
  /** Takes the last visit back; visits of the computer after it too, so a person is up again. */
  boolean undo() {
    if (actions.size() == 0) return false;
    boolean person = false; for (int i = 0; i < count(); i++) person |= bot(i) == 0;
    actions.remove(actions.size() - 1); replay();
    while (person && actions.size() > 0 && bot(side()) > 0) { actions.remove(actions.size() - 1); replay(); }
    return true;
  }
  String title() { return type == 0 ? String.valueOf(start) : "Cricket"; }

  JSONObject save() throws JSONException {
    JSONArray l = new JSONArray();
    for (int i = 0; i < actions.size(); i++) { JSONArray a = new JSONArray(); int[] v = actions.get(i); for (int j = 0; j < v.length; j++) a.put(v[j]); l.put(a); }
    return new JSONObject().put("type", type).put("start", start).put("in", in).put("out", out).put("legs", legs).put("scoring", scoring).put("first", first).put("date", date).put("players", players).put("actions", l);
  }
  /** Every match has its own list, or a new player in the next one would also get into the old one. */
  static JSONArray copy(JSONArray l) throws JSONException { return new JSONArray(l.toString()); }
  static Match load(JSONObject o) throws JSONException {
    Match m = new Match(); m.type = o.getInt("type"); m.start = o.getInt("start"); m.in = o.getInt("in"); m.out = o.getInt("out"); m.legs = o.getInt("legs"); m.scoring = o.getInt("scoring"); m.first = o.getInt("first"); m.date = o.getLong("date"); m.players = copy(o.getJSONArray("players"));
    JSONArray l = o.getJSONArray("actions");
    for (int i = 0; i < l.length(); i++) { JSONArray a = l.getJSONArray(i); int[] v = new int[a.length()]; for (int j = 0; j < v.length; j++) v[j] = a.getInt(j); m.actions.add(v); }
    m.replay(); return m;
  }
}
