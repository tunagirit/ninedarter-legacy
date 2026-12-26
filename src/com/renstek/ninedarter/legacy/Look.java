package com.renstek.ninedarter.legacy;

/** The colours of ninedarter: worked out from one hue, like in the big app. */
final class Look {
  static int primary, onPrimary, primaryC, onPrimaryC, secondaryC, onSecondaryC, tertiaryC, onTertiaryC, surface, low, high, highest, on, muted, outline, error;
  static boolean dark;
  static final int[] HUES = { 50, 25, 350, 320, 285, 250, 225, 175, 150, 100 };

  static int ok(double l, double c, double hue) {
    double h = hue * Math.PI / 180, a = c * Math.cos(h), b = c * Math.sin(h);
    double x = l + 0.3963377774 * a + 0.2158037573 * b, y = l - 0.1055613458 * a - 0.0638541728 * b, z = l - 0.0894841775 * a - 1.291485548 * b;
    x = x * x * x; y = y * y * y; z = z * z * z;
    return 0xff000000 | part(4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z) << 16 | part(-1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z) << 8 | part(-0.0041960863 * x - 0.7034186147 * y + 1.707614701 * z);
  }
  private static int part(double v) { return (int) Math.round(255 * Math.min(1, Math.max(0, v <= 0.0031308 ? 12.92 * v : 1.055 * Math.pow(v, 1 / 2.4) - 0.055))); }

  static void set(int h, boolean night) {
    dark = night; int g = 125;
    if (night) {
      primary = ok(.82, .11, h); onPrimary = ok(.29, .12, h); primaryC = ok(.38, .13, h); onPrimaryC = ok(.91, .07, h); secondaryC = ok(.36, .05, h); onSecondaryC = ok(.92, .04, h); tertiaryC = ok(.4, .08, g); onTertiaryC = ok(.92, .08, g);
      surface = ok(.17, .012, h); low = ok(.215, .014, h); high = ok(.28, .016, h); highest = ok(.32, .018, h); on = ok(.93, .01, h); muted = ok(.78, .02, h); outline = ok(.5, .02, h); error = ok(.75, .14, 27);
    } else {
      primary = ok(.47, .17, h); onPrimary = 0xffffffff; primaryC = ok(.89, .08, h); onPrimaryC = ok(.28, .12, h); secondaryC = ok(.9, .045, h); onSecondaryC = ok(.27, .05, h); tertiaryC = ok(.9, .08, g); onTertiaryC = ok(.28, .1, g);
      surface = ok(.985, .006, h); low = ok(.955, .012, h); high = ok(.925, .015, h); highest = ok(.89, .02, h); on = ok(.21, .015, h); muted = ok(.43, .02, h); outline = ok(.7, .02, h); error = ok(.53, .2, 27);
    }
  }
  static int player(int hue) { return dark ? ok(.42, .11, hue) : ok(.86, .09, hue); }
  static int onPlayer(int hue) { return dark ? ok(.92, .06, hue) : ok(.28, .1, hue); }
}
