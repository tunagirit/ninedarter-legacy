package android.widget;

public class EditText extends android.view.View {
  private String text = ""; public EditText(android.content.Context c) { super(c); }
  public void setSingleLine(boolean b) { } public void setFilters(android.text.InputFilter[] f) { } public void setText(CharSequence t) { text = t.toString(); } public Object getText() { return text; } public void selectAll() { }
}
