package com.renstek.ninedarter.legacy;

import android.content.Context;

/** Between the pages and Speech, so that a phone older than Android 1.6 never looks at the speech classes. */
final class Voice {
  static Object open(Context c) { return new Speech(c); }
  static void say(Object s, String t, String lang) { ((Speech) s).say(t, lang); }
  static void close(Object s) { ((Speech) s).close(); }
}
