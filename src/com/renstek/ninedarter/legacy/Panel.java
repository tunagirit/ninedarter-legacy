package com.renstek.ninedarter.legacy;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.Scroller;
import java.util.ArrayList;

/** Draws the whole app: a list of boxes with text, a part of them scrolls. Works with a finger, a trackball, arrow keys and a keyboard. */
class Panel extends View {
  static final int LEFT = 1, BOLD = 2, FIXED = 4, TOP = 8, ROUND = 16, SHAPE = 32, BACK = 64, MARK = 128, LOGO = 256, RING = 512, UP = 1024;
  static final class Box { float x, y, w, h, size, radius; String text = "", sub; int bg, fg, flags, mark; Runnable act; }
  interface Pages { void build(float w, float h); void key(int digit); boolean back(); }

  final ArrayList<Box> boxes = new ArrayList<Box>();
  /** One unit: like a pixel of a 320 pixel wide phone. */
  float u = 1; float width, height, top, bottom, scroll; // top / bottom: what stays while the rest scrolls
  private final Pages pages; private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF r = new RectF(); private final Path path = new Path();
  private final float density; private float end, downX, downY, downScroll; private Box down; private boolean moving, dirty = true, unseen = true; private int focus = -1;
  private VelocityTracker speed; private final Scroller glide;

  Panel(Context c, Pages pages) {
    super(c); this.pages = pages; density = getResources().getDisplayMetrics().density; glide = new Scroller(c);
    setFocusable(true); setFocusableInTouchMode(true);
  }
  /** Something else is shown now: a finger that comes before it was drawn meant the old buttons and is ignored. */
  void refresh() { unseen = true; update(); }
  /** Other texts, but every button stays where it is: fast typing goes on without waiting for the screen. */
  void update() { dirty = true; invalidate(); }
  void toTop() { scroll = 0; focus = -1; glide.forceFinished(true); refresh(); }

  Box add(float x, float y, float w, float h, String text, float size, int bg, int fg, int flags, Runnable act) {
    Box b = new Box(); b.x = x; b.y = y; b.w = w; b.h = h; b.text = text; b.size = size; b.bg = bg; b.fg = fg; b.flags = flags; b.act = act; b.radius = Math.min(16, h / 2); boxes.add(b); return b;
  }

