package com.labscript.engine;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.Value;

/** Session S1 (sessions/S1_NUMERICS.md): polynomial, calculus and solver functions fixed or added after comparison with Octave and the oracle.
 *  Installed last by Builtins, so a function registered here overrides an older one of the same name.
 *  Add regression cases for each new builtin to engine/src/test/resources/extras_S1.txt (same format as extras.txt).
 *
 *  Ported from GNU Octave (GPL-3.0-or-later, Copyright (C) The Octave Project Developers), rewritten in Java:
 *   - residue / mpoles / rresidue: scripts/polynomial/residue.m and mpoles.m (pole grouping by magnitude, scaled linear solve)
 *   - conv orientation rule: scripts/polynomial/conv.m (output follows the longer input, ties follow the second)
 *   - polyfit S.R / S.df / S.normr and polyval delta: scripts/polynomial/polyfit.m and polyval.m (R2010a field set) */
final class PortNumerics {
    private final Interp in; private final Builtins b;
    PortNumerics(Interp in, Builtins b) { this.in = in; this.b = b; }

    void install() {
        b.put("conv", (a, n) -> new Value[]{conv(a)});
        b.put("polyint", (a, n) -> new Value[]{polyint(a)});
        b.put("polyfit", this::polyfit);
        b.put("polyval", this::polyval);
        b.put("residue", this::residue);
        b.put("interp1", (a, n) -> new Value[]{interp1(a)});
        for (String fn : new String[]{"spline", "pchip"}) b.put(fn, (a, n) -> {
            argc(a, 2, 3);
            if (a.length == 2) throw new MError("The piecewise polynomial (pp) form is not supported in this build; use " + fn + "(x,y,xi).", fn);
            Mat y = num(a[1], fn);
            if (fn.equals("spline") && y.size() == num(a[0], fn).size() + 2) throw new MError("Clamped end slopes are not supported in this build.", fn);
            return new Value[]{interp1(new Value[]{a[0], a[1], a[2], Mat.str(fn), Mat.str("extrap")})};
        });
        b.put("odeset", (a, n) -> new Value[]{odeset(a)});
        b.put("odeget", (a, n) -> new Value[]{odeget(a)});
        for (String fn : new String[]{"ode45", "ode23"}) {
            final Builtins.Fn old = b.get(fn);
            if (old != null) b.put(fn, (a, n) -> odeSolve(fn, old, a, n));
        }
        b.put("optimset", (a, n) -> new Value[]{optimset(a)});
        b.put("optimget", (a, n) -> new Value[]{optimget(a)});
        b.put("trapz", (a, n) -> new Value[]{trap(a, false)});
        b.put("cumtrapz", (a, n) -> new Value[]{trap(a, true)});
    }

    // ------------------------------------------------------------------ helpers
    private static Mat num(Value v, String fn) { return Ops.num(v, fn); }
    private static boolean isVec(Mat m) { return m.size() > 0 && (m.r == 1 || m.c == 1); }
    private static void argc(Value[] a, int lo, int hi) {
        if (a.length < lo) throw new MError("Not enough input arguments.");
        if (a.length > hi) throw new MError("Too many input arguments.");
    }
    private static Mat withShape(int rows, int cols) { return new Mat(rows, cols); }

    // ------------------------------------------------------------------ interp1
    private static Mat real(Value v, String fn) {
        Mat m = num(v, fn);
        if (m.im != null) throw new MError("Complex input to '" + fn + "' is not supported in this build.", fn);
        return m;
    }

    /** Slopes of the not-a-knot cubic spline through (x,y) (MATLAB spline). */
    private static double[] splineSlopes(double[] x, double[] y) {
        int n = x.length; double[] h = new double[n - 1], d = new double[n - 1], s = new double[n];
        for (int i = 0; i < n - 1; i++) { h[i] = x[i + 1] - x[i]; d[i] = (y[i + 1] - y[i]) / h[i]; }
        if (n == 2) { s[0] = s[1] = d[0]; return s; }
        if (n == 3) {
            double c = (d[1] - d[0]) / (x[2] - x[0]);
            s[0] = d[0] - c * h[0]; s[1] = d[0] + c * h[0]; s[2] = d[0] + c * (h[0] + 2 * h[1]); return s;
        }
        double r0 = ((h[0] + 2 * (h[0] + h[1])) * h[1] * d[0] + h[0] * h[0] * d[1]) / (h[0] + h[1]);
        double rn = (h[n - 2] * h[n - 2] * d[n - 3] + (2 * (h[n - 3] + h[n - 2]) + h[n - 2]) * h[n - 3] * d[n - 2]) / (h[n - 3] + h[n - 2]);
        int m = n - 2; double[] lo = new double[m], di = new double[m], up = new double[m], rhs = new double[m];
        for (int i = 1; i <= n - 2; i++) {
            int k = i - 1;
            if (i == 1) { di[k] = h[0] + h[1]; up[k] = h[0]; rhs[k] = 3 * (h[1] * d[0] + h[0] * d[1]) - r0; }
            else if (i == n - 2) { lo[k] = h[n - 2]; di[k] = h[n - 3] + h[n - 2]; rhs[k] = 3 * (h[n - 2] * d[n - 3] + h[n - 3] * d[n - 2]) - rn; }
            else { lo[k] = h[i]; di[k] = 2 * (h[i - 1] + h[i]); up[k] = h[i - 1]; rhs[k] = 3 * (h[i] * d[i - 1] + h[i - 1] * d[i]); }
        }
        if (m == 2) { lo[1] = h[2]; di[1] = h[1] + h[2]; up[0] = h[0]; }   // n == 4: both ends modify the two interior rows
        for (int k = 1; k < m; k++) { double f = lo[k] / di[k - 1]; di[k] -= f * up[k - 1]; rhs[k] -= f * rhs[k - 1]; }
        double[] t = new double[m]; t[m - 1] = rhs[m - 1] / di[m - 1];
        for (int k = m - 2; k >= 0; k--) t[k] = (rhs[k] - up[k] * t[k + 1]) / di[k];
        for (int k = 0; k < m; k++) s[k + 1] = t[k];
        s[0] = (r0 - (h[0] + h[1]) * s[1]) / h[1];
        s[n - 1] = (rn - (h[n - 2] + h[n - 3]) * s[n - 2]) / h[n - 3];
        return s;
    }

