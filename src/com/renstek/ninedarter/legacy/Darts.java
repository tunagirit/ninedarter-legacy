package com.renstek.ninedarter.legacy;

/** The board, dart values, checkout routes. A dart is one number: n * 4 + m (n: 0 miss, 1..20, 25; m: 1..3). */
final class Darts {
  static final int STRAIGHT = 0, DOUBLE = 1, MASTER = 2;
  static final int[] ORDER = { 20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5 };
  static final int MISS = 1;

  static int dart(int n, int m) { return n * 4 + m; }
  static int n(int d) { return d >> 2; }
  static int m(int d) { return d & 3; }
  static int value(int d) { return (d >> 2) * (d & 3); }
  static String label(int d) { int n = n(d), m = m(d); return n == 0 ? "-" : n == 25 ? (m == 2 ? "Bull" : "25") : (m == 3 ? "T" : m == 2 ? "D" : "") + n; }
  static int parse(String s) {
    if (s.equals("Bull")) return dart(25, 2);
    if (s.equals("25")) return dart(25, 1);
    char c = s.charAt(0);
    return c == 'T' ? dart(Integer.parseInt(s.substring(1)), 3) : c == 'D' ? dart(Integer.parseInt(s.substring(1)), 2) : dart(Integer.parseInt(s), 1);
  }

  /** Can three darts score this? */
  static boolean possible(int s) { return s >= 0 && s <= 180 && s != 163 && s != 166 && s != 169 && s != 172 && s != 173 && s != 175 && s != 176 && s != 178 && s != 179; }
  static boolean finishes(int d, int out) { return out == STRAIGHT || (out == MASTER ? m(d) >= 2 : m(d) == 2); }
  static boolean oneDart(int rem, int out) {
    boolean dbl = rem > 0 && rem <= 40 && rem % 2 == 0, tr = rem > 0 && rem <= 60 && rem % 3 == 0;
    if (out == STRAIGHT) return (rem >= 1 && rem <= 20) || rem == 25 || rem == 50 || dbl || tr;
    return out == MASTER ? dbl || rem == 50 || tr : dbl || rem == 50;
  }

  // ---------- checkout routes ----------
  private static final int[] PREF = { 20, 16, 18, 8, 10, 12, 4, 14, 6, 2, 25, 19, 17, 15, 13, 11, 9, 7, 5, 3, 1 };
  private static final double[] TREBLE = { 2.6, 2.2, 1.9, 1.6, 1.2, 1 }; // 15..20
  private static final String[] CHART = { "170 T20 T20 Bull", "167 T20 T19 Bull", "164 T20 T18 Bull", "161 T20 T17 Bull", "160 T20 T20 D20", "100 T20 D20", "50 Bull", "41 9 D16", "49 17 D16", "57 17 D20", "81 T19 D12",
    "82 Bull D16", "62 T10 D16", "63 T13 D12", "61 T15 D8", "87 T17 D18", "84 T20 D12", "101 T17 Bull", "110 T20 Bull" };
  private static final int[][][][] TABLES = new int[3][][][];

  private static double finishCost(int d) {
    int rank = -1; for (int i = 0; i < PREF.length; i++) if (PREF[i] == n(d)) rank = i;
    return (m(d) == 2 ? 0 : m(d) == 3 ? 6 : 8) + rank * 0.7;
  }
  private static double setupCost(int d) {
    int n = n(d), m = m(d);
    if (n == 25) return m == 2 ? 6 : 3.5;
    if (m == 1) return 0.4 + (20 - n) * 0.01;
    if (m == 3) return n >= 15 ? TREBLE[n - 15] : 3.2 + (15 - n) * 0.05;
    return 4.5;
  }
  private static int[][][] build(int out) {
    int[] all = new int[62]; int k = 0;
    for (int n = 1; n <= 20; n++) for (int m = 1; m <= 3; m++) all[k++] = dart(n, m);
    all[k++] = dart(25, 1); all[k] = dart(25, 2);
    int[] one = new int[121]; int[][] two = new int[121][]; double[] c1 = new double[121], c2 = new double[121];
    for (int i = 0; i < 62; i++) { int v = value(all[i]); double p = setupCost(all[i]); if (one[v] == 0 || p < c1[v]) { one[v] = all[i]; c1[v] = p; } }
    for (int i = 0; i < 62; i++) for (int j = 0; j < 62; j++) {
      int a = all[i], b = all[j], v = value(a) + value(b); double p = setupCost(a) + setupCost(b);
      if (two[v] == null || p < c2[v]) { two[v] = value(a) >= value(b) ? new int[] { a, b } : new int[] { b, a }; c2[v] = p; }
    }
    int[][][] t = new int[4][181][];
    for (int v = 1; v <= 180; v++) {
      int[] b1 = null, b2 = null, b3 = null; double p1 = 0, p2 = 0, p3 = 0;
      for (int i = 0; i < 62; i++) {
        int f = all[i], rest = v - value(f); if (!finishes(f, out) || rest < 0) continue;
        double fp = finishCost(f);
        if (rest == 0) { if (b1 == null || fp < p1) { b1 = new int[] { f }; p1 = fp; } continue; }
        if (rest > 120) continue;
        if (one[rest] != 0 && (b2 == null || c1[rest] + fp < p2)) { b2 = new int[] { one[rest], f }; p2 = c1[rest] + fp; }
        if (two[rest] != null && (b3 == null || c2[rest] + fp < p3)) { b3 = new int[] { two[rest][0], two[rest][1], f }; p3 = c2[rest] + fp; }
      }
      t[1][v] = b1; t[2][v] = b1 != null ? b1 : b2; t[3][v] = b1 != null ? b1 : b2 != null ? b2 : b3;
    }
    if (out == DOUBLE) for (int i = 0; i < CHART.length; i++) { // the classic chart where taste matters
      String[] w = CHART[i].split(" "); int v = Integer.parseInt(w[0]); int[] r = new int[w.length - 1];
      for (int j = 0; j < r.length; j++) r[j] = parse(w[j + 1]);
      t[r.length][v] = r; if (r.length <= 2) t[3][v] = r; if (r.length == 1) t[2][v] = r;
    }
    return t;
  }
  /** The best way to finish with at most this many darts, or null. */
  static int[] route(int rem, int left, int out) {
    if (rem < 1 || rem > 180 || left < 1) return null;
    if (TABLES[out] == null) TABLES[out] = build(out);
    return TABLES[out][Math.min(3, left)][rem];
  }
  static int minDarts(int rem, int out) { for (int k = 1; k <= 3; k++) if (route(rem, k, out) != null) return k; return 0; }
  /** The same before the first double (or treble) of a leg: the fewest darts that open and score exactly this; to finish with it when end is set. 0: not possible. */
  static int opening(int s, int in, int out, boolean end) {
    int most = 4; boolean[] value = new boolean[61]; for (int i = 0; i < 62; i++) value[value(any(i))] = true;
    for (int i = 0; i < 62; i++) {
      int a = any(i), rest = s - value(a); if (!finishes(a, in) || rest < 0) continue;
      if (rest == 0) { if (!end || finishes(a, out)) return 1; continue; }
      for (int j = 0; j < 62; j++) { int b = any(j), last = rest - value(b); if (last < 0 || last > 60 || end && !finishes(b, out)) continue; if (last == 0) most = 2; else if (value[last]) most = Math.min(most, 3); }
    }
    return most == 4 ? 0 : most;
  }
  private static int any(int i) { return i < 60 ? dart(i / 3 + 1, i % 3 + 1) : dart(25, i - 59); }
}
