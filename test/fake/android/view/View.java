package android.view;

public class View {
  public interface OnKeyListener { boolean onKey(View v, int code, KeyEvent e); }
  public static int width = 320, height = 455; private final android.content.Context context;
  public View(android.content.Context c) { context = c; } public android.content.res.Resources getResources() { return context.getResources(); }
  public void setFocusable(boolean b) { } public void setFocusableInTouchMode(boolean b) { } public boolean requestFocus() { return true; } public void invalidate() { } public int getWidth() { return width; } public int getHeight() { return height; }
  protected void onSizeChanged(int w, int h, int ow, int oh) { } protected void onDraw(android.graphics.Canvas c) { } public boolean onTouchEvent(MotionEvent e) { return false; } public boolean onKeyDown(int code, KeyEvent e) { return false; } public void setOnKeyListener(OnKeyListener l) { }
}
