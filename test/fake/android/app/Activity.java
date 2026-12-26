package android.app;

/** Just enough of Android to run the pages of the app on a computer, see Pages.java. */
public class Activity extends android.content.Context {
  public android.view.View content; private final android.view.Window window = new android.view.Window();
  protected void onCreate(android.os.Bundle b) { } protected void onResume() { } protected void onPause() { } protected void onDestroy() { }
  public boolean requestWindowFeature(int f) { return true; } public android.view.Window getWindow() { return window; } public void setContentView(android.view.View v) { content = v; }
  public boolean onKeyDown(int code, android.view.KeyEvent e) { return false; }
}
