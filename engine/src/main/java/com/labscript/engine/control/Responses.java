package com.labscript.engine.control;

import com.labscript.engine.num.*;
import com.labscript.engine.plot.BodeCurve;
import com.labscript.engine.plot.Curve;
import java.util.*;

/** Time and frequency responses, stability margins and root locus (port of the second half of reference-python lti.py). */
public final class Responses {
    private Responses() {}

    // ================================================================ time domain
    /** Exact discretisation with first-order (ramp) hold between samples; returns {y[N][p], x[N][n]}. */
    public static double[][][] simulate(double[][] A, double[][] B, double[][] C, double[][] D, double[][] u, double[] t, double[] x0) {
        int n = A.length, N = t.length, p = n > 0 ? C.length : D.length, mi = n > 0 ? B[0].length : D[0].length;
        double[][] y = new double[N][p], X = new double[N][n];
        if (n == 0) { for (int k = 0; k < N; k++) y[k] = Linalg.mulv(D, u[k]); return new double[][][]{y, X}; }
        double[] x = x0 == null ? new double[n] : x0.clone(); Map<Double, double[][][]> cache = new HashMap<>();
        for (int k = 0; k < N; k++) {
            X[k] = x.clone(); double[] cx = Linalg.mulv(C, x), du = Linalg.mulv(D, u[k]); for (int i = 0; i < p; i++) y[k][i] = cx[i] + du[i];
            if (k < N - 1) {
                double dt = t[k + 1] - t[k]; Double key = Math.rint(dt * 1e12) / 1e12; double[][][] g = cache.get(key);
                if (g == null) {
                    int s = n + 2 * mi; double[][] M = new double[s][s];
                    for (int i = 0; i < n; i++) { for (int j = 0; j < n; j++) M[i][j] = A[i][j] * dt; for (int j = 0; j < mi; j++) M[i][n + j] = B[i][j] * dt; }
                    for (int j = 0; j < mi; j++) M[n + j][n + mi + j] = dt;
                    double[][] E = Linalg.expm(M); double[][] ad = new double[n][n], g1 = new double[n][mi], g2 = new double[n][mi];
                    for (int i = 0; i < n; i++) { for (int j = 0; j < n; j++) ad[i][j] = E[i][j]; for (int j = 0; j < mi; j++) { g1[i][j] = E[i][n + j]; g2[i][j] = E[i][n + mi + j] / dt; } }
                    g = new double[][][]{ad, g1, g2}; cache.put(key, g);
                }
                double[] a1 = Linalg.mulv(g[0], x), a2 = Linalg.mulv(g[1], u[k]), du2 = new double[mi]; for (int j = 0; j < mi; j++) du2[j] = u[k + 1][j] - u[k][j];
                double[] a3 = Linalg.mulv(g[2], du2); double[] nx = new double[n]; for (int i = 0; i < n; i++) nx[i] = a1[i] + a2[i] + a3[i]; x = nx;
            }
        }
        return new double[][][]{y, X};
    }
    /** {tfinal, wmax} suggested by the poles. */
    public static double[] autoTfEnd(Cplx[] p) {
        if (p.length == 0) return new double[]{1.0, 0.0};
        double wmax = 0; for (Cplx c : p) wmax = Math.max(wmax, c.abs());
        double thr = 1e-8 * Math.max(1.0, wmax), mn = Double.POSITIVE_INFINITY;
        for (Cplx c : p) { double re = Math.abs(c.re); if (re > thr) mn = Math.min(mn, re); }
        double tf = !Double.isInfinite(mn) ? 7.0 / mn : wmax > 0 ? 10 * 2 * Math.PI / wmax : 10.0;
        return new double[]{tf, wmax};
    }
    public static double[] linspace(double a, double b, int n) {
        double[] o = new double[n]; if (n == 1) { o[0] = b; return o; }
        double st = (b - a) / (n - 1); for (int i = 0; i < n; i++) o[i] = a + i * st; if (n > 0) o[n - 1] = b; return o;
    }
    public static double[] logspace(double a, double b, int n) { double[] o = linspace(a, b, n); for (int i = 0; i < n; i++) o[i] = Math.pow(10, o[i]); return o; }
    public static double[] autoT(List<Named> systems) {
        double tf = 0, wm = 0;
        for (Named s : systems) {
            double[][] A = Lti.toSs(s.model)[0]; Cplx[] ev = new Cplx[0];
            if (A.length > 0) { Linalg.Eig e = Linalg.eig(A, false); ev = new Cplx[e.re.length]; for (int i = 0; i < ev.length; i++) ev[i] = new Cplx(e.re[i], e.im[i]); }
            double[] r = autoTfEnd(ev); tf = Math.max(tf, r[0]); wm = Math.max(wm, r[1]);
        }
        double dt = tf / 500.0; if (wm > 0) dt = Math.min(dt, 2 * Math.PI / (20 * wm));
        int N = Math.min((int) (tf / dt) + 1, 20000); return linspace(0, tf, N);
    }
    /** spec == null: automatic; one value: final time; otherwise the user's time vector. */
    public static double[] tgrid(List<Named> systems, double[] spec) {
        for (Named s : systems) if (s.model.ts != 0) throw new ControlException("Discrete-time models are not supported by step, impulse and lsim in this build.", "step");
        if (spec == null || spec.length == 0) return autoT(systems);
        if (spec.length > 1) return spec;
        double[] base = autoT(systems); double dt = base.length > 1 ? base[1] - base[0] : spec[0] / 500;
        return linspace(0, spec[0], Math.max((int) (spec[0] / dt) + 1, 2));
    }
    public static final class TimeResult { public double[] t, y; public double[][] ym; public double[][] x; }   // y: first output; ym: N-by-p, every output
    /** kind = "step" or "impulse" for one system on the grid t (first output only). */
    public static TimeResult respond(String kind, Model m, double[] t) {
        double[][][] s = Lti.toSs(m); int N = t.length, n = s[0].length; double[][] u = new double[N][1];
        double[] x0 = null;
        if (kind.equals("step")) for (double[] r : u) r[0] = 1; else if (n > 0) { x0 = new double[n]; for (int i = 0; i < n; i++) x0[i] = s[1][i][0]; }
        double[][][] r = simulate(s[0], s[1], s[2], s[3], u, t, x0); TimeResult o = new TimeResult(); o.t = t; o.x = r[1]; o.y = new double[N];
        for (int i = 0; i < N; i++) o.y[i] = r[0][i][0];
        o.ym = allOutputs(r[0]);
        return o;
    }
    private static double[][] allOutputs(double[][] y) { double[][] m = new double[y.length][]; for (int i = 0; i < y.length; i++) m[i] = y[i].clone(); return m; }
    public static TimeResult lsim(Model m, double[] uvec, double[] t, double[] x0) {
        if (m.ts != 0) throw new ControlException("Discrete-time models are not supported by step, impulse and lsim in this build.", "lsim");
        double[][][] s = Lti.toSs(m); double[][] u = new double[t.length][1]; for (int i = 0; i < t.length; i++) u[i][0] = uvec[i];
        double[][][] r = simulate(s[0], s[1], s[2], s[3], u, t, x0); TimeResult o = new TimeResult(); o.t = t; o.x = r[1]; o.y = new double[t.length];
        for (int i = 0; i < t.length; i++) o.y[i] = r[0][i][0];
        o.ym = allOutputs(r[0]);
        return o;
    }
    private static void singleOutput(Model m, String fn) {
        if (Lti.toSs(m)[2].length > 1) throw new ControlException("Plotting a model with more than one output is not supported in this build; call " + fn + " with output arguments.", fn);
    }
    /** Curves for step()/impulse() called without output arguments. */
    public static List<Curve> timeCurves(String kind, List<Named> systems, double[] t) {
        List<Curve> out = new ArrayList<>();
        for (Named s : systems) {
            singleOutput(s.model, kind); TimeResult r = respond(kind, s.model, t); Curve c = new Curve(t, r.y, s.name, s.style);
            Tf tf = Lti.toTf(s.model); double d0 = Poly.polyval(tf.den, 0.0);
            Double yss = kind.equals("step") && Math.abs(d0) > 1e-12 ? Poly.polyval(tf.num, 0.0) / d0 : null;
            c.meta("yss", yss); out.add(c);
        }
        return out;
    }
    public static List<Curve> lsimCurves(Named sys, double[] uvec, double[] t, double[] x0) {
        singleOutput(sys.model, "lsim"); TimeResult r = lsim(sys.model, uvec, t, x0); List<Curve> out = new ArrayList<>();
        out.add(new Curve(t, r.y, sys.name, sys.style)); out.add(new Curve(t, uvec, "input", "g").meta("input", Boolean.TRUE)); return out;
    }

