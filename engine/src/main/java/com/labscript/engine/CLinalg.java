package com.labscript.engine;

import com.labscript.engine.Values.Mat;

/** Complex dense linear algebra on interpreter matrices (column-major re/im): LU solve, determinant, 1-norm. Real inputs are accepted too. */
final class CLinalg {
    private CLinalg() { }

    /** Solves a*x = b by Gaussian elimination with partial pivoting (pivot chosen by modulus). Returns null if exactly singular. */
    static Mat solve(Mat a, Mat b) {
        int n = a.r, nb = b.c;
        double[] mr = a.re.clone(), mi = a.im == null ? new double[n * n] : a.im.clone();
        double[] xr = b.re.clone(), xi = b.im == null ? new double[n * nb] : b.im.clone();
        for (int k = 0; k < n; k++) {
            int p = k; double best = Math.hypot(mr[k * n + k], mi[k * n + k]);
            for (int i = k + 1; i < n; i++) { double v = Math.hypot(mr[k * n + i], mi[k * n + i]); if (v > best) { best = v; p = i; } }
            if (best == 0) return null;
            if (p != k) {
                for (int j = 0; j < n; j++) { swap(mr, j * n + k, j * n + p); swap(mi, j * n + k, j * n + p); }
                for (int j = 0; j < nb; j++) { swap(xr, j * n + k, j * n + p); swap(xi, j * n + k, j * n + p); }
            }
            double pr = mr[k * n + k], pi = mi[k * n + k];
            for (int i = k + 1; i < n; i++) {
                double[] f = div(mr[k * n + i], mi[k * n + i], pr, pi);
                if (f[0] == 0 && f[1] == 0) continue;
                for (int j = k; j < n; j++) {
                    double ar = mr[j * n + k], ai = mi[j * n + k];
                    mr[j * n + i] -= f[0] * ar - f[1] * ai; mi[j * n + i] -= f[0] * ai + f[1] * ar;
                }
                for (int j = 0; j < nb; j++) {
                    double ar = xr[j * n + k], ai = xi[j * n + k];
                    xr[j * n + i] -= f[0] * ar - f[1] * ai; xi[j * n + i] -= f[0] * ai + f[1] * ar;
                }
            }
        }
        Mat o = new Mat(n, nb); o.im = new double[n * nb];
        for (int j = 0; j < nb; j++)
            for (int i = n - 1; i >= 0; i--) {
                double sr = xr[j * n + i], si = xi[j * n + i];
                for (int k = i + 1; k < n; k++) {
                    double ar = mr[k * n + i], ai = mi[k * n + i], br = o.re[j * n + k], bi = o.im[j * n + k];
                    sr -= ar * br - ai * bi; si -= ar * bi + ai * br;
                }
                double[] q = div(sr, si, mr[i * n + i], mi[i * n + i]);
                o.re[j * n + i] = q[0]; o.im[j * n + i] = q[1];
            }
        return o.simplify();
    }

    /** Determinant as {re, im}. */
    static double[] det(Mat a) {
        int n = a.r;
        double[] mr = a.re.clone(), mi = a.im == null ? new double[n * n] : a.im.clone();
        double dr = 1, di = 0;
        for (int k = 0; k < n; k++) {
            int p = k; double best = Math.hypot(mr[k * n + k], mi[k * n + k]);
            for (int i = k + 1; i < n; i++) { double v = Math.hypot(mr[k * n + i], mi[k * n + i]); if (v > best) { best = v; p = i; } }
            if (best == 0) return new double[]{0, 0};
            if (p != k) { for (int j = 0; j < n; j++) { swap(mr, j * n + k, j * n + p); swap(mi, j * n + k, j * n + p); } dr = -dr; di = -di; }
            double pr = mr[k * n + k], pi = mi[k * n + k];
            double t = dr * pr - di * pi; di = dr * pi + di * pr; dr = t;
            for (int i = k + 1; i < n; i++) {
                double[] f = div(mr[k * n + i], mi[k * n + i], pr, pi);
                for (int j = k; j < n; j++) {
                    double ar = mr[j * n + k], ai = mi[j * n + k];
                    mr[j * n + i] -= f[0] * ar - f[1] * ai; mi[j * n + i] -= f[0] * ai + f[1] * ar;
                }
            }
        }
        return new double[]{dr, di};
    }

    /** Maximum absolute column sum. */
    static double norm1(Mat a) {
        double best = 0;
        for (int j = 0; j < a.c; j++) {
            double s = 0;
            for (int i = 0; i < a.r; i++) s += Math.hypot(a.re[j * a.r + i], a.im == null ? 0 : a.im[j * a.r + i]);
            best = Math.max(best, s);
        }
        return best;
    }

    private static double[] div(double ar, double ai, double br, double bi) {
        if (bi == 0) return new double[]{ar / br, ai / br};
        if (Math.abs(br) >= Math.abs(bi)) { double r = bi / br, d = br + bi * r; return new double[]{(ar + ai * r) / d, (ai - ar * r) / d}; }
        double r = br / bi, d = br * r + bi; return new double[]{(ar * r + ai) / d, (ai * r - ar) / d};
    }
    private static void swap(double[] a, int i, int j) { double t = a[i]; a[i] = a[j]; a[j] = t; }
}
