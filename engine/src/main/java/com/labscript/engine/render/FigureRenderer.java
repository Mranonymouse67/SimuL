package com.labscript.engine.render;

import com.labscript.engine.num.CFmt;
import com.labscript.engine.plot.Plotter;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns a figure scene into drawing operations (pure Java, no Android or AWT). Layout follows the MATLAB R2010a look:
 * grey figure, white axes with a black box, inward ticks, bold title, rotated y label, dotted grid.
 * {@code d} is the display density (px per dp); all sizes below are in dp.
 */
public final class FigureRenderer {
    private FigureRenderer() {}
    public static final int BG = 0xFFE6E6E6, WHITE = 0xFFFFFFFF, BLACK = 0xFF000000, GRID = 0x66000000, SGRID = 0xFF8C8C8C;

    public static Frame render(Scene sc, int W, int H, float d, Viewport vp) {
        Frame f = new Frame(W, H); f.ops.add(Op.rect(0, 0, W, H, BG, 0, 0));
        float outer = 6 * d, font = 11 * d;
        for (int i = 0; i < sc.axes.size(); i++) {
            Scene.Axes ax = sc.axes.get(i); int m = Math.max(1, ax.pos[0]), n = Math.max(1, ax.pos[1]), p = Math.max(1, ax.pos[2]) - 1;
            float cw = (W - 2 * outer) / n, ch = (H - 2 * outer) / m, cx = outer + (p % n) * cw, cy = outer + (p / n) * ch;
            Frame.Box b = new Frame.Box(); b.index = i; b.axes = ax; b.xlog = ax.xscale.equals("log"); b.ylog = ax.yscale.equals("log");
            double[] z = vp == null ? null : vp.get(i);
            double[] xl = fixLim(z != null ? z[0] : ax.xlim[0], z != null ? z[1] : ax.xlim[1], b.xlog), yl = fixLim(z != null ? z[2] : ax.ylim[0], z != null ? z[3] : ax.ylim[1], b.ylog);
            b.xlo = xl[0]; b.xhi = xl[1]; b.ylo = yl[0]; b.yhi = yl[1];
            double[] xt = z != null ? ticksFor(b.xlo, b.xhi, b.xlog) : within(ax.xticks, b.xlo, b.xhi), yt = z != null ? ticksFor(b.ylo, b.yhi, b.ylog) : within(ax.yticks, b.ylo, b.yhi);
            String[] ylab = labels(yt, b.ylog), xlab = labels(xt, b.xlog);
            float tw = 0; for (String s : ylab) tw = Math.max(tw, width(s, font));
            int titleLines = ax.title.isEmpty() ? 0 : ax.title.split("\n", -1).length;
            float left = 6 * d + (ax.ylabel.isEmpty() ? 0 : 16 * d) + tw + 9 * d, right = 14 * d, top = 6 * d + (titleLines == 0 ? 2 * d : titleLines * 15 * d + 4 * d), bottom = 6 * d + (ax.xlabel.isEmpty() ? 0 : 16 * d) + 15 * d + 6 * d;
            b.x = cx + left; b.y = cy + top; b.w = Math.max(20 * d, cw - left - right); b.h = Math.max(20 * d, ch - top - bottom);
            if (!b.xlog && !b.ylog && (ax.axis.equals("equal") || ax.axis.equals("square"))) equalize(b, ax.axis.equals("square"));
            f.boxes.add(b); drawAxes(f, b, xt, xlab, yt, ylab, d, font, tw);
        }
        return f;
    }

