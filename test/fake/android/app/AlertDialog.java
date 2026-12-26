package android.app;

public class AlertDialog {
  /** The dialog that is open: the test types into the field and presses OK. */
  public static android.widget.EditText field; public static android.content.DialogInterface.OnClickListener yes;
  public void dismiss() { }
  public static class Builder {
    public Builder(android.content.Context c) { } public Builder setTitle(CharSequence t) { return this; } public Builder setView(android.view.View v) { field = (android.widget.EditText) v; return this; }
    public Builder setNegativeButton(CharSequence t, android.content.DialogInterface.OnClickListener l) { return this; } public Builder setPositiveButton(CharSequence t, android.content.DialogInterface.OnClickListener l) { yes = l; return this; }
    public AlertDialog show() { return new AlertDialog(); }
  }
}
