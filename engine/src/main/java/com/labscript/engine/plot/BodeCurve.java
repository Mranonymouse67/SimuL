package com.labscript.engine.plot;

import com.labscript.engine.num.Cplx;

/** Frequency response of one system for the Bode plotter: frequencies w (rad/s) and complex response h. */
public final class BodeCurve {
    public final double[] w; public final Cplx[] h; public final String name, style;
    public BodeCurve(double[] w, Cplx[] h, String name, String style) { this.w = w; this.h = h; this.name = name; this.style = style; }
}
