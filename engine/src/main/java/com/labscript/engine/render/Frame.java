package com.labscript.engine.render;

import java.util.ArrayList;
import java.util.List;

/** Result of rendering one figure at one size: the operations to draw plus the geometry needed for touch handling. */
public final class Frame {
    public final int width, height; public final List<Op> ops = new ArrayList<>(); public final List<Box> boxes = new ArrayList<>();
    Frame(int w, int h) { width = w; height = h; }

    /** Plot rectangle of one axes with its data-to-pixel mapping (the limits actually drawn, after any zoom). */
    public static final class Box {
        public int index; public Scene.Axes axes; public float x, y, w, h; public double xlo, xhi, ylo, yhi; public boolean xlog, ylog;
        private double tx(double v) { return xlog ? Math.log10(v) : v; }
        private double ty(double v) { return ylog ? Math.log10(v) : v; }
        public float px(double v) { return (float) (x + (tx(v) - tx(xlo)) / (tx(xhi) - tx(xlo)) * w); }
        public float py(double v) { return (float) (y + h - (ty(v) - ty(ylo)) / (ty(yhi) - ty(ylo)) * h); }
        public double dataX(float p) { double t = tx(xlo) + (p - x) / w * (tx(xhi) - tx(xlo)); return xlog ? Math.pow(10, t) : t; }
        public double dataY(float p) { double t = ty(ylo) + (y + h - p) / h * (ty(yhi) - ty(ylo)); return ylog ? Math.pow(10, t) : t; }
        public boolean contains(float qx, float qy) { return qx >= x && qx <= x + w && qy >= y && qy <= y + h; }
    }
    public static final class Pick { public int axis, line, index; public double x, y; public float px, py; }

    public Box boxAt(float qx, float qy) { for (Box b : boxes) if (b.contains(qx, qy)) return b; return null; }

    /** Nearest data vertex within radius pixels of (qx, qy), over all lines of the axes under the point; null if none. */
    public Pick pick(float qx, float qy, float radius) {
        Box b = boxAt(qx, qy); if (b == null) return null; Pick best = null; double bd = radius * (double) radius;
        for (int li = 0; li < b.axes.lines.size(); li++) {
            Scene.Line l = b.axes.lines.get(li); if (l.metaTrue("mirror")) continue;
            int n = Math.min(l.x.length, l.y.length);
            for (int i = 0; i < n; i++) {
                if (Double.isNaN(l.x[i]) || Double.isNaN(l.y[i]) || (b.xlog && l.x[i] <= 0) || (b.ylog && l.y[i] <= 0)) continue;
                float vx = b.px(l.x[i]), vy = b.py(l.y[i]); double d = (vx - qx) * (double) (vx - qx) + (vy - qy) * (double) (vy - qy);
                if (d < bd) { bd = d; best = new Pick(); best.axis = b.index; best.line = li; best.index = i; best.x = l.x[i]; best.y = l.y[i]; best.px = vx; best.py = vy; }
            }
        }
        return best;
    }
}