  @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); focus = -1; refresh(); }
  private void layoutBoxes() {
    dirty = false; boxes.clear(); int w = getWidth(), h = getHeight();
    float small = Math.min(w, h * 1.12f) / density; // the shorter side; the status bar takes a bit of the height
    u = density * Math.max(0.7f, Math.min(1.7f, small / 320)); width = w / u; height = h / u; top = 0; bottom = height;
    pages.build(width, height);
    end = 0; for (int i = 0; i < boxes.size(); i++) { Box b = boxes.get(i); if ((b.flags & FIXED) == 0) end = Math.max(end, b.y + b.h + 12); }
    scroll = Math.max(0, Math.min(scroll, limit())); if (focus >= boxes.size()) focus = -1;
  }
  private float limit() { return Math.max(0, end - bottom); }

  @Override protected void onDraw(Canvas c) {
    if (dirty) layoutBoxes(); unseen = false;
    if (glide.computeScrollOffset()) { scroll = Math.max(0, Math.min(limit(), glide.getCurrY() / u)); invalidate(); }
    c.drawColor(Look.surface); c.save(); c.scale(u, u);
    c.save(); c.clipRect(0, top, width, bottom); c.translate(0, -scroll);
    for (int i = 0; i < boxes.size(); i++) { Box b = boxes.get(i); if ((b.flags & FIXED) == 0 && b.y + b.h > scroll + top && b.y < scroll + bottom) draw(c, b, i); }
    if (limit() > 0) { float t = bottom - top, s = t * t / (t + limit()); p.setColor(Look.outline); r.set(width - 4, scroll + top + (t - s) * scroll / limit(), width - 2, scroll + top + (t - s) * scroll / limit() + s); c.drawRoundRect(r, 1, 1, p); }
    c.restore();
    for (int i = 0; i < boxes.size(); i++) if ((boxes.get(i).flags & FIXED) != 0) draw(c, boxes.get(i), i);
    c.restore();
  }

  private void draw(Canvas c, Box b, int i) {
    r.set(b.x, b.y, b.x + b.w, b.y + b.h); p.setStyle(Paint.Style.FILL);
    if (b.bg != 0) {
      p.setColor(b.bg);
      if ((b.flags & SHAPE) != 0) { cookie(b.x + b.w / 2, b.y + b.h / 2, Math.min(b.w, b.h) / 2); c.drawPath(path, p); } else c.drawRoundRect(r, b.radius, b.radius, p);
    }
    if ((b.flags & RING) != 0 || (i == focus && b.act != null)) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(Look.primary); r.inset(1, 1); c.drawRoundRect(r, b.radius, b.radius, p); r.inset(-1, -1); p.setStyle(Paint.Style.FILL); }
    if (b == down && !moving && b.act != null) { p.setColor(Look.dark ? 0x30ffffff : 0x22000000); c.drawRoundRect(r, b.radius, b.radius, p); }
    p.setColor(b.fg);
    float cx = b.x + b.w / 2, cy = b.y + b.h / 2;
    if ((b.flags & BACK) != 0) { line(c, cx + 7, cy, cx - 7, cy, 2.5f); line(c, cx - 7, cy, cx - 1, cy - 6, 2.5f); line(c, cx - 7, cy, cx - 1, cy + 6, 2.5f); return; }
    if ((b.flags & UP) != 0) { line(c, cx, cy + 7, cx, cy - 7, 2); line(c, cx, cy - 7, cx - 5, cy - 2, 2); line(c, cx, cy - 7, cx + 5, cy - 2, 2); return; }
    if ((b.flags & LOGO) != 0) { logo(c, cx, cy, Math.min(b.w, b.h) / 2); return; }
    if ((b.flags & MARK) != 0) { // cricket: / X and a circle around it
      float s = Math.min(b.w, b.h) * 0.27f, t = Math.max(2, s / 3.5f);
      if (b.mark > 0) line(c, cx - s, cy + s, cx + s, cy - s, t);
      if (b.mark > 1) line(c, cx - s, cy - s, cx + s, cy + s, t);
      if (b.mark > 2) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(t); c.drawCircle(cx, cy, s * 1.45f, p); p.setStyle(Paint.Style.FILL); }
      return;
    }
    float pad = (b.flags & LEFT) != 0 ? (b.bg == 0 ? 0 : 12) : 3, room = b.w - 2 * pad;
    if (b.sub != null && b.sub.length() > 0) {
      float s2 = Math.min(b.size * 0.72f, 14), mid = (b.flags & TOP) != 0 ? b.y + 16 : cy - s2 * 0.6f;
      text(c, b.text, b.x + pad, mid, room, b.size, b.flags); p.setColor(b.fg); p.setAlpha(190); text(c, b.sub, b.x + pad, mid + b.size * 0.5f + s2 * 0.75f, room, s2, b.flags & ~BOLD); p.setAlpha(255);
    } else text(c, b.text, b.x + pad, (b.flags & TOP) != 0 ? b.y + 14 : cy, room, b.size, b.flags);
  }
  /** One line around the height y: gets smaller when there is no room, then is cut. */
  private void text(Canvas c, String t, float x, float y, float room, float size, int flags) {
    if (t.length() == 0 || room <= 0) return;
    p.setTypeface((flags & BOLD) != 0 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT); p.setTextSize(size); float w = p.measureText(t);
    if (w > room) { p.setTextSize(Math.max(size * 0.6f, size * room / w)); w = p.measureText(t); while (w > room && t.length() > 2) { t = t.substring(0, t.length() - 2) + "."; w = p.measureText(t); } }
    float by = y - (p.ascent() + p.descent()) / 2; p.setTextAlign(Paint.Align.LEFT);
    c.drawText(t, (flags & LEFT) != 0 ? x : x + (room - w) / 2, by, p);
  }
  private void line(Canvas c, float x, float y, float x2, float y2, float w) { p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND); c.drawLine(x, y, x2, y2, p); }
  /** The wavy circle of ninedarter. */
  private void cookie(float x, float y, float s) {
    path.reset(); for (int i = 0; i < 72; i++) { double a = i * Math.PI / 36; float q = (float) (s * (0.94 + 0.06 * Math.cos(9 * a))), px = x + (float) Math.cos(a) * q, py = y + (float) Math.sin(a) * q; if (i == 0) path.moveTo(px, py); else path.lineTo(px, py); } path.close();
  }
  private void logo(Canvas c, float x, float y, float s) {
    cookie(x, y, s); p.setColor(Look.primaryC); c.drawPath(path, p); p.setColor(Look.primary); c.drawCircle(x, y, s * .64f, p); p.setColor(Look.primaryC); c.drawCircle(x, y, s * .42f, p); p.setColor(Look.on); c.drawCircle(x, y, s * .2f, p);
    p.setColor(Look.primary); line(c, x, y, x + s * .62f, y - s * .62f, s * .09f); line(c, x + s * .62f, y - s * .62f, x + s * .95f, y - s * .68f, s * .07f); line(c, x + s * .62f, y - s * .62f, x + s * .68f, y - s * .95f, s * .07f);
  }

  // ---------- finger ----------
  private Box at(float x, float y) {
    for (int k = 0; k < 2; k++) for (int i = boxes.size() - 1; i >= 0; i--) {
      Box b = boxes.get(i); boolean fixed = (b.flags & FIXED) != 0; if (fixed != (k == 0) || (!fixed && (y < top || y > bottom))) continue;
      float by = fixed ? y : y + scroll; if (x >= b.x - 2 && x <= b.x + b.w + 2 && by >= b.y - 2 && by <= b.y + b.h + 2) { if (b.act != null) return b; if (fixed && b.bg != 0) return null; }
    }
    return null;
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    float x = e.getX() / u, y = e.getY() / u; if (speed == null) speed = VelocityTracker.obtain(); speed.addMovement(e);
    switch (e.getAction()) {
      case MotionEvent.ACTION_DOWN: glide.forceFinished(true); focus = -1; downX = x; downY = y; downScroll = scroll; moving = false; if (dirty && !unseen) layoutBoxes(); down = unseen ? null : at(x, y); break;
      case MotionEvent.ACTION_MOVE:
        if (!moving && Math.abs(y - downY) * u > ViewConfiguration.getTouchSlop() * 1.5f && limit() > 0 && downY > top && downY < bottom) moving = true;
        if (moving) scroll = Math.max(0, Math.min(limit(), downScroll + downY - y)); else if (down != null && at(x, y) != down) down = null; else return true;
        break;
      case MotionEvent.ACTION_UP:
        Box b = down; down = null;
        if (moving) { speed.computeCurrentVelocity(1000); glide.fling(0, (int) (scroll * u), 0, (int) -speed.getYVelocity(), 0, 0, 0, (int) (limit() * u)); } else if (b != null && b.act != null) b.act.run();
        moving = false; speed.recycle(); speed = null; break;
      case MotionEvent.ACTION_CANCEL: down = null; moving = false; speed.recycle(); speed = null; break;
      default: return true;
    }
    invalidate(); return true;
  }

  // ---------- keys ----------
  @Override public boolean onKeyDown(int code, KeyEvent e) {
    if (code >= KeyEvent.KEYCODE_0 && code <= KeyEvent.KEYCODE_9) { focus = -1; pages.key(code - KeyEvent.KEYCODE_0); return true; } // typing: enter is OK again
    if (code == KeyEvent.KEYCODE_DEL) { pages.key(-1); return true; }
    int dx = code == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : 0, dy = code == KeyEvent.KEYCODE_DPAD_UP ? -1 : code == KeyEvent.KEYCODE_DPAD_DOWN ? 1 : 0;
    if (dx != 0 || dy != 0) { move(dx, dy); return true; }
    if (code == KeyEvent.KEYCODE_ENTER || code == KeyEvent.KEYCODE_DPAD_CENTER) { if (focus >= 0 && focus < boxes.size() && boxes.get(focus).act != null) boxes.get(focus).act.run(); else pages.key(-2); return true; }
    return super.onKeyDown(code, e);
  }
  /** To the next button that way: first what lies straight ahead on the page, then anything (the buttons that stay at the edge come last). */
  private void move(int dx, int dy) {
    if (dirty) layoutBoxes();
    Box f = focus >= cover && focus < boxes.size() ? boxes.get(focus) : null; int to = f == null && dy >= 0 ? first() : -1;
    float fx = f == null ? width / 2 : f.x + f.w / 2, fy = f == null ? top - 1 : screenY(f) + f.h / 2, fw = f == null ? 0 : f.w, fh = f == null ? 0 : f.h;
    for (int k = f != null && (f.flags & FIXED) == 0 && dy != 0 ? 0 : 1; k < 2 && to < 0; k++) {
      float best = 1e9f;
      for (int i = cover; i < boxes.size(); i++) {
        Box b = boxes.get(i); if (b.act == null || i == focus) continue;
        float x = b.x + b.w / 2 - fx, y = screenY(b) + b.h / 2 - fy, along = x * dx + y * dy, side = dy != 0 ? Math.abs(x) : Math.abs(y), gap = Math.max(0, side - (dy != 0 ? b.w + fw : b.h + fh) / 2);
        if (along < 4 || (gap > 0 && (k == 0 || (dx != 0 && f != null))) || (k == 0 && (b.flags & FIXED) != 0)) continue;
        float cost = along + gap * 2.5f + side * 0.05f; if (cost < best) { best = cost; to = i; }
      }
    }
    if (to < 0) return;
    focus = to; Box b = boxes.get(to);
    if ((b.flags & FIXED) == 0) { if (b.y - scroll < top + 8) scroll = b.y - top - 8; if (b.y + b.h - scroll > bottom - 8) scroll = b.y + b.h - bottom + 8; scroll = Math.max(0, Math.min(limit(), scroll)); }
    invalidate();
  }
  /** Where the keys start: the first answer of a question, else the first button of the page that can be seen, else the first of all. */
  private int first() {
    int to = -1, any = -1; for (int i = cover; i < boxes.size(); i++) {
      Box b = boxes.get(i); if (b.act == null) continue; if (cover > 0) return i; if (any < 0) any = i;
      if ((b.flags & FIXED) == 0 && screenY(b) + b.h / 2 > top && (to < 0 || b.y < boxes.get(to).y)) to = i;
    }
    return to < 0 ? any : to;
  }
  /** Set by the pages while a question lies on top: the boxes before this one are out of reach. */
  int cover;
  void unfocus() { focus = -1; }
  private float screenY(Box b) { return (b.flags & FIXED) != 0 ? b.y : b.y - scroll; }
}
