package com.labscript.engine.num;

/**
 * Dense real linear algebra on double[rows][cols]. Pure Java, no dependencies, no shared state.
 * Algorithms: LU with partial pivoting, one-sided Jacobi SVD, Householder Hessenberg + shifted QR (EISPACK hqr, the JAMA
 * formulation), cyclic Jacobi for symmetric eigenproblems, Pade scaling and squaring for expm.
 */
public final class Linalg {
    private Linalg() {}
    public static final double EPS = Math.ulp(1.0); // 2.220446049250313e-16, same as MATLAB eps

    // ---------- basics
    public static double[][] zeros(int r, int c) { return new double[r][c]; }
    public static double[][] eye(int n) { double[][] a = new double[n][n]; for (int i = 0; i < n; i++) a[i][i] = 1; return a; }
    public static double[][] copy(double[][] a) { double[][] b = new double[a.length][]; for (int i = 0; i < a.length; i++) b[i] = a[i].clone(); return b; }
    public static int cols(double[][] a) { return a.length == 0 ? 0 : a[0].length; }
    public static double[][] transpose(double[][] a) {
        int r = a.length, c = cols(a); double[][] t = new double[c][r];
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) t[j][i] = a[i][j];
        return t;
    }
    public static double[][] mul(double[][] a, double[][] b) {
        int r = a.length, k = cols(a), c = cols(b); double[][] o = new double[r][c];
        if (b.length != k) throw new IllegalArgumentException("inner dimensions");
        for (int i = 0; i < r; i++) for (int p = 0; p < k; p++) { double v = a[i][p]; if (v != 0) for (int j = 0; j < c; j++) o[i][j] += v * b[p][j]; }
        return o;
    }
    public static double[] mulv(double[][] a, double[] x) {
        double[] y = new double[a.length];
        for (int i = 0; i < a.length; i++) { double s = 0; for (int j = 0; j < x.length; j++) s += a[i][j] * x[j]; y[i] = s; }
        return y;
    }
    public static double[][] add(double[][] a, double[][] b, double kb) {
        double[][] o = new double[a.length][cols(a)];
        for (int i = 0; i < a.length; i++) for (int j = 0; j < cols(a); j++) o[i][j] = a[i][j] + kb * b[i][j];
        return o;
    }
    public static double[][] scale(double[][] a, double k) {
        double[][] o = new double[a.length][cols(a)];
        for (int i = 0; i < a.length; i++) for (int j = 0; j < cols(a); j++) o[i][j] = a[i][j] * k;
        return o;
    }
    public static double[][] matpow(double[][] a, int k) {
        double[][] r = eye(a.length); for (int i = 0; i < k; i++) r = mul(r, a); return r;
    }
    public static double[][] hcat(double[][] a, double[][] b) {
        double[][] o = new double[a.length][cols(a) + cols(b)];
        for (int i = 0; i < a.length; i++) { System.arraycopy(a[i], 0, o[i], 0, cols(a)); System.arraycopy(b[i], 0, o[i], cols(a), cols(b)); }
        return o;
    }
    public static double[][] vcat(double[][] a, double[][] b) {
        double[][] o = new double[a.length + b.length][];
        for (int i = 0; i < a.length; i++) o[i] = a[i].clone();
        for (int i = 0; i < b.length; i++) o[a.length + i] = b[i].clone();
        return o;
    }
    public static double[][] kron(double[][] a, double[][] b) {
        int ar = a.length, ac = cols(a), br = b.length, bc = cols(b); double[][] o = new double[ar * br][ac * bc];
        for (int i = 0; i < ar; i++) for (int j = 0; j < ac; j++) for (int p = 0; p < br; p++) for (int q = 0; q < bc; q++) o[i * br + p][j * bc + q] = a[i][j] * b[p][q];
        return o;
    }
    public static double trace(double[][] a) { double s = 0; for (int i = 0; i < Math.min(a.length, cols(a)); i++) s += a[i][i]; return s; }
    public static double norm1(double[][] a) {
        double m = 0; for (int j = 0; j < cols(a); j++) { double s = 0; for (double[] row : a) s += Math.abs(row[j]); m = Math.max(m, s); } return m;
    }
    public static double normInf(double[][] a) {
        double m = 0; for (double[] row : a) { double s = 0; for (double v : row) s += Math.abs(v); m = Math.max(m, s); } return m;
    }
    public static double normFro(double[][] a) {
        double s = 0; for (double[] row : a) for (double v : row) s += v * v; return Math.sqrt(s);
    }

    // ---------- LU
    public static final class LU {
        public final double[][] lu; public final int[] piv; public final int sign; public final boolean singular;
        LU(double[][] lu, int[] piv, int sign, boolean singular) { this.lu = lu; this.piv = piv; this.sign = sign; this.singular = singular; }
    }
    public static LU lu(double[][] a) {
        int n = a.length; double[][] m = copy(a); int[] piv = new int[n]; int sign = 1; boolean sing = false;
        for (int i = 0; i < n; i++) piv[i] = i;
        for (int k = 0; k < n; k++) {
            int p = k; double mx = Math.abs(m[k][k]);
            for (int i = k + 1; i < n; i++) if (Math.abs(m[i][k]) > mx) { mx = Math.abs(m[i][k]); p = i; }
            if (p != k) { double[] t = m[p]; m[p] = m[k]; m[k] = t; int ti = piv[p]; piv[p] = piv[k]; piv[k] = ti; sign = -sign; }
            if (m[k][k] == 0) { sing = true; continue; }
            for (int i = k + 1; i < n; i++) {
                m[i][k] /= m[k][k]; double f = m[i][k];
                if (f != 0) for (int j = k + 1; j < n; j++) m[i][j] -= f * m[k][j];
            }
        }
        return new LU(m, piv, sign, sing);
    }
    /** Solves A X = B using a non-singular LU. */
    public static double[][] luSolve(LU f, double[][] b) {
        int n = f.lu.length, nc = cols(b); double[][] x = new double[n][nc];
        for (int i = 0; i < n; i++) x[i] = b[f.piv[i]].clone();
        for (int k = 0; k < n; k++) for (int i = k + 1; i < n; i++) { double l = f.lu[i][k]; if (l != 0) for (int j = 0; j < nc; j++) x[i][j] -= l * x[k][j]; }
        for (int k = n - 1; k >= 0; k--) {
            for (int j = 0; j < nc; j++) x[k][j] /= f.lu[k][k];
            for (int i = 0; i < k; i++) { double u = f.lu[i][k]; if (u != 0) for (int j = 0; j < nc; j++) x[i][j] -= u * x[k][j]; }
        }
        return x;
    }
    /** Square solve; returns null when an exact zero pivot occurs (caller prints "Matrix is singular to working precision."). */
    public static double[][] solve(double[][] a, double[][] b) { LU f = lu(a); return f.singular ? null : luSolve(f, b); }
    /** Inverse; null when exactly singular. */
    public static double[][] inv(double[][] a) { LU f = lu(a); return f.singular ? null : luSolve(f, eye(a.length)); }
    public static double det(double[][] a) {
        int n = a.length; if (n == 0) return 1;
        LU f = lu(a); double d = f.sign; for (int i = 0; i < n; i++) d *= f.lu[i][i]; return d;
    }
    /** Reciprocal 1-norm condition number, 1/(norm1(A)*norm1(inv(A))); 0 if singular. */
    public static double rcond(double[][] a) {
        double[][] i = inv(a); if (i == null) return 0; double p = norm1(a) * norm1(i); return p == 0 ? 0 : 1 / p;
    }

    // ---------- SVD (one-sided Jacobi)
    public static final class Svd { public double[][] u; public double[] s; public double[][] v; }
    public static Svd svd(double[][] a) {
        int m = a.length, n = cols(a);
        if (m < n) { Svd t = svd(transpose(a)); Svd r = new Svd(); r.u = t.v; r.s = t.s; r.v = t.u; return r; }
        double[][] u = copy(a), v = eye(n);
        for (int sweep = 0; sweep < 60; sweep++) {
            boolean rot = false;
            for (int p = 0; p < n - 1; p++) for (int q = p + 1; q < n; q++) {
                double al = 0, be = 0, ga = 0;
                for (int i = 0; i < m; i++) { al += u[i][p] * u[i][p]; be += u[i][q] * u[i][q]; ga += u[i][p] * u[i][q]; }
                if (ga == 0 || Math.abs(ga) <= 1e-15 * Math.sqrt(al * be)) continue;
                rot = true;
                double zeta = (be - al) / (2 * ga), t = Math.signum(zeta == 0 ? 1 : zeta) / (Math.abs(zeta) + Math.sqrt(1 + zeta * zeta));
                double c = 1 / Math.sqrt(1 + t * t), s = c * t;
                for (int i = 0; i < m; i++) { double x = u[i][p], y = u[i][q]; u[i][p] = c * x - s * y; u[i][q] = s * x + c * y; }
                for (int i = 0; i < n; i++) { double x = v[i][p], y = v[i][q]; v[i][p] = c * x - s * y; v[i][q] = s * x + c * y; }
            }
            if (!rot) break;
        }
        double[] s = new double[n]; Integer[] idx = new Integer[n];
        for (int j = 0; j < n; j++) { double q = 0; for (int i = 0; i < m; i++) q += u[i][j] * u[i][j]; s[j] = Math.sqrt(q); idx[j] = j; }
        java.util.Arrays.sort(idx, (x, y) -> Double.compare(s[y], s[x]));
        Svd r = new Svd(); r.s = new double[n]; r.u = new double[m][n]; r.v = new double[n][n];
        for (int k = 0; k < n; k++) {
            int j = idx[k]; r.s[k] = s[j];
            for (int i = 0; i < m; i++) r.u[i][k] = s[j] > 0 ? u[i][j] / s[j] : 0;
            for (int i = 0; i < n; i++) r.v[i][k] = v[i][j];
        }
        return r;
    }
    public static double[] singularValues(double[][] a) { return a.length == 0 || cols(a) == 0 ? new double[0] : svd(a).s; }
    public static double norm2(double[][] a) { double[] s = singularValues(a); return s.length == 0 ? 0 : s[0]; }
    public static int rank(double[][] a) {
        double[] s = singularValues(a); if (s.length == 0) return 0;
        double tol = s[0] * Math.max(a.length, cols(a)) * EPS; int r = 0; for (double x : s) if (x > tol) r++; return r;
    }
    /** Least-squares / minimum-norm solution via SVD pseudo-inverse (same as numpy lstsq with rcond=None). */
    public static double[][] lstsq(double[][] a, double[][] b) { return lstsq(a, b, Math.max(a.length, cols(a)) * EPS); }
    public static double[][] lstsq(double[][] a, double[][] b, double rcond) {
        int m = a.length, n = cols(a), nc = cols(b);
        if (m == 0 || n == 0) return new double[n][nc];
        Svd d = svd(a); int k = d.s.length; double tol = d.s[0] * rcond; double[][] x = new double[n][nc];
        for (int q = 0; q < k; q++) {
            if (d.s[q] <= tol) continue;
            for (int j = 0; j < nc; j++) {
                double c = 0; for (int i = 0; i < m; i++) c += d.u[i][q] * b[i][j]; c /= d.s[q];
                for (int i = 0; i < n; i++) x[i][j] += d.v[i][q] * c;
            }
        }
        return x;
    }

    // ---------- eigenvalues
    /** Result of an eigenvalue computation: eigenvalue i is (re[i], im[i]), in the order the algorithm deflates them. */
    public static final class Eig { public double[] re, im; public double[][] vecRe, vecIm; }

    public static boolean isSymmetric(double[][] a) {
        for (int i = 0; i < a.length; i++) for (int j = 0; j < i; j++) if (a[i][j] != a[j][i]) return false; return true;
    }

    /** Eigenvalues (and optionally unit-norm eigenvectors in the columns of vecRe/vecIm) of a square real matrix. */
    public static Eig eig(double[][] a, boolean vectors) {
        int n = a.length; Eig e = new Eig();
        if (n == 0) { e.re = new double[0]; e.im = new double[0]; return e; }
        if (isSymmetric(a)) return symEig(a, vectors);
        double[][] h = copy(a); hessenberg(h); e.re = new double[n]; e.im = new double[n]; hqr(h, e.re, e.im);
        if (vectors) generalVectors(a, e);
        return e;
    }
    private static void hessenberg(double[][] h) {
        int n = h.length;
        for (int m = 1; m <= n - 2; m++) {
            double scale = 0; for (int i = m; i < n; i++) scale += Math.abs(h[i][m - 1]);
            if (scale == 0) continue;
            double[] ort = new double[n]; double hh = 0;
            for (int i = n - 1; i >= m; i--) { ort[i] = h[i][m - 1] / scale; hh += ort[i] * ort[i]; }
            double g = Math.sqrt(hh); if (ort[m] > 0) g = -g;
            hh -= ort[m] * g; ort[m] -= g;
            for (int j = m; j < n; j++) { double f = 0; for (int i = n - 1; i >= m; i--) f += ort[i] * h[i][j]; f /= hh; for (int i = m; i < n; i++) h[i][j] -= f * ort[i]; }
            for (int i = 0; i < n; i++) { double f = 0; for (int j = n - 1; j >= m; j--) f += ort[j] * h[i][j]; f /= hh; for (int j = m; j < n; j++) h[i][j] -= f * ort[j]; }
            h[m][m - 1] = scale * g;
            for (int i = m + 1; i < n; i++) h[i][m - 1] = 0;
        }
    }
    private static void hqr(double[][] H, double[] d, double[] e) {
        int nn = H.length, n = nn - 1, low = 0; double eps = Math.pow(2.0, -52.0), exshift = 0, p = 0, q = 0, r = 0, s = 0, z = 0, t, w, x, y;
        double norm = 0; for (int i = 0; i < nn; i++) for (int j = Math.max(i - 1, 0); j < nn; j++) norm += Math.abs(H[i][j]);
        int iter = 0, total = 0;
        while (n >= low) {
            int l = n;
            while (l > low) {
                s = Math.abs(H[l - 1][l - 1]) + Math.abs(H[l][l]); if (s == 0.0) s = norm;
                if (Math.abs(H[l][l - 1]) < eps * s) break;
                l--;
            }
            if (l == n) { H[n][n] += exshift; d[n] = H[n][n]; e[n] = 0.0; n--; iter = 0; }
            else if (l == n - 1) {
                w = H[n][n - 1] * H[n - 1][n]; p = (H[n - 1][n - 1] - H[n][n]) / 2.0; q = p * p + w; z = Math.sqrt(Math.abs(q));
                H[n][n] += exshift; H[n - 1][n - 1] += exshift; x = H[n][n];
                if (q >= 0) {
                    z = p >= 0 ? p + z : p - z; d[n - 1] = x + z; d[n] = d[n - 1]; if (z != 0.0) d[n] = x - w / z; e[n - 1] = 0.0; e[n] = 0.0;
                } else { d[n - 1] = x + p; d[n] = x + p; e[n - 1] = z; e[n] = -z; }
                n -= 2; iter = 0;
            } else {
                x = H[n][n]; y = 0.0; w = 0.0;
                if (l < n) { y = H[n - 1][n - 1]; w = H[n][n - 1] * H[n - 1][n]; }
                if (iter == 10) {
                    exshift += x; for (int i = low; i <= n; i++) H[i][i] -= x;
                    s = Math.abs(H[n][n - 1]) + Math.abs(H[n - 1][n - 2]); x = y = 0.75 * s; w = -0.4375 * s * s;
                }
                if (iter == 30) {
                    s = (y - x) / 2.0; s = s * s + w;
                    if (s > 0) { s = Math.sqrt(s); if (y < x) s = -s; s = x - w / ((y - x) / 2.0 + s); for (int i = low; i <= n; i++) H[i][i] -= s; exshift += s; x = y = w = 0.964; }
                }
                iter++; if (++total > 10000) throw new ArithmeticException("eig: no convergence");
                int m = n - 2;
                while (m >= l) {
                    z = H[m][m]; r = x - z; s = y - z; p = (r * s - w) / H[m + 1][m] + H[m][m + 1]; q = H[m + 1][m + 1] - z - r - s; r = H[m + 2][m + 1];
                    s = Math.abs(p) + Math.abs(q) + Math.abs(r); p /= s; q /= s; r /= s;
                    if (m == l) break;
                    if (Math.abs(H[m][m - 1]) * (Math.abs(q) + Math.abs(r)) < eps * (Math.abs(p) * (Math.abs(H[m - 1][m - 1]) + Math.abs(z) + Math.abs(H[m + 1][m + 1])))) break;
                    m--;
                }
                for (int i = m + 2; i <= n; i++) { H[i][i - 2] = 0.0; if (i > m + 2) H[i][i - 3] = 0.0; }
                for (int k = m; k <= n - 1; k++) {
                    boolean notlast = (k != n - 1);
                    if (k != m) {
                        p = H[k][k - 1]; q = H[k + 1][k - 1]; r = notlast ? H[k + 2][k - 1] : 0.0; x = Math.abs(p) + Math.abs(q) + Math.abs(r);
                        if (x == 0.0) continue; p /= x; q /= x; r /= x;
                    }
                    s = Math.sqrt(p * p + q * q + r * r); if (p < 0) s = -s;
                    if (s != 0) {
                        if (k != m) H[k][k - 1] = -s * x; else if (l != m) H[k][k - 1] = -H[k][k - 1];
                        p += s; x = p / s; y = q / s; z = r / s; q /= p; r /= p;
                        for (int j = k; j < nn; j++) {
                            p = H[k][j] + q * H[k + 1][j]; if (notlast) { p += r * H[k + 2][j]; H[k + 2][j] -= p * z; }
                            H[k][j] -= p * x; H[k + 1][j] -= p * y;
                        }
                        for (int i = 0; i <= Math.min(n, k + 3); i++) {
                            p = x * H[i][k] + y * H[i][k + 1]; if (notlast) { p += z * H[i][k + 2]; H[i][k + 2] -= p * r; }
                            H[i][k] -= p; H[i][k + 1] -= p * q;
                        }
                    }
                }
            }
        }
    }
    /** Cyclic Jacobi for symmetric matrices: ascending eigenvalues, orthonormal eigenvectors (sign arbitrary [V]). */
    private static Eig symEig(double[][] a, boolean vectors) {
        int n = a.length; double[][] A = copy(a), V = eye(n);
        for (int sweep = 0; sweep < 100; sweep++) {
            double off = 0; for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) off += A[i][j] * A[i][j];
            if (off < 1e-300) break;
            for (int p = 0; p < n - 1; p++) for (int q = p + 1; q < n; q++) {
                if (A[p][q] == 0) continue;
                double th = (A[q][q] - A[p][p]) / (2 * A[p][q]), t = Math.signum(th == 0 ? 1 : th) / (Math.abs(th) + Math.sqrt(th * th + 1)), c = 1 / Math.sqrt(t * t + 1), s = t * c;
                for (int k = 0; k < n; k++) { double x = A[k][p], y = A[k][q]; A[k][p] = c * x - s * y; A[k][q] = s * x + c * y; }
                for (int k = 0; k < n; k++) { double x = A[p][k], y = A[q][k]; A[p][k] = c * x - s * y; A[q][k] = s * x + c * y; }
                for (int k = 0; k < n; k++) { double x = V[k][p], y = V[k][q]; V[k][p] = c * x - s * y; V[k][q] = s * x + c * y; }
            }
        }
        Integer[] idx = new Integer[n]; for (int i = 0; i < n; i++) idx[i] = i;
        final double[][] AA = A; java.util.Arrays.sort(idx, (x, y) -> Double.compare(AA[x][x], AA[y][y]));
        Eig e = new Eig(); e.re = new double[n]; e.im = new double[n];
        for (int k = 0; k < n; k++) e.re[k] = A[idx[k]][idx[k]];
        if (vectors) { e.vecRe = new double[n][n]; e.vecIm = new double[n][n]; for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) e.vecRe[i][k] = V[i][idx[k]]; }
        return e;
    }
    /** Eigenvectors of a general real matrix by complex inverse iteration; unit 2-norm, largest component real (as LAPACK geev). */
    private static void generalVectors(double[][] a, Eig e) {
        int n = a.length; e.vecRe = new double[n][n]; e.vecIm = new double[n][n]; double nrm = Math.max(normFro(a), 1e-300);
        for (int k = 0; k < n; k++) {
            Cplx lam = new Cplx(e.re[k], e.im[k]), shift = new Cplx(lam.re + nrm * 1e-10, lam.im);
            Cplx[][] M = new Cplx[n][n];
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) M[i][j] = new Cplx(a[i][j] - (i == j ? shift.re : 0), i == j ? -shift.im : 0);
            Cplx[] x = new Cplx[n]; for (int i = 0; i < n; i++) x[i] = new Cplx(1.0 / Math.sqrt(n) + 0.01 * i, 0);
            for (int it = 0; it < 4; it++) { x = csolve(M, x); double s = 0; for (Cplx c : x) s += c.re * c.re + c.im * c.im; s = Math.sqrt(s); for (int i = 0; i < n; i++) x[i] = x[i].scale(1 / s); }
            int big = 0; for (int i = 1; i < n; i++) if (x[i].abs() > x[big].abs()) big = i;
            Cplx rot = x[big].conj().scale(1 / x[big].abs());
            for (int i = 0; i < n; i++) { Cplx v = x[i].mul(rot); e.vecRe[i][k] = v.re; e.vecIm[i][k] = v.im; }
            if (e.im[k] == 0) for (int i = 0; i < n; i++) e.vecIm[i][k] = 0;
        }
    }
    private static Cplx[] csolve(Cplx[][] A, Cplx[] b) {
        int n = b.length; Cplx[][] m = new Cplx[n][]; for (int i = 0; i < n; i++) m[i] = A[i].clone(); Cplx[] x = b.clone();
        for (int k = 0; k < n; k++) {
            int p = k; for (int i = k + 1; i < n; i++) if (m[i][k].abs() > m[p][k].abs()) p = i;
            Cplx[] tr = m[p]; m[p] = m[k]; m[k] = tr; Cplx tb = x[p]; x[p] = x[k]; x[k] = tb;
            if (m[k][k].abs() == 0) m[k][k] = new Cplx(1e-300, 0);
            for (int i = k + 1; i < n; i++) { Cplx f = m[i][k].div(m[k][k]); for (int j = k; j < n; j++) m[i][j] = m[i][j].sub(f.mul(m[k][j])); x[i] = x[i].sub(f.mul(x[k])); }
        }
        for (int k = n - 1; k >= 0; k--) { Cplx s = x[k]; for (int j = k + 1; j < n; j++) s = s.sub(m[k][j].mul(x[j])); x[k] = s.div(m[k][k]); }
        return x;
    }

    // ---------- matrix functions
    /** Pade(8) scaling and squaring (Golub and Van Loan, algorithm 11.3.1); identical to reference-python lti._expm. */
    public static double[][] expm(double[][] M) {
        int n = M.length, q = 8; if (n == 0) return new double[0][0];
        double nrm = norm1(M); int s = nrm > 0.5 ? Math.max(0, (int) Math.ceil(Math.log(nrm / 0.5) / Math.log(2))) : 0;
        double[][] X0 = scale(M, Math.pow(2.0, -s)); double c = 0.5; double[][] X = copy(X0), N = add(eye(n), X0, c), D = add(eye(n), X0, -c);
        for (int k = 2; k <= q; k++) {
            c = c * (q - k + 1) / (k * (2 * q - k + 1)); X = mul(X0, X); N = add(N, X, c); D = add(D, X, (k % 2 == 0 ? 1 : -1) * c);
        }
        double[][] E = solve(D, N);
        for (int i = 0; i < s; i++) E = mul(E, E);
        return E;
    }
    /** Characteristic polynomial coefficients by the Faddeev-LeVerrier recurrence (as the reference; exact for integer data). */
    public static double[] charpoly(double[][] M) {
        int n = M.length; double[] c = new double[n + 1]; c[0] = 1; double[][] Mk = new double[n][n], I = eye(n);
        for (int k = 1; k <= n; k++) { Mk = add(mul(M, Mk), I, c[k - 1]); c[k] = -trace(mul(M, Mk)) / k; }
        return c;
    }
}
