package com.labscript.engine.simulink;

import com.labscript.engine.num.Cplx;

/** A numeric array handed to the kernels by the interpreter: column-major, optionally complex. */
public final class SlNum {
    public final int r, c; public final double[] re, im;
    public SlNum(int r, int c, double[] re, double[] im) { this.r = r; this.c = c; this.re = re; this.im = im; }
    public static SlNum of(double v) { return new SlNum(1, 1, new double[]{v}, null); }
    public int size() { return re.length; }
    public double scalar() { if (re.length < 1) throw new SlException("Parameter must not be empty."); return re[0]; }
    public double[] vec() { return re.clone(); }
    public double[][] rows() { double[][] o = new double[r][c]; for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) o[i][j] = re[j * r + i]; return o; }
    public Cplx[] cplx() { Cplx[] o = new Cplx[re.length]; for (int i = 0; i < o.length; i++) o[i] = new Cplx(re[i], im == null ? 0 : im[i]); return o; }
}