    /** Slopes of the shape-preserving piecewise cubic Hermite interpolant (MATLAB pchip, Fritsch-Carlson). */
    private static double[] pchipSlopes(double[] x, double[] y) {
        int n = x.length; double[] h = new double[n - 1], d = new double[n - 1], s = new double[n];
        for (int i = 0; i < n - 1; i++) { h[i] = x[i + 1] - x[i]; d[i] = (y[i + 1] - y[i]) / h[i]; }
        if (n == 2) { s[0] = s[1] = d[0]; return s; }
        for (int k = 1; k < n - 1; k++)
            if (d[k - 1] * d[k] > 0) {
                double w1 = 2 * h[k] + h[k - 1], w2 = h[k] + 2 * h[k - 1];
                s[k] = (w1 + w2) / (w1 / d[k - 1] + w2 / d[k]);
            }
        s[0] = pchipEnd(h[0], h[1], d[0], d[1]);
        s[n - 1] = pchipEnd(h[n - 2], h[n - 3], d[n - 2], d[n - 3]);
        return s;
    }
    private static double pchipEnd(double h0, double h1, double del0, double del1) {
        double d = ((2 * h0 + h1) * del0 - h0 * del1) / (h0 + h1);
        if (Math.signum(d) != Math.signum(del0)) return 0;
        if (Math.signum(del0) != Math.signum(del1) && Math.abs(d) > 3 * Math.abs(del0)) return 3 * del0;
        return d;
    }

    /** interp1(x,Y,xi,method,extrap), interp1(Y,xi,...): methods nearest, linear, spline, pchip, cubic (= pchip); '*' prefix ignored;
     *  out-of-range gives NaN unless 'extrap' or a scalar extrapolation value is given; matrix Y interpolates each column. */
    private Value interp1(Value[] a) {
        if (a.length < 2) throw new MError("Not enough input arguments.", "interp1");
        boolean thirdChar = a.length >= 3 && a[2] instanceof Mat && ((Mat) a[2]).isChar();
        Mat x = null, y, xi; int next;
        if (a.length == 2 || thirdChar) { y = real(a[0], "interp1"); xi = real(a[1], "interp1"); next = 2; }
        else { x = real(a[0], "interp1"); y = real(a[1], "interp1"); xi = real(a[2], "interp1"); next = 3; }
        String method = "linear"; boolean extrap = false; double extrapVal = Double.NaN;
        for (int i = next; i < a.length; i++) {
            if (a[i] instanceof Mat && ((Mat) a[i]).isChar()) {
                String t = ((Mat) a[i]).string().toLowerCase();
                if (t.equals("extrap")) extrap = true;
                else {
                    if (t.startsWith("*")) t = t.substring(1);
                    if (t.equals("cubic")) t = "pchip";
                    if (!t.equals("nearest") && !t.equals("linear") && !t.equals("spline") && !t.equals("pchip"))
                        throw new MError("Invalid method '" + ((Mat) a[i]).string() + "'.", "interp1");
                    method = t;
                }
            } else {
                Mat e = real(a[i], "interp1");
                if (e.size() != 1) throw new MError("The extrapolation value must be a scalar.", "interp1");
                extrapVal = e.re[0];
            }
        }
        boolean yVec = y.r == 1 || y.c == 1;
        int n = yVec ? y.size() : y.r, m = yVec ? 1 : y.c;
        if (n < 2 || (x != null && !(x.r == 1 || x.c == 1)) || (x != null && x.size() != n))
            throw new MError("X and Y must be vectors of the same length (at least 2).", "interp1");
        Integer[] ord = new Integer[n]; for (int i = 0; i < n; i++) ord[i] = i;
        if (x != null) { final Mat xf = x; java.util.Arrays.sort(ord, (p, q) -> Double.compare(xf.re[p], xf.re[q])); }
        double[] xs = new double[n]; for (int i = 0; i < n; i++) xs[i] = x == null ? i + 1 : x.re[ord[i]];
        boolean cubic = method.equals("spline") || method.equals("pchip");
        if (cubic) for (int i = 1; i < n; i++) if (xs[i] == xs[i - 1]) throw new MError("The data abscissae must be distinct.", "interp1");
        int q = xi.size();
        Mat o = yVec ? new Mat(xi.r, xi.c) : new Mat(q, m);
        for (int col = 0; col < m; col++) {
            double[] ys = new double[n]; for (int i = 0; i < n; i++) ys[i] = y.re[col * n + ord[i]];
            double[] sl = method.equals("spline") ? splineSlopes(xs, ys) : method.equals("pchip") ? pchipSlopes(xs, ys) : null;
            for (int k = 0; k < q; k++) {
                double v = xi.re[k], r;
                if (Double.isNaN(v)) r = Double.NaN;
                else if ((v < xs[0] || v > xs[n - 1]) && !extrap) r = extrapVal;
                else {
                    int lo = 0, hi = n - 2;   // largest j in [0,n-2] with xs[j] <= v (right-continuous at repeated x)
                    while (lo < hi) { int mid = (lo + hi + 1) >>> 1; if (xs[mid] <= v) lo = mid; else hi = mid - 1; }
                    int j = lo; double h = xs[j + 1] - xs[j];
                    if (method.equals("nearest")) r = v < xs[0] ? ys[0] : v > xs[n - 1] ? ys[n - 1] : (v - xs[j] < xs[j + 1] - v ? ys[j] : ys[j + 1]);
                    else if (method.equals("linear")) r = h == 0 ? ys[j + 1] : ys[j] + (v - xs[j]) / h * (ys[j + 1] - ys[j]);
                    else {
                        double del = (ys[j + 1] - ys[j]) / h, c2 = (3 * del - 2 * sl[j] - sl[j + 1]) / h, c3 = (sl[j] + sl[j + 1] - 2 * del) / (h * h), t = v - xs[j];
                        r = ys[j] + t * (sl[j] + t * (c2 + t * c3));
                    }
                }
                o.re[col * q + k] = r;
            }
        }
        return o;
    }

