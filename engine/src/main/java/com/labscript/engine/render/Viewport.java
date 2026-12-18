package com.labscript.engine.render;

import java.util.HashMap;
import java.util.Map;

/** Per-axes zoom and pan state (data limits that override the scene's). Pure data; the UI owns one per figure and resets it when the scene changes. */
public final class Viewport {
    private final Map<Integer, double[]> lim = new HashMap<>();
    public double[] get(int axis) { return lim.get(axis); }
    public void reset() { lim.clear(); }
    public void reset(int axis) { lim.remove(axis); }
    public boolean isZoomed() { return !lim.isEmpty(); }

    private static double t(double v, boolean log) { return log ? Math.log10(v) : v; }
    private static double u(double v, boolean log) { return log ? Math.pow(10, v) : v; }

    /** Zooms about the pixel (px, py) by factor (>1 zooms in). */
    public void zoomAt(Frame.Box b, float px, float py, double factor) {
        if (!(factor > 0)) return;
        double cx = t(b.dataX(px), b.xlog), cy = t(b.dataY(py), b.ylog), xl = t(b.xlo, b.xlog), xh = t(b.xhi, b.xlog), yl = t(b.ylo, b.ylog), yh = t(b.yhi, b.ylog);
        double nxl = cx - (cx - xl) / factor, nxh = cx + (xh - cx) / factor, nyl = cy - (cy - yl) / factor, nyh = cy + (yh - cy) / factor;
        if (nxh - nxl < 1e-12 * Math.max(1, Math.abs(cx)) || nyh - nyl < 1e-12 * Math.max(1, Math.abs(cy))) return;
        lim.put(b.index, new double[]{u(nxl, b.xlog), u(nxh, b.xlog), u(nyl, b.ylog), u(nyh, b.ylog)});
    }
    /** Moves the view so that content follows a finger drag of (dpx, dpy) pixels. */
    public void pan(Frame.Box b, float dpx, float dpy) {
        double xl = t(b.xlo, b.xlog), xh = t(b.xhi, b.xlog), yl = t(b.ylo, b.ylog), yh = t(b.yhi, b.ylog);
        double dx = -dpx / b.w * (xh - xl), dy = dpy / b.h * (yh - yl);
        lim.put(b.index, new double[]{u(xl + dx, b.xlog), u(xh + dx, b.xlog), u(yl + dy, b.ylog), u(yh + dy, b.ylog)});
    }
}