    // ---------------------------------------------------------------- axes
    private static void drawAxes(Frame f, Frame.Box b, double[] xt, String[] xlab, double[] yt, String[] ylab, float d, float font, float tw) {
        Scene.Axes ax = b.axes; List<Op> o = f.ops;
        o.add(Op.rect(b.x, b.y, b.w, b.h, WHITE, 0, 0)); o.add(Op.clip(b.x, b.y, b.w, b.h));
        if (ax.grid) {
            for (double v : xt) o.add(Op.line(new float[]{b.px(v), b.y, b.px(v), b.y + b.h}, GRID, 1f * d, new float[]{1.5f * d, 3 * d}));
            for (double v : yt) o.add(Op.line(new float[]{b.x, b.py(v), b.x + b.w, b.py(v)}, GRID, 1f * d, new float[]{1.5f * d, 3 * d}));
        }
        if (ax.hasSgrid) sgrid(f, b, d, font);
        for (Scene.Mark m : ax.vlines) if (m.value == m.value && (!b.xlog || m.value > 0)) addLine(o, new float[]{b.px(m.value), b.y, b.px(m.value), b.y + b.h}, colorOf(m.color), 1.2f * d, dash(m.style, d), b);
        for (Scene.Mark m : ax.hlines) if (m.value == m.value && (!b.ylog || m.value > 0)) addLine(o, new float[]{b.x, b.py(m.value), b.x + b.w, b.py(m.value)}, colorOf(m.color), 1.2f * d, dash(m.style, d), b);
        for (Scene.Line l : ax.lines) drawLine(o, b, l, d);
        for (Scene.Label t : ax.texts) { if (t.x != t.x || t.y != t.y) continue; o.add(Op.text(t.s, b.px(t.x), b.py(t.y), font, BLACK, 0, 0, false)); }
        o.add(Op.unclip());
        o.add(Op.rect(b.x, b.y, b.w, b.h, 0, BLACK, 1f * d));
        float tick = 4 * d; int xs = stride(xt, xlab, b, true, font), ys = stride(yt, ylab, b, false, font);
        for (int i = 0; i < xt.length; i++) {
            float x = b.px(xt[i]); o.add(Op.line(new float[]{x, b.y + b.h, x, b.y + b.h - tick}, BLACK, 1f * d, null)); o.add(Op.line(new float[]{x, b.y, x, b.y + tick}, BLACK, 1f * d, null));
            if (i % xs == 0) o.add(Op.text(xlab[i], x, b.y + b.h + 5 * d + font * 0.85f, font, BLACK, 1, 0, false));
        }
        for (int i = 0; i < yt.length; i++) {
            float y = b.py(yt[i]); o.add(Op.line(new float[]{b.x, y, b.x + tick, y}, BLACK, 1f * d, null)); o.add(Op.line(new float[]{b.x + b.w, y, b.x + b.w - tick, y}, BLACK, 1f * d, null));
            if (i % ys == 0) o.add(Op.text(ylab[i], b.x - 5 * d, y + font * 0.35f, font, BLACK, 2, 0, false));
        }
        if (!ax.title.isEmpty()) {
            String[] ls = ax.title.split("\n", -1); float avail = f.width - 8 * d, tsize = font * 1.1f, need = 0; for (String t : ls) need = Math.max(need, width(t, tsize) * 1.2f);
            if (need > avail) tsize = Math.max(7 * d, tsize * avail / need);
            for (int k = 0; k < ls.length; k++) o.add(Op.text(ls[k], Math.max(avail / 2 + 4 * d, Math.min(f.width - avail / 2 - 4 * d, b.x + b.w / 2)), b.y - 8 * d - (ls.length - 1 - k) * 15 * d, tsize, BLACK, 1, 0, true));
        }
        if (!ax.xlabel.isEmpty()) o.add(Op.text(ax.xlabel, b.x + b.w / 2, b.y + b.h + 5 * d + 15 * d + 6 * d + font * 0.8f, font, BLACK, 1, 0, false));
        if (!ax.ylabel.isEmpty()) o.add(Op.text(ax.ylabel, b.x - tw - 9 * d, b.y + b.h / 2, font, BLACK, 1, -90, false));
        legend(f, b, d, font);
    }

    /** Label stride so that neighbouring tick labels do not overlap. */
    private static int stride(double[] t, String[] lab, Frame.Box b, boolean horizontal, float font) {
        if (t.length < 2) return 1; float minGap = Float.MAX_VALUE, wmax = 0;
        for (int i = 1; i < t.length; i++) minGap = Math.min(minGap, Math.abs(horizontal ? b.px(t[i]) - b.px(t[i - 1]) : b.py(t[i]) - b.py(t[i - 1])));
        for (String s : lab) wmax = Math.max(wmax, width(s, font));
        float need = horizontal ? wmax * 1.25f : font * 1.35f; return minGap <= 0 ? 1 : Math.max(1, (int) Math.ceil(need / minGap));
    }
    private static void equalize(Frame.Box b, boolean square) {
        float ox = b.x, oy = b.y, ow = b.w, oh = b.h;
        double sx = ow / (b.xhi - b.xlo), sy = oh / (b.yhi - b.ylo), s = square ? 0 : Math.min(sx, sy);
        float nw = square ? Math.min(ow, oh) : (float) (s * (b.xhi - b.xlo)), nh = square ? Math.min(ow, oh) : (float) (s * (b.yhi - b.ylo));
        b.x = ox + (ow - nw) / 2; b.y = oy + (oh - nh) / 2; b.w = nw; b.h = nh;
    }

