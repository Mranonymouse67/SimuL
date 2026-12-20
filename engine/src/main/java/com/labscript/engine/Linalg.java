package com.labscript.engine;

import com.labscript.engine.Values.Mat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Dense numerics for real matrices: eigenvalues, singular values, least squares, polynomials. */
final class Linalg {
    private Linalg() { }
    private static final double EPS = Math.ulp(1.0);

    static void requireFinite(Mat a, String fn) {
        if (a.im != null) throw new MError("Complex input to '" + fn + "' is not supported in this build.", fn);
        for (double d : a.re) if (!Double.isFinite(d)) throw new MError("Input to " + fn.toUpperCase(java.util.Locale.ROOT) + " must not contain NaN or Inf.", fn);
    }
    private static double[][] rows(Mat a) {
        double[][] h = new double[a.r][a.c];
        for (int i = 0; i < a.r; i++) for (int j = 0; j < a.c; j++) h[i][j] = a.re[j * a.r + i];
        return h;
    }
    static boolean symmetric(Mat a) {
        for (int i = 0; i < a.r; i++) for (int j = 0; j < i; j++) if (a.re[j * a.r + i] != a.re[i * a.r + j]) return false;
        return true;
    }

    /** Cyclic Jacobi for a symmetric matrix: ascending eigenvalues, eigenvectors in the columns of v. */
    static double[] symEig(Mat m, Mat v) {
        int n = m.r;
        double[][] a = rows(m), q = rows(Ops.eye(n));
        for (int sweep = 0; sweep < 100; sweep++) {
            double off = 0, all = 0;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { all += a[i][j] * a[i][j]; if (i != j) off += a[i][j] * a[i][j]; }
            if (off <= all * EPS * EPS) break;
            for (int p = 0; p < n; p++)
                for (int r = p + 1; r < n; r++) {
                    if (a[p][r] == 0) continue;
                    double th = (a[r][r] - a[p][p]) / (2 * a[p][r]);
                    double t = Math.copySign(1, th) / (Math.abs(th) + Math.hypot(th, 1)), c = 1 / Math.hypot(t, 1), s = t * c;
                    for (double[][] x : Arrays.asList(a, q))
                        for (double[] row : x) { double u = row[p], w = row[r]; row[p] = c * u - s * w; row[r] = s * u + c * w; }
                    for (int k = 0; k < n; k++) { double u = a[p][k], w = a[r][k]; a[p][k] = c * u - s * w; a[r][k] = s * u + c * w; }
                }
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        Arrays.sort(order, (i, j) -> Double.compare(a[i][i], a[j][j]));
        double[] w = new double[n];
        for (int k = 0; k < n; k++) {
            w[k] = a[order[k]][order[k]];
            if (v != null) for (int i = 0; i < n; i++) v.re[k * n + i] = q[i][order[k]];
        }
        return w;
    }

    /** Eigenvalues of a general real matrix (balancing, Hessenberg reduction, Francis double-shift QR). */
    static Mat eigValues(Mat m) {
        int n = m.r;
        double[][] a = rows(m);
        balance(a);
        hessenberg(a);
        double[] wr = new double[n], wi = new double[n];
        double norm = 0;
        for (double[] row : a) for (double d : row) norm += Math.abs(d);
        double shift = 0;
        int hi = n - 1, its = 0;
        while (hi >= 0) {
            int lo;
            for (lo = hi; lo > 0; lo--) {
                double s = Math.abs(a[lo - 1][lo - 1]) + Math.abs(a[lo][lo]);
                if (s == 0) s = norm;
                if (Math.abs(a[lo][lo - 1]) <= EPS * s) break;
            }
            double x = a[hi][hi];
            if (lo == hi) { wr[hi] = x + shift; hi--; its = 0; continue; }
            double y = a[hi - 1][hi - 1], w = a[hi][hi - 1] * a[hi - 1][hi];
            if (lo == hi - 1) {
                double p = (y - x) / 2, q = p * p + w, z = Math.sqrt(Math.abs(q));
                x += shift;
                if (q >= 0) {
                    z = p + (p >= 0 ? z : -z);
                    wr[hi - 1] = x + z; wr[hi] = z != 0 ? x - w / z : x + z;
                } else {
                    wr[hi - 1] = wr[hi] = x + p; wi[hi - 1] = z; wi[hi] = -z;
                }
                hi -= 2; its = 0; continue;
            }
            if (its == 100) throw new MError("Eigenvalue computation did not converge.", "eig");
            if (its > 0 && its % 10 == 0) {          // exceptional shift
                shift += x;
                for (int i = 0; i <= hi; i++) a[i][i] -= x;
                double s = Math.abs(a[hi][hi - 1]) + Math.abs(a[hi - 1][hi - 2]);
                x = y = 0.75 * s; w = -0.4375 * s * s;
            }
            its++;
            francis(a, lo, hi, x, y, w);
        }
        Mat o = new Mat(n, 1);
        o.im = new double[n];
        System.arraycopy(wr, 0, o.re, 0, n);
        System.arraycopy(wi, 0, o.im, 0, n);
        return o.simplify();
    }

    private static void francis(double[][] a, int lo, int hi, double x, double y, double w) {
        double p = 0, q = 0, r = 0, s, z;
        int m;
        for (m = hi - 2; m >= lo; m--) {
            z = a[m][m]; r = x - z; s = y - z;
            p = (r * s - w) / a[m + 1][m] + a[m][m + 1];
            q = a[m + 1][m + 1] - z - r - s;
            r = a[m + 2][m + 1];
            s = Math.abs(p) + Math.abs(q) + Math.abs(r);
            p /= s; q /= s; r /= s;
            if (m == lo) break;
            double u = Math.abs(a[m][m - 1]) * (Math.abs(q) + Math.abs(r));
            double v = Math.abs(p) * (Math.abs(a[m - 1][m - 1]) + Math.abs(z) + Math.abs(a[m + 1][m + 1]));
            if (u <= EPS * v) break;
        }
        for (int i = m + 2; i <= hi; i++) { a[i][i - 2] = 0; if (i != m + 2) a[i][i - 3] = 0; }
        for (int k = m; k <= hi - 1; k++) {
            if (k != m) {
                p = a[k][k - 1]; q = a[k + 1][k - 1]; r = k + 1 != hi ? a[k + 2][k - 1] : 0;
                x = Math.abs(p) + Math.abs(q) + Math.abs(r);
                if (x != 0) { p /= x; q /= x; r /= x; }
            }
            s = Math.copySign(Math.sqrt(p * p + q * q + r * r), p);
            if (s == 0) continue;
            if (k == m) { if (lo != m) a[k][k - 1] = -a[k][k - 1]; }
            else a[k][k - 1] = -s * x;
            p += s; x = p / s; y = q / s; z = r / s; q /= p; r /= p;
            for (int j = k; j <= hi; j++) {
                p = a[k][j] + q * a[k + 1][j];
                if (k + 1 != hi) { p += r * a[k + 2][j]; a[k + 2][j] -= p * z; }
                a[k + 1][j] -= p * y; a[k][j] -= p * x;
            }
            for (int i = lo; i <= Math.min(hi, k + 3); i++) {
                p = x * a[i][k] + y * a[i][k + 1];
                if (k + 1 != hi) { p += z * a[i][k + 2]; a[i][k + 2] -= p * r; }
                a[i][k + 1] -= p * q; a[i][k] -= p;
            }
        }
    }

    private static void balance(double[][] a) {
        int n = a.length;
        boolean done = false;
        while (!done) {
            done = true;
            for (int i = 0; i < n; i++) {
                double c = 0, r = 0;
                for (int j = 0; j < n; j++) if (j != i) { c += Math.abs(a[j][i]); r += Math.abs(a[i][j]); }
                if (c == 0 || r == 0) continue;
                double f = 1, s = c + r;
                while (c < r / 2) { f *= 2; c *= 4; }
                while (c >= r * 2) { f /= 2; c /= 4; }
                if ((c + r) / f < 0.95 * s) {
                    done = false;
                    for (int j = 0; j < n; j++) a[i][j] /= f;
                    for (int j = 0; j < n; j++) a[j][i] *= f;
                }
            }
        }
    }

    private static void hessenberg(double[][] a) {
        int n = a.length;
        for (int k = 1; k < n - 1; k++) {
            int p = k;
            for (int i = k + 1; i < n; i++) if (Math.abs(a[i][k - 1]) > Math.abs(a[p][k - 1])) p = i;
            if (a[p][k - 1] == 0) continue;
            if (p != k) {
                double[] t = a[p]; a[p] = a[k]; a[k] = t;
                for (double[] row : a) { double u = row[p]; row[p] = row[k]; row[k] = u; }
            }
            for (int i = k + 1; i < n; i++) {
                double f = a[i][k - 1] / a[k][k - 1];
                if (f == 0) continue;
                for (int j = 0; j < n; j++) a[i][j] -= f * a[k][j];
                for (int j = 0; j < n; j++) a[j][k] += f * a[j][i];
            }
        }
    }

    /**
     * Unit eigenvectors as columns: for each eigenvalue, a null vector of A - lambda I found by elimination
     * with complete pivoting. Repeated eigenvalues take successive free columns where they exist.
     */
    static Mat eigVectors(Mat a, Mat values) {
        int n = a.r;
        Mat v = new Mat(n, n);
        v.im = new double[n * n];
        double scale = 0;
        for (double d : a.re) scale = Math.max(scale, Math.abs(d));
        for (int k = 0; k < n; k++) {
            double lr = values.re[k], li = values.im(k), tol = 1e-7 * Math.max(scale, 1);
            int repeat = 0;
            for (int j = 0; j < k; j++) if (Math.hypot(values.re[j] - lr, values.im(j) - li) <= tol) repeat++;
            double[][] mr = rows(a), mi = new double[n][n];
            for (int i = 0; i < n; i++) { mr[i][i] -= lr; mi[i][i] = -li; }
            int[] col = new int[n];
            for (int i = 0; i < n; i++) col[i] = i;
            int rank = 0;
            for (; rank < n - 1; rank++) {
                int pr = rank, pc = rank;
                for (int i = rank; i < n; i++)
                    for (int j = rank; j < n; j++)
                        if (Math.hypot(mr[i][j], mi[i][j]) > Math.hypot(mr[pr][pc], mi[pr][pc])) { pr = i; pc = j; }
                if (Math.hypot(mr[pr][pc], mi[pr][pc]) <= tol) break;
                for (double[][] x : Arrays.asList(mr, mi)) {
                    double[] t = x[pr]; x[pr] = x[rank]; x[rank] = t;
                    for (double[] row : x) { double u = row[pc]; row[pc] = row[rank]; row[rank] = u; }
                }
                int t = col[pc]; col[pc] = col[rank]; col[rank] = t;
                double den = mr[rank][rank] * mr[rank][rank] + mi[rank][rank] * mi[rank][rank];
                for (int j = n - 1; j >= rank; j--) {          // normalise the pivot row
                    double x = mr[rank][j], y = mi[rank][j], u = j == rank ? x : mr[rank][rank], w = j == rank ? y : mi[rank][rank];
                    if (j == rank) { mr[rank][j] = 1; mi[rank][j] = 0; }
                    else { mr[rank][j] = (x * u + y * w) / den; mi[rank][j] = (y * u - x * w) / den; }
                }
                for (int i = 0; i < n; i++) {
                    double fr = mr[i][rank], fi = mi[i][rank];
                    if (i == rank || (fr == 0 && fi == 0)) continue;
                    for (int j = rank; j < n; j++) {
                        mr[i][j] -= fr * mr[rank][j] - fi * mi[rank][j];
                        mi[i][j] -= fr * mi[rank][j] + fi * mr[rank][j];
                    }
                }
            }
            int free = rank + repeat % (n - rank);
            double[] xr = new double[n], xi = new double[n];
            xr[col[free]] = 1;
            for (int i = 0; i < rank; i++) { xr[col[i]] = -mr[i][free]; xi[col[i]] = -mi[i][free]; }
            double len = 0;
            int big = 0;
            for (int i = 0; i < n; i++) {
                len += xr[i] * xr[i] + xi[i] * xi[i];
                if (Math.hypot(xr[i], xi[i]) > Math.hypot(xr[big], xi[big]) * (1 + 1e-12)) big = i;
            }
            len = Math.sqrt(len);
            double mag = Math.hypot(xr[big], xi[big]), cr = xr[big] / mag, ci = xi[big] / mag;
            for (int i = 0; i < n; i++) {
                v.re[k * n + i] = (xr[i] * cr + xi[i] * ci) / len;
                v.im[k * n + i] = (xi[i] * cr - xr[i] * ci) / len;
            }
        }
        return v.simplify();
    }

    /** Singular values, largest first (one-sided Jacobi). */
    static double[] singular(Mat m) {
        Mat a = m.r >= m.c ? m : Ops.transpose(m, false);
        double[][] col = rows(Ops.transpose(a, false));
        for (int sweep = 0; sweep < 60; sweep++) {
            boolean rotated = false;
            for (int p = 0; p < col.length; p++)
                for (int q = p + 1; q < col.length; q++) {
                    double x = dot(col[p], col[p]), y = dot(col[q], col[q]), z = dot(col[p], col[q]);
                    if (Math.abs(z) <= EPS * Math.sqrt(x * y)) continue;
                    rotated = true;
                    double th = (y - x) / (2 * z), t = Math.copySign(1, th) / (Math.abs(th) + Math.hypot(th, 1));
                    double c = 1 / Math.hypot(t, 1), s = t * c;
                    for (int i = 0; i < col[p].length; i++) {
                        double u = col[p][i], w = col[q][i];
                        col[p][i] = c * u - s * w; col[q][i] = s * u + c * w;
                    }
                }
            if (!rotated) break;
        }
        double[] sv = new double[col.length];
        for (int i = 0; i < sv.length; i++) sv[i] = Math.sqrt(dot(col[i], col[i]));
        Arrays.sort(sv);
        for (int i = 0, j = sv.length - 1; i < j; i++, j--) { double t = sv[i]; sv[i] = sv[j]; sv[j] = t; }
        return sv;
    }
    private static double dot(double[] x, double[] y) {
        double s = 0;
        for (int i = 0; i < x.length; i++) s += x[i] * y[i];
        return s;
    }
    static int rank(Mat m) { return rank(m, Double.NaN); }
    /** Rank by singular values above tol (default: max(size) * eps(norm), as in MATLAB). */
    static int rank(Mat m, double tol) {
        double[] s = singular(m);
        if (Double.isNaN(tol)) tol = Math.max(m.r, m.c) * Math.ulp(s[0]);
        int k = 0;
        for (double d : s) if (d > tol) k++;
        return k;
    }

    /** Least squares by Householder QR with column pivoting; rank deficient systems get a basic solution. */
    static Mat leastSquares(Mat a, Mat b) {
        int m = a.r, n = a.c, p = b.c;
        double[][] r = rows(a), y = rows(b);
        int[] perm = new int[n];
        for (int j = 0; j < n; j++) perm[j] = j;
        int rank = 0;
        double first = 0;
        for (int k = 0; k < Math.min(m, n); k++) {
            int best = k;
            double bn = -1;
            for (int j = k; j < n; j++) {
                double s = 0;
                for (int i = k; i < m; i++) s += r[i][j] * r[i][j];
                if (s > bn) { bn = s; best = j; }
            }
            double len = Math.sqrt(bn);
            if (k == 0) first = len;
            if (len <= Math.max(m, n) * EPS * first) break;
            for (double[] row : r) { double t = row[k]; row[k] = row[best]; row[best] = t; }
            int t = perm[k]; perm[k] = perm[best]; perm[best] = t;
            double alpha = r[k][k] > 0 ? -len : len;
            double[] v = new double[m];
            for (int i = k; i < m; i++) v[i] = r[i][k];
            v[k] -= alpha;
            double vv = 0;
            for (int i = k; i < m; i++) vv += v[i] * v[i];
            reflect(r, v, vv, k, n);
            reflect(y, v, vv, k, p);
            rank++;
        }
        Mat x = new Mat(n, p);
        for (int c = 0; c < p; c++)
            for (int i = rank - 1; i >= 0; i--) {
                double s = y[i][c];
                for (int j = i + 1; j < rank; j++) s -= r[i][j] * x.re[c * n + perm[j]];
                x.re[c * n + perm[i]] = s / r[i][i];
            }
        return x;
    }
    private static void reflect(double[][] a, double[] v, double vv, int k, int cols) {
        for (int j = 0; j < cols; j++) {
            double s = 0;
            for (int i = k; i < a.length; i++) s += v[i] * a[i][j];
            double f = 2 * s / vv;
            for (int i = k; i < a.length; i++) a[i][j] -= f * v[i];
        }
    }

    /** Roots of a real polynomial, highest power first, as a column vector. */
    static Mat roots(double[] c) {
        int from = 0, to = c.length;
        while (from < to && c[from] == 0) from++;
        while (to > from && c[to - 1] == 0) to--;
        int zeros = from == to ? 0 : c.length - to, n = Math.max(to - from - 1, 0);
        if (n + zeros == 0) return Mat.empty();
        Mat o = new Mat(n + zeros, 1);
        if (n > 0) {
            Mat comp = new Mat(n, n);
            for (int j = 0; j < n; j++) comp.re[j * n] = -c[from + j + 1] / c[from];
            for (int i = 1; i < n; i++) comp.re[(i - 1) * n + i] = 1;
            Mat e = eigValues(comp);
            System.arraycopy(e.re, 0, o.re, 0, n);
            if (e.im != null) { o.im = new double[o.size()]; System.arraycopy(e.im, 0, o.im, 0, n); }
        }
        return o;
    }

    /** Monic polynomial with the given roots; conjugate pairs give real coefficients. */
    static Mat fromRoots(Mat z) {
        int n = z.size();
        double[] re = new double[n + 1], im = new double[n + 1];
        re[0] = 1;
        for (int k = 0; k < n; k++)
            for (int i = k + 1; i > 0; i--) {
                double a = z.re[k], b = z.im(k);
                re[i] -= a * re[i - 1] - b * im[i - 1];
                im[i] -= a * im[i - 1] + b * re[i - 1];
            }
        Mat o = Mat.row(re);
        List<Double> up = new ArrayList<>(), down = new ArrayList<>();
        for (int k = 0; k < n; k++) if (z.im(k) != 0) (z.im(k) > 0 ? up : down).add(z.im(k) > 0 ? z.im(k) : -z.im(k));
        java.util.Collections.sort(up); java.util.Collections.sort(down);
        if (!up.equals(down)) o.im = im;
        return o.simplify();
    }
}
