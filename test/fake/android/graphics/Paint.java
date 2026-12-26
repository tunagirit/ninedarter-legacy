package android.graphics;

public class Paint {
  public static final int ANTI_ALIAS_FLAG = 1; public enum Style { FILL, STROKE } public enum Cap { ROUND } public enum Align { LEFT } private float size = 12;
  public Paint(int f) { } public void setColor(int c) { } public void setAlpha(int a) { } public void setStyle(Style s) { } public void setStrokeWidth(float w) { } public void setStrokeCap(Cap c) { } public void setTextAlign(Align a) { } public Typeface setTypeface(Typeface t) { return t; }
  public void setTextSize(float s) { size = s; } public float measureText(String t) { return t.length() * size * 0.55f; } public float ascent() { return -size * 0.9f; } public float descent() { return size * 0.2f; }
}
