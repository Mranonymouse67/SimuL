package com.labscript.engine.control;

/** Session S2. SISO state-space interconnection that keeps the model a state-space model (as R2010a does for ss*ss, ss+ss, feedback, inv).
 *  The state vector is [x of the first operand; x of the second operand]. The formulas are the textbook block-diagram ones, derived here
 *  for scalar D1, D2 (see sessions/S2_FINDINGS.md); no Octave or SLICOT code is used. Continuous or discrete: Ts is carried over. */
public final class SsAlg {
    private SsAlg() {}

    private static int n(Ss s) { return s.a.length; }
    private static double[][] zeros(int r, int c) { return new double[r][c]; }
    private static double ts(Ss x, Ss y) { return x.ts != 0 ? x.ts : y.ts; }
    private static double d(Ss s) { return s.d[0][0]; }
    /** Merge fix: `ss` accepts single-input multi-output models (for initial/step), but this algebra is scalar; refuse them instead of dropping outputs. */
    private static Ss siso(Ss s, String fn) {
        if (s.c.length != 1 || s.d.length != 1) throw new ControlException("Models with more than one output are not supported in this build.", fn);
        return s;
    }

    /** Static gain k as a model with no states. */
    public static Ss gain(double k, double ts) { return new Ss(zeros(0, 0), zeros(0, 1), zeros(1, 0), new double[][]{{k}}, ts); }

    public static Ss neg(Ss s) {
        siso(s, "uminus");
        double[][] c = new double[1][n(s)]; for (int j = 0; j < n(s); j++) c[0][j] = -s.c[0][j];
        return new Ss(s.a, s.b, c, new double[][]{{-d(s)}}, s.ts);
    }

    /** g1*g2 in MATLAB's sense: the input goes through g2 first, then g1. States [x1; x2]. */
    public static Ss series(Ss g1, Ss g2) {
        siso(g1, "mtimes"); siso(g2, "mtimes");
        int n1 = n(g1), n2 = n(g2), n = n1 + n2; double d1 = d(g1), d2 = d(g2);
        double[][] A = zeros(n, n), B = zeros(n, 1), C = zeros(1, n);
        for (int i = 0; i < n1; i++) {
            for (int j = 0; j < n1; j++) A[i][j] = g1.a[i][j];
            for (int j = 0; j < n2; j++) A[i][n1 + j] = g1.b[i][0] * g2.c[0][j];
            B[i][0] = g1.b[i][0] * d2;
        }
        for (int i = 0; i < n2; i++) { for (int j = 0; j < n2; j++) A[n1 + i][n1 + j] = g2.a[i][j]; B[n1 + i][0] = g2.b[i][0]; }
        for (int j = 0; j < n1; j++) C[0][j] = g1.c[0][j];
        for (int j = 0; j < n2; j++) C[0][n1 + j] = d1 * g2.c[0][j];
        return new Ss(A, B, C, new double[][]{{d1 * d2}}, ts(g1, g2));
    }

    /** g1 + g2 */
    public static Ss parallel(Ss g1, Ss g2) {
        siso(g1, "plus"); siso(g2, "plus");
        int n1 = n(g1), n2 = n(g2), n = n1 + n2;
        double[][] A = zeros(n, n), B = zeros(n, 1), C = zeros(1, n);
        for (int i = 0; i < n1; i++) { for (int j = 0; j < n1; j++) A[i][j] = g1.a[i][j]; B[i][0] = g1.b[i][0]; C[0][i] = g1.c[0][i]; }
        for (int i = 0; i < n2; i++) { for (int j = 0; j < n2; j++) A[n1 + i][n1 + j] = g2.a[i][j]; B[n1 + i][0] = g2.b[i][0]; C[0][n1 + i] = g2.c[0][i]; }
        return new Ss(A, B, C, new double[][]{{d(g1) + d(g2)}}, ts(g1, g2));
    }

    /** Closed loop of g (forward) with h (in the feedback path): y = g (u + sign*h y); sign = -1 is negative feedback. */
    public static Ss feedback(Ss g, Ss h, double sign) {
        siso(g, "feedback"); siso(h, "feedback");
        int n1 = n(g), n2 = n(h), n = n1 + n2; double d1 = d(g), d2 = d(h), den = 1 - sign * d1 * d2;
        if (Math.abs(den) < 1e-12) throw new ControlException("The feedback loop contains an algebraic loop.", "feedback");
        double M = 1 / den, e1 = sign * d2 * M, e2 = sign * M;
        double[][] A = zeros(n, n), B = zeros(n, 1), C = zeros(1, n);
        for (int i = 0; i < n1; i++) {
            for (int j = 0; j < n1; j++) A[i][j] = g.a[i][j] + e1 * g.b[i][0] * g.c[0][j];
            for (int j = 0; j < n2; j++) A[i][n1 + j] = e2 * g.b[i][0] * h.c[0][j];
            B[i][0] = M * g.b[i][0];
        }
        for (int i = 0; i < n2; i++) {
            for (int j = 0; j < n1; j++) A[n1 + i][j] = M * h.b[i][0] * g.c[0][j];
            for (int j = 0; j < n2; j++) A[n1 + i][n1 + j] = h.a[i][j] + M * sign * d1 * h.b[i][0] * h.c[0][j];
            B[n1 + i][0] = M * d1 * h.b[i][0];
        }
        for (int j = 0; j < n1; j++) C[0][j] = M * g.c[0][j];
        for (int j = 0; j < n2; j++) C[0][n1 + j] = M * sign * d1 * h.c[0][j];
        return new Ss(A, B, C, new double[][]{{M * d1}}, ts(g, h));
    }

    /** Inverse model; needs D != 0 (otherwise the inverse is improper). */
    public static Ss inv(Ss s) {
        siso(s, "inv");
        double D = d(s); if (D == 0) throw new ControlException("Cannot invert a state-space model whose D matrix is singular.", "inv");
        int n = n(s); double di = 1 / D; double[][] A = zeros(n, n), B = zeros(n, 1), C = zeros(1, n);
        for (int i = 0; i < n; i++) { for (int j = 0; j < n; j++) A[i][j] = s.a[i][j] - s.b[i][0] * di * s.c[0][j]; B[i][0] = s.b[i][0] * di; C[0][i] = -di * s.c[0][i]; }
        return new Ss(A, B, C, new double[][]{{di}}, s.ts);
    }

    /** Integer power by repeated series connection; a negative power inverts first. */
    public static Ss power(Ss s, int k) {
        if (k < 0) { s = inv(s); k = -k; }
        Ss r = gain(1, s.ts); for (int i = 0; i < k; i++) r = series(r, s); return r;
    }
}
