package com.renstek.ninedarter.legacy;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import java.util.Locale;

/** Reads scores out. Only touched from Android 1.6 on: older phones do not have the class behind it. */
final class Speech implements TextToSpeech.OnInitListener {
  private final TextToSpeech tts; private boolean ready;
  Speech(Context c) { tts = new TextToSpeech(c, this); }
  public void onInit(int r) { ready = r == TextToSpeech.SUCCESS; }
  @SuppressWarnings("deprecation")
  void say(String text, String lang) {
    if (!ready) return;
    Locale l = lang.equals("tr") ? new Locale("tr", "TR") : Locale.UK;
    if (tts.isLanguageAvailable(l) < 0) return;
    tts.setLanguage(l); tts.speak(text, TextToSpeech.QUEUE_FLUSH, null);
  }
  void close() { tts.shutdown(); }
}
