package com.renstek.ninedarter.legacy;

/** Computer opponents, level 1 to 11: they aim at the right target and miss by a spread in millimetres. */
final class Bot {
  /** Where chance comes from; the tests put in their own. */
  static class Chance { double next() { return Math.random(); } }
  static Chance chance = new Chance();
  static final double[] SPREAD = { 70, 48, 33, 24, 18, 15, 12.5, 10.5, 9, 7, 6 }, DOUBLES = { 14, 13, 11, 9, 8, 7, 6.5, 6, 5.5, 4.8, 4.2 };
  static final int[] AVG = { 25, 31, 38, 44, 54, 62, 69, 78, 87, 97, 107 };
  private static final int[] PREF = { 20, 16, 18, 8, 10, 12, 4, 14, 6, 2 };

  private static double gauss() {
    double u = 0, v = 0; while (u == 0) u = chance.next(); while (v == 0) v = chance.next();
    return Math.sqrt(-2 * Math.log(u)) * Math.cos(2 * Math.PI * v);
  }
  static int at(double x, double y) {
    double r = Math.sqrt(x * x + y * y);
    if (r <= 6.35) return Darts.dart(25, 2);
    if (r <= 15.9) return Darts.dart(25, 1);
    if (r > 170) return Darts.MISS;
    double a = (Math.atan2(x, y) * 180 / Math.PI + 360) % 360; int n = Darts.ORDER[(int) Math.floor((a + 9) % 360 / 18)];
    return Darts.dart(n, r > 99 && r <= 107 ? 3 : r > 162 ? 2 : 1);
  }
  static int throwAt(int d, double sigma) {
    double x = 0, y = 0; int n = Darts.n(d), m = Darts.m(d);
    if (n != 25 && n != 0) { int i = 0; while (Darts.ORDER[i] != n) i++; double a = i * 18 * Math.PI / 180, r = m == 3 ? 103 : m == 2 ? 166 : 135; x = Math.sin(a) * r; y = Math.cos(a) * r; }
    x += gauss() * sigma; y += gauss() * sigma; return at(x, y);
  }

  static int target(int rem, int left, int in, int out, boolean opened) {
    if (!opened && in != Darts.STRAIGHT) return Darts.dart(20, 2);
    if (rem <= 180) { int[] r = Darts.route(rem, left, out); if (r != null) return r[0]; }
    if (out == Darts.STRAIGHT) return Darts.dart(20, 3);
    if (rem <= 60) {
      for (int i = 0; i < PREF.length; i++) { int s = rem - 2 * PREF[i]; if (s >= 1 && s <= 20) return Darts.dart(s, 1); }
      if (rem > 40) return Darts.dart(rem - 40 <= 20 ? rem - 40 : 20, 1);
    }
    if (rem >= 62) return Darts.dart(20, 3);
    return rem >= 59 ? Darts.dart(19, 3) : Darts.dart(20, 1);
  }
  static int[] action(int[] d, int count) { int[] a = new int[count + 1]; a[0] = 1; System.arraycopy(d, 0, a, 1, count); return a; }

  /** A bust is handed in like a typed one, as too many points: it counts three darts for everybody. */
  static int[] x01(X01 s, int level) {
    int[] d = new int[3]; int before = s.remaining[s.side], rem = before, i = 0; boolean first = s.opened[s.side], opened = first;
    while (i < 3) {
      int t = target(rem, 3 - i, s.in, s.out, opened);
      d[i++] = throwAt(t, Darts.m(t) == 2 || Darts.n(t) == 25 ? DOUBLES[level - 1] : SPREAD[level - 1]);
      X01.Eval e = X01.evaluate(before, d, 0, i, s.in, s.out, first); if (e.bust) return new int[] { 0, before + 1, 0, e.dbl }; if (e.checkout) break;
      rem = before - e.score; opened = e.opened;
    }
    return action(d, i);
  }
  static int[] cricket(Cricket c, int level) {
    int[] d = new int[3]; int i = 0;
    while (i < 3) {
      Cricket s = c.preview(d, i); if (s.legEnded) break;
      int k = key(s, c.side); d[i++] = throwAt(k == 6 ? Darts.dart(25, 2) : Darts.dart(Cricket.TARGETS[k], 3), SPREAD[level - 1] * 1.3);
    }
    return action(d, i);
  }
  /** What to go for: score when behind, else close the highest number that is still alive. */
  private static int key(Cricket s, int me) {
    int best = -1; for (int o = 0; o < s.n; o++) if (o != me) best = Math.max(best, s.points[o]);
    if (s.scoring != Cricket.NONE && s.points[me] < best) for (int k = 0; k < 7; k++) if (s.marks[me][k] >= 3 && s.someOpen(me, k)) return k;
    for (int k = 0; k < 7; k++) if (s.marks[me][k] < 3 && s.someOpen(me, k)) return k;
    for (int k = 0; k < 7; k++) if (s.marks[me][k] < 3) return k;
    for (int k = 0; k < 7; k++) if (s.someOpen(me, k)) return k;
    return 0;
  }
}