    // ------------------------------------------------------------------ odeset / odeget / ode45, ode23 structure output
    private static final String[] ODE_NAMES = {"AbsTol", "BDF", "Events", "InitialStep", "Jacobian", "JConstant", "JPattern", "Mass", "MassSingular",
        "MaxOrder", "MaxStep", "MStateDependence", "MvPattern", "NonNegative", "NormControl", "OutputFcn", "OutputSel", "Refine", "RelTol", "Stats",
        "Vectorized", "InitialSlope"};

    private static String odeCanon(String name) {
        for (String k : ODE_NAMES) if (k.equalsIgnoreCase(name)) return k;
        String hit = null;   // unique abbreviation, as in MATLAB
        for (String k : ODE_NAMES) if (k.regionMatches(true, 0, name, 0, name.length())) { if (hit != null) return name; hit = k; }
        return hit != null && !name.isEmpty() ? hit : name;
    }

    /** odeset('Name',value,...), odeset(old,'Name',value,...), odeset(old,new). The result has every R2010a option field, unset ones empty [V]. */
    private Value odeset(Value[] a) {
        Struct o = new Struct();
        for (String k : ODE_NAMES) o.f.put(k, Mat.empty());
        int i = 0;
        for (; i < a.length && a[i] instanceof Struct; i++)
            for (java.util.Map.Entry<String, Value> e : ((Struct) a[i]).f.entrySet())
                if (!(e.getValue() instanceof Mat) || ((Mat) e.getValue()).size() > 0 || !o.f.containsKey(e.getKey())) o.f.put(e.getKey(), e.getValue());
        for (; i < a.length; i += 2) {
            if (!(a[i] instanceof Mat) || !((Mat) a[i]).isChar()) throw new MError("Argument " + (i + 1) + " must be a property name string or an options structure.", "odeset");
            if (i + 1 >= a.length) throw new MError("Arguments must occur in name-value pairs.", "odeset");
            o.f.put(odeCanon(((Mat) a[i]).string()), a[i + 1]);
        }
        return o;
    }

    private Value odeget(Value[] a) {
        argc(a, 2, 3);
        if (!(a[1] instanceof Mat) || !((Mat) a[1]).isChar()) throw new MError("Property name must be a string.", "odeget");
        Value v = a[0] instanceof Struct ? ((Struct) a[0]).f.get(odeCanon(((Mat) a[1]).string())) : null;
        if (v instanceof Mat && ((Mat) v).size() == 0) v = null;
        return v != null ? v : a.length == 3 ? a[2] : Mat.empty();
    }

    /** ode45/ode23 with one output return a solution structure sol (fields solver, x row, y n-by-N) computed without Refine [V]. */
    private Value[] odeSolve(String fn, Builtins.Fn old, Value[] a, int nargout) {
        if (nargout != 1) return old.call(a, nargout);
        Value[] aa = java.util.Arrays.copyOf(a, Math.max(a.length, 4));
        Struct o = new Struct();
        if (a.length > 3 && a[3] instanceof Struct) o.f.putAll(((Struct) a[3]).f);
        o.f.put("Refine", Mat.of(1)); aa[3] = o;
        Value[] r = old.call(aa, 2);
        Mat t = (Mat) r[0], y = (Mat) r[1];
        Mat x = new Mat(1, t.r); System.arraycopy(t.re, 0, x.re, 0, t.r);
        Mat yt = new Mat(y.c, y.r);
        for (int i = 0; i < y.r; i++) for (int j = 0; j < y.c; j++) yt.re[i * y.c + j] = y.re[j * y.r + i];
        Struct s = new Struct();
        s.f.put("solver", Mat.str(fn)); s.f.put("x", x); s.f.put("y", yt);
        return new Value[]{s};
    }

