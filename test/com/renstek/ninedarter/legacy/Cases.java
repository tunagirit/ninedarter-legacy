package com.renstek.ninedarter.legacy;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;

/** Plays the matches of cases.txt and compares every number with what the Rust version said. Runs on a computer. */
public final class Cases {
  private static int bad;
  private static int[] ints(String s) { if (s.trim().isEmpty()) return new int[0]; String[] p = s.trim().split("[ ,]"); int[] r = new int[p.length]; for (int i = 0; i < r.length; i++) r[i] = Integer.parseInt(p[i]); return r; }
  private static String all(int[] a) { StringBuilder s = new StringBuilder(); for (int x : a) s.append(x).append(' '); return s.toString(); }
  private static void same(String line, String want, String got) { if (want.trim().equals(got.trim())) return; if (bad++ < 5) System.out.println("FAIL " + line + "\n  want " + want + "\n  got  " + got); }

  public static void main(String[] args) throws Exception {
    List<String> lines = Files.readAllLines(Paths.get(args[0])); int routes = 0, x01 = 0, cricket = 0;
    for (String l : lines) {
      String ask = l.substring(0, l.indexOf(" = ")), want = l.substring(l.indexOf(" = ") + 3), got;
      if (l.charAt(0) == 'r') {
        int[] a = ints(ask.substring(2)); int[] r = Darts.route(a[0], a[1], a[2]); routes++;
        got = (r == null ? "" : all(r).trim()) + " | " + Darts.minDarts(a[0], a[2]) + " " + (Darts.oneDart(a[0], a[2]) ? 1 : 0);
      } else {
        String[] h = ask.substring(2).split(" : "); int[] c = ints(h[0]); String[] acts = h[1].split(" "); StringBuilder s = new StringBuilder(), t = new StringBuilder();
        if (l.charAt(0) == 'x') {
          X01 g = new X01(c[0], c[1], c[2], c[3], c[4], c[5]); for (String a : acts) g.apply(ints(a)); x01++;
          s.append(all(g.remaining)); for (boolean o : g.opened) s.append(o ? "1 " : "0 "); s.append(all(g.legsWon)).append(g.finished ? -1 : g.side).append(' ').append(g.winner); for (int p = 0; p < g.n; p++) t.append(all(g.stats(p)));
        } else {
          Cricket g = new Cricket(c[0], c[1], c[2], c[3]); for (String a : acts) g.apply(ints(a)); cricket++;
          if (!g.finished) { for (int[] m : g.marks) s.append(all(m)); s.append(all(g.points)); } s.append(all(g.legsWon)).append(g.finished ? -1 : g.side).append(' ').append(g.winner); for (int p = 0; p < g.n; p++) t.append(all(g.stats(p)));
        }
        got = s + " | " + t.toString().trim();
      }
      same(ask.length() > 90 ? ask.substring(0, 90) : ask, want, got);
    }
    System.out.println(routes + " checkout routes, " + x01 + " X01 and " + cricket + " Cricket matches compared with Rust, " + bad + " different");
    // bots: they finish, and a better bot scores more
    final Random r = new Random(7); Bot.chance = new Bot.Chance() { double next() { return r.nextDouble(); } }; double before = 0;
    for (int level = 1; level <= 11; level += 2) {
      int[] sum = new int[X01.COUNT]; int visits = 0; for (int k = 0; k < 60; k++) { X01 g = new X01(1, 501, 0, 1, 1, 0); int n = 0; while (!g.finished && n++ < 900) g.apply(Bot.x01(g, level)); if (!g.finished) bad++; int[] s = g.stats(0); for (int i = 0; i < s.length; i++) sum[i] += s[i]; }
      for (int k = 0; k < 20; k++) { Cricket g = new Cricket(2, 1, 1, 0); int n = 0; while (!g.finished && n++ < 2000) g.apply(Bot.cricket(g, level)); if (!g.finished) bad++; visits += n; }
      double avg = X01.avg(sum); System.out.printf("bot %d: average %.1f (said %d), cricket %d visits%n", level, avg, Bot.AVG[level - 1], visits / 20); if (avg <= before || Math.abs(avg - Bot.AVG[level - 1]) > 9) bad++; before = avg;
    }
    System.out.println(bad == 0 ? "ok   rules" : "FAIL rules: " + bad); System.exit(bad == 0 ? 0 : 1);
  }
}
