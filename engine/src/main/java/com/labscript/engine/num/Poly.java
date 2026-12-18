package com.labscript.engine.num;

/** Polynomial utilities on coefficient arrays in descending powers (MATLAB convention). Ports of numpy poly* semantics used by the reference. */
public final class Poly {
    private Poly() {}

    /** Removes leading exact zeros (MATLAB/numpy trim_zeros 'f'); returns an empty array if all are zero. */
    public static double[] trim(double[] p) {
        int i = 0; while (i < p.length && p[i] == 0) i++;
        return i == 0 ? p : java.util.Arrays.copyOfRange(p, i, p.length);
    }
    public static Cplx[] roots(double[] coeffs) {
        double[] p = trim(coeffs); int k = 0, n = p.length;
        while (n > 0 && p[n - 1] == 0) { n--; k++; }
        p = java.util.Arrays.copyOf(p, n);
        Cplx[] r = new Cplx[0];
        if (n > 1) {
            int d = n - 1; double[][] c = new double[d][d];
            for (int j = 0; j < d; j++) c[0][j] = -p[j + 1] / p[0];
            for (int i = 1; i < d; i++) c[i][i - 1] = 1;
            Linalg.Eig e = Linalg.eig(c, false); r = new Cplx[d];
            for (int i = 0; i < d; i++) r[i] = new Cplx(e.re[i], e.im[i]);
        }
        Cplx[] out = java.util.Arrays.copyOf(r, r.length + k);
        for (int i = r.length; i < out.length; i++) out[i] = Cplx.ZERO;
        return out;
    }
    /** Coefficients of prod(x - r_i). */
    public static Cplx[] fromRoots(Cplx[] r) {
        Cplx[] a = new Cplx[r.length + 1]; a[0] = Cplx.ONE; for (int i = 1; i < a.length; i++) a[i] = Cplx.ZERO;
        for (int k = 0; k < r.length; k++) for (int j = k + 1; j >= 1; j--) a[j] = a[j].sub(r[k].mul(a[j - 1]));
        return a;
    }
    /** Real coefficients when the roots form exact conjugate pairs (numpy.poly rule), else null. */
    public static double[] realFromRoots(Cplx[] r) {
        boolean[] used = new boolean[r.length];
        for (int i = 0; i < r.length; i++) {
            if (used[i]) continue;
            if (r[i].im == 0) { used[i] = true; continue; }
            int m = -1; for (int j = i + 1; j < r.length; j++) if (!used[j] && r[j].re == r[i].re && r[j].im == -r[i].im) { m = j; break; }
            if (m < 0) return null; used[i] = used[m] = true;
        }
        Cplx[] a = fromRoots(r); double[] o = new double[a.length]; for (int i = 0; i < a.length; i++) o[i] = a[i].re; return o;
    }
    public static double[] conv(double[] a, double[] b) {
        if (a.length == 0 || b.length == 0) return new double[0];
        double[] o = new double[a.length + b.length - 1];
        for (int i = 0; i < a.length; i++) for (int j = 0; j < b.length; j++) o[i + j] += a[i] * b[j];
        return o;
    }
    /** numpy.polydiv: {q, r}; leading remainder terms with |x| <= 1e-8 are dropped (allclose default atol). r is not padded. */
    public static double[][] polydiv(double[] u, double[] v) {
        int n = v.length - 1, m = u.length - n - 1; double scale = 1.0 / v[0];
        double[] q = new double[Math.max(m + 1, 1)], r = u.clone();
        for (int k = 0; k < m + 1; k++) { double d = scale * r[k]; q[k] = d; for (int j = 0; j <= n; j++) r[k + j] -= d * v[j]; }
        int s = 0; while (Math.abs(r[s]) <= 1e-8 && r.length - s > 1) s++;
        return new double[][]{q, java.util.Arrays.copyOfRange(r, s, r.length)};
    }
    public static double polyval(double[] p, double x) { double y = 0; for (double c : p) y = y * x + c; return y; }
    public static Cplx polyval(double[] p, Cplx x) { Cplx y = Cplx.ZERO; for (double c : p) y = y.mul(x).add(Cplx.of(c)); return y; }
    public static Cplx polyval(Cplx[] p, Cplx x) { Cplx y = Cplx.ZERO; for (Cplx c : p) y = y.mul(x).add(c); return y; }
    /** numpy.polyadd: right-aligned, not trimmed. */
    public static double[] add(double[] a, double[] b) {
        int n = Math.max(a.length, b.length); double[] o = new double[n];
        for (int i = 0; i < a.length; i++) o[n - a.length + i] += a[i];
        for (int i = 0; i < b.length; i++) o[n - b.length + i] += b[i];
        return o;
    }
    public static double[] sub(double[] a, double[] b) { double[] nb = new double[b.length]; for (int i = 0; i < b.length; i++) nb[i] = -b[i]; return add(a, nb); }
    public static double[] scale(double[] a, double k) { double[] o = new double[a.length]; for (int i = 0; i < a.length; i++) o[i] = a[i] * k; return o; }
    public static double[] pad(double[] a, int len) { if (a.length >= len) return a; double[] o = new double[len]; System.arraycopy(a, 0, o, len - a.length, a.length); return o; }
    public static double[] polyder(double[] p) {
        if (p.length <= 1) return new double[]{0};
        int n = p.length - 1; double[] o = new double[n]; for (int i = 0; i < n; i++) o[i] = p[i] * (n - i); return o;
    }
    public static double[] polyint(double[] p) {
        double[] o = new double[p.length + 1]; for (int i = 0; i < p.length; i++) o[i] = p[i] / (p.length - i); return o;
    }
    /** numpy.polyfit(x, y, deg): column-scaled Vandermonde least squares with rcond = len(x)*eps. */
    public static double[] polyfit(double[] x, double[] y, int deg) {
        int m = x.length, n = deg + 1; double[][] a = new double[m][n], b = new double[m][1]; double[] sc = new double[n];
        for (int i = 0; i < m; i++) { b[i][0] = y[i]; for (int j = 0; j < n; j++) a[i][j] = Math.pow(x[i], deg - j); }
        for (int j = 0; j < n; j++) { double s = 0; for (int i = 0; i < m; i++) s += a[i][j] * a[i][j]; sc[j] = Math.sqrt(s); if (sc[j] == 0) sc[j] = 1; for (int i = 0; i < m; i++) a[i][j] /= sc[j]; }
        double[][] c = Linalg.lstsq(a, b, m * Linalg.EPS); double[] o = new double[n];
        for (int j = 0; j < n; j++) o[j] = c[j][0] / sc[j];
        return o;
    }
}
