package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.Value;
import com.labscript.engine.control.*;
import com.labscript.engine.num.Cplx;
import com.labscript.engine.num.Linalg;
import com.labscript.engine.num.Poly;
import com.labscript.engine.plot.Curve;
import com.labscript.engine.plot.Plotter.PlotArg;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;
import java.util.function.DoubleUnaryOperator;

/** Lab-driven additions: degree trig, squeeze, expm, svd/cond, place, initial, stepinfo, bandwidth, allmargin, ord2, nichols/ngrid,
 *  fzero, unique/ismember, inline, stairs/stem, cumtrapz. Registered into Builtins by install(). */
final class ExtraLib {
    private final Interp in; private final Builtins b;
    ExtraLib(Interp in, Builtins b) { this.in = in; this.b = b; }
    private static Value[] v(Value... x) { return x; }

    void install() { elementary(); linear(); design(); analysis(); plots(); utilities(); arrayTools(); }


    // ================================================================ magic, cell2mat, bsxfun
    private static int[][] magicSquare(int n) {
        int[][] m = new int[n][n];
        if (n == 1) { m[0][0] = 1; return m; }
        if (n == 2) { return new int[][]{{4, 3}, {1, 2}}; }
        if (n % 2 == 1) {
            for (int k = 0; k < n * n; k++) {
                int shift = k / n, c = Math.floorMod(k + 1 - shift + (n - 3) / 2, n), r = Math.floorMod(n * n - k + 2 * shift, n);
                m[r][c] = k + 1;
            }
        } else if (n % 4 == 0) {
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) m[i][j] = i * n + j + 1;
            for (int blk = 0; blk < 2; blk++) {
                List<Integer> idx = new ArrayList<>();
                for (int i = blk; i < n; i += 4) idx.add(i);
                for (int i = 3 - blk; i < n; i += 4) idx.add(i);
                for (int i : idx) for (int j : idx) m[i][j] = n * n + 1 - m[i][j];
            }
        } else {
            int p = n / 2, k = (n - 2) / 4; int[][] q = magicSquare(p); int pp = p * p;
            for (int i = 0; i < p; i++) for (int j = 0; j < p; j++) {
                m[i][j] = q[i][j]; m[i][j + p] = q[i][j] + 2 * pp; m[i + p][j] = q[i][j] + 3 * pp; m[i + p][j + p] = q[i][j] + pp;
            }
            List<Integer> cols = new ArrayList<>();
            for (int j = 0; j < k; j++) cols.add(j);
            for (int j = n - k + 1; j < n; j++) cols.add(j);
            for (int i = 0; i < p; i++) for (int j : cols) { int t = m[i][j]; m[i][j] = m[i + p][j]; m[i + p][j] = t; }
            for (int j : new int[]{0, k}) { int t = m[k][j]; m[k][j] = m[k + p][j]; m[k + p][j] = t; }
        }
        return m;
    }
    private static Mat expandTo(Mat x, int r, int c) {
        Mat o = new Mat(r, c); o.type = x.type; if (x.im != null) o.im = new double[o.size()];
        for (int j = 0; j < c; j++) for (int i = 0; i < r; i++) {
            int src = (x.c == 1 ? 0 : j) * x.r + (x.r == 1 ? 0 : i);
            o.re[j * r + i] = x.re[src]; if (x.im != null) o.im[j * r + i] = x.im[src];
        }
        return o;
    }
    private void arrayTools() {
        b.put("magic", (a, n) -> {
            need(a, 1, "magic"); int k = (int) Math.floor(scalar(a[0], "magic"));
            if (k < 1) return v(Mat.empty());
            int[][] m = magicSquare(k); Mat o = new Mat(k, k);
            for (int i = 0; i < k; i++) for (int j = 0; j < k; j++) o.re[j * k + i] = m[i][j];
            return v(o);
        });
        b.put("cell2mat", (a, n) -> {
            need(a, 1, "cell2mat");
            if (!(a[0] instanceof CellA)) throw new MError("Input argument must be a cell array.", "cell2mat");
            CellA c = (CellA) a[0]; if (c.size() == 0) return v(Mat.empty());
            for (Value e : c.v) if (!(e instanceof Mat)) throw new MError("All contents of the input cell array must be of the same data type.", "cell2mat");
            List<Value> rowsOut = new ArrayList<>();
            for (int i = 0; i < c.r; i++) {
                List<Value> items = new ArrayList<>();
                for (int j = 0; j < c.c; j++) items.add(c.v[j * c.r + i]);
                rowsOut.add(Ops.cat(items, true));
            }
            return v(rowsOut.size() == 1 ? rowsOut.get(0) : Ops.cat(rowsOut, false));
        });
        b.put("bsxfun", (a, n) -> {
            need(a, 3, "bsxfun");
            FH f = a[0] instanceof FH ? (FH) a[0] : new FH(str(a[0]), null, null, null, str(a[0]));
            Mat x = mat(a[1], "bsxfun"), y = mat(a[2], "bsxfun");
            if ((x.r != y.r && x.r != 1 && y.r != 1) || (x.c != y.c && x.c != 1 && y.c != 1))
                throw new MError("Non-singleton dimensions of the two input arrays must match each other.", "bsxfun");
            int r = x.r == 1 ? y.r : x.r, c = x.c == 1 ? y.c : x.c;
            return in.callHandle(f, new Value[]{expandTo(x, r, c), expandTo(y, r, c)}, 1);
        });
    }

    // ================================================================ elementary
    private void map1(String name, DoubleUnaryOperator f) {
        b.put(name, (a, n) -> {
            need(a, 1, name); Mat x = mat(a[0], name);
            if (x.im != null) throw new MError("Complex input to '" + name + "' is not supported in this build.", name);
            Mat o = new Mat(x.r, x.c); for (int i = 0; i < o.size(); i++) o.re[i] = f.applyAsDouble(x.re[i]);
            return v(o);
        });
    }
    private static double mod360(double x) { double r = x % 360.0; return r < 0 ? r + 360.0 : r; }
    private void elementary() {
        map1("sind", x -> { double r = mod360(x); return r % 180.0 == 0 ? 0.0 : Math.sin(Math.toRadians(r)); });
        map1("cosd", x -> { double r = mod360(x); return (r - 90.0) % 180.0 == 0 ? 0.0 : Math.cos(Math.toRadians(r)); });
        map1("tand", x -> { double r = mod360(x); if (r % 180.0 == 0) return 0.0; if ((r - 90.0) % 180.0 == 0) return r == 90.0 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY; return Math.tan(Math.toRadians(r)); });
        map1("asind", x -> { if (Math.abs(x) > 1) throw new MError("Complex results from 'asind' are not supported in this build.", "asind"); return Math.toDegrees(Math.asin(x)); });
        map1("acosd", x -> { if (Math.abs(x) > 1) throw new MError("Complex results from 'acosd' are not supported in this build.", "acosd"); return Math.toDegrees(Math.acos(x)); });
        map1("atand", x -> Math.toDegrees(Math.atan(x)));
        map1("sec", x -> 1 / Math.cos(x)); map1("csc", x -> 1 / Math.sin(x)); map1("cot", x -> 1 / Math.tan(x));
        map1("asinh", x -> Math.log(x + Math.sqrt(x * x + 1)));
        map1("acosh", x -> { if (x < 1) throw new MError("Complex results from 'acosh' are not supported in this build.", "acosh"); return Math.log(x + Math.sqrt(x * x - 1)); });
        map1("atanh", x -> { if (Math.abs(x) > 1) throw new MError("Complex results from 'atanh' are not supported in this build.", "atanh"); return 0.5 * Math.log((1 + x) / (1 - x)); });
        b.put("squeeze", (a, n) -> { need(a, 1, "squeeze"); return v(a[0]); });   // arrays are 2-D in this build, so squeeze is the identity
    }

    // ================================================================ linear algebra
    private void linear() {
        b.put("expm", (a, n) -> guard(() -> {
            need(a, 1, "expm"); Mat x = mat(a[0], "expm");
            if (x.im != null) throw new MError("Complex input to 'expm' is not supported in this build.", "expm");
            if (x.r != x.c) throw new MError("Matrix must be square.", "expm");
            return v(fromRows(Linalg.expm(rows(x, "expm")), x.c));
        }));
        b.put("svd", (a, n) -> guard(() -> {
            need(a, 1, "svd"); Mat x = mat(a[0], "svd");
            if (x.im != null) throw new MError("Complex input to 'svd' is not supported in this build.", "svd");
            if (n > 1) throw new MError("Only singular values are available from 'svd' in this build.", "svd");
            double[] s = Linalg.singularValues(rows(x, "svd")); Mat o = col(s); return v(o);
        }));
        b.put("cond", (a, n) -> guard(() -> {
            need(a, 1, "cond"); Mat x = mat(a[0], "cond");
            if (x.im != null) throw new MError("Complex input to 'cond' is not supported in this build.", "cond");
            double[] s = Linalg.singularValues(rows(x, "cond")); if (s.length == 0) return v(num(0));
            return v(num(s[s.length - 1] == 0 ? Double.POSITIVE_INFINITY : s[0] / s[s.length - 1]));
        }));
    }

    // ================================================================ design / models
    private void design() {
        b.put("place", (a, n) -> guard(() -> {
            need(a, 3, "place"); double[][] A = rows(a[0], "place"), B = rows(a[1], "place"); Cplx[] p = cplxVec(a[2], "place");
            if (A.length != Linalg.cols(A)) throw new MError("A must be a square matrix.", "place");
            if (B.length != A.length) throw new MError("A and B must have the same number of rows.", "place");
            if (B[0].length != 1) throw new MError("Only single-input systems are supported by 'place' in this build.", "place");
            if (p.length != A.length) throw new MError("The number of poles must equal the number of states.", "place");
            for (int i = 0; i < p.length; i++) for (int j = i + 1; j < p.length; j++)
                if (Math.abs(p[i].re - p[j].re) < 1e-9 * Math.max(1, Math.abs(p[i].re)) && Math.abs(p[i].im - p[j].im) < 1e-9 * Math.max(1, Math.abs(p[i].re)))
                    throw new MError("Can't place eigenvalues there.", "place");
            if (Linalg.rank(Lti.ctrb(A, B)) < A.length) throw new MError("Can't place eigenvalues there.", "place");
            return v(row(Lti.acker(A, B, p)));
        }));
        b.put("zpk", (a, n) -> guard(() -> {
            need(a, 1, "zpk");
            if (isChar(a[0])) { Tf t = new Tf(new double[]{1, 0}, new double[]{1}); t.zpk = true; return v(new LtiValue(t)); }
            if (a[0] instanceof LtiValue) { Tf q = Lti.toTf(((LtiValue) a[0]).m); Tf t = new Tf(q.num, q.den, q.ts); t.zpk = true; return v(new LtiValue(t)); }
            need(a, 3, "zpk"); Cplx[] z = a[0].size() == 0 ? new Cplx[0] : cplxVec(a[0], "zpk"), p = a[1].size() == 0 ? new Cplx[0] : cplxVec(a[1], "zpk"); double k = scalar(a[2], "zpk");
            double[] nz = Poly.realFromRoots(z), dp = Poly.realFromRoots(p);
            if (nz == null || dp == null) throw new MError("Complex zeros and poles must come in conjugate pairs.", "zpk");
            if (z.length == 0) nz = new double[]{1};
            if (p.length == 0) dp = new double[]{1};
            if (z.length > p.length) throw new MError("Model must be proper (more poles than zeros is required).", "zpk");
            Tf t = new Tf(Poly.scale(nz, k), dp, modelOptions(a, 3, "zpk")); t.zpk = true; return v(new LtiValue(t));
        }));
        b.put("zpkdata", (a, n) -> guard(() -> {
            need(a, 1, "zpkdata"); Tf t = ControlLib.asTf(a[0]); Mat z = t.num.length > 1 ? cplxCol(Lti.zero(t)) : new Mat(0, 1), p = t.den.length > 1 ? cplxCol(Lti.pole(t)) : new Mat(0, 1);
            double k = Poly.trim(t.num).length == 0 ? 0 : t.num[0] / t.den[0];
            return v(z, p, num(k));
        }));
        b.put("lqr", (a, n) -> guard(() -> {
            need(a, a.length > 0 && a[0] instanceof LtiValue ? 3 : 4, "lqr"); double[][] A, B, Q, R;
            if (a[0] instanceof LtiValue) {
                Model m = ((LtiValue) a[0]).m; if (!(m instanceof Ss)) throw new MError("The \"lqr\" command is only applicable to state-space models.", "lqr");
                A = ((Ss) m).a; B = ((Ss) m).b; Q = rows(a[1], "lqr"); R = rows(a[2], "lqr");
            } else { A = rows(a[0], "lqr"); B = rows(a[1], "lqr"); Q = rows(a[2], "lqr"); R = rows(a[3], "lqr"); }
            int ns = A.length; if (B.length != ns || B[0].length != 1 || R.length != 1) throw new MError("Only single-input systems are supported by 'lqr' in this build.", "lqr");
            if (Q.length != ns || Linalg.cols(Q) != ns) throw new MError("Q must be a square matrix with as many rows as A.", "lqr");
            double r = R[0][0]; if (!(r > 0)) throw new MError("R must be positive definite.", "lqr");
            double[][] BRB = Linalg.scale(Linalg.mul(B, Linalg.transpose(B)), 1 / r), H = new double[2 * ns][2 * ns];
            double[][] At = Linalg.transpose(A);
            for (int i = 0; i < ns; i++) for (int j = 0; j < ns; j++) { H[i][j] = A[i][j]; H[i][ns + j] = -BRB[i][j]; H[ns + i][j] = -Q[i][j]; H[ns + i][ns + j] = -At[i][j]; }
            Linalg.Eig e = Linalg.eig(H, true); int[] stab = new int[ns]; int c = 0;
            for (int j = 0; j < 2 * ns && c < ns; j++) if (e.re[j] < 0) stab[c++] = j;
            if (c != ns) throw new MError("The Hamiltonian matrix has no stabilizing solution: check that (A,B) is stabilizable and (Q,A) is detectable.", "lqr");
            Mat x1 = new Mat(ns, ns), x2 = new Mat(ns, ns); x1.im = new double[ns * ns]; x2.im = new double[ns * ns];
            for (int j = 0; j < ns; j++) for (int i = 0; i < ns; i++) {
                x1.re[j * ns + i] = e.vecRe[i][stab[j]]; x1.im[j * ns + i] = e.vecIm[i][stab[j]]; x2.re[j * ns + i] = e.vecRe[ns + i][stab[j]]; x2.im[j * ns + i] = e.vecIm[ns + i][stab[j]];
            }
            Mat pt = in.ops.solve(Ops.transpose(x1, false), Ops.transpose(x2, false)), pm = Ops.transpose(pt, false);   // P = X2 * inv(X1)
            double[][] P = new double[ns][ns]; for (int i = 0; i < ns; i++) for (int j = 0; j < ns; j++) P[i][j] = pm.re[j * ns + i];
            for (int i = 0; i < ns; i++) for (int j = i + 1; j < ns; j++) { double q = 0.5 * (P[i][j] + P[j][i]); P[i][j] = P[j][i] = q; }
            double[][] K = Linalg.scale(Linalg.mul(Linalg.transpose(B), P), 1 / r);
            double[][] Acl = Linalg.add(A, Linalg.mul(B, K), -1.0); Linalg.Eig ec = Linalg.eig(Acl, false); Cplx[] ev = new Cplx[ns]; for (int i = 0; i < ns; i++) ev[i] = new Cplx(ec.re[i], ec.im[i]);
            return v(fromRows(K, ns), fromRows(P, ns), cplxCol(ev));
        }));
        b.put("ord2", (a, n) -> guard(() -> {
            need(a, 2, "ord2"); double wn = scalar(a[0], "ord2"), z = scalar(a[1], "ord2");
            if (n > 2) throw new MError("Only the [num,den] form of 'ord2' is available in this build.", "ord2");
            return v(row(new double[]{wn * wn}), row(new double[]{1, 2 * z * wn, wn * wn}));
        }));
    }

    // ================================================================ analysis
    private static boolean stable(Tf t) {
        if (t.den.length <= 1) return true;
        for (Cplx p : Poly.roots(t.den)) if (p.re >= 0) return false;
        return true;
    }
    private static double[] fineGrid(Named s) {
        List<Named> l = new ArrayList<>(); l.add(s); double[] base = Responses.autoT(l);
        int N = Math.min((base.length - 1) * 5 + 1, 40001); return Responses.linspace(0, base[base.length - 1], Math.max(N, 2));
    }
    private static double crossTime(double[] t, double[] y, double lv) {
        for (int i = 0; i < y.length; i++) if (y[i] >= lv) { if (i == 0) return t[0]; return t[i - 1] + (lv - y[i - 1]) * (t[i] - t[i - 1]) / (y[i] - y[i - 1]); }
        return Double.NaN;
    }
    private static Mat sc(double x) { return Mat.of(x); }

    private void analysis() {
        b.put("initial", (a, n) -> guard(() -> {
            need(a, 2, "initial"); Model m; double[] x0; List<Value> rest;
            if (a[0] instanceof LtiValue) {
                m = ((LtiValue) a[0]).m;
                if (!(m instanceof Ss)) throw new MError("The \"initial\" command is only applicable to state-space models.", "initial");
                x0 = vec(a[1], "initial"); rest = tail(a, 2);
            } else { need(a, 5, "initial"); m = new Ss(rows(a[0], "initial"), rows(a[1], "initial"), rows(a[2], "initial"), rows(a[3], "initial"), 0); x0 = vec(a[4], "initial"); rest = tail(a, 5); }
            int ns = ((Ss) m).a.length; if (x0.length != ns) throw new MError("X0 must be a vector of length equal to the number of states.", "initial");
            String nm = a[0] instanceof LtiValue && in.argNames.length > 0 && !in.argNames[0].isEmpty() ? in.argNames[0] : "sys";
            double[] spec = null; for (int i = rest.size() - 1; i >= 0; i--) if (numeric(rest.get(i)) && rest.get(i).size() >= 1) { spec = vec(rest.get(i), "initial"); break; }
            Named s = new Named(m, nm, null); List<Named> l = new ArrayList<>(); l.add(s); double[] t = Responses.tgrid(l, spec);
            Responses.TimeResult r = Responses.lsim(m, new double[t.length], t, x0);
            if (n == 0) { List<Curve> cs = new ArrayList<>(); cs.add(new Curve(t, r.y, nm, null)); in.plot.ltiPlot("initial", cs, null, null, null); return new Value[0]; }
            return v(col(r.y), col(t), fromRows(r.x, ns));
        }));

        b.put("stepinfo", (a, n) -> guard(() -> {
            need(a, 1, "stepinfo");
            // stepinfo(y, t) and stepinfo(y, t, yfinal) work on a response the script already has
            boolean data = numeric(a[0]) && a.length >= 2 && numeric(a[1]);
            if (!data && !(a[0] instanceof LtiValue)) throw new MError("Undefined function or method 'stepinfo' for input arguments of type '" + a[0].cls() + "'.");
            int first = 1; double[] dy = null, dt = null; double dyf = 0;
            if (data) {
                dy = vec(a[0], "stepinfo"); dt = vec(a[1], "stepinfo"); first = 2;
                if (dy.length != dt.length || dy.length < 2) throw new MError("Y and T must be vectors of the same length (at least 2).", "stepinfo");
                if (a.length > 2 && numeric(a[2])) { dyf = scalar(a[2], "stepinfo"); first = 3; } else dyf = dy[dy.length - 1];
            }
            double settle = 0.02, lo = 0.1, hi = 0.9;
            for (int i = first; i + 1 < a.length; i += 2) {
                String k = str(a[i]).toLowerCase();
                if (k.equals("settlingtimethreshold")) settle = scalar(a[i + 1], "stepinfo");
                else if (k.equals("risetimelimits")) { double[] r = vec(a[i + 1], "stepinfo"); lo = r[0]; hi = r[1]; }
                else throw new MError("Unknown property '" + str(a[i]) + "'.", "stepinfo");
            }
            double[] t, y; double yf; boolean ok;
            if (data) { t = dt; y = dy; yf = dyf; ok = yf != 0 && !Double.isNaN(yf) && !Double.isInfinite(yf); }
            else {
                Model m = ((LtiValue) a[0]).m; Tf tf = Lti.toTf(m); Named s = new Named(m, "sys", null);
                t = fineGrid(s); y = Responses.respond("step", m, t).y;
                yf = Lti.dcgain(tf); ok = stable(tf) && !Double.isNaN(yf) && !Double.isInfinite(yf) && yf != 0;
            }
            double rise = Double.NaN, ts = Double.NaN, smin = Double.NaN, smax = Double.NaN, os = Double.NaN, us = Double.NaN, pk = Double.NaN, tp = Double.NaN;
            int kp = 0; for (int i = 1; i < y.length; i++) if (Math.abs(y[i]) > Math.abs(y[kp])) kp = i;
            pk = Math.abs(y[kp]); tp = t[kp];
            if (ok) {
                double sg = Math.signum(yf), af = Math.abs(yf); double[] z = new double[y.length]; for (int i = 0; i < z.length; i++) z[i] = sg * y[i];
                double t1 = crossTime(t, z, lo * af), t2 = crossTime(t, z, hi * af); rise = t2 - t1;
                int last = -1; for (int i = 0; i < z.length; i++) if (Math.abs(z[i] - af) > settle * af) last = i;
                ts = last < 0 ? 0.0 : t[Math.min(last + 1, t.length - 1)];
                int i90 = 0; for (int i = 0; i < z.length; i++) if (z[i] >= hi * af) { i90 = i; break; }
                smin = Double.POSITIVE_INFINITY; smax = Double.NEGATIVE_INFINITY;
                for (int i = i90; i < z.length; i++) { smin = Math.min(smin, z[i]); smax = Math.max(smax, z[i]); }
                smin *= sg; smax *= sg; if (sg < 0) { double q = smin; smin = smax; smax = q; }
                double zmax = Double.NEGATIVE_INFINITY, zmin = Double.POSITIVE_INFINITY; for (double q : z) { zmax = Math.max(zmax, q); zmin = Math.min(zmin, q); }
                os = Math.max(0, 100 * (zmax - af) / af); us = Math.max(0, -100 * zmin / af);
            }
            Struct st = new Struct();
            st.f.put("RiseTime", sc(rise)); st.f.put("SettlingTime", sc(ts)); st.f.put("SettlingMin", sc(smin)); st.f.put("SettlingMax", sc(smax));
            st.f.put("Overshoot", sc(os)); st.f.put("Undershoot", sc(us)); st.f.put("Peak", sc(pk)); st.f.put("PeakTime", sc(tp));
            return v(st);
        }));

        b.put("bandwidth", (a, n) -> guard(() -> {
            need(a, 1, "bandwidth"); Tf t = a[0] instanceof LtiValue ? Lti.toTf(((LtiValue) a[0]).m) : null;
            if (t == null) throw new MError("Undefined function or method 'bandwidth' for input arguments of type '" + a[0].cls() + "'.");
            double drop = a.length > 1 ? scalar(a[1], "bandwidth") : -3.0, dc = Math.abs(Lti.dcgain(t));
            if (Double.isNaN(dc) || Double.isInfinite(dc) || dc == 0) return v(num(Double.NaN));
            double target = dc * Math.pow(10, drop / 20), lo0 = 0, hi0 = 0;
            double[] w0 = Responses.autoW(t); double[] w = Responses.logspace(Math.log10(w0[0]) - 1, Math.log10(w0[w0.length - 1]) + 2, 4000);
            Cplx[] h = Responses.freqresp(t, w); int k = -1;
            for (int i = 0; i < w.length; i++) if (h[i].abs() <= target) { k = i; break; }
            if (k < 0) return v(num(Double.POSITIVE_INFINITY));
            if (k == 0) return v(num(w[0]));
            lo0 = w[k - 1]; hi0 = w[k];
            for (int it = 0; it < 200; it++) { double mid = Math.sqrt(lo0 * hi0); if (Responses.freqresp(t, new double[]{mid})[0].abs() > target) lo0 = mid; else hi0 = mid; }
            return v(num(Math.sqrt(lo0 * hi0)));
        }));

        b.put("allmargin", (a, n) -> guard(() -> {
            need(a, 1, "allmargin"); Tf t = a[0] instanceof LtiValue ? Lti.toTf(((LtiValue) a[0]).m) : null;
            if (t == null) throw new MError("Undefined function or method 'allmargin' for input arguments of type '" + a[0].cls() + "'.");
            double[][] r = Responses.allMargins(t); double[] dm = new double[r[2].length];
            for (int i = 0; i < dm.length; i++) dm[i] = (r[2][i] < 0 ? r[2][i] + 360.0 : r[2][i]) * Math.PI / 180.0 / r[3][i];
            Struct st = new Struct();
            st.f.put("GainMargin", colOrEmpty(r[0])); st.f.put("GMFrequency", colOrEmpty(r[1])); st.f.put("PhaseMargin", colOrEmpty(r[2])); st.f.put("PMFrequency", colOrEmpty(r[3]));
            st.f.put("DelayMargin", colOrEmpty(dm)); st.f.put("DMFrequency", colOrEmpty(r[3]));
            boolean cl = true; Tf c = Lti.feedback(t, Tf.gain(1), -1.0); cl = stable(c);
            st.f.put("Stable", Mat.bool(cl)); return v(st);
        }));
    }
    private static Mat colOrEmpty(double[] x) { return x.length == 0 ? new Mat(0, 1) : col(x); }

    // ================================================================ plots: nichols, ngrid, stairs, stem
    private void plots() {
        b.put("nichols", (a, n) -> guard(() -> {
            need(a, 1, "nichols");
            if (!(a[0] instanceof LtiValue)) throw new MError("Undefined function or method 'nichols' for input arguments of type '" + a[0].cls() + "'.");
            List<Named> systems = new ArrayList<>(); int i = 0;
            while (i < a.length && a[i] instanceof LtiValue) {
                String nm = i < in.argNames.length && !in.argNames[i].isEmpty() ? in.argNames[i] : "sys"; Model m = ((LtiValue) a[i]).m; String sty = null; i++;
                if (i < a.length && isChar(a[i])) { sty = str(a[i]); i++; }
                systems.add(new Named(m, nm, sty));
            }
            double[] w = null; for (; i < a.length; i++) if (numeric(a[i]) && a[i].size() >= 1) { w = vec(a[i], "nichols"); break; }
            if (w == null) w = Responses.autoW(Lti.toTf(systems.get(0).model));
            List<Curve> cs = new ArrayList<>();
            for (Named s : systems) {
                Cplx[] h = Responses.freqresp(Lti.toTf(s.model), w); double[] ph = Responses.unwrapDeg(h), db = new double[h.length];
                for (int k = 0; k < h.length; k++) db[k] = 20 * Math.log10(h[k].abs());
                if (n > 0) return v(col(db), col(ph), col(w));
                cs.add(new Curve(ph, db, s.name, s.style).meta("w", w));
            }
            in.plot.ltiPlot("nichols", cs, null, null, null); return new Value[0];
        }));
        b.put("ngrid", (a, n) -> guard(() -> { in.plot.ngrid(); return new Value[0]; }));
        b.put("bar", (a, n) -> guard(() -> {
            need(a, 1, "bar"); Mat x = null, y; int at = 1;
            if (a.length >= 2 && numeric(a[1])) { x = mat(a[0], "bar"); y = mat(a[1], "bar"); at = 2; } else y = mat(a[0], "bar");
            double width = 0.8;
            if (at < a.length && numeric(a[at])) { width = scalar(a[at], "bar"); at++; }
            if (at < a.length && isChar(a[at])) {
                String sty = str(a[at]).toLowerCase();
                if (sty.equals("stacked") || sty.equals("hist") || sty.equals("histc")) throw new MError("Bar style '" + sty + "' is not supported in this build.", "bar");
            }
            double[][] ym = y.r == 1 ? new double[][]{} : rows(y, "bar");
            if (y.r == 1) { ym = new double[y.c][1]; for (int i = 0; i < y.c; i++) ym[i][0] = y.re[i]; }
            double[] xv; if (x != null) { xv = vec(x, "bar"); } else { xv = new double[ym.length]; for (int i = 0; i < xv.length; i++) xv[i] = i + 1; }
            if (xv.length != ym.length) throw new MError("X must be same length as Y.", "bar");
            in.plot.bar(xv, ym, width); return new Value[0];
        }));
        b.put("stairs", (a, n) -> guard(() -> {
            need(a, 1, "stairs"); double[] x, y; int at;
            if (a.length >= 2 && numeric(a[1])) { x = vec(a[0], "stairs"); y = vec(a[1], "stairs"); at = 2; }
            else { y = vec(a[0], "stairs"); x = new double[y.length]; for (int i = 0; i < x.length; i++) x[i] = i + 1; at = 1; }
            if (x.length != y.length) throw new MError("X and Y must be the same length.", "stairs");
            int m = x.length; double[] xs = new double[Math.max(2 * m - 1, m)], ys = new double[xs.length];
            if (m > 0) { int k = 0; for (int i = 0; i < m; i++) { xs[k] = x[i]; ys[k++] = y[i]; if (i < m - 1) { xs[k] = x[i + 1]; ys[k++] = y[i]; } } }
            List<PlotArg> args = new ArrayList<>(); args.add(PlotArg.vec(xs)); args.add(PlotArg.vec(ys));
            for (int i = at; i < a.length; i++) args.add(isChar(a[i]) ? PlotArg.str(str(a[i])) : PlotArg.num(rows(a[i], "stairs")));
            in.plot.plot(args, "linear", "linear"); return new Value[0];
        }));
        b.put("stem", (a, n) -> guard(() -> {
            need(a, 1, "stem"); double[] x, y; int at;
            if (a.length >= 2 && numeric(a[1])) { x = vec(a[0], "stem"); y = vec(a[1], "stem"); at = 2; }
            else { y = vec(a[0], "stem"); x = new double[y.length]; for (int i = 0; i < x.length; i++) x[i] = i + 1; at = 1; }
            if (x.length != y.length) throw new MError("X and Y must be the same length.", "stem");
            int m = x.length; double[] lx = new double[3 * m], ly = new double[3 * m];
            for (int i = 0; i < m; i++) { lx[3 * i] = x[i]; ly[3 * i] = 0; lx[3 * i + 1] = x[i]; ly[3 * i + 1] = y[i]; lx[3 * i + 2] = Double.NaN; ly[3 * i + 2] = Double.NaN; }
            String sty = at < a.length && isChar(a[at]) ? str(a[at]) : "";
            String color = sty.isEmpty() ? "b" : sty.substring(0, 1).matches("[bgrcmykw]") ? sty.substring(0, 1) : "b";
            List<PlotArg> args = new ArrayList<>();
            args.add(PlotArg.vec(lx)); args.add(PlotArg.vec(ly)); args.add(PlotArg.str(color + "-")); args.add(PlotArg.vec(x)); args.add(PlotArg.vec(y)); args.add(PlotArg.str(color + "o"));
            in.plot.plot(args, "linear", "linear"); return new Value[0];
        }));
    }

    // ================================================================ utilities
    private double feval(Value f, double x) {
        Value[] args = {Mat.of(x)}; Value[] r = f instanceof FH ? in.callHandle((FH) f, args, 1) : in.call(str(f), args, 1);
        if (r.length == 0) throw new MError("Function returned no value.", "fzero");
        return scalar(r[0], "fzero");
    }
    private void utilities() {
        b.put("fzero", (a, n) -> guard(() -> {
            need(a, 2, "fzero"); Value f = a[0]; double[] x0 = vec(a[1], "fzero"); double lo, hi, flo, fhi;
            if (x0.length >= 2) { lo = x0[0]; hi = x0[1]; flo = feval(f, lo); fhi = feval(f, hi); }
            else {
                lo = x0[0]; flo = feval(f, lo); hi = lo; fhi = flo; double aa = lo == 0 ? 1 : lo; boolean found = flo == 0;
                if (!found) for (double dx : new double[]{-.01, .025, -.05, .10, -.25, .50, -1, 2.5, -5, 10, -50, 100, -500, 1000}) {
                    hi = aa + aa * dx; fhi = feval(f, hi);
                    if (Math.signum(fhi) != Math.signum(flo)) { found = true; break; }
                }
                if (!found) throw new MError("Function values at the starting point's search interval do not change sign.", "fzero");
            }
            if (Double.isNaN(flo) || Double.isNaN(fhi)) throw new MError("Function values at interval endpoints must be finite and real.", "fzero");
            if (flo != 0 && fhi != 0 && Math.signum(flo) == Math.signum(fhi)) throw new MError("The function values at the interval endpoints must differ in sign.", "fzero");
            double ra = lo, rb = hi, fa = flo, fb = fhi, c = ra, fc = fa, d = rb - ra, e = d;
            for (int it = 0; it < 500; it++) {
                if (fb == 0) break;
                if ((fb > 0) == (fc > 0)) { c = ra; fc = fa; d = rb - ra; e = d; }
                if (Math.abs(fc) < Math.abs(fb)) { ra = rb; rb = c; c = ra; fa = fb; fb = fc; fc = fa; }
                double tol = 2 * PortNumerics.opt(a.length > 2 ? a[2] : null, "TolX", Math.ulp(1.0)) * Math.max(Math.abs(rb), 1), m = 0.5 * (c - rb);   // S1: options.TolX
                if (Math.abs(m) <= tol || fb == 0) break;
                if (Math.abs(e) < tol || Math.abs(fa) <= Math.abs(fb)) { d = m; e = m; }
                else {
                    double s = fb / fa, p, q;
                    if (ra == c) { p = 2 * m * s; q = 1 - s; } else { double qq = fa / fc, r = fb / fc; p = s * (2 * m * qq * (qq - r) - (rb - ra) * (r - 1)); q = (qq - 1) * (r - 1) * (s - 1); }
                    if (p > 0) q = -q; else p = -p;
                    if (2 * p < Math.min(3 * m * q - Math.abs(tol * q), Math.abs(e * q))) { e = d; d = p / q; } else { d = m; e = m; }
                }
                ra = rb; fa = fb; rb += Math.abs(d) > tol ? d : (m > 0 ? tol : -tol); fb = feval(f, rb);
            }
            return v(num(rb), num(fb), num(1));
        }));

        b.put("unique", (a, n) -> guard(() -> {
            need(a, 1, "unique"); Mat x = mat(a[0], "unique"); boolean first = false;
            for (int i = 1; i < a.length; i++) if (isChar(a[i]) && str(a[i]).equals("first")) first = true;
            if (x.im != null) throw new MError("Complex input to 'unique' is not supported in this build.", "unique");
            int m = x.size(); Integer[] ord = new Integer[m]; for (int i = 0; i < m; i++) ord[i] = i;
            Arrays.sort(ord, (p, q) -> { int c = Double.compare(x.re[p], x.re[q]); return c != 0 ? c : Integer.compare(p, q); });
            List<Double> u = new ArrayList<>(); List<Integer> iu = new ArrayList<>(); double[] j = new double[m];
            for (int k = 0; k < m; k++) {
                double val = x.re[ord[k]];
                if (u.isEmpty() || Double.compare(u.get(u.size() - 1), val) != 0) { u.add(val); iu.add(ord[k] + 1); } else if (!first) iu.set(iu.size() - 1, ord[k] + 1);
                j[ord[k]] = u.size();
            }
            boolean rowOut = x.r == 1 && x.c >= 1; Mat o = rowOut ? new Mat(1, u.size()) : new Mat(u.size(), 1), oi = rowOut ? new Mat(1, u.size()) : new Mat(u.size(), 1);
            for (int k = 0; k < u.size(); k++) { o.re[k] = u.get(k); oi.re[k] = iu.get(k); }
            o.type = x.type; Mat oj = rowOut ? row(j) : col(j); return v(o, oi, oj);
        }));
        b.put("ismember", (a, n) -> guard(() -> {
            need(a, 2, "ismember"); Mat x = mat(a[0], "ismember"), s = mat(a[1], "ismember"); Mat o = new Mat(x.r, x.c), loc = new Mat(x.r, x.c); o.type = Mat.LOGICAL;
            for (int i = 0; i < x.size(); i++) for (int k = 0; k < s.size(); k++) if (x.re[i] == s.re[k] && x.im(i) == s.im(k)) { o.re[i] = 1; loc.re[i] = k + 1; break; }   // lowest index; S5: R2010a may return the highest (Octave 'legacy' test), asked in the capture kit: ismember_dup
            return v(o, loc);
        }));
        b.put("cumtrapz", (a, n) -> guard(() -> {
            need(a, 1, "cumtrapz"); double[] x, y;
            if (a.length >= 2) { x = vec(a[0], "cumtrapz"); y = vec(a[1], "cumtrapz"); } else { y = vec(a[0], "cumtrapz"); x = new double[y.length]; for (int i = 0; i < x.length; i++) x[i] = i + 1; }
            if (x.length != y.length) throw new MError("Vectors must be the same lengths.", "cumtrapz");
            Mat src = mat(a[a.length >= 2 ? 1 : 0], "cumtrapz"); Mat o = new Mat(src.r, src.c);
            for (int i = 1; i < y.length; i++) o.re[i] = o.re[i - 1] + (x[i] - x[i - 1]) * (y[i] + y[i - 1]) / 2;
            return v(o);
        }));
        b.put("inline", (a, n) -> guard(() -> {
            need(a, 1, "inline"); String expr = str(a[0]); List<String> args = new ArrayList<>();
            if (a.length > 1) for (int i = 1; i < a.length; i++) args.add(str(a[i]));
            else {
                TreeSet<String> ids = new TreeSet<>(); java.util.regex.Matcher mt = java.util.regex.Pattern.compile("[A-Za-z_]\\w*(\\s*\\()?").matcher(expr);
                while (mt.find()) { String id = mt.group().replaceAll("\\s*\\($", ""); if (mt.group().endsWith("(")) continue; if (id.matches("i|j|pi|eps|inf|Inf|nan|NaN|e")) continue; ids.add(id); }
                args.addAll(ids); if (args.isEmpty()) args.add("x");
            }
            String tmp = "__inline_tmp__"; in.run(tmp + " = @(" + String.join(",", args) + ") " + expr + ";");
            Value f = in.scope().v.remove(tmp); return v(f);
        }));
    }
}
