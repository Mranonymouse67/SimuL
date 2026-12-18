package com.labscript.engine;

import com.labscript.engine.KernelCheck.Tok;
import com.labscript.engine.control.*;
import com.labscript.engine.num.CFmt;
import com.labscript.engine.num.Cplx;
import com.labscript.engine.num.Linalg;
import com.labscript.engine.num.Poly;
import java.util.*;

/** Dispatch table for KernelCheck: maps a case name to the Java kernel call. Returns null for names not implemented yet. */
final class Kernels {
    private Kernels() {}
    // ---- JSON comparison (tolerant on numbers)
    static Object parseJson(String s) { int[] p = {0}; Object o = jv(s, p); return o; }
    private static void ws(String s, int[] p) { while (p[0] < s.length() && Character.isWhitespace(s.charAt(p[0]))) p[0]++; }
    private static Object jv(String s, int[] p) {
        ws(s, p); char c = s.charAt(p[0]);
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>(); p[0]++; ws(s, p);
            if (s.charAt(p[0]) == '}') { p[0]++; return m; }
            while (true) { ws(s, p); String k = (String) jv(s, p); ws(s, p); p[0]++; m.put(k, jv(s, p)); ws(s, p); if (s.charAt(p[0]++) == '}') return m; }
        }
        if (c == '[') {
            List<Object> l = new ArrayList<>(); p[0]++; ws(s, p);
            if (s.charAt(p[0]) == ']') { p[0]++; return l; }
            while (true) { l.add(jv(s, p)); ws(s, p); if (s.charAt(p[0]++) == ']') return l; }
        }
        if (c == '"') {
            StringBuilder b = new StringBuilder(); p[0]++;
            while (s.charAt(p[0]) != '"') {
                char ch = s.charAt(p[0]++);
                if (ch == '\\') { char n = s.charAt(p[0]++); if (n == 'u') { b.append((char) Integer.parseInt(s.substring(p[0], p[0] + 4), 16)); p[0] += 4; } else b.append(n == 'n' ? '\n' : n == 't' ? '\t' : n == 'r' ? '\r' : n); }
                else b.append(ch);
            }
            p[0]++; return b.toString();
        }
        if (s.startsWith("null", p[0])) { p[0] += 4; return null; }
        if (s.startsWith("true", p[0])) { p[0] += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p[0])) { p[0] += 5; return Boolean.FALSE; }
        int st = p[0]; while (p[0] < s.length() && "+-0123456789.eEInfinityNa".indexOf(s.charAt(p[0])) >= 0) p[0]++;
        return Double.valueOf(s.substring(st, p[0]).replace("Infinity", "Infinity").replace("NaN", "NaN"));
    }
    @SuppressWarnings("unchecked")
    private static String cmp(Object g, Object e, double rt, double at, String path) {
        if (e == null || g == null) return e == g ? null : path + ": expected " + e + " got " + g;
        if (e instanceof Double) {
            if (!(g instanceof Double)) return path + ": expected number " + e + " got " + g;
            return KernelCheck.close((Double) g, (Double) e, rt, at) ? null : path + ": expected " + e + " got " + g;
        }
        if (e instanceof Map) {
            if (!(g instanceof Map)) return path + ": expected object";
            Map<String, Object> gm = (Map<String, Object>) g, em = (Map<String, Object>) e;
            for (String k : em.keySet()) { if (!gm.containsKey(k)) return path + "." + k + ": missing"; String r = cmp(gm.get(k), em.get(k), rt, at, path + "." + k); if (r != null) return r; }
            for (String k : gm.keySet()) if (!em.containsKey(k)) return path + "." + k + ": unexpected key";
            return null;
        }
        if (e instanceof List) {
            if (!(g instanceof List)) return path + ": expected array";
            List<Object> gl = (List<Object>) g, el = (List<Object>) e; if (gl.size() != el.size()) return path + ": length expected " + el.size() + " got " + gl.size();
            for (int i = 0; i < el.size(); i++) { String r = cmp(gl.get(i), el.get(i), rt, at, path + "[" + i + "]"); if (r != null) return r; }
            return null;
        }
        return e.equals(g) ? null : path + ": expected " + e + " got " + g;
    }
    static String compareJson(String got, String exp, double rtol, double atol) {
        try { return cmp(parseJson(got), parseJson(exp), rtol, atol, "$"); } catch (RuntimeException ex) { return "bad json: " + ex + " in " + (got.length() > 120 ? got.substring(0, 120) : got); }
    }
    private static Tok json(String s) { Tok t = new Tok(); t.json = s; return t; }
    private static Session runScript(String script) {
        Session s = new Session(true, new java.io.File(".")); String o = s.run(script).out; if (o.contains("???")) throw new IllegalStateException(o); return s;
    }

    private static List<Tok> out(Tok... t) { return new ArrayList<>(Arrays.asList(t)); }
    private static Tok inf(int r, int c) { double[] v = new double[r * c]; Arrays.fill(v, Double.POSITIVE_INFINITY); return Tok.mat(r, c, v, null); }
    private static Tok col(Cplx[] v) { Tok t = Tok.crow(v); t.r = v.length; t.c = 1; return t; }

    static List<Tok> run(String name, List<Tok> in) {
        switch (name) {
            case "inv": { double[][] r = Linalg.inv(in.get(0).m()); return out(r == null ? inf(in.get(0).r, in.get(0).c) : Tok.of(r)); }
            case "det": return out(Tok.num(Linalg.det(in.get(0).m())));
            case "norm": {
                double[][] a = in.get(0).m(); double p = in.get(1).d();
                return out(Tok.num(p == 1 ? Linalg.norm1(a) : p == 2 ? Linalg.norm2(a) : p == Double.POSITIVE_INFINITY ? Linalg.normInf(a) : Linalg.normFro(a)));
            }
            case "rank": return out(Tok.num(Linalg.rank(in.get(0).m())));
            case "rcond": return out(Tok.num(Linalg.rcond(in.get(0).m())));
            case "eig": { Linalg.Eig e = Linalg.eig(in.get(0).m(), false); return out(Tok.mat(1, e.re.length, e.re, e.im)); }
            case "eigvec_residual": {
                double[][] a = in.get(0).m(); Linalg.Eig e = Linalg.eig(a, true); int n = a.length; double worst = 0;
                for (int k = 0; k < n; k++) for (int i = 0; i < n; i++) {
                    double sr = 0, si = 0;
                    for (int j = 0; j < n; j++) { sr += a[i][j] * e.vecRe[j][k]; si += a[i][j] * e.vecIm[j][k]; }
                    double lr = e.re[k] * e.vecRe[i][k] - e.im[k] * e.vecIm[i][k], li = e.re[k] * e.vecIm[i][k] + e.im[k] * e.vecRe[i][k];
                    worst = Math.max(worst, Math.hypot(sr - lr, si - li));
                }
                return out(Tok.num(worst));
            }
            case "expm": return out(Tok.of(Linalg.expm(in.get(0).m())));
            case "charpoly": return out(Tok.row(Linalg.charpoly(in.get(0).m())));
            case "solve": { double[][] r = Linalg.solve(in.get(0).m(), in.get(1).m()); return out(r == null ? inf(in.get(0).r, in.get(1).c) : Tok.of(r)); }
            case "lstsq": return out(Tok.of(Linalg.lstsq(in.get(0).m(), in.get(1).m())));
            case "svd_values": return out(Tok.row(Linalg.singularValues(in.get(0).m())));
            case "kron": return out(Tok.of(Linalg.kron(in.get(0).m(), in.get(1).m())));
            case "roots": return out(Tok.crow(Poly.roots(in.get(0).v())));
            case "poly": return out(Tok.row(Poly.realFromRoots(in.get(0).cv())));
            case "poly_roots": return out(Tok.row(Poly.realFromRoots(in.get(0).cv())));
            case "conv": return out(Tok.row(Poly.conv(in.get(0).v(), in.get(1).v())));
            case "deconv": {
                double[] b = in.get(0).v(); double[][] qr = Poly.polydiv(b, in.get(1).v()); return out(Tok.row(qr[0]), Tok.row(Poly.pad(qr[1], b.length)));
            }
            case "polyval": {
                double[] p = in.get(0).v(); Tok x = in.get(1); Cplx[] y = new Cplx[x.re.length];
                for (int i = 0; i < y.length; i++) y[i] = Poly.polyval(p, new Cplx(x.re[i], x.im == null ? 0 : x.im[i]));
                return out(Tok.crow(y));
            }
            case "polyfit": return out(Tok.row(Poly.polyfit(in.get(0).v(), in.get(1).v(), in.get(2).n())));
            case "polyder": return out(Tok.row(Poly.polyder(in.get(0).v())));
            case "polyint": return out(Tok.row(Poly.polyint(in.get(0).v())));
            case "cfmt_g": return out(Tok.str(CFmt.g(in.get(0).re[0], (int) in.get(0).re[1])));
            case "cfmt_e": return out(Tok.str(CFmt.e(in.get(0).re[0], (int) in.get(0).re[1])));
            default: return control(name, in);
        }
    }

    private static Tf tf(List<Tok> in, int i) { return new Tf(in.get(i).v(), in.get(i + 1).v()); }
    private static List<Named> one(Tf t) { List<Named> l = new ArrayList<>(); l.add(new Named(t, "sys", null)); return l; }
    private static Tok mat(double[][] m) { return Tok.of(m); }
    private static Tok cmat(Cplx[][] r) {
        int n = r.length, k = n == 0 ? 0 : r[0].length; double[] re = new double[n * k], im = new double[n * k];
        for (int i = 0; i < n; i++) for (int j = 0; j < k; j++) { re[i * k + j] = r[i][j].re; im[i * k + j] = r[i][j].im; }
        return Tok.mat(n, k, re, im);
    }
    private static Tok tfOut(Tf t) { return Tok.row(t.num); }

    static List<Tok> control(String name, List<Tok> in) {
        switch (name) {
            case "tf2ss": { double[][][] r = Lti.tf2ss(in.get(0).v(), in.get(1).v()); return out(mat(r[0]), mat(r[1]), mat(r[2]), mat(r[3])); }
            case "ss2tf": { double[][] r = Lti.ss2tf(in.get(0).m(), in.get(1).m(), in.get(2).m(), in.get(3).m()); return out(Tok.row(Poly.pad(r[0], r[1].length)), Tok.row(r[1])); }
            case "tf_display": return out(Tok.str(tf(in, 0).display()));
            case "polystr": return out(Tok.str(Tf.polystr(in.get(0).v(), "s")));
            case "ss_display": return out(Tok.str(new Ss(in.get(0).m(), in.get(1).m(), in.get(2).m(), in.get(3).m(), 0).display()));
            case "autoT": return out(Tok.row(Responses.autoT(one(tf(in, 0)))));
            case "resp_step": case "resp_impulse": {
                Responses.TimeResult r = Responses.respond(name.equals("resp_step") ? "step" : "impulse", tf(in, 0), in.get(2).v()); return out(Tok.row(r.y), mat(r.x));
            }
            case "resp_lsim": return out(Tok.row(Responses.lsim(tf(in, 0), in.get(2).v(), in.get(3).v(), null).y));
            case "autoW": return out(Tok.row(Responses.autoW(tf(in, 0))));
            case "freqresp": return out(Tok.crow(Responses.freqresp(tf(in, 0), in.get(2).v())));
            case "bode_phase": {
                Cplx[] h = Responses.freqresp(tf(in, 0), in.get(2).v()); double[] m = new double[h.length]; for (int i = 0; i < m.length; i++) m[i] = h[i].abs();
                return out(Tok.row(m), Tok.row(Responses.unwrapDeg(h)));
            }
            case "margins": return out(Tok.row(Responses.margins(tf(in, 0))));
            case "locus": { Responses.Locus L = Responses.locus(tf(in, 0), null); return out(cmat(L.r), Tok.row(L.k)); }
            case "pole": return out(Tok.crow(Lti.pole(tf(in, 0))));
            case "dcgain": return out(Tok.num(Lti.dcgain(tf(in, 0))));
            case "damp_text": return out(Tok.str(Lti.dampText(tf(in, 0))));
            case "rlocfind": {
                Object[] r = Responses.rlocfind(tf(in, 0), new Cplx(in.get(2).re[0], in.get(2).im[0])); Cplx k = (Cplx) r[0];
                return out(Tok.mat(1, 1, new double[]{k.re}, new double[]{k.im}), Tok.crow((Cplx[]) r[1]));
            }
            case "tf_binop": {
                Tf a = new Tf(in.get(1).v(), in.get(2).v()), b = new Tf(in.get(3).v(), in.get(4).v()); Tf r = Lti.binop(in.get(0).s.charAt(0), a, b);
                return out(Tok.row(r.num), Tok.row(r.den));
            }
            case "tf_pow": { Tf r = Lti.power(new Tf(in.get(0).v(), in.get(1).v()), in.get(2).n()); return out(Tok.row(r.num), Tok.row(r.den)); }
            case "tf_feedback": {
                Tf r = Lti.feedback(new Tf(in.get(0).v(), in.get(1).v()), new Tf(in.get(2).v(), in.get(3).v()), in.get(4).d()); return out(Tok.row(r.num), Tok.row(r.den));
            }
            case "ctrb": return out(mat(Lti.ctrb(in.get(0).m(), in.get(1).m())));
            case "obsv": return out(mat(Lti.obsv(in.get(0).m(), in.get(1).m())));
            case "acker": return out(Tok.row(Lti.acker(in.get(0).m(), in.get(1).m(), in.get(2).cv())));
            default: return plotKernels(name, in);
        }
    }

    static List<Tok> plotKernels(String name, List<Tok> in) {
        switch (name) {
            case "scene": { Session s = runScript(in.get(0).s); return out(json(s.scene((int) in.get(1).re[0]))); }
            case "tip": { Session s = runScript(in.get(0).s); double[] q = in.get(1).re; return out(json(s.tip((int) q[0], (int) q[1], (int) q[2], q[3], q[4]))); }
            case "chars": { Session s = runScript(in.get(0).s); double[] q = in.get(1).re; return out(json(s.characteristics((int) q[0], (int) q[1], (int) q[2], in.get(2).s))); }
            case "ode45_-y": case "ode45_osc": case "ode45_multi": case "ode45_vdp": case "ode45_stiffish": case "ode45_opts": return ode(name, in);
            default: return null;
        }
    }
    static List<Tok> ode(String name, List<Tok> in) {
        double[] ts = in.get(0).v(), y0 = in.get(1).v(); com.labscript.engine.ode.Ode45.Rhs f; com.labscript.engine.ode.Ode45.Options o = new com.labscript.engine.ode.Ode45.Options();
        switch (name) {
            case "ode45_osc": f = (t, y) -> new double[]{y[1], -y[0]}; break;
            case "ode45_vdp": f = (t, y) -> new double[]{y[1], 2 * (1 - y[0] * y[0]) * y[1] - y[0]}; break;
            case "ode45_stiffish": f = (t, y) -> new double[]{-5 * y[0] + Math.sin(t)}; break;
            default: f = (t, y) -> new double[]{-y[0]};
        }
        if (name.equals("ode45_opts")) { o.rtol = 1e-6; o.atol = 1e-9; o.hmax = 0.05; o.refine = 1; }
        com.labscript.engine.ode.Ode45.Result r = com.labscript.engine.ode.Ode45.solve(f, ts, y0, o); return out(Tok.row(r.t), Tok.of(r.y));
    }
}
