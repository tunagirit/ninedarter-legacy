package android.content;

public class SharedPreferences {
  public boolean contains(String k) { return Context.stored.containsKey(k); } public String getString(String k, String d) { return contains(k) ? Context.stored.get(k) : d; } public Editor edit() { return new Editor(); }
  public static class Editor { public Editor putString(String k, String v) { Context.stored.put(k, v); return this; } public Editor remove(String k) { Context.stored.remove(k); return this; } public boolean commit() { return true; } }
}
