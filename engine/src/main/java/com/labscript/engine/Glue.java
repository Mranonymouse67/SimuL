package com.labscript.engine;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import com.labscript.engine.control.ControlException;
import com.labscript.engine.num.Cplx;
import java.util.ArrayList;
import java.util.List;

/** Conversions between interpreter values (column-major Mat) and the pure kernels (row arrays), shared by ControlLib and PlotLib. */
final class Glue {
    private Glue() {}
    static boolean numeric(Value v) { return v instanceof Mat && !((Mat) v).isChar(); }
    static boolean isChar(Value v) { return v instanceof Mat && ((Mat) v).isChar(); }
    static String str(Value v) { return v instanceof Mat ? ((Mat) v).string() : ""; }
    /** Sample time from an optional positional Ts at a[from] followed by property/value pairs (tf/ss/zpk). Time delays are rejected loudly rather than dropped; label-only properties are accepted and ignored. */
    static double modelOptions(Value[] a, int from, String fn) {
        double ts = 0.0; int i = from;
        if (i < a.length && numeric(a[i])) { ts = scalar(a[i], fn); i++; }
        if ((a.length - i) % 2 != 0 && i < a.length) throw new MError("Property/value pairs must come in pairs.", fn);
        for (; i + 1 < a.length; i += 2) {
            if (!isChar(a[i])) throw new MError("Property names must be strings.", fn);
            String p = str(a[i]), q = p.toLowerCase(); Value val = a[i + 1];
            if (q.equals("inputdelay") || q.equals("outputdelay") || q.equals("iodelay")) {
                if (!numeric(val)) throw new MError("Delay values must be numeric.", fn);
                for (double d : ((Mat) val).re) if (d != 0) throw new MError("Time delays are not supported in this build (property '" + p + "').", fn);
            } else if (q.equals("ts")) ts = scalar(val, fn);
            else if (q.equals("name") || q.equals("notes") || q.equals("userdata") || q.equals("inputname") || q.equals("outputname")) { /* labels only */ }
            else throw new MError("Property '" + p + "' is not supported in this build.", fn);
        }
        return ts;
    }
    static void need(Value[] a, int k, String fn) { if (a.length < k) throw new MError("Not enough input arguments.", fn); }
    static Mat mat(Value v, String fn) { return Ops.num(v, fn); }
    static double scalar(Value v, String fn) {
        Mat m = mat(v, fn); if (m.size() < 1) throw new MError("Input must not be empty.", fn); return m.re[0];
    }
    static int intOf(Value v, String fn) { return (int) Math.rint(scalar(v, fn)); }
    /** Real parts in column-major order (a vector's natural order). */
    static double[] vec(Value v, String fn) { return mat(v, fn).re.clone(); }
    static double[][] rows(Value v, String fn) {
        Mat m = mat(v, fn); double[][] o = new double[m.r][m.c];
        for (int i = 0; i < m.r; i++) for (int j = 0; j < m.c; j++) o[i][j] = m.re[j * m.r + i];
        return o;
    }
    static Mat fromRows(double[][] a, int cols) {
        Mat m = new Mat(a.length, a.length == 0 ? cols : a[0].length);
        for (int i = 0; i < m.r; i++) for (int j = 0; j < m.c; j++) m.re[j * m.r + i] = a[i][j];
        return m;
    }
    static Mat fromRows(double[][] a) { return fromRows(a, 0); }
    static Mat col(double[] v) { Mat m = new Mat(v.length, 1); System.arraycopy(v, 0, m.re, 0, v.length); return m; }
    static Mat row(double[] v) { Mat m = new Mat(1, v.length); System.arraycopy(v, 0, m.re, 0, v.length); return m; }
    static Mat num(double v) { return Mat.of(v); }
    static Mat cplxCol(Cplx[] z) {
        Mat m = new Mat(z.length, 1); m.im = new double[z.length];
        for (int i = 0; i < z.length; i++) { m.re[i] = z[i].re; m.im[i] = z[i].im; }
        return m.simplify();
    }
    static Mat cplx(Cplx z) { Mat m = Mat.of(z.re); m.im = new double[]{z.im}; return m.simplify(); }
    static Mat cplxMat(Cplx[][] r, int rowsIfEmpty) {
        int n = r.length, k = n == 0 ? 0 : r[0].length; Mat m = new Mat(n, k); m.im = new double[n * k];
        for (int i = 0; i < n; i++) for (int j = 0; j < k; j++) { m.re[j * n + i] = r[i][j].re; m.im[j * n + i] = r[i][j].im; }
        return m.simplify();
    }
    static Cplx[] cplxVec(Value v, String fn) {
        Mat m = mat(v, fn); Cplx[] o = new Cplx[m.size()]; for (int i = 0; i < o.length; i++) o[i] = new Cplx(m.re[i], m.im(i)); return o;
    }
    static List<Value> tail(Value[] a, int from) { List<Value> l = new ArrayList<>(); for (int i = from; i < a.length; i++) l.add(a[i]); return l; }
    /** Runs a kernel call and turns kernel errors into MATLAB errors. */
    interface Body { Value[] run(); }
    static Value[] guard(Body b) {
        try { return b.run(); } catch (ControlException e) { throw new MError(e.getMessage(), e.fn); }
    }
}
