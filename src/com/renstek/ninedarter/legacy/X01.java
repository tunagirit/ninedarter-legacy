package com.renstek.ninedarter.legacy;

import java.util.ArrayList;

/** 301, 501 ...: the state is worked out from the list of actions, so undo only takes the last one away.
    An action is { 0, score, darts used (0: not said), darts at a double (-1: not said) } or { 1, dart, dart, dart }. */
final class X01 {
  static final class Visit { int p, before, score, used, dbl; boolean bust, checkout; }
  static final class Leg { int winner; ArrayList<Visit> visits; }
  static final class Eval { int score, used, dbl; boolean bust, checkout, opened; }

  final int n, start, in, out, legsToWin;
  int[] remaining, legsWon; boolean[] opened;
  int starter, side, winner = -1; boolean finished, legEnded; // legEnded: by the last action
  ArrayList<Visit> visits = new ArrayList<Visit>(); final ArrayList<Leg> legs = new ArrayList<Leg>();

  X01(int n, int start, int in, int out, int legsToWin, int first) {
    this.n = n; this.start = start; this.in = in; this.out = out; this.legsToWin = legsToWin;
    legsWon = new int[n]; starter = side = first % n; fresh();
  }
  private void fresh() { remaining = new int[n]; opened = new boolean[n]; for (int i = 0; i < n; i++) { remaining[i] = start; opened[i] = in == Darts.STRAIGHT; } }

  static Eval evaluate(int before, int[] d, int from, int to, int in, int out, boolean opened) {
    Eval e = new Eval(); e.opened = opened; int rem = before;
    for (int i = from; i < to; i++) {
      e.used++;
      if (out != Darts.STRAIGHT && Darts.oneDart(rem, out)) e.dbl++;
      if (!e.opened) {
        if (in == Darts.STRAIGHT || Darts.n(d[i]) > 0 && (in == Darts.DOUBLE ? Darts.m(d[i]) == 2 : Darts.m(d[i]) >= 2)) e.opened = true; else continue;
      }
      int nr = rem - Darts.value(d[i]);
      if (nr < 0 || nr == 1 && out != Darts.STRAIGHT) { e.bust = true; return e; }
      if (nr == 0) { if (Darts.finishes(d[i], out)) { e.score = before; e.checkout = true; } else e.bust = true; return e; }
      rem = nr;
    }
    e.score = before - rem; return e;
  }

  void apply(int[] a) {
    if (finished) return;
    legEnded = false;
    Visit v = new Visit(); v.p = side; v.before = remaining[side];
    if (a[0] == 1) {
      Eval e = evaluate(v.before, a, 1, a.length, in, out, opened[side]);
      opened[side] = e.opened; v.score = e.score; v.bust = e.bust; v.checkout = e.checkout; v.used = e.bust ? 3 : e.used; v.dbl = e.dbl;
    } else {
      int after = v.before - a[1];
      v.bust = after < 0 || after == 1 && out != Darts.STRAIGHT; v.checkout = !v.bust && after == 0;
      if (a[1] > 0) opened[side] = true;
      v.score = v.bust ? 0 : a[1]; v.used = v.checkout && a[2] > 0 ? a[2] : 3; v.dbl = a[3] >= 0 ? a[3] : v.checkout ? 1 : 0;
    }
    visits.add(v);
    if (!v.bust) remaining[side] = v.before - v.score;
    if (!v.checkout) { side = (side + 1) % n; return; }
    Leg l = new Leg(); l.winner = side; l.visits = visits; legs.add(l); visits = new ArrayList<Visit>();
    legEnded = true;
    if (++legsWon[side] >= legsToWin) { finished = true; winner = side; return; }
    starter = (starter + 1) % n; side = starter; fresh();
  }

  Visit last(int p) { for (int i = visits.size() - 1; i >= 0; i--) if (visits.get(i).p == p) return visits.get(i); return null; }

  // ---------- statistics ----------
  static final int POINTS = 0, DARTS = 1, F9POINTS = 2, F9DARTS = 3, T180 = 4, T140 = 5, T100 = 6, T60 = 7, HIGH = 8, HICO = 9, CHECKOUTS = 10, DBL = 11, BEST = 12, LEGS = 13, BUSTS = 14, VISITS = 15, COUNT = 16;
  /** BEST is -1 without a won leg. */
  int[] stats(int p) {
    int[] s = new int[COUNT]; s[BEST] = -1; s[LEGS] = legsWon[p];
    for (int i = 0; i <= legs.size(); i++) {
      ArrayList<Visit> list = i < legs.size() ? legs.get(i).visits : visits; int k = 0, darts = 0;
      for (int j = 0; j < list.size(); j++) {
        Visit v = list.get(j); if (v.p != p) continue;
        darts += v.used; s[POINTS] += v.score; s[DARTS] += v.used; s[VISITS]++;
        if (k++ < 3) { s[F9POINTS] += v.score; s[F9DARTS] += v.used; }
        if (v.score == 180) s[T180]++; else if (v.score >= 140) s[T140]++; else if (v.score >= 100) s[T100]++; else if (v.score >= 60) s[T60]++;
        s[HIGH] = Math.max(s[HIGH], v.score); if (v.bust) s[BUSTS]++; s[DBL] += v.dbl;
        if (v.checkout) { s[CHECKOUTS]++; s[HICO] = Math.max(s[HICO], v.score); }
      }
      if (i < legs.size() && legs.get(i).winner == p && (s[BEST] < 0 || darts < s[BEST])) s[BEST] = darts;
    }
    return s;
  }
  static double avg(int[] s) { return s[DARTS] == 0 ? 0 : s[POINTS] * 3.0 / s[DARTS]; }
}