    // ================================================================ frequency domain
    public static Cplx[] freqresp(Tf t, double[] w) {
        Cplx[] h = new Cplx[w.length];
        for (int i = 0; i < w.length; i++) {
            Cplx s = t.ts == 0 ? new Cplx(0, w[i]) : Cplx.exp(new Cplx(0, w[i] * t.ts));
            h[i] = Poly.polyval(t.num, s).div(Poly.polyval(t.den, s));
        }
        return h;
    }
    public static double[] autoW(Tf t) {
        List<Double> f = new ArrayList<>();
        if (t.den.length > 1) for (Cplx r : Poly.roots(t.den)) if (r.abs() > 1e-8) f.add(r.abs());
        if (t.num.length > 1) for (Cplx r : Poly.roots(t.num)) if (r.abs() > 1e-8) f.add(r.abs());
        if (t.ts != 0) return logspace(-3, Math.log10(Math.PI / t.ts), 400);
        double lo = 1, hi = 1; if (!f.isEmpty()) { lo = Collections.min(f); hi = Collections.max(f); }
        lo = Math.pow(10, Math.floor(Math.log10(lo)) - 1); hi = Math.pow(10, Math.ceil(Math.log10(hi)) + 1);
        return logspace(Math.log10(lo), Math.log10(hi), (int) Math.max(200, 30 * Math.log10(hi / lo)));
    }
    /** vec: explicit frequencies; range: {wmin, wmax} from a cell array; both null: automatic. */
    public static double[] wvec(double[] vec, double[] range, Tf t) {
        if (range != null) return logspace(Math.log10(range[0]), Math.log10(range[1]), 200);
        if (vec != null && vec.length >= 1) return vec;
        return autoW(t);
    }
    public static double[] unwrapDeg(Cplx[] h) {
        double[] ph = new double[h.length]; for (int i = 0; i < h.length; i++) ph[i] = h[i].arg();
        double[] o = ph.clone(); double off = 0;
        for (int i = 1; i < ph.length; i++) { double d = ph[i] - ph[i - 1]; if (Math.abs(d) > Math.PI) off -= 2 * Math.PI * Math.round(d / (2 * Math.PI)); o[i] = ph[i] + off; }
        for (int i = 0; i < o.length; i++) o[i] = o[i] * 180 / Math.PI;
        return o;
    }
    public static List<BodeCurve> bodeCurves(List<Named> systems, double[] w) {
        List<BodeCurve> o = new ArrayList<>(); for (Named s : systems) o.add(new BodeCurve(w, freqresp(Lti.toTf(s.model), w), s.name, s.style)); return o;
    }
    public static List<Curve> nyquistCurves(List<Named> systems, double[] w) {
        List<Curve> o = new ArrayList<>();
        for (Named s : systems) {
            Cplx[] h = freqresp(Lti.toTf(s.model), w); double[] re = new double[h.length], im = new double[h.length]; for (int i = 0; i < h.length; i++) { re[i] = h[i].re; im[i] = h[i].im; }
            o.add(new Curve(re, im, s.name, s.style).meta("w", w));
        }
        return o;
    }

