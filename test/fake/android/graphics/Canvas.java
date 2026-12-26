package android.graphics;

public class Canvas {
  /** The texts that were drawn. */
  public final java.util.ArrayList<String> texts = new java.util.ArrayList<String>();
  public void drawColor(int c) { } public int save() { return 0; } public void restore() { } public void scale(float x, float y) { } public void translate(float x, float y) { } public boolean clipRect(float a, float b, float c, float d) { return true; }
  public void drawRoundRect(RectF r, float x, float y, Paint p) { } public void drawPath(Path q, Paint p) { } public void drawLine(float a, float b, float c, float d, Paint p) { } public void drawCircle(float x, float y, float r, Paint p) { } public void drawText(String t, float x, float y, Paint p) { texts.add(t); }
}
