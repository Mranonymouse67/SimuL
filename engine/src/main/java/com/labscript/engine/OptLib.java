package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import java.util.Arrays;

/** Quadrature and minimisation: quad, quadl, fminsearch, fminbnd. Registered into Builtins by install(). */
final class OptLib {
    private final Interp in; private final Builtins b;
    OptLib(Interp in, Builtins b) { this.in = in; this.b = b; }
    private static Value[] v(Value... x) { return x; }

    private Mat call(Value f, Mat x, String fn) {
        Value[] args = {x};
        Value[] r = f instanceof FH ? in.callHandle((FH) f, args, 1) : in.call(str(f), args, 1);
        if (r.length == 0) throw new MError("Function returned no value.", fn);
        return mat(r[0], fn);
    }
    /** Evaluates f on a row of points (quad needs a vectorised integrand, as in MATLAB). */
    private double[] callVec(Value f, double[] xs, String fn) {
        Mat y = call(f, row(xs), fn);
        if (y.size() != xs.length) throw new MError("The integrand function must return an output vector of the same length as the input vector.", fn);
        return y.re.clone();
    }
    private double callScalar(Value f, Mat x, String fn) {
        Mat y = call(f, x, fn);
        if (y.size() != 1) throw new MError("User supplied objective function must return a scalar value.", fn);
        return y.re[0];
    }

    void install() { quadrature(); minimisers(); }

    // ================================================================ quad, quadl
    private int evals;
    private double simpson(Value f, double a, double fa, double m, double fm, double c, double fc, double whole, double tol, int depth, String fn) {
        double lm = (a + m) / 2, rm = (m + c) / 2;
        double[] y = callVec(f, new double[]{lm, rm}, fn); evals += 2;
        double left = (m - a) / 6 * (fa + 4 * y[0] + fm), right = (c - m) / 6 * (fm + 4 * y[1] + fc);
        double delta = left + right - whole;
        if (depth <= 0 || Math.abs(delta) <= 15 * tol) return left + right + delta / 15;
        return simpson(f, a, fa, lm, y[0], m, fm, left, tol / 2, depth - 1, fn) + simpson(f, m, fm, rm, y[1], c, fc, right, tol / 2, depth - 1, fn);
    }
    // 10-point Gauss-Legendre rule on [-1,1]
    private static final double[] GX = {0.1488743389816312, 0.4333953941292472, 0.6794095682990244, 0.8650633666889845, 0.9739065285171717};
    private static final double[] GW = {0.2955242247147529, 0.2692667193099963, 0.2190863625159820, 0.1494513491505806, 0.0666713443086881};
    private double gauss(Value f, double a, double c, String fn) {
        double h = (c - a) / 2, mid = (a + c) / 2; double[] xs = new double[10];
        for (int i = 0; i < 5; i++) { xs[2 * i] = mid - h * GX[i]; xs[2 * i + 1] = mid + h * GX[i]; }
        double[] y = callVec(f, xs, fn); evals += 10; double s = 0;
        for (int i = 0; i < 5; i++) s += GW[i] * (y[2 * i] + y[2 * i + 1]);
        return s * h;
    }
    private double adaptGauss(Value f, double a, double c, double whole, double tol, int depth, String fn) {
        double m = (a + c) / 2, l = gauss(f, a, m, fn), r = gauss(f, m, c, fn);
        if (depth <= 0 || Math.abs(l + r - whole) <= tol) return l + r;
        return adaptGauss(f, a, m, l, tol / 2, depth - 1, fn) + adaptGauss(f, m, c, r, tol / 2, depth - 1, fn);
    }
    private void quadrature() {
        for (String fn : new String[]{"quad", "quadl"}) b.put(fn, (a, n) -> guard(() -> {
            need(a, 3, fn); Value f = a[0]; double lo = scalar(a[1], fn), hi = scalar(a[2], fn);
            double tol = a.length > 3 && mat(a[3], fn).size() > 0 ? scalar(a[3], fn) : 1e-6; evals = 0; double q;
            if (lo == hi) q = 0;
            else if (fn.equals("quad")) {
                double mid = (lo + hi) / 2; double[] y = callVec(f, new double[]{lo, mid, hi}, fn); evals += 3;
                double whole = (hi - lo) / 6 * (y[0] + 4 * y[1] + y[2]);
                q = simpson(f, lo, y[0], mid, y[1], hi, y[2], whole, tol, 48, fn);
            } else q = adaptGauss(f, lo, hi, gauss(f, lo, hi, fn), tol, 40, fn);
            if (Double.isNaN(q) || Double.isInfinite(q)) warn(fn, "Infinite or Not-a-Number value encountered.");
            return v(num(q), num(evals));
        }));
    }
    private void warn(String fn, String msg) { in.warn(msg); }