    // ---------- margins
    private static double[] even(double[] p0) {
        int n = p0.length; double[] p = new double[n]; for (int i = 0; i < n; i++) p[i] = p0[n - 1 - i];
        double[] q = new double[(n + 1) / 2]; for (int k = 0; k < n; k += 2) q[k / 2] = p[k] * ((k / 2) % 2 == 0 ? 1 : -1);
        double[] r = new double[q.length]; for (int i = 0; i < q.length; i++) r[i] = q[q.length - 1 - i]; return r;
    }
    private static double[] negs(double[] p) { int n = p.length; double[] o = new double[n]; for (int i = 0; i < n; i++) o[i] = p[i] * (((n - 1 - i) % 2 == 0) ? 1.0 : -1.0); return o; }
    /** {Gm (linear), Pm (deg), Wcg, Wcp}; Inf / NaN when there is no crossover. */
    public static double[] margins(Tf t) {
        double[] nn = t.num, d = t.den; double gm = Double.POSITIVE_INFINITY, wcg = Double.NaN, pm = Double.POSITIVE_INFINITY, wcp = Double.NaN;
        double[] q = Poly.sub(even(Poly.conv(nn, negs(nn))), even(Poly.conv(d, negs(d))));
        List<Double> cands = new ArrayList<>(); boolean nz = false; for (double v : q) if (v != 0) nz = true;
        if (q.length > 1 && nz) for (Cplx x : Poly.roots(Poly.trim(q))) if (Math.abs(x.im) < 1e-9 * Math.max(1, x.abs()) && x.re > 0) cands.add(Math.sqrt(x.re));
        double[] best = null;
        for (double w : cands) {
            double ph = Math.toDegrees(freqresp(t, new double[]{w})[0].arg()), pmv = (((ph + 180.0 + 180.0) % 360.0) + 360.0) % 360.0 - 180.0;
            if (best == null || Math.abs(pmv) < Math.abs(best[0])) best = new double[]{pmv, w};
        }
        if (best != null) { pm = best[0]; wcp = best[1]; }
        double[] r0 = Poly.conv(nn, negs(d)), r = new double[r0.length]; for (int i = 0; i < r.length; i++) r[i] = r0[r0.length - 1 - i];
        double[] im = new double[(r.length + 1) / 2]; for (int k = 1; k < r.length; k += 2) im[(k - 1) / 2] = r[k] * (((k - 1) / 2) % 2 == 0 ? 1 : -1);
        double[] imr = new double[im.length]; for (int i = 0; i < im.length; i++) imr[i] = im[im.length - 1 - i]; imr = Poly.trim(imr); best = null;
        if (imr.length > 1) for (Cplx x : Poly.roots(imr)) if (Math.abs(x.im) < 1e-9 * Math.max(1, x.abs()) && x.re > 0) {
            double w = Math.sqrt(x.re); Cplx g = freqresp(t, new double[]{w})[0];
            if (g.re < 0 && (best == null || Math.abs(Math.log(1 / g.abs())) < Math.abs(Math.log(best[0])))) best = new double[]{1 / g.abs(), w};
        }
        if (best != null) { gm = best[0]; wcg = best[1]; }
        return new double[]{gm, pm, wcg, wcp};
    }
    /** All crossovers for allmargin: {gainMargins, gmFreqs, phaseMargins(deg), pmFreqs} (each a double[], ascending frequency). */
    public static double[][] allMargins(Tf t) {
        double[] nn = t.num, d = t.den;
        List<Double> gmf = new ArrayList<>(), gmv = new ArrayList<>(), pmf = new ArrayList<>(), pmv = new ArrayList<>();
        double[] q = Poly.sub(even(Poly.conv(nn, negs(nn))), even(Poly.conv(d, negs(d)))); boolean nz = false; for (double v : q) if (v != 0) nz = true;
        List<Double> w1 = new ArrayList<>();
        if (q.length > 1 && nz) for (Cplx x : Poly.roots(Poly.trim(q))) if (Math.abs(x.im) < 1e-9 * Math.max(1, x.abs()) && x.re > 0) w1.add(Math.sqrt(x.re));
        Collections.sort(w1);
        for (double w : w1) { double ph = Math.toDegrees(freqresp(t, new double[]{w})[0].arg()); pmf.add(w); pmv.add(wrap180(ph + 180.0)); }
        double[] r0 = Poly.conv(nn, negs(d)), r = new double[r0.length]; for (int i = 0; i < r.length; i++) r[i] = r0[r0.length - 1 - i];
        double[] im = new double[(r.length + 1) / 2]; for (int k = 1; k < r.length; k += 2) im[(k - 1) / 2] = r[k] * (((k - 1) / 2) % 2 == 0 ? 1 : -1);
        double[] imr = new double[im.length]; for (int i = 0; i < im.length; i++) imr[i] = im[im.length - 1 - i]; imr = Poly.trim(imr);
        List<Double> w2 = new ArrayList<>();
        if (imr.length > 1) for (Cplx x : Poly.roots(imr)) if (Math.abs(x.im) < 1e-9 * Math.max(1, x.abs()) && x.re > 0) w2.add(Math.sqrt(x.re));
        Collections.sort(w2);
        for (double w : w2) { Cplx g = freqresp(t, new double[]{w})[0]; if (g.re < 0) { gmf.add(w); gmv.add(1 / g.abs()); } }
        return new double[][]{toArr(gmv), toArr(gmf), toArr(pmv), toArr(pmf)};
    }
    private static double wrap180(double x) { double y = ((x % 360.0) + 360.0) % 360.0; return y > 180 ? y - 360 : y; }
    private static double[] toArr(List<Double> l) { double[] o = new double[l.size()]; for (int i = 0; i < o.length; i++) o[i] = l.get(i); return o; }