    // ---------------------------------------------------------------- lines and markers
    private static void drawBars(List<Op> o, Frame.Box b, Scene.Line l, float d) {
        double half = ((Number) l.meta.get("bw")).doubleValue() / 2; int col = argb(l.color);
        for (int i = 0; i < Math.min(l.x.length, l.y.length); i++) {
            if (Double.isNaN(l.x[i]) || Double.isNaN(l.y[i])) continue;
            float xa = b.px(l.x[i] - half), xb = b.px(l.x[i] + half), ya = b.py(0), yb = b.py(l.y[i]);
            o.add(Op.rect(Math.min(xa, xb), Math.min(ya, yb), Math.abs(xb - xa), Math.abs(yb - ya), col, BLACK, 1f * d));
        }
    }
    private static void drawLine(List<Op> o, Frame.Box b, Scene.Line l, float d) {
        if (l.metaTrue("bar") && l.meta.get("bw") instanceof Number) { drawBars(o, b, l, d); return; }
        int col = argb(l.color); int n = Math.min(l.x.length, l.y.length); float w = d * (1.0f + 1.6f * (float) l.lw);
        if (!l.ls.equals("none") && n >= 2) {
            List<Float> run = new ArrayList<>(); float[] dsh = dash(l.ls, d);
            for (int i = 0; i < n; i++) {
                boolean ok = !Double.isNaN(l.x[i]) && !Double.isNaN(l.y[i]) && !Double.isInfinite(l.x[i]) && !Double.isInfinite(l.y[i]) && (!b.xlog || l.x[i] > 0) && (!b.ylog || l.y[i] > 0);
                if (ok) { run.add(clamp(b.px(l.x[i]))); run.add(clamp(b.py(l.y[i]))); }
                if (!ok || i == n - 1) { if (run.size() >= 4) { float[] a = new float[run.size()]; for (int k = 0; k < a.length; k++) a[k] = run.get(k); addLine(o, a, col, w, dsh, b); } run.clear(); }
            }
        }
        if (l.marker != null && !l.marker.isEmpty()) {
            float ms = (float) l.ms * d * 0.95f;
            for (int i = 0; i < n; i++) {
                if (Double.isNaN(l.x[i]) || Double.isNaN(l.y[i]) || (b.xlog && l.x[i] <= 0) || (b.ylog && l.y[i] <= 0)) continue;
                float x = b.px(l.x[i]), y = b.py(l.y[i]); if (x < b.x - ms || x > b.x + b.w + ms || y < b.y - ms || y > b.y + b.h + ms) continue;
                o.add(Op.marker(x, y, l.marker.charAt(0), ms, col, 1.3f * d));
            }
        }
    }
    private static float clamp(float v) { return Math.max(-1e6f, Math.min(1e6f, v)); }

    /** Adds a polyline clipped to the axes rectangle (Liang-Barsky), so huge pixel values never reach the canvas. */
    private static void addLine(List<Op> o, float[] pts, int color, float w, float[] dash, Frame.Box b) {
        float x0 = b.x, x1 = b.x + b.w, y0 = b.y, y1 = b.y + b.h; List<Float> run = new ArrayList<>();
        for (int i = 0; i + 3 < pts.length; i += 2) {
            double ax = pts[i], ay = pts[i + 1], bx = pts[i + 2], by = pts[i + 3], t0 = 0, t1 = 1, dx = bx - ax, dy = by - ay; boolean vis = true;
            double[] pp = {-dx, dx, -dy, dy}, qq = {ax - x0, x1 - ax, ay - y0, y1 - ay};
            for (int k = 0; k < 4 && vis; k++) {
                if (pp[k] == 0) { if (qq[k] < 0) vis = false; }
                else { double r = qq[k] / pp[k]; if (pp[k] < 0) { if (r > t1) vis = false; else if (r > t0) t0 = r; } else { if (r < t0) vis = false; else if (r < t1) t1 = r; } }
            }
            if (!vis) { flush(o, run, color, w, dash); continue; }
            float sx = (float) (ax + t0 * dx), sy = (float) (ay + t0 * dy), ex = (float) (ax + t1 * dx), ey = (float) (ay + t1 * dy);
            if (run.isEmpty() || t0 > 0) { flush(o, run, color, w, dash); run.add(sx); run.add(sy); }
            run.add(ex); run.add(ey); if (t1 < 1) flush(o, run, color, w, dash);
        }
        flush(o, run, color, w, dash);
    }
    private static void flush(List<Op> o, List<Float> run, int color, float w, float[] dash) {
        if (run.size() >= 4) { float[] a = new float[run.size()]; for (int k = 0; k < a.length; k++) a[k] = run.get(k); o.add(Op.line(a, color, w, dash)); }
        run.clear();
    }