    // ------------------------------------------------------------------ optimset / optimget
    private static final String[] OPT_NAMES = {"Display", "MaxFunEvals", "MaxIter", "TolFun", "TolX", "FunValCheck", "OutputFcn", "PlotFcns"};

    /** Numeric option value from an optimset struct, or dflt when absent or empty. Used by fzero, fminsearch, fminbnd. */
    static double opt(Value o, String name, double dflt) {
        if (!(o instanceof Struct)) return dflt;
        Value v = ((Struct) o).f.get(name);
        return v instanceof Mat && ((Mat) v).size() > 0 && !((Mat) v).isChar() ? ((Mat) v).re[0] : dflt;
    }

    private static String canon(String name) {
        for (String k : OPT_NAMES) if (k.equalsIgnoreCase(name)) return k;
        return name;
    }

    /** optimset('Name',value,...), optimset(oldopts,'Name',value,...), optimset(old,new). Only the fields given are set [V]. */
    private Value optimset(Value[] a) {
        Struct o = new Struct(); int i = 0;
        if (a.length == 0) return o;
        if (a[0] instanceof Struct) { o.f.putAll(((Struct) a[0]).f); i = 1; }
        if (i < a.length && a[i] instanceof Struct) {   // optimset(old, new): non-empty fields of new override
            for (java.util.Map.Entry<String, Value> e : ((Struct) a[i]).f.entrySet())
                if (!(e.getValue() instanceof Mat) || ((Mat) e.getValue()).size() > 0) o.f.put(e.getKey(), e.getValue());
            i++;
        }
        for (; i < a.length; i += 2) {
            if (!(a[i] instanceof Mat) || !((Mat) a[i]).isChar()) throw new MError("Parameter names must be strings.", "optimset");
            if (i + 1 >= a.length) throw new MError("Arguments must occur in name-value pairs.", "optimset");
            o.f.put(canon(((Mat) a[i]).string()), a[i + 1]);
        }
        return o;
    }

    private Value optimget(Value[] a) {
        argc(a, 2, 3);
        if (!(a[1] instanceof Mat) || !((Mat) a[1]).isChar()) throw new MError("Parameter name must be a string.", "optimget");
        String name = canon(((Mat) a[1]).string());
        Value v = a[0] instanceof Struct ? ((Struct) a[0]).f.get(name) : null;
        if (v instanceof Mat && ((Mat) v).size() == 0) v = null;
        return v != null ? v : a.length == 3 ? a[2] : Mat.empty();
    }

    // ------------------------------------------------------------------ conv
    /** conv(a,b[,shape]). R2010a orientation: the result has the orientation of the longer input, a tie follows the second input [V]. */
    private Value conv(Value[] a) {
        argc(a, 2, 3);
        Mat x = num(a[0], "conv"), y = num(a[1], "conv");
        if (x.size() == 0 || y.size() == 0) throw new MError("Inputs must not be empty.", "conv");
        if (!isVec(x) || !isVec(y)) throw new MError("A and B must be vectors.", "conv");
        String shape = "full";
        if (a.length == 3) {
            shape = a[2] instanceof Mat && ((Mat) a[2]).isChar() ? ((Mat) a[2]).string().toLowerCase() : "";
            if (!shape.equals("full") && !shape.equals("same") && !shape.equals("valid"))
                throw new MError("SHAPE argument must be 'full', 'same', or 'valid'.", "conv");
        }
        int la = x.size(), lb = y.size(), n = la + lb - 1;
        boolean cx = x.im != null || y.im != null;
        double[] re = new double[n], im = cx ? new double[n] : null;
        for (int i = 0; i < la; i++)
            for (int j = 0; j < lb; j++) {
                re[i + j] += x.re[i] * y.re[j] - (cx ? x.im(i) * y.im(j) : 0);
                if (cx) im[i + j] += x.re[i] * y.im(j) + x.im(i) * y.re[j];
            }
        int start = 0, len = n; boolean row;
        if (shape.equals("full")) { Mat src = la > lb ? x : y; row = src.r == 1; }
        else {
            row = x.r == 1;
            if (shape.equals("same")) { start = (int) Math.ceil((lb - 1) / 2.0); len = la; }
            else { start = lb - 1; len = Math.max(la - lb + 1, 0); }
        }
        Mat o = row ? withShape(1, len) : withShape(len, 1);
        System.arraycopy(re, start, o.re, 0, len);
        if (cx) { o.im = new double[len]; System.arraycopy(im, start, o.im, 0, len); }
        return o.simplify();
    }

    // ------------------------------------------------------------------ polyint
    /** polyint(p) and polyint(p,k): integral of a polynomial with constant of integration k (default 0). The result is a row [V]. */
    private Value polyint(Value[] a) {
        argc(a, 1, 2);
        Mat p = num(a[0], "polyint");
        if (p.size() > 0 && !isVec(p)) throw new MError("Argument must be a vector.", "polyint");
        Mat k = a.length == 2 ? num(a[1], "polyint") : Mat.of(0);
        if (k.size() != 1) throw new MError("Constant of integration must be a scalar.", "polyint");
        int m = p.size();
        Mat o = new Mat(1, m + 1);
        boolean cx = p.im != null || k.im != null;
        if (cx) o.im = new double[m + 1];
        for (int i = 0; i < m; i++) { o.re[i] = p.re[i] / (m - i); if (cx) o.im[i] = p.im(i) / (m - i); }
        o.re[m] = k.re[0]; if (cx) o.im[m] = k.im(0);
        return o.simplify();
    }

