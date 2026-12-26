package android.os;

public class Handler {
  private static final java.util.ArrayList<Runnable> waiting = new java.util.ArrayList<Runnable>();
  public boolean postDelayed(Runnable r, long ms) { return waiting.add(r); } public void removeCallbacks(Runnable r) { while (waiting.remove(r)) { } }
  /** Time passes: runs what is waiting, not what that starts. */
  public static boolean pass() { if (waiting.isEmpty()) return false; Runnable[] now = waiting.toArray(new Runnable[0]); waiting.clear(); for (Runnable r : now) r.run(); return true; }
}