    // ================================================================ fminsearch, fminbnd
    private void minimisers() {
        b.put("fminsearch", (a, n) -> guard(() -> {
            String fn = "fminsearch"; need(a, 2, fn); Value f = a[0]; Mat x0 = mat(a[1], fn); int nv = x0.size();
            if (nv == 0) throw new MError("Input must not be empty.", fn);
            Value op = a.length > 2 ? a[2] : null;   // S1: options (optimset)
            double tolX = PortNumerics.opt(op, "TolX", 1e-4), tolF = PortNumerics.opt(op, "TolFun", 1e-4);
            int maxIter = (int) PortNumerics.opt(op, "MaxIter", 200 * nv), maxFun = (int) PortNumerics.opt(op, "MaxFunEvals", 200 * nv);
            double rho = 1, chi = 2, psi = 0.5, sigma = 0.5;
            double[][] vx = new double[nv + 1][nv]; double[] fv = new double[nv + 1]; int fe = 0, it = 0;
            vx[0] = x0.re.clone(); fv[0] = fm(f, x0, vx[0], fn); fe++;
            for (int j = 0; j < nv; j++) {
                double[] y = x0.re.clone(); y[j] = y[j] != 0 ? 1.05 * y[j] : 0.00025;
                vx[j + 1] = y; fv[j + 1] = fm(f, x0, y, fn); fe++;
            }
            sortSimplex(vx, fv);
            while (fe < maxFun && it < maxIter) {
                double df = 0, dx = 0;
                for (int j = 1; j <= nv; j++) { df = Math.max(df, Math.abs(fv[0] - fv[j])); for (int k = 0; k < nv; k++) dx = Math.max(dx, Math.abs(vx[j][k] - vx[0][k])); }
                double xmax = 0; for (double e : vx[0]) xmax = Math.max(xmax, e);
                if (df <= Math.max(tolF, 10 * Math.ulp(fv[0])) && dx <= Math.max(tolX, 10 * Math.ulp(xmax))) break;
                double[] xbar = new double[nv];
                for (int j = 0; j < nv; j++) { for (int k = 0; k < nv; k++) xbar[k] += vx[j][k]; }
                for (int k = 0; k < nv; k++) xbar[k] /= nv;
                double[] worst = vx[nv];
                double[] xr = lin(xbar, worst, 1 + rho, -rho); double fxr = fm(f, x0, xr, fn); fe++;
                boolean shrink = false; double[] acc; double facc;
                if (fxr < fv[0]) {
                    double[] xe = lin(xbar, worst, 1 + rho * chi, -rho * chi); double fxe = fm(f, x0, xe, fn); fe++;
                    if (fxe < fxr) { acc = xe; facc = fxe; } else { acc = xr; facc = fxr; }
                } else if (fxr < fv[nv - 1]) { acc = xr; facc = fxr; }
                else if (fxr < fv[nv]) {
                    double[] xc = lin(xbar, worst, 1 + psi * rho, -psi * rho); double fxc = fm(f, x0, xc, fn); fe++;
                    if (fxc <= fxr) { acc = xc; facc = fxc; } else { acc = null; facc = 0; shrink = true; }
                } else {
                    double[] xcc = lin(xbar, worst, 1 - psi, psi); double fxcc = fm(f, x0, xcc, fn); fe++;
                    if (fxcc < fv[nv]) { acc = xcc; facc = fxcc; } else { acc = null; facc = 0; shrink = true; }
                }
                if (shrink) {
                    for (int j = 1; j <= nv; j++) { vx[j] = lin(vx[0], vx[j], 1 - sigma, sigma); fv[j] = fm(f, x0, vx[j], fn); fe++; }
                } else { vx[nv] = acc; fv[nv] = facc; }
                sortSimplex(vx, fv); it++;
            }
            Mat xo = new Mat(x0.r, x0.c); System.arraycopy(vx[0], 0, xo.re, 0, nv);
            return v(xo, num(fv[0]), num(fe < maxFun && it < maxIter ? 1 : 0));
        }));
        b.put("fminbnd", (a, n) -> guard(() -> {
            String fn = "fminbnd"; need(a, 3, fn); Value f = a[0]; double lo = scalar(a[1], fn), hi = scalar(a[2], fn);
            if (lo > hi) throw new MError("The lower bound must be less than the upper bound.", fn);
            double tolX = PortNumerics.opt(a.length > 3 ? a[3] : null, "TolX", 1e-4), c = 0.5 * (3 - Math.sqrt(5)), sqrteps = Math.sqrt(Math.ulp(1.0));   // S1: options.TolX
            double aa = lo, bb = hi, x = aa + c * (bb - aa), w = x, vv = x, e = 0, d = 0;
            double fx = callScalar(f, num(x), fn), fw = fx, fvv = fx; int it = 0;
            while (it < 500) {
                double xm = 0.5 * (aa + bb), tol = sqrteps * Math.abs(x) + tolX / 3, tol2 = 2 * tol;
                if (Math.abs(x - xm) <= tol2 - 0.5 * (bb - aa)) break;
                boolean golden = true;
                if (Math.abs(e) > tol) {
                    double r = (x - w) * (fx - fvv), q = (x - vv) * (fx - fw), p = (x - vv) * q - (x - w) * r;
                    q = 2 * (q - r); if (q > 0) p = -p; q = Math.abs(q); r = e; e = d;
                    if (Math.abs(p) < Math.abs(0.5 * q * r) && p > q * (aa - x) && p < q * (bb - x)) {
                        d = p / q; double u = x + d; golden = false;
                        if (u - aa < tol2 || bb - u < tol2) d = x < xm ? tol : -tol;
                    }
                }
                if (golden) { e = x >= xm ? aa - x : bb - x; d = c * e; }
                double u = Math.abs(d) >= tol ? x + d : x + (d > 0 ? tol : -tol), fu = callScalar(f, num(u), fn); it++;
                if (fu <= fx) { if (u >= x) aa = x; else bb = x; vv = w; fvv = fw; w = x; fw = fx; x = u; fx = fu; }
                else {
                    if (u < x) aa = u; else bb = u;
                    if (fu <= fw || w == x) { vv = w; fvv = fw; w = u; fw = fu; }
                    else if (fu <= fvv || vv == x || vv == w) { vv = u; fvv = fu; }
                }
            }
            return v(num(x), num(fx), num(it < 500 ? 1 : 0));
        }));
    }
    private double fm(Value f, Mat shape, double[] x, String fn) {
        Mat m = new Mat(shape.r, shape.c); System.arraycopy(x, 0, m.re, 0, x.length); return callScalar(f, m, fn);
    }
    private static double[] lin(double[] p, double[] q, double cp, double cq) {
        double[] o = new double[p.length]; for (int i = 0; i < o.length; i++) o[i] = cp * p[i] + cq * q[i]; return o;
    }
    private static void sortSimplex(double[][] vx, double[] fv) {
        Integer[] ord = new Integer[fv.length]; for (int i = 0; i < ord.length; i++) ord[i] = i;
        Arrays.sort(ord, (p, q) -> Double.compare(fv[p], fv[q])); // stable, like MATLAB's sort
        double[][] nv = new double[vx.length][]; double[] nf = new double[fv.length];
        for (int i = 0; i < ord.length; i++) { nv[i] = vx[ord[i]]; nf[i] = fv[ord[i]]; }
        System.arraycopy(nv, 0, vx, 0, vx.length); System.arraycopy(nf, 0, fv, 0, fv.length);
    }
}