    // ------------------------------------------------------------------ polyfit / polyval
    /** Householder QR of the m-by-n column-major matrix; returns R (min(m,n)-by-n, column-major) with LAPACK sign convention. */
    private static double[] qrR(double[] v, int m, int n) {
        double[] a = v.clone(); int kmax = Math.min(m, n);
        for (int k = 0; k < kmax; k++) {
            double nrm = 0; for (int i = k; i < m; i++) nrm = Math.hypot(nrm, a[k * m + i]);
            if (nrm == 0) continue;
            double alpha = a[k * m + k], beta = alpha >= 0 ? -nrm : nrm;
            double[] w = new double[m]; for (int i = k; i < m; i++) w[i] = a[k * m + i]; w[k] -= beta;
            double ww = 0; for (int i = k; i < m; i++) ww += w[i] * w[i];
            if (ww != 0)
                for (int j = k; j < n; j++) {
                    double s = 0; for (int i = k; i < m; i++) s += w[i] * a[j * m + i];
                    s = 2 * s / ww; for (int i = k; i < m; i++) a[j * m + i] -= s * w[i];
                }
            a[k * m + k] = beta; for (int i = k + 1; i < m; i++) a[k * m + i] = 0;
        }
        double[] r = new double[kmax * n];
        for (int j = 0; j < n; j++) for (int i = 0; i <= Math.min(j, kmax - 1); i++) r[j * kmax + i] = a[j * m + i];
        return r;
    }

    /** [p,S,mu] = polyfit(x,y,n). S has the R2010a fields R, df, normr; mu = [mean(x), std(x)] (row) [V]. */
    private Value[] polyfit(Value[] a, int nargout) {
        argc(a, 3, 3);
        Mat x = num(a[0], "polyfit"), y = num(a[1], "polyfit"), dm = num(a[2], "polyfit");
        Linalg.requireFinite(x, "polyfit"); Linalg.requireFinite(y, "polyfit");
        if (dm.size() != 1 || dm.type == Mat.LOGICAL || dm.re[0] < 0 || dm.re[0] != Math.rint(dm.re[0]) || Double.isInfinite(dm.re[0]))
            throw new MError("N must be a non-negative integer.", "polyfit");
        int deg = (int) dm.re[0], m = x.size(), np = deg + 1;
        if (y.size() != m) throw new MError("X and Y vectors must be the same size.", "polyfit");
        double[] xs = x.re.clone(); Mat mu = null;
        if (nargout >= 3) {
            double mean = 0; for (double d : xs) mean += d; mean /= m;
            double ss = 0; for (double d : xs) ss += (d - mean) * (d - mean);
            double sd = m > 1 ? Math.sqrt(ss / (m - 1)) : 0;
            for (int i = 0; i < m; i++) xs[i] = (xs[i] - mean) / sd;
            mu = Mat.row(new double[]{mean, sd});
        }
        Mat v = new Mat(m, np), rhs = new Mat(m, 1);
        for (int i = 0; i < m; i++) {
            rhs.re[i] = y.re[i]; v.re[deg * m + i] = 1;
            for (int j = deg - 1; j >= 0; j--) v.re[j * m + i] = xs[i] * v.re[(j + 1) * m + i];
        }
        Mat c = Linalg.leastSquares(v, rhs);
        Mat p = Mat.row(c.re);
        if (nargout < 2) return new Value[]{p};
        int kr = Math.min(m, np);
        Mat r = new Mat(kr, np); System.arraycopy(qrR(v.re, m, np), 0, r.re, 0, r.re.length);
        double resid = 0;
        for (int i = 0; i < m; i++) {
            double f = 0; for (int j = 0; j < np; j++) f += v.re[j * m + i] * c.re[j];
            resid += (y.re[i] - f) * (y.re[i] - f);
        }
        Struct s = new Struct();
        s.f.put("R", r); s.f.put("df", Mat.of(Math.max(0, m - np))); s.f.put("normr", Mat.of(Math.sqrt(resid)));
        return nargout < 3 ? new Value[]{p, s} : new Value[]{p, s, mu};
    }

