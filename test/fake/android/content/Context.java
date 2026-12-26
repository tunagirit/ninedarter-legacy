package android.content;

public class Context {
  public static final String VIBRATOR_SERVICE = "vibrator"; public static final java.util.HashMap<String, String> stored = new java.util.HashMap<String, String>();
  public SharedPreferences getSharedPreferences(String n, int mode) { return new SharedPreferences(); } public Object getSystemService(String n) { return new android.os.Vibrator(); } public android.content.res.Resources getResources() { return new android.content.res.Resources(); }
}
