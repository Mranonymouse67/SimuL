package com.labscript.engine.control;

import com.labscript.engine.num.*;

/** Model conversion and algebra (port of the first half of reference-python/labscript/lti.py). Real SISO models only. */
public final class Lti {
    private Lti() {}

    // ---------- conversions
    /** {A, B, C, D} for the controllable canonical realisation, as tf2ss. */
    public static double[][][] tf2ss(double[] num, double[] den) {
        double[] n = Poly.trim(num), d = Poly.trim(den);
        if (d.length == 0) throw new ControlException("Denominator must not be zero.", "tf2ss");
        if (n.length > d.length) throw new ControlException("Transfer function is not proper.", "tf2ss");
        double[] np = Poly.pad(n, d.length), dd = new double[d.length]; double d0 = d[0];
        double[] nn = new double[np.length]; for (int i = 0; i < nn.length; i++) nn[i] = np[i] / d0; for (int i = 0; i < dd.length; i++) dd[i] = d[i] / d0;
        int k = dd.length - 1;
        if (k == 0) return new double[][][]{new double[0][0], new double[0][1], new double[1][0], {{nn[0]}}};
        double[][] A = new double[k][k], B = new double[k][1], C = new double[1][k];
        for (int j = 0; j < k; j++) A[0][j] = -dd[j + 1];
        for (int i = 1; i < k; i++) A[i][i - 1] = 1;
        B[0][0] = 1;
        for (int j = 0; j < k; j++) C[0][j] = nn[j + 1] - nn[0] * dd[j + 1];
        return new double[][][]{A, B, C, {{nn[0]}}};
    }
    /** {num, den}; num is NOT padded (use Poly.pad to den length for MATLAB's output). */
    public static double[][] ss2tf(double[][] A, double[][] B, double[][] C, double[][] D) {
        int k = A.length;
        if (k == 0) return new double[][]{{D[0][0]}, {1}};
        double[] d = Linalg.charpoly(A), n = Linalg.charpoly(Linalg.add(A, Linalg.mul(B, C), -1));
        for (int i = 0; i < n.length; i++) n[i] += (D[0][0] - 1) * d[i];
        return new double[][]{n, d};
    }
    public static Tf toTf(Model m) {
        if (m instanceof Tf) return (Tf) m; Ss s = (Ss) m; double[][] r = ss2tf(s.a, s.b, s.c, s.d); return new Tf(r[0], r[1], s.ts);
    }
    public static double[][][] toSs(Model m) {
        if (m instanceof Ss) { Ss s = (Ss) m; return new double[][][]{s.a, s.b, s.c, s.d}; }
        Tf t = (Tf) m; return tf2ss(t.num, t.den);
    }
    public static Ss ss(Model m) { if (m instanceof Ss) return (Ss) m; double[][][] r = toSs(m); return new Ss(r[0], r[1], r[2], r[3], m.ts); }

    // ---------- algebra
    private static boolean allclose(double[] a, double[] b) {
        if (a.length != b.length) return false; for (int i = 0; i < a.length; i++) if (!(Math.abs(a[i] - b[i]) <= 1e-8 + 1e-5 * Math.abs(b[i]))) return false; return true;
    }
    private static double ts(Tf x, Tf y) { return x.ts != 0 ? x.ts : y.ts; }
    public static Tf binop(char op, Tf x, Tf y) {
        switch (op) {
            case '+': case '-': {
                boolean add = op == '+';
                if (allclose(x.den, y.den)) return new Tf(add ? Poly.add(x.num, y.num) : Poly.sub(x.num, y.num), x.den, ts(x, y));
                double[] a = Poly.conv(x.num, y.den), b = Poly.conv(y.num, x.den);
                return new Tf(add ? Poly.add(a, b) : Poly.sub(a, b), Poly.conv(x.den, y.den), ts(x, y));
            }
            case '*': return new Tf(Poly.conv(x.num, y.num), Poly.conv(x.den, y.den), ts(x, y));
            case '/': return new Tf(Poly.conv(x.num, y.den), Poly.conv(x.den, y.num), ts(x, y));
            default: throw new IllegalArgumentException("op " + op);
        }
    }
    public static Tf power(Tf x, int k) {
        if (k < 0) { x = new Tf(x.den, x.num, x.ts); k = -k; }
        double[] n = {1}, d = {1}; for (int i = 0; i < k; i++) { n = Poly.conv(n, x.num); d = Poly.conv(d, x.den); }
        return new Tf(n, d, x.ts);
    }
    public static Tf neg(Tf t) { return new Tf(Poly.scale(t.num, -1), t.den, t.ts); }
    /** Closed loop g/(1 - sign*g*h); sign = -1 for negative feedback. */
    public static Tf feedback(Tf g, Tf h, double sign) {
        return new Tf(Poly.conv(g.num, h.den), Poly.add(Poly.conv(g.den, h.den), Poly.scale(Poly.conv(g.num, h.num), -sign)), ts(g, h));
    }