    /** [y,delta] = polyval(p,x,S,mu). */
    private Value[] polyval(Value[] a, int nargout) {
        argc(a, 2, 4);
        Mat p = num(a[0], "polyval"), x = num(a[1], "polyval");
        Mat mu = a.length == 4 ? num(a[3], "polyval") : Mat.empty();
        if (p.size() > 0 && !isVec(p)) throw new MError("The first input must be a vector.", "polyval");
        Mat xs = x;
        if (mu.size() >= 2) {
            xs = new Mat(x.r, x.c);
            if (x.im != null) xs.im = new double[x.size()];
            for (int i = 0; i < x.size(); i++) { xs.re[i] = (x.re[i] - mu.re[0]) / mu.re[1]; if (x.im != null) xs.im[i] = x.im[i] / mu.re[1]; }
        }
        Mat o = new Mat(xs.r, xs.c); o.im = new double[o.size()];
        for (int i = 0; i < o.size(); i++) {
            double re = 0, im = 0;
            for (int k = 0; k < p.size(); k++) {
                double t = re * xs.re[i] - im * xs.im(i) + p.re[k];
                im = re * xs.im(i) + im * xs.re[i] + p.im(k);
                re = t;
            }
            o.re[i] = re; o.im[i] = im;
        }
        o.simplify();
        if (nargout < 2) return new Value[]{o};
        Value sv = a.length >= 3 ? a[2] : null;
        if (!(sv instanceof Struct) || !((Struct) sv).f.containsKey("R"))
            throw new MError("S is required for the second output DELTA (use the S from polyfit).", "polyval");
        Struct s = (Struct) sv;
        Mat R = num(s.f.get("R"), "polyval");
        double df = num(s.f.get("df"), "polyval").re[0], normr = num(s.f.get("normr"), "polyval").re[0];
        int np = p.size();
        Mat d = new Mat(xs.r, xs.c);
        for (int i = 0; i < d.size(); i++) {
            if (R.c != np || R.r < np) { d.re[i] = Double.NaN; continue; }
            double[] z = new double[np], vrow = new double[np];
            vrow[np - 1] = 1; for (int j = np - 2; j >= 0; j--) vrow[j] = vrow[j + 1] * xs.re[i];
            double sum = 0;
            for (int j = 0; j < np; j++) {
                double t = vrow[j]; for (int q = 0; q < j; q++) t -= z[q] * R.re[j * R.r + q];
                z[j] = t / R.re[j * R.r + j]; sum += z[j] * z[j];
            }
            d.re[i] = Math.sqrt(1 + sum) * normr / Math.sqrt(df);
        }
        return new Value[]{o, d};
    }

    // ------------------------------------------------------------------ trapz / cumtrapz
    /** trapz(y), trapz(x,y), trapz(x,y,dim) and the cumulative form. Real input, 2-D. */
    private Value trap(Value[] a, boolean cum) {
        String fn = cum ? "cumtrapz" : "trapz";
        argc(a, 1, 3);
        Mat x = null, y; Value[] aa = a;
        if (a.length == 2 && num(a[1], fn).size() == 1 && num(a[0], fn).size() != 1)   // trapz(Y,dim)
            aa = new Value[]{a[0], Mat.empty(), a[1]};
        if (aa.length == 1) y = num(aa[0], fn);
        else if (aa.length == 3 && aa[1] instanceof Mat && ((Mat) aa[1]).size() == 0 && a.length == 2) { y = num(aa[0], fn); }
        else { x = num(aa[0], fn); y = num(aa[1], fn); if (x.size() == 0 && aa.length == 2) x = null; }
        if (x != null && x.size() == 0) x = null;
        if (y.im != null || (x != null && x.im != null)) throw new MError("Complex input to '" + fn + "' is not supported in this build.", fn);
        int dim = y.r != 1 ? 1 : 2;
        if (aa.length == 3) {
            double d = num(aa[2], fn).re[0];
            if (d != 1 && d != 2) throw new MError("DIM must be 1 or 2 in this build.", fn);
            dim = (int) d;
        }
        if (y.size() == 0) return cum ? Mat.empty() : Mat.of(0);
        int len = dim == 1 ? y.r : y.c, other = dim == 1 ? y.c : y.r;
        boolean vecX = false, fullX = false;
        if (x != null) {
            if ((x.r == 1 || x.c == 1) && x.size() == len) vecX = true;
            else if (x.r == y.r && x.c == y.c) fullX = true;
            else throw new MError("LENGTH(X) must equal the length of the first non-singleton dimension of Y.", fn);
        }
        Mat o = cum ? new Mat(y.r, y.c) : (dim == 1 ? new Mat(1, y.c) : new Mat(y.r, 1));
        for (int s = 0; s < other; s++) {
            double acc = 0, sum = 0;
            for (int i = 0; i + 1 < len; i++) {
                int i0 = dim == 1 ? s * y.r + i : i * y.r + s, i1 = dim == 1 ? i0 + 1 : i0 + y.r;
                double dx = x == null ? 1 : vecX ? x.re[i + 1] - x.re[i] : x.re[i1] - x.re[i0];
                double seg = 0.5 * (dx * (y.re[i0] + y.re[i1]));
                if (cum) { acc += seg; o.re[i1] = acc; } else sum += seg;
            }
            if (!cum) o.re[s] = sum;
        }
        return o;
    }

    // ------------------------------------------------------------------ residue (port of Octave residue.m, mpoles.m)
    /** Octave mpoles: returns {idx (0-based, into the original p), mult (aligned with idx)}. reorder = sort by |p| descending first. */
    private static int[][] mpoles(double[] pr, double[] pi, double tol, boolean reorder) {
        int n = pr.length; Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        if (reorder) java.util.Arrays.sort(order, (u, w) -> Double.compare(Math.hypot(pr[w], pi[w]), Math.hypot(pr[u], pi[u])));   // stable, descending
        double[] qr = new double[n], qi = new double[n];
        for (int i = 0; i < n; i++) { qr[i] = pr[order[i]]; qi[i] = pi[order[i]]; }
        int[] multp = new int[n], idxp = new int[n]; int cnt = 0;
        while (true) {
            int first = -1; for (int i = 0; i < n; i++) if (multp[i] == 0) { first = i; break; }
            if (first < 0) break;
            double an = Math.hypot(qr[first], qi[first]); int m = 0;
            for (int k = 0; k < n; k++) {
                if (multp[k] != 0) continue;
                double dp = Math.hypot(qr[k] - qr[first], qi[k] - qi[first]);
                double vt = Math.hypot(qr[k], qi[k]) != 0 ? tol * an : tol;
                if (dp < vt) { multp[k] = ++m; idxp[cnt++] = k; }
            }
        }
        int[] idx = new int[n], mult = new int[n];
        for (int i = 0; i < n; i++) { idx[i] = order[idxp[i]]; mult[i] = multp[idxp[i]]; }
        return new int[][]{idx, mult};
    }

