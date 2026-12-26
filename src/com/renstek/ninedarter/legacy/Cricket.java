package com.renstek.ninedarter.legacy;

import java.util.ArrayList;

/** Cricket on 20 to 15 and the bull. An action is { 1, dart, dart, dart }; extra marks score for the thrower. */
final class Cricket {
  static final int[] TARGETS = { 20, 19, 18, 17, 16, 15, 25 };
  /** NONE: only closing counts. POINTS: extra marks score. MASTER: only doubles and trebles score extra marks. */
  static final int NONE = 0, POINTS = 1, MASTER = 2;
  static final class Visit { int p, marks, used; }

  final int n, scoring, legsToWin;
  int[][] marks; int[] points, legsWon; int starter, side, winner = -1, legsDone; boolean finished, legEnded;
  final ArrayList<Visit> all = new ArrayList<Visit>(); // of every leg

  Cricket(int n, int scoring, int legsToWin, int first) { this.n = n; this.scoring = scoring; this.legsToWin = legsToWin; legsWon = new int[n]; starter = side = first % n; fresh(); }
  private void fresh() { marks = new int[n][7]; points = new int[n]; }
  static int index(int number) { for (int i = 0; i < 7; i++) if (TARGETS[i] == number) return i; return -1; }

  int hit(int p, int d) {
    int k = index(Darts.n(d)), m = Darts.m(d); if (k < 0) return 0;
    int close = Math.min(m, Math.max(0, 3 - marks[p][k])), extra = m - close;
    marks[p][k] = Math.min(3, marks[p][k] + m);
    if (extra > 0 && scoring != NONE && !(scoring == MASTER && m < 2) && someOpen(p, k)) { points[p] += extra * TARGETS[k]; return m; }
    return close;
  }
  boolean someOpen(int me, int k) { for (int o = 0; o < n; o++) if (o != me && marks[o][k] < 3) return true; return false; }
  int leader() {
    next: for (int p = 0; p < n; p++) {
      for (int k = 0; k < 7; k++) if (marks[p][k] < 3) continue next;
      if (scoring != NONE) for (int o = 0; o < n; o++) if (points[p] < points[o]) continue next;
      return p;
    }
    return -1;
  }

  void apply(int[] a) {
    if (finished) return;
    legEnded = false; int w = -1; Visit v = new Visit(); v.p = side;
    for (int i = 1; i < a.length && w < 0; i++) { v.used++; v.marks += hit(side, a[i]); w = leader(); }
    all.add(v);
    if (w < 0) { side = (side + 1) % n; return; }
    legEnded = true; legsDone++;
    if (++legsWon[w] >= legsToWin) { finished = true; winner = w; return; }
    starter = (starter + 1) % n; side = starter; fresh();
  }
  /** The board after some darts of the running visit; stops when they end the leg. */
  Cricket preview(int[] darts, int count) {
    Cricket c = new Cricket(n, scoring, legsToWin, 0); c.side = side; c.points = (int[]) points.clone(); c.legsWon = legsWon;
    for (int i = 0; i < n; i++) c.marks[i] = (int[]) marks[i].clone();
    for (int i = 0; i < count && !c.legEnded; i++) { c.hit(side, darts[i]); c.legEnded = c.leader() >= 0; }
    return c;
  }

  static final int MARKS = 0, DARTS = 1, ROUNDS = 2, FIVE = 3, HIGH = 4, LEGS = 5, COUNT = 6;
  int[] stats(int p) {
    int[] s = new int[COUNT]; s[LEGS] = legsWon[p];
    for (int i = 0; i < all.size(); i++) { Visit v = all.get(i); if (v.p != p) continue; s[MARKS] += v.marks; s[DARTS] += v.used; s[ROUNDS]++; if (v.marks >= 5) s[FIVE]++; s[HIGH] = Math.max(s[HIGH], v.marks); }
    return s;
  }
  static double mpr(int[] s) { return s[ROUNDS] == 0 ? 0 : (double) s[MARKS] / s[ROUNDS]; }
}
