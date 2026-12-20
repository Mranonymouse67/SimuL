package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import com.labscript.engine.control.*;
import com.labscript.engine.num.Cplx;
import com.labscript.engine.num.Linalg;
import com.labscript.engine.num.Poly;

/** Session S2 (sessions/S2_CONTROL.md): control-analysis functions fixed or added after comparison with the Octave Control Package.
 *  Installed last by Builtins, so a function registered here overrides an older one of the same name.
 *  Regression cases for each builtin are in engine/src/test/resources/extras_S2.txt (same format as extras.txt).
 *  Everything here is single-input single-output and continuous time (the syllabus is CO3); the algorithms are textbook ones written for this engine. */
final class PortControl {
    private final Interp in; private final Builtins b;
    PortControl(Interp in, Builtins b) { this.in = in; this.b = b; }

    private static Value[] v(Value... x) { return x; }
    private static Model modelOf(Value x) { return x instanceof LtiValue ? ((LtiValue) x).m : ControlLib.asTf(x); }

    void install() {
        inv(); get(); ssdata(); zpk(); minreal();
    }

    // ================================================================ inv (models); a numeric argument goes to the matrix inverse
    private void inv() {
        b.put("inv", (a, n) -> {
            need(a, 1, "inv");
            if (!(a[0] instanceof LtiValue)) return v(in.ops.inverse(mat(a[0], "inv")));
            return guard(() -> {
                Model m = ((LtiValue) a[0]).m;
                if (m instanceof Ss) return v(new LtiValue(SsAlg.inv((Ss) m)));
                Tf t = (Tf) m; if (t.num.length == 1 && t.num[0] == 0) throw new MError("Cannot invert a transfer function whose numerator is zero.", "inv");
                Tf r = new Tf(t.den, t.num, t.ts); r.zpk = t.zpk; return v(new LtiValue(r));
            });
        });
    }

    // ================================================================ get(sys, 'Property')
    private void get() {
        b.put("get", (a, n) -> {
            need(a, 1, "get");
            if (!(a[0] instanceof LtiValue)) throw new MError("Undefined function or method 'get' for input arguments of type '" + a[0].cls() + "'.");
            if (a.length < 2) throw new MError("Not enough input arguments.", "get");
            if (!isChar(a[1])) throw new MError("Property names must be strings.", "get");
            try { return v(ControlLib.property((LtiValue) a[0], str(a[1]))); }
            catch (MError e) { throw new MError("Invalid property name \"" + str(a[1]) + "\".", "get"); }
        });
    }

    // ================================================================ ssdata: [A,B,C,D,Ts] of a transfer function or state-space model
    private void ssdata() {
        b.put("ssdata", (a, n) -> guard(() -> {
            need(a, 1, "ssdata"); Ss s = Lti.ss(modelOf(a[0])); int ns = s.a.length;
            return v(fromRows(s.a, ns), fromRows(s.b, 1), fromRows(s.c, ns), fromRows(s.d), num(s.ts));
        }));
    }

    // ================================================================ zpk: adds zpk(k) and a clear error for cell-array (MIMO) arguments
    private void zpk() {
        b.put("zpk", (a, n) -> guard(() -> {
            need(a, 1, "zpk");
            for (Value x : a) if (x instanceof CellA) throw new MError("MIMO models (cell array arguments) are not supported in this build.", "zpk");
            if (isChar(a[0])) { Tf t = new Tf(new double[]{1, 0}, new double[]{1}); t.zpk = true; return v(new LtiValue(t)); }
            if (a[0] instanceof LtiValue) { Tf q = Lti.toTf(((LtiValue) a[0]).m); Tf t = new Tf(q.num, q.den, q.ts); t.zpk = true; return v(new LtiValue(t)); }
            if (a.length == 1) {   // zpk(k): static gain
                Mat m = mat(a[0], "zpk"); if (m.size() != 1) throw new MError("MIMO models are not supported in this build.", "zpk");
                Tf t = Tf.gain(m.re[0]); t.zpk = true; return v(new LtiValue(t));
            }
            need(a, 3, "zpk"); Cplx[] z = a[0].size() == 0 ? new Cplx[0] : cplxVec(a[0], "zpk"), p = a[1].size() == 0 ? new Cplx[0] : cplxVec(a[1], "zpk"); double k = scalar(a[2], "zpk");
            double[] nz = Poly.realFromRoots(z), dp = Poly.realFromRoots(p);
            if (nz == null || dp == null) throw new MError("Complex zeros and poles must come in conjugate pairs.", "zpk");
            if (z.length == 0) nz = new double[]{1};
            if (p.length == 0) dp = new double[]{1};
            if (z.length > p.length) throw new MError("Model must be proper (more poles than zeros is required).", "zpk");
            Tf t = new Tf(Poly.scale(nz, k), dp, modelOptions(a, 3, "zpk")); t.zpk = true; return v(new LtiValue(t));
        }));
    }