    private static double[][] cmul(double[][] p, double[] zr) {   // multiply complex poly {re,im} by (s - z), z = {zr, zi}
        int n = p[0].length; double[][] o = {new double[n + 1], new double[n + 1]};
        for (int i = 0; i < n; i++) {
            o[0][i] += p[0][i]; o[1][i] += p[1][i];
            o[0][i + 1] -= p[0][i] * zr[0] - p[1][i] * zr[1]; o[1][i + 1] -= p[0][i] * zr[1] + p[1][i] * zr[0];
        }
        return o;
    }

    /** True if poles i and j belong to the same multiple pole (Octave mpoles tolerance: relative, absolute for a zero pole). */
    private static boolean same(double[] qr, double[] qi, int i, int j, double tol) {
        double an = Math.hypot(qr[i], qi[i]);
        return Math.hypot(qr[i] - qr[j], qi[i] - qi[j]) < (an != 0 ? tol * an : tol);
    }

    private static Mat cmat(double[] re, double[] im, int r, int c) {
        Mat m = new Mat(r, c); System.arraycopy(re, 0, m.re, 0, re.length);
        if (im != null) { m.im = new double[im.length]; System.arraycopy(im, 0, m.im, 0, im.length); }
        return m.simplify();
    }

    private Value[] residue(Value[] a, int nargout) {
        argc(a, 2, 4);
        final double tol = 0.001;
        if (a.length >= 3) return residueInverse(a, tol);
        Mat bm = num(a[0], "residue"), am = num(a[1], "residue");
        if (bm.im != null || am.im != null) throw new MError("Complex input to 'residue' is not supported in this build.", "residue");
        double[] bb = strip(bm.re), aa = strip(am.re);
        Mat none = Mat.empty();
        if (aa.length == 0 || bb.length == 0) return new Value[]{none, none, none, none};
        double a0 = aa[0]; bb = bb.clone(); aa = aa.clone();
        for (int i = 0; i < bb.length; i++) bb[i] /= a0;
        for (int i = 0; i < aa.length; i++) aa[i] /= a0;
        int la = aa.length, lb = bb.length;
        if (la == 1) return new Value[]{none, none, Mat.row(bb.length == 1 ? new double[]{bb[0] / aa[0]} : bb), none};
        Mat pm = Linalg.roots(aa); int lp = pm.size();
        double[] pr = pm.re.clone(), pi = new double[lp]; if (pm.im != null) pi = pm.im.clone();
        int[][] mp = mpoles(pr, pi, tol, true); int[] idx = mp[0], e = mp[1];
        double[] qr = new double[lp], qi = new double[lp];
        for (int i = 0; i < lp; i++) { qr[i] = pr[idx[i]]; qi[i] = pi[idx[i]]; }
        int[] grp = new int[lp]; int g = 0;
        for (int i = 0; i < lp; i++) { if (e[i] == 1) g++; grp[i] = g; }
        for (int gi = 1; gi <= g; gi++) {
            double sr = 0, si = 0; int cnt = 0;
            for (int i = 0; i < lp; i++) if (grp[i] == gi) { sr += qr[i]; si += qi[i]; cnt++; }
            for (int i = 0; i < lp; i++) if (grp[i] == gi) { qr[i] = sr / cnt; qi[i] = si / cnt; }
        }
        Mat kk = Mat.empty();
        if (lb >= la) {   // [k, b] = deconv(b, a): quotient k, remainder keeps the length of b
            double[] rem = bb.clone(), q = new double[lb - la + 1];
            for (int i = 0; i + la <= lb; i++) { q[i] = rem[i] / aa[0]; for (int j = 0; j < la; j++) rem[i + j] -= q[i] * aa[j]; }
            kk = Mat.row(q); bb = rem; lb = bb.length;
        }
        double small = 0; for (int i = 0; i < lp; i++) small = Math.max(small, Math.hypot(qr[i], qi[i]));
        small = Math.max(small, 1) * Math.ulp(1.0) * 1e4 * (1 + lp) * (1 + lp);
        for (int i = 0; i < lp; i++) if (Math.hypot(qr[i], qi[i]) < small) { qr[i] = 0; qi[i] = 0; }
        for (int i = 0; i < lp; i++) if (Math.abs(qi[i]) < small) qi[i] = 0;
        for (int i = 0; i < lp; i++) if (Math.abs(qr[i]) < small) qr[i] = 0;
        Mat pOut = cmat(qr, qi, lp, 1), eOut = new Mat(lp, 1);
        for (int i = 0; i < lp; i++) eOut.re[i] = e[i];
        if (lp == 1) {
            double re = 0, im = 0;
            for (double c : bb) { double t = re * qr[0] - im * qi[0] + c; im = re * qi[0] + im * qr[0]; re = t; }
            return new Value[]{cmat(new double[]{re}, new double[]{im}, 1, 1), pOut, kk, eOut};
        }
        int nn = lp;   // = la - 1 = border + 1
        double[] Ar = new double[nn * nn], Ai = new double[nn * nn];
        for (int ip = 0; ip < nn; ip++) {
            double[][] pn = {{1}, {0}}; int skip = e[ip] - 1;
            for (int j = 0; j < nn; j++) {
                if (j == ip) continue;
                if (skip > 0 && same(qr, qi, ip, j, tol)) { skip--; continue; }
                pn = cmul(pn, new double[]{qr[j], qi[j]});
            }
            int off = nn - pn[0].length;   // prepad to nn
            for (int i = 0; i < pn[0].length; i++) { Ar[ip * nn + off + i] = pn[0][i]; Ai[ip * nn + off + i] = pn[1][i]; }
        }
        double[] B = new double[nn];
        for (int i = 0; i < nn; i++) { int src = lb - nn + i; B[i] = src >= 0 ? bb[src] : 0; }
        for (int i = 0; i < nn; i++) {   // row scaling by the largest modulus in the row
            double d = 0; for (int j = 0; j < nn; j++) d = Math.max(d, Math.hypot(Ar[j * nn + i], Ai[j * nn + i]));
            if (d == 0) d = 1;
            for (int j = 0; j < nn; j++) { Ar[j * nn + i] /= d; Ai[j * nn + i] /= d; } B[i] /= d;
        }
        Mat A = cmat(Ar, Ai, nn, nn); if (A.im == null) A.im = null;
        Mat rhs = new Mat(nn, 1); System.arraycopy(B, 0, rhs.re, 0, nn);
        Mat r = CLinalg.solve(A, rhs);
        if (r == null) throw new MError("Matrix is singular to working precision.", "residue");
        return new Value[]{r, pOut, kk, eOut};
    }