    /** Title text drawn by margin() with no outputs, e.g. "Bode Diagram\nGm = 9.54 dB (at 1.41 rad/sec), Pm = 53.4 deg (at 0.446 rad/sec)". */
    public static String marginTitle(double[] mg) {
        String s1 = !Double.isInfinite(mg[0]) && !Double.isNaN(mg[0]) ? "Gm = " + CFmt.g(20 * Math.log10(mg[0]), 3) + " dB (at " + CFmt.g(mg[2], 3) + " rad/sec)" : "Gm = Inf";
        String s2 = !Double.isInfinite(mg[1]) && !Double.isNaN(mg[1]) ? "Pm = " + CFmt.g(mg[1], 3) + " deg (at " + CFmt.g(mg[3], 3) + " rad/sec)" : "Pm = Inf";
        return "Bode Diagram\n" + s1 + ", " + s2;
    }
    /** Frequency grid used by margin(): the automatic grid with both crossover frequencies inserted. */
    public static double[] marginGrid(Tf t, double[] mg) {
        double[] w = autoW(t);
        for (int k : new int[]{2, 3}) if (!Double.isNaN(mg[k]) && !Double.isInfinite(mg[k])) { double[] n = Arrays.copyOf(w, w.length + 1); n[w.length] = mg[k]; Arrays.sort(n); w = n; }
        return w;
    }