    // ---------------------------------------------------------------- s-plane grid
    private static void sgrid(Frame f, Frame.Box b, float d, float font) {
        Scene.Axes ax = b.axes; double R = Math.hypot(Math.max(Math.abs(b.xlo), Math.abs(b.xhi)), Math.max(Math.abs(b.ylo), Math.abs(b.yhi)));
        double[] zeta = ax.sgridZeta == null ? new double[0] : ax.sgridZeta; float[] dsh = {1.5f * d, 3 * d};
        for (double z : zeta) {
            if (!(z >= 0 && z < 1)) continue; double s = Math.sqrt(1 - z * z);
            for (int sg = -1; sg <= 1; sg += 2) {
                addLine(f.ops, new float[]{b.px(0), b.py(0), b.px(-z * R * 3), b.py(sg * s * R * 3)}, SGRID, 1f * d, dsh, b);
                if (z > 0 && z < 1 && sg > 0) { double r = 0.8 * R; f.ops.add(Op.text(CFmt.g(z, 2), b.px(-z * r), b.py(s * r), font * 0.8f, SGRID, 1, 0, false)); }
            }
        }
        double[] wn = ax.sgridWn; if (wn == null) { double[] t = Plotter.niceTicks(0, R, false); wn = new double[Math.max(0, t.length - 3)]; for (int i = 0; i < wn.length; i++) wn[i] = t[3 + i]; }
        for (double r : wn) {
            if (!(r > 0)) continue; float[] pts = new float[2 * 61];
            for (int k = 0; k <= 60; k++) { double a = Math.PI / 2 + Math.PI * k / 60; pts[2 * k] = b.px(r * Math.cos(a)); pts[2 * k + 1] = b.py(r * Math.sin(a)); }
            addLine(f.ops, pts, SGRID, 1f * d, dsh, b);
            if (-r > b.xlo && -r < b.xhi) f.ops.add(Op.text(CFmt.g(r, 3), b.px(-r), b.py(0) - 3 * d, font * 0.8f, SGRID, 1, 0, false));
        }
    }

    // ---------------------------------------------------------------- legend
    private static void legend(Frame f, Frame.Box b, float d, float font) {
        Scene.Axes ax = b.axes; if (ax.legend == null || ax.legend.isEmpty()) return;
        List<Scene.Line> ls = new ArrayList<>(); List<String> names = new ArrayList<>(); int k = 0;
        for (Scene.Line l : ax.lines) { if ("x".equals(l.marker) && "none".equals(l.ls)) continue; if (k >= ax.legend.size()) break; ls.add(l); names.add(ax.legend.get(k++)); }
        if (ls.isEmpty()) return;
        float rowH = 15 * d, sample = 24 * d, pad = 6 * d, tw = 0; for (String s : names) tw = Math.max(tw, width(s, font));
        float bw = sample + tw + 3 * pad + 2 * d, bh = ls.size() * rowH + pad, bx = b.x + b.w - bw - 6 * d, by = b.y + 6 * d;
        f.ops.add(Op.rect(bx, by, bw, bh, WHITE, BLACK, 1f * d));
        for (int i = 0; i < ls.size(); i++) {
            Scene.Line l = ls.get(i); float cy = by + pad / 2 + rowH * i + rowH / 2; int col = argb(l.color);
            if (l.metaTrue("bar")) f.ops.add(Op.rect(bx + pad + sample / 2 - 6 * d, cy - 5 * d, 12 * d, 10 * d, col, BLACK, 1f * d));
            else if (!l.ls.equals("none")) f.ops.add(Op.line(new float[]{bx + pad, cy, bx + pad + sample, cy}, col, d * (1.0f + 1.6f * (float) l.lw), dash(l.ls, d)));
            if (l.marker != null && !l.marker.isEmpty()) f.ops.add(Op.marker(bx + pad + sample / 2, cy, l.marker.charAt(0), (float) l.ms * d * 0.95f, col, 1.3f * d));
            f.ops.add(Op.text(names.get(i), bx + 2 * pad + sample, cy + font * 0.35f, font, BLACK, 0, 0, false));
        }
    }