    // ================================================================ minreal: pole-zero cancellation for SISO models
    /** Cancels each zero against the nearest unused pole closer than tol (relative to max(1,|pole|)); returns the reduced model and the number of pairs removed in count[0]. */
    static Tf cancel(Tf t, double tol, int[] count) {
        count[0] = 0;
        Cplx[] z = t.num.length > 1 ? Poly.roots(t.num) : new Cplx[0], p = t.den.length > 1 ? Poly.roots(t.den) : new Cplx[0];
        boolean[] zu = new boolean[z.length], pu = new boolean[p.length]; double thr = Math.max(tol, 1e-12);
        for (int i = 0; i < z.length; i++) {
            int best = -1; double bd = Double.POSITIVE_INFINITY;
            for (int j = 0; j < p.length; j++) if (!pu[j]) { double d = z[i].sub(p[j]).abs(); if (d < bd) { bd = d; best = j; } }
            if (best >= 0 && bd <= thr * Math.max(1, p[best].abs())) { zu[i] = true; pu[best] = true; count[0]++; }
        }
        if (count[0] == 0) return t;
        Cplx[] zr = new Cplx[z.length - count[0]], pr = new Cplx[p.length - count[0]]; int a = 0, c = 0;
        for (int i = 0; i < z.length; i++) if (!zu[i]) zr[a++] = z[i];
        for (int j = 0; j < p.length; j++) if (!pu[j]) pr[c++] = p[j];
        double k = t.num[0] / t.den[0];
        double[] nz = zr.length == 0 ? new double[]{1} : Poly.realFromRoots(zr), dp = pr.length == 0 ? new double[]{1} : Poly.realFromRoots(pr);
        if (nz == null || dp == null) { count[0] = 0; return t; }
        Tf r = new Tf(Poly.scale(nz, k), dp, t.ts); r.zpk = t.zpk; return r;
    }
    private void minreal() {
        b.put("minreal", (a, n) -> guard(() -> {
            need(a, 1, "minreal");
            if (!(a[0] instanceof LtiValue)) throw new MError("Undefined function or method 'minreal' for input arguments of type '" + a[0].cls() + "'.");
            double tol = a.length > 1 && numeric(a[1]) && a[1].size() > 0 ? scalar(a[1], "minreal") : Math.sqrt(Linalg.EPS);
            boolean verbose = !(a.length > 2 && numeric(a[2]) && a[2].size() > 0 && scalar(a[2], "minreal") == 0);
            Model m = ((LtiValue) a[0]).m; int[] cnt = new int[1];
            if (m instanceof Ss && ((Ss) m).c.length != 1) throw new MError("Models with more than one output are not supported in this build.", "minreal");
            if (m instanceof Tf) {
                Tf r = cancel((Tf) m, tol, cnt); if (cnt[0] == 0) return v(a[0]);
                if (verbose) in.write(cnt[0] + (cnt[0] == 1 ? " pole-zero cancellation\n" : " pole-zero cancellations\n"));
                return v(new LtiValue(r));
            }
            Tf r = cancel(Lti.toTf(m), tol, cnt); if (cnt[0] == 0) return v(a[0]);   // [V] the state basis of R2010a's reduced model differs; the transfer function is the same
            if (verbose) in.write(cnt[0] + (cnt[0] == 1 ? " state removed.\n" : " states removed.\n"));
            Ss s = Lti.ss(r); s.ts = m.ts; return v(new LtiValue(s));
        }));
    }
}