    // ================================================================ root locus
    private static Cplx[] match(Cplx[] prev, Cplx[] nw) {
        int n = prev.length; Cplx[] res = new Cplx[n]; final double[] D = new double[n * n]; Integer[] idx = new Integer[n * n];
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { D[i * n + j] = prev[i].sub(nw[j]).abs(); idx[i * n + j] = i * n + j; }
        Arrays.sort(idx, (a, b) -> Double.compare(Double.isNaN(D[a]) ? Double.MAX_VALUE * 2 : D[a], Double.isNaN(D[b]) ? Double.MAX_VALUE * 2 : D[b]));
        boolean[] ur = new boolean[n], uc = new boolean[n]; int used = 0;
        for (int f : idx) {
            int i = f / n, j = f % n; if (ur[i] || uc[j]) continue; res[i] = nw[j]; ur[i] = true; uc[j] = true; used++; if (used == n) break;
        }
        return res;
    }
    private static Cplx[] rootsAt(Tf t, double k, int deg) {
        double[] p = Poly.add(t.den, Poly.scale(t.num, k)); if (p.length < deg) p = Poly.pad(p, deg); return Poly.roots(Poly.trim(p));
    }
    public static final class Locus { public Cplx[][] r; public double[] k; }
    private static Cplx[] rootsPadded(Tf t, double k, int deg, int nb) {
        Cplx[] r = rootsAt(t, k, deg); if (r.length == nb) return r;
        Cplx[] q = new Cplx[nb]; for (int j = 0; j < nb; j++) q[j] = j < r.length ? r[j] : new Cplx(Double.POSITIVE_INFINITY, 0); return q;
    }
    private static double zeroDist(Cplx c, Cplx[] pts) { double m = Double.POSITIVE_INFINITY; for (Cplx z : pts) m = Math.min(m, c.sub(z).abs()); return m; }
    /** Gain-grid builder: walks the gains in order and inserts extra gains wherever a branch would otherwise jump. */
    private static final class Walk {
        final Tf t; final int deg, nb; final double scale; final List<Double> ks = new ArrayList<>(); final List<Cplx[]> st = new ArrayList<>(); Cplx[] prev; double kPrev;
        Walk(Tf t, int deg, int nb, double scale, Cplx[] start) { this.t = t; this.deg = deg; this.nb = nb; this.scale = scale; prev = start; kPrev = 0; ks.add(0.0); st.add(start); }
        void step(double kTo, int depth) {
            Cplx[] r = match(prev, rootsPadded(t, kTo, deg, nb)); boolean big = false;
            for (int i = 0; i < nb && !big; i++) {
                if (Double.isNaN(prev[i].re) || Double.isInfinite(prev[i].re) || Double.isInfinite(r[i].re)) continue;
                if (r[i].sub(prev[i]).abs() > 0.02 * Math.max(scale, prev[i].abs())) big = true;
            }
            if (big && depth < 14 && ks.size() < 4000) {
                double mid = kPrev > 0 ? Math.sqrt(kPrev * kTo) : kTo / 2; step(mid, depth + 1); step(kTo, depth + 1);
            } else { ks.add(kTo); st.add(r); prev = r; kPrev = kTo; }
        }
    }
    /** Branches r[branch][gainIndex]; K == null picks an automatic gain range and refines it adaptively.
     *  A transfer function with more zeros than poles has numerator-degree branches; the extra ones start at infinity (NaN at K = 0). */
    public static Locus locus(Tf t, double[] K) {
        double[] nn = Poly.trim(t.num), d = t.den; int deg = Math.max(d.length, nn.length), n = d.length - 1, nz = nn.length - 1, nb = Math.max(n, nz);
        Cplx[] poles = n > 0 ? Poly.roots(d) : new Cplx[0], zeros = nz > 0 ? Poly.roots(nn) : new Cplx[0];
        double scale = 1.0; for (Cplx c : poles) scale = Math.max(scale, c.abs()); for (Cplx c : zeros) scale = Math.max(scale, c.abs());
        Locus L = new Locus();
        if (nb == 0) { L.k = K != null ? K : new double[]{0}; L.r = new Cplx[0][L.k.length]; return L; }
        Cplx[] r0 = n > 0 ? rootsAt(t, 0, deg) : new Cplx[0]; Arrays.sort(r0, (a, b) -> a.re != b.re ? Double.compare(a.re, b.re) : Double.compare(a.im, b.im));
        Cplx[] start = new Cplx[nb]; for (int j = 0; j < nb; j++) start[j] = j < r0.length ? r0[j] : new Cplx(Double.NaN, Double.NaN);
        if (K != null) {
            L.k = K; L.r = new Cplx[nb][K.length]; Cplx[] prev = start;
            for (int j = 0; j < nb; j++) L.r[j][0] = K[0] == 0 ? start[j] : null;
            for (int i = K[0] == 0 ? 1 : 0; i < K.length; i++) { prev = match(prev, rootsPadded(t, K[i], deg, nb)); for (int j = 0; j < nb; j++) L.r[j][i] = prev[j]; }
            return L;
        }
        double k0 = nn[nn.length - 1] != 0 && d[d.length - 1] != 0 ? Math.abs(d[d.length - 1] / nn[nn.length - 1]) : 1.0;
        {   // the original fixed grid (500 log-spaced gains over six decades) is kept when it really covers the locus: it starts on the poles and ends past every escape or zero
            double kmax = Math.max(k0, 1e-3);
            for (int i = 0; i < 80; i++) {
                double mx = 0; for (Cplx c : rootsAt(t, kmax, deg)) mx = Math.max(mx, c.abs());
                if (mx > 12 * scale || kmax > 1e12) break; kmax *= 1.5;
            }
            boolean ok = nz <= n; double lo6 = kmax * 1e-6;
            if (ok) { double far = 0; for (Cplx c : rootsAt(t, lo6, deg)) far = Math.max(far, poles.length == 0 ? 0 : zeroDist(c, poles)); ok = far < 5e-2 * scale; }
            if (ok && nz == n && zeros.length > 0) { double far = 0; for (Cplx c : rootsAt(t, kmax, deg)) far = Math.max(far, zeroDist(c, zeros)); ok = far < 5e-2 * scale; }
            if (ok) {
                double[] lg = logspace(Math.log10(kmax) - 6, Math.log10(kmax), 500), KK = new double[lg.length + 1]; System.arraycopy(lg, 0, KK, 1, lg.length);
                return locus(t, KK);
            }
        }
        double khi = Math.max(k0, 1e-3);
        // upper end: roots that leave for infinity are 12 scales out, otherwise every branch has settled onto a zero
        for (int i = 0; i < 120; i++) {
            Cplx[] rr = rootsAt(t, khi, deg); double mx = 0, far = 0; boolean settled = zeros.length > 0;
            for (Cplx c : rr) { mx = Math.max(mx, c.abs()); if (zeros.length > 0) far = Math.max(far, zeroDist(c, zeros)); }
            if (nz < n) { if (mx > 12 * scale) break; } else if (settled && far < 1e-3 * scale) break;
            if (khi > 1e14) break; khi *= 1.5;
        }
        // lower end: roots sit on the poles (proper) or the extra roots are only a few scales out (improper)
        double klo = khi;
        for (int i = 0; i < 200 && klo > khi * 1e-14; i++) {
            Cplx[] rr = rootsAt(t, klo, deg); boolean done;
            if (nz > n) { double mx = 0; for (Cplx c : rr) mx = Math.max(mx, c.abs()); done = mx > 3 * scale && rr.length > 0; }
            else { double far = 0; for (Cplx c : rr) far = Math.max(far, zeroDist(c, poles)); done = poles.length == 0 || far < 1e-3 * scale; }
            if (done) break; klo /= 1.5;
        }
        if (klo >= khi) klo = khi * 1e-6;
        Walk w = new Walk(t, deg, nb, scale, start);
        double[] lg = logspace(Math.log10(klo), Math.log10(khi), 120); for (double g : lg) w.step(g, 0);
        int m = w.ks.size(); L.k = new double[m]; L.r = new Cplx[nb][m];
        for (int i = 0; i < m; i++) { L.k[i] = w.ks.get(i); for (int j = 0; j < nb; j++) L.r[j][i] = w.st.get(i)[j]; }
        return L;
    }
    public static List<Curve> locusCurves(Locus L, Named sys) {
        List<Curve> o = new ArrayList<>();
        for (int b = 0; b < L.r.length; b++) {
            double[] x = new double[L.k.length], y = new double[L.k.length]; for (int i = 0; i < x.length; i++) { x[i] = L.r[b][i].re; y[i] = L.r[b][i].im; }
            o.add(new Curve(x, y, sys.name, sys.style).meta("K", L.k).meta("branch", b));
        }
        return o;
    }
    /** rlocfind: the real gain K >= 0 whose closed-loop poles come closest to s0 (exactly -den(s0)/num(s0) when s0 is on the locus) [V], and the poles at that gain. */
    public static Object[] rlocfind(Tf t, Cplx s0) {
        Cplx k = Poly.polyval(t.den, s0).div(Poly.polyval(t.num, s0)).neg(); double kb;
        if (Double.isFinite(k.re) && Double.isFinite(k.im) && Math.abs(k.im) < 1e-6 * Math.max(1, k.abs()) && k.re >= 0) kb = k.re;
        else {
            double k0 = Double.isFinite(k.re) && Double.isFinite(k.im) && k.abs() > 0 ? k.abs() : 1.0;
            double[] grid = new double[2002], ds = new double[2002]; grid[0] = 0; int best = 0;
            for (int q = 0; q < 2001; q++) grid[q + 1] = Math.pow(10, Math.log10(k0) - 4 + 8.0 * q / 2000);
            for (int q = 0; q < grid.length; q++) { ds[q] = rlDist(t, grid[q], s0); if (ds[q] < ds[best]) best = q; }
            double a = grid[Math.max(best - 1, 0)], b = grid[Math.min(best + 1, grid.length - 1)], g = (Math.sqrt(5) - 1) / 2;
            double c = b - g * (b - a), d = a + g * (b - a), fc = rlDist(t, c, s0), fd = rlDist(t, d, s0);
            for (int it = 0; it < 120; it++) {
                if (fc < fd) { b = d; d = c; fd = fc; c = b - g * (b - a); fc = rlDist(t, c, s0); }
                else { a = c; c = d; fc = fd; d = a + g * (b - a); fd = rlDist(t, d, s0); }
            }
            double mid = (a + b) / 2; kb = rlDist(t, mid, s0) <= ds[best] ? mid : grid[best];
        }
        return new Object[]{Cplx.of(kb), Poly.roots(Poly.add(t.den, Poly.scale(t.num, kb)))};
    }
    private static double rlDist(Tf t, double k, Cplx s0) {
        Cplx[] r = Poly.roots(Poly.add(t.den, Poly.scale(t.num, k))); double m = Double.POSITIVE_INFINITY;
        for (Cplx z : r) m = Math.min(m, Math.hypot(z.re - s0.re, z.im - s0.im));
        return m;
    }
}