    /** [b,a] = residue(r,p,k[,e]) (Octave rresidue). */
    private Value[] residueInverse(Value[] a, double tol) {
        Mat r = num(a[0], "residue"), p = num(a[1], "residue"), k = num(a[2], "residue");
        if (r.size() != p.size()) throw new MError("R and P must be the same length.", "residue");
        int n = p.size();
        double[] pr = p.re.clone(), pi = new double[n]; if (p.im != null) pi = p.im.clone();
        int[] e, idx;
        if (a.length == 4) {
            Mat em = num(a[3], "residue"); e = new int[n]; idx = new int[n];
            for (int i = 0; i < n; i++) { e[i] = (int) em.re[i]; idx[i] = i; }
        } else { int[][] mp = mpoles(pr, pi, tol, false); idx = mp[0]; e = mp[1]; }
        double[] qr = new double[n], qi = new double[n], rr = new double[n], ri = new double[n];
        for (int i = 0; i < n; i++) { qr[i] = pr[idx[i]]; qi[i] = pi[idx[i]]; rr[i] = r.re[idx[i]]; ri[i] = r.im(idx[i]); }
        int[] grp = new int[n]; int g = 0;
        for (int i = 0; i < n; i++) { if (e[i] == 1) g++; grp[i] = g; }
        double[][] pden = {{1}, {0}};
        for (int i = 0; i < n; i++) pden = cmul(pden, new double[]{qr[i], qi[i]});
        int D = n, K = k.size() - 1, N = K + D;
        double[] numr = new double[N + 1], numi = new double[N + 1];
        for (int i = 0; i < n; i++) {
            if (Math.hypot(rr[i], ri[i]) <= 0) continue;
            double[][] pn = {{1}, {0}}; int skip = e[i] - 1;
            for (int j = 0; j < n; j++) {
                if (j == i) continue;
                if (skip > 0 && same(qr, qi, i, j, tol)) { skip--; continue; }
                pn = cmul(pn, new double[]{qr[j], qi[j]});
            }
            int off = N + 1 - pn[0].length;
            for (int t = 0; t < pn[0].length; t++) {
                numr[off + t] += rr[i] * pn[0][t] - ri[i] * pn[1][t];
                numi[off + t] += rr[i] * pn[1][t] + ri[i] * pn[0][t];
            }
        }
        if (k.size() > 0)
            for (int i = 0; i < pden[0].length; i++)
                for (int j = 0; j < k.size(); j++) {
                    numr[i + j] += pden[0][i] * k.re[j] - pden[1][i] * k.im(j);
                    numi[i + j] += pden[0][i] * k.im(j) + pden[1][i] * k.re[j];
                }
        int s0 = 0; while (s0 < numr.length - 1 && numr[s0] == 0 && numi[s0] == 0) s0++;
        int len = numr.length - s0;
        Mat bo = cmat(java.util.Arrays.copyOfRange(numr, s0, numr.length), java.util.Arrays.copyOfRange(numi, s0, numr.length), 1, len);
        Mat ao = cmat(pden[0], pden[1], 1, pden[0].length);
        return new Value[]{bo, ao};
    }

    private static double[] strip(double[] v) {
        int s = 0; while (s < v.length && v[s] == 0) s++;
        return java.util.Arrays.copyOfRange(v, s, v.length);
    }
}