    // ---------------------------------------------------------------- data tip overlay
    /** Marker plus a yellow tip box with the given text lines, placed beside (x, y) of the axes and kept inside the figure. */
    public static List<Op> tipOps(Frame f, int axis, double x, double y, List<String> lines, float d) {
        List<Op> o = new ArrayList<>(); Frame.Box b = f.boxes.get(axis); float px = b.px(x), py = b.py(y), font = 11 * d, pad = 6 * d;
        float tw = 0; for (String s : lines) tw = Math.max(tw, width(s, font));
        float bw = tw + 2 * pad, bh = lines.size() * 14 * d + 2 * pad, bx = px + 10 * d, by = py - bh - 6 * d;
        if (bx + bw > f.width - 2 * d) bx = px - 10 * d - bw; if (bx < 2 * d) bx = 2 * d; if (by < 2 * d) by = py + 10 * d; if (by + bh > f.height - 2 * d) by = f.height - 2 * d - bh;
        o.add(Op.marker(px, py, 'o', 8 * d, BLACK, 1.6f * d)); o.add(Op.rect(bx, by, bw, bh, 0xFFFFFFC8, BLACK, 1f * d));
        for (int i = 0; i < lines.size(); i++) o.add(Op.text(lines.get(i), bx + pad, by + pad + 11 * d + i * 14 * d, font, BLACK, 0, 0, false));
        return o;
    }

    // ---------------------------------------------------------------- helpers
    static int argb(float[] c) { return 0xFF000000 | (Math.round(c[0] * 255) << 16) | (Math.round(c[1] * 255) << 8) | Math.round(c[2] * 255); }
    static int colorOf(String s) { float[] c = s == null || s.isEmpty() ? null : Plotter.specColorF(s.charAt(0)); return c == null ? BLACK : argb(c); }
    static float[] dash(String ls, float d) {
        switch (ls) { case "--": return new float[]{7 * d, 4 * d}; case ":": return new float[]{2 * d, 3 * d}; case "-.": return new float[]{7 * d, 3 * d, 2 * d, 3 * d}; default: return null; }
    }
    /** Estimated text width in px (about 0.56 em per character); the UI may re-measure. */
    static float width(String s, float size) { Measurer m = measurer; return m != null ? m.width(s, size) : RichText.plain(s).length() * size * 0.56f; }

    /** Real text measurement supplied by the UI (the Android Paint); when null the 0.56 em estimate is used (tests, headless). */
    public interface Measurer { float width(String richText, float size); }
    public static volatile Measurer measurer;
    private static double[] fixLim(double lo, double hi, boolean log) {
        if (!(lo == lo) || !(hi == hi)) { lo = log ? 1 : 0; hi = log ? 10 : 1; }
        if (log) { if (!(lo > 0)) lo = hi > 0 ? hi / 10 : 1; if (!(hi > lo)) hi = lo * 10; return new double[]{lo, hi}; }
        if (hi < lo) { double t = lo; lo = hi; hi = t; }
        if (hi == lo) { double e = Math.abs(lo) * 0.1; if (e == 0) e = 1; lo -= e; hi += e; }
        return new double[]{lo, hi};
    }
    private static double[] within(double[] t, double lo, double hi) {
        double eps = 1e-9 * Math.abs(hi - lo); int n = 0; double[] o = new double[t.length];
        for (double v : t) if (v >= lo - eps && v <= hi + eps) o[n++] = v; return java.util.Arrays.copyOf(o, n);
    }
    /** Ticks for a zoomed view. */
    static double[] ticksFor(double lo, double hi, boolean log) {
        if (!log) { double[] t = Plotter.niceTicks(lo, hi, false); return within(java.util.Arrays.copyOfRange(t, 2, t.length), lo, hi); }
        List<Double> out = new ArrayList<>(); int a = (int) Math.floor(Math.log10(lo)), z = (int) Math.ceil(Math.log10(hi));
        boolean fine = Math.log10(hi / lo) <= 1.0;
        for (int k = a; k <= z; k++) for (int mlt = 1; mlt <= (fine ? 9 : 1); mlt++) { double v = mlt * Math.pow(10, k); if (v >= lo && v <= hi) out.add(v); }
        double[] o = new double[out.size()]; for (int i = 0; i < o.length; i++) o[i] = out.get(i); return o;
    }
    static String[] labels(double[] t, boolean log) {
        String[] s = new String[t.length];
        for (int i = 0; i < t.length; i++) {
            double v = t[i];
            if (log) { double e = Math.log10(v); if (Math.abs(e - Math.rint(e)) < 1e-9) { s[i] = "10^{" + (long) Math.rint(e) + "}"; continue; } }
            s[i] = num(v);
        }
        return s;
    }
    static String num(double v) {
        if (v == 0) return "0"; String g = CFmt.g(Plotter.round12(v), 5); int e = g.indexOf('e'); if (e < 0) return g;
        String mant = g.substring(0, e); int ex = Integer.parseInt(g.substring(e + 1).replace("+", ""));
        return (mant.equals("1") ? "" : mant + "\u00d7") + "10^{" + ex + "}";
    }
}