    // ---------- model queries
    public static Cplx[] pole(Tf t) { return t.den.length > 1 ? Poly.roots(t.den) : new Cplx[0]; }
    public static Cplx[] zero(Tf t) { return t.num.length > 1 ? Poly.roots(t.num) : new Cplx[0]; }
    public static double dcgain(Tf t) { double x = t.ts != 0 ? 1.0 : 0.0; return Poly.polyval(t.num, x) / Poly.polyval(t.den, x); }
    public static Cplx evalfr(Tf t, Cplx s) { return Poly.polyval(t.num, s).div(Poly.polyval(t.den, s)); }
    public static double[][] ctrb(double[][] A, double[][] B) {
        double[][] o = null; for (int k = 0; k < A.length; k++) { double[][] c = Linalg.mul(Linalg.matpow(A, k), B); o = o == null ? c : Linalg.hcat(o, c); } return o == null ? new double[0][0] : o;
    }
    public static double[][] obsv(double[][] A, double[][] C) {
        double[][] o = null; for (int k = 0; k < A.length; k++) { double[][] c = Linalg.mul(C, Linalg.matpow(A, k)); o = o == null ? c : Linalg.vcat(o, c); } return o == null ? new double[0][0] : o;
    }
    /** Ackermann pole placement for single input; poles may be complex but must come in conjugate pairs. */
    public static double[] acker(double[][] A, double[][] B, Cplx[] p) {
        int k = A.length; double[] c = Poly.realFromRoots(p);
        if (c == null) throw new ControlException("Complex poles must come in conjugate pairs.", "acker");
        double[][] Cm = ctrb(A, B), phi = new double[k][k];
        for (int i = 0; i <= k; i++) phi = Linalg.add(phi, Linalg.matpow(A, k - i), c[i]);
        double[][] inv = Linalg.inv(Cm); if (inv == null) throw new ControlException("System is not controllable.", "acker");
        double[][] last = new double[1][k]; last[0][k - 1] = 1;
        return Linalg.mul(Linalg.mul(last, inv), phi)[0];
    }
    /** {wn, zeta} for each pole of the denominator, as damp. */
    public static double[][] damp(Tf t) {
        Cplx[] p = Poly.roots(t.den); double[] wn = new double[p.length], z = new double[p.length];
        for (int i = 0; i < p.length; i++) { wn[i] = p[i].abs(); z[i] = wn[i] > 0 ? -p[i].re / wn[i] : -Math.signum(p[i].re); }
        return new double[][]{wn, z};
    }
    /** Command Window table printed by damp with no output arguments. */
    public static String dampText(Tf t) {
        Cplx[] p = Poly.roots(t.den); double[][] wz = damp(t); StringBuilder s = new StringBuilder("        Eigenvalue          Damping     Freq. (rad/s)   \n");
        for (int i = 0; i < p.length; i++) {
            String ev = CFmt.e(p[i].re, 2) + (p[i].im != 0 ? " " + (p[i].im >= 0 ? "+" : "-") + " " + CFmt.e(Math.abs(p[i].im), 2) + "i" : "");
            StringBuilder line = new StringBuilder("  " + ev); while (line.length() < 26) line.append(' ');
            s.append(line).append(CFmt.e(wz[1][i], 2)).append("        ").append(CFmt.e(wz[0][i], 2)).append('\n');
        }
        return s.toString();
    }
}
