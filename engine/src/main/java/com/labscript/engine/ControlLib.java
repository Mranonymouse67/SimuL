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
import com.labscript.engine.ode.Ode45;
import com.labscript.engine.plot.BodeCurve;
import com.labscript.engine.plot.Curve;
import com.labscript.engine.plot.Plotter.PlotArg;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Control-system and ODE builtins (port of lti.py and ode.py glue). Registered into Builtins by install(). */
final class ControlLib {
    private final Interp in; private final Builtins b;
    ControlLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    // ================================================================ operators
    private static String opName(String op) {
        switch (op) {
            case "+": return "plus"; case "-": return "minus"; case ".*": return "times"; case "./": return "rdivide"; case ".\\": return "ldivide";
            case ".^": return "power"; case "*": return "mtimes"; case "/": return "mrdivide"; case "\\": return "mldivide"; case "^": return "mpower";
            case "<": return "lt"; case ">": return "gt"; case "<=": return "le"; case ">=": return "ge"; case "==": return "eq"; case "~=": case "!=": return "ne";
            case "&": return "and"; case "|": return "or"; default: return op;
        }
    }
    static Tf asTf(Value v) {
        if (v instanceof LtiValue) return Lti.toTf(((LtiValue) v).m);
        if (numeric(v)) {
            Mat m = (Mat) v; if (m.size() != 1) throw new MError("MIMO/matrix operands are not supported in this build.");
            return Tf.gain(m.re[0]);
        }
        throw new MError("Undefined function or method 'tf' for input arguments of type '" + v.cls() + "'.");
    }
    /** Result of a model operation: it is shown as zero/pole/gain when any operand is (zpk takes precedence over tf, as in MATLAB). */
    static LtiValue mark(Tf t, Value... in) {
        for (Value x : in) if (x instanceof LtiValue && ((LtiValue) x).m.zpk) { t.zpk = true; break; }
        return new LtiValue(t);
    }
    // ---- S2: a state-space operand keeps the result a state-space model (ss*ss, ss+tf, 2*ss, ss/ss, feedback), as in R2010a
    static boolean hasSs(Value... v) { for (Value x : v) if (x instanceof LtiValue && ((LtiValue) x).m instanceof Ss) return true; return false; }
    static Ss asSs(Value v) {
        if (v instanceof LtiValue) return Lti.ss(((LtiValue) v).m);
        if (numeric(v)) { Mat m = (Mat) v; if (m.size() != 1) throw new MError("MIMO/matrix operands are not supported in this build."); return SsAlg.gain(m.re[0], 0); }
        throw new MError("Undefined function or method 'ss' for input arguments of type '" + v.cls() + "'.");
    }
    private static Value ssBinop(String op, Value a, Value b) {
        switch (op) {
            case "+": return new LtiValue(SsAlg.parallel(asSs(a), asSs(b)));
            case "-": return new LtiValue(SsAlg.parallel(asSs(a), SsAlg.neg(asSs(b))));
            case "*": case ".*": return new LtiValue(SsAlg.series(asSs(a), asSs(b)));
            case "/": case "./": return new LtiValue(SsAlg.series(asSs(a), SsAlg.inv(asSs(b))));
            case "^": case ".^": return new LtiValue(SsAlg.power(asSs(a), (int) scalar(b, "mpower")));
            default: throw new MError("Undefined function or method '" + opName(op) + "' for input arguments of type 'ss'.");
        }
    }
    static Value binop(String op, Value a, Value b) {
        if (hasSs(a, b)) return guardOne(() -> ssBinop(op, a, b));
        return guardOne(() -> {
            Tf x = asTf(a), y = asTf(b);
            switch (op) {
                case "+": case "-": return mark(Lti.binop(op.charAt(0), x, y), a, b);
                case "*": case ".*": return mark(Lti.binop('*', x, y), a, b);
                case "/": case "./": return mark(Lti.binop('/', x, y), a, b);
                case "^": case ".^": return mark(Lti.power(x, (int) scalar(b, "mpower")), a);
                default: throw new MError("Undefined function or method '" + opName(op) + "' for input arguments of type 'tf'.");
            }
        });
    }
    static Value unop(String op, Value a) {
        if (op.equals("-") && hasSs(a)) return guardOne(() -> new LtiValue(SsAlg.neg(asSs(a))));
        if (op.equals("-")) return guardOne(() -> mark(Lti.neg(asTf(a)), a));
        if (op.equals("+")) return a;
        throw new MError("Undefined function or method 'not' for input arguments of type 'tf'.");
    }
    private interface One { Value run(); }
    private static Value guardOne(One o) { try { return o.run(); } catch (ControlException e) { throw new MError(e.getMessage(), e.fn); } }

    // ================================================================ argument parsing
    private static final class Parsed { final List<Named> systems = new ArrayList<>(); List<Value> rest; boolean legacy; }
    private Parsed parse(Value[] a, String fn) {
        Parsed p = new Parsed();
        if (a[0] instanceof LtiValue) {
            int i = 0;
            while (i < a.length && a[i] instanceof LtiValue) {
                String nm = i < in.argNames.length && !in.argNames[i].isEmpty() ? in.argNames[i] : "sys"; Model m = ((LtiValue) a[i]).m; String sty = null; i++;
                if (i < a.length && isChar(a[i])) { sty = str(a[i]); i++; }
                p.systems.add(new Named(m, nm, sty));
            }
            p.rest = tail(a, i); return p;
        }
        boolean four = a.length >= 4; for (int i = 0; i < Math.min(4, a.length); i++) four &= numeric(a[i]);
        p.legacy = true;
        if ((four && !fn.equals("lsim")) || (fn.equals("lsim") && a.length >= 6)) {
            p.systems.add(new Named(new Ss(rows(a[0], fn), rows(a[1], fn), rows(a[2], fn), rows(a[3], fn), 0), "sys", null)); p.rest = tail(a, 4);
        } else { p.systems.add(new Named(new Tf(vec(a[0], fn), vec(a[1], fn)), "sys", null)); p.rest = tail(a, 2); }
        return p;
    }
    /** Single-system argument for functions that accept a model or numerator/denominator vectors. */
    private static Tf tfArg(Value[] a, String fn) {
        if (a[0] instanceof LtiValue) return Lti.toTf(((LtiValue) a[0]).m);
        return new Tf(vec(a[0], fn), vec(a[1], fn));
    }
    private static boolean legacyArgs(Value[] a) { return !(a[0] instanceof LtiValue); }
    private static Value[] padded(Tf t) { return new Value[]{row(Poly.pad(t.num, t.den.length)), row(t.den)}; }
    private static Value[] ret(Tf t, boolean legacy, Value... in) { return legacy ? padded(t) : new Value[]{mark(t, in)}; }
    private static Value[] v(Value... x) { return x; }


    // ================================================================ model properties (sys.num, sys.a, sys.Ts, get(sys,'den'))
    private static CellA cell1(Value x) { CellA c = new CellA(1, 1); c.v[0] = x; return c; }
    private static CellA blankNames(int n) {
        CellA c = new CellA(n, 1); for (int i = 0; i < n; i++) c.v[i] = Mat.str(""); return c;
    }
    /** Value of a model property for {@code sys.name}; property names are case-insensitive. Only the properties of the model's own type exist, as in MATLAB. */
    static Value property(LtiValue lv, String name) {
        Model m = lv.m; String q = name.toLowerCase();
        switch (q) {
            case "ts": return Mat.of(m.ts);
            case "name": return Mat.str(m.name);
            case "notes": return new CellA(0, 1);
            case "userdata": return Mat.empty();
            case "inputdelay": case "outputdelay": case "iodelay": return Mat.of(0);
            case "inputname": case "outputname": return blankNames(1);
            default: break;
        }
        if (m instanceof Ss) {
            Ss s = (Ss) m; int n = s.a.length;
            switch (q) {
                case "a": return fromRows(s.a, n);
                case "b": return fromRows(s.b, 1);
                case "c": return fromRows(s.c, n);
                case "d": return fromRows(s.d);
                case "e": return Mat.empty();
                case "statename": return blankNames(n);
                default: break;
            }
        } else {
            Tf t = (Tf) m;
            if (q.equals("variable")) return Mat.str(t.ts != 0 ? "z" : "s");
            if (t.zpk) {
                double k = t.num[0] / t.den[0];
                switch (q) {
                    case "z": return cell1(t.num.length > 1 ? cplxCol(Poly.roots(t.num)) : new Mat(0, 1));
                    case "p": return cell1(t.den.length > 1 ? cplxCol(Poly.roots(t.den)) : new Mat(0, 1));
                    case "k": return Mat.of(k);
                    default: break;
                }
            } else {
                switch (q) {
                    case "num": return cell1(row(Poly.pad(t.num, t.den.length)));
                    case "den": return cell1(row(t.den));
                    default: break;
                }
            }
        }
        throw new MError("Reference to non-existent field '" + name + "'.");
    }

    // ================================================================ install
    void install() {
        poly(); models(); algebra(); queries(); timeResponses(); freqResponses(); locus(); ode();
    }

    private void poly() {
        b.put("polyder", (a, n) -> { need(a, 1, "polyder"); return v(row(Poly.polyder(vec(a[0], "polyder")))); });
        b.put("polyint", (a, n) -> { need(a, 1, "polyint"); return v(row(Poly.polyint(vec(a[0], "polyint")))); });
    }

    private void models() {
        b.put("tf", (a, n) -> guard(() -> {
            need(a, 1, "tf");
            if (isChar(a[0])) { String s = str(a[0]); if (s.equals("s")) return v(new LtiValue(new Tf(new double[]{1, 0}, new double[]{1}))); if (s.equals("z")) return v(new LtiValue(new Tf(new double[]{1, 0}, new double[]{1}, 1.0))); }
            if (a[0] instanceof LtiValue) { Tf q = Lti.toTf(((LtiValue) a[0]).m); return v(new LtiValue(new Tf(q.num, q.den, q.ts))); }
            if (a.length == 1) return v(new LtiValue(new Tf(vec(a[0], "tf"), new double[]{1})));
            for (int i = 0; i < 2; i++) if (!numeric(a[i])) throw new MError("Numerator and denominator must be numeric row vectors (MIMO is not supported in this build).", "tf");
            double ts = modelOptions(a, 2, "tf");
            return v(new LtiValue(new Tf(vec(a[0], "tf"), vec(a[1], "tf"), ts)));
        }));
        b.put("ss", (a, n) -> guard(() -> {
            need(a, 1, "ss");
            if (a.length == 1 && numeric(a[0])) { Mat m = (Mat) a[0]; if (m.size() != 1) throw new MError("MIMO models are not supported in this build.", "ss"); return v(new LtiValue(SsAlg.gain(m.re[0], 0))); }
            if (a.length == 1) return v(new LtiValue(Lti.ss(((LtiValue) a[0]).m)));
            need(a, 4, "ss");
            for (int i = 0; i < 4; i++) if (!numeric(a[i])) throw new MError("The A, B, C and D arguments must be numeric matrices (MIMO and cell arrays are not supported in this build).", "ss");
            double[][] A = rows(a[0], "ss"), B = rows(a[1], "ss"), C = rows(a[2], "ss"), D = rows(a[3], "ss");
            int ns = A.length;
            if (ns != Linalg.cols(A)) throw new MError("The A matrix must be square.", "ss");
            if (B.length != ns) throw new MError("The A and B matrices must have the same number of rows.", "ss");
            if (a[2].size() > 0 && Linalg.cols(C) != ns) throw new MError("The A and C matrices must have the same number of columns.", "ss");
            if (B.length > 0 && Linalg.cols(B) != 1 || Linalg.cols(D) != 1)   // multi-input is rejected; several outputs (SIMO, e.g. C = eye(n)) stay allowed: initial/step use them
                throw new MError("MIMO state-space models are not supported in this build (single-input only).", "ss");
            if (C.length != D.length) throw new MError("The C and D matrices must have the same number of rows.", "ss");
            return v(new LtiValue(new Ss(A, ns == 0 ? new double[0][1] : B, ns == 0 ? new double[1][0] : C, D, modelOptions(a, 4, "ss"))));
        }));
        b.put("tf2ss", (a, n) -> guard(() -> {
            need(a, 2, "tf2ss"); double[][][] r = Lti.tf2ss(vec(a[0], "tf2ss"), vec(a[1], "tf2ss"));
            return v(fromRows(r[0], 0), fromRows(r[1], 1), fromRows(r[2], 0), fromRows(r[3]));
        }));
        b.put("ss2tf", (a, n) -> guard(() -> {
            need(a, 4, "ss2tf"); double[][] r = Lti.ss2tf(rows(a[0], "ss2tf"), rows(a[1], "ss2tf"), rows(a[2], "ss2tf"), rows(a[3], "ss2tf"));
            return v(row(Poly.pad(r[0], r[1].length)), row(r[1]));
        }));
        b.put("tf2zp", (a, n) -> guard(() -> {
            need(a, 2, "tf2zp"); double[] nn = Poly.trim(vec(a[0], "tf2zp")), d = Poly.trim(vec(a[1], "tf2zp"));
            return v(nn.length > 1 ? cplxCol(Poly.roots(nn)) : new Mat(0, 1), d.length > 1 ? cplxCol(Poly.roots(d)) : new Mat(0, 1), num(nn[0] / d[0]));
        }));
        b.put("zp2tf", (a, n) -> guard(() -> {
            need(a, 3, "zp2tf"); double k = scalar(a[2], "zp2tf"); Cplx[] zc = Poly.fromRoots(cplxVec(a[0], "zp2tf")), pc = Poly.fromRoots(cplxVec(a[1], "zp2tf"));
            double[] d = new double[pc.length], nn = new double[zc.length]; for (int i = 0; i < d.length; i++) d[i] = pc[i].re; for (int i = 0; i < nn.length; i++) nn[i] = k * zc[i].re;
            return v(row(Poly.pad(nn, d.length)), row(d));
        }));
    }

    private void algebra() {
        b.put("series", (a, n) -> guard(() -> two(a, "series", '+')));
        b.put("parallel", (a, n) -> guard(() -> two(a, "parallel", '+')));
        b.put("feedback", (a, n) -> guard(() -> {
            need(a, 1, "feedback");
            if (a[0] instanceof LtiValue || (a.length >= 2 && a[1] instanceof LtiValue)) {
                double sg0 = a.length > 2 ? scalar(a[2], "feedback") : -1.0;
                if (hasSs(a[0]) || (a.length > 1 && hasSs(a[1]))) return v(new LtiValue(SsAlg.feedback(asSs(a[0]), a.length > 1 ? asSs(a[1]) : SsAlg.gain(1, 0), sg0 == 1 ? 1.0 : -1.0)));
                Tf g = asTf(a[0]), h = a.length > 1 ? asTf(a[1]) : Tf.gain(1); double sg = sg0;
                return v(mark(Lti.feedback(g, h, sg == 1 ? 1.0 : -1.0), a));
            }
            need(a, 4, "feedback"); Tf g = new Tf(vec(a[0], "feedback"), vec(a[1], "feedback")), h = new Tf(vec(a[2], "feedback"), vec(a[3], "feedback"));
            double sg = a.length > 4 ? scalar(a[4], "feedback") : -1.0; return padded(Lti.feedback(g, h, sg == 1 ? 1.0 : -1.0));
        }));
        b.put("cloop", (a, n) -> guard(() -> {
            need(a, 2, "cloop"); Tf g = new Tf(vec(a[0], "cloop"), vec(a[1], "cloop")); double sg = a.length > 2 ? scalar(a[2], "cloop") : -1.0;
            return padded(Lti.feedback(g, Tf.gain(1), sg == 1 ? 1.0 : -1.0));
        }));
    }
    private Value[] two(Value[] a, String fn, char dummy) {
        need(a, 2, fn); Tf x, y; boolean legacy = false;
        if (hasSs(a[0], a[1]) && (a[0] instanceof LtiValue || a[1] instanceof LtiValue)) {
            Ss p = asSs(a[0]), q = asSs(a[1]);   // series(sys1,sys2) = sys2*sys1
            return v(new LtiValue(fn.equals("series") ? SsAlg.series(q, p) : SsAlg.parallel(p, q)));
        }
        if (a[0] instanceof LtiValue || a[1] instanceof LtiValue || a.length == 2 || (a.length > 2 && isChar(a[2]))) { x = asTf(a[0]); y = asTf(a[1]); }
        else { need(a, 4, fn); x = new Tf(vec(a[0], fn), vec(a[1], fn)); y = new Tf(vec(a[2], fn), vec(a[3], fn)); legacy = true; }
        return ret(Lti.binop(fn.equals("series") ? '*' : '+', x, y), legacy, a[0], a[1]);
    }

    private void queries() {
        b.put("pole", (a, n) -> guard(() -> { need(a, 1, "pole"); Cplx[] p = Lti.poles(a[0] instanceof LtiValue ? ((LtiValue) a[0]).m : asTf(a[0])); return v(p.length > 0 ? cplxCol(p) : new Mat(0, 1)); }));
        b.put("zero", (a, n) -> guard(() -> {   // [z, gain] = zero(sys): gain is the k of the zero/pole/gain form
            need(a, 1, "zero"); Tf t = asTf(a[0]); Mat z = t.num.length > 1 ? cplxCol(Lti.zero(t)) : new Mat(0, 1);
            return n >= 2 ? v(z, num(t.num[0] / t.den[0])) : v(z);
        }));
        b.put("dcgain", (a, n) -> guard(() -> { need(a, 1, "dcgain"); return v(num(Lti.dcgain(tfArg(a, "dcgain")))); }));
        b.put("evalfr", (a, n) -> guard(() -> {
            need(a, 2, "evalfr"); Mat s = mat(a[1], "evalfr"); return v(cplx(Lti.evalfr(asTf(a[0]), new Cplx(s.re[0], s.im(0)))));
        }));
        b.put("tfdata", (a, n) -> guard(() -> {
            need(a, 1, "tfdata"); Tf t = asTf(a[0]); Mat nn = row(Poly.pad(t.num, t.den.length)), dd = row(t.den);
            if (a.length > 1 && str(a[1]).equals("v")) return v(nn, dd);
            CellA c1 = new CellA(1, 1), c2 = new CellA(1, 1); c1.v[0] = nn; c2.v[0] = dd; return v(c1, c2);
        }));
        b.put("ctrb", (a, n) -> guard(() -> { need(a, 2, "ctrb"); return v(fromRows(Lti.ctrb(rows(a[0], "ctrb"), rows(a[1], "ctrb")))); }));
        b.put("obsv", (a, n) -> guard(() -> { need(a, 2, "obsv"); return v(fromRows(Lti.obsv(rows(a[0], "obsv"), rows(a[1], "obsv")))); }));
        b.put("acker", (a, n) -> guard(() -> { need(a, 3, "acker"); return v(row(Lti.acker(rows(a[0], "acker"), rows(a[1], "acker"), cplxVec(a[2], "acker")))); }));
        b.put("damp", (a, n) -> guard(() -> {
            need(a, 1, "damp"); Model m = a[0] instanceof LtiValue ? ((LtiValue) a[0]).m : asTf(a[0]);
            if (n >= 1) { double[][] wz = Lti.damp(m); return v(col(wz[0]), col(wz[1]), cplxCol(Lti.dampPoles(m))); }
            in.write(Lti.dampText(m)); return new Value[0];
        }));
    }

    // ================================================================ time responses
    private Value[] respond(Value[] a, int n, String fn) {
        need(a, 1, fn); Parsed p = parse(a, fn); double[] spec = null;
        for (int i = p.rest.size() - 1; i >= 0; i--) { Value r = p.rest.get(i); if (numeric(r) && r.size() >= 1) { spec = vec(r, fn); break; } }
        double[] t = Responses.tgrid(p.systems, spec);
        if (n == 0) { in.plot.ltiPlot(fn, Responses.timeCurves(fn, p.systems, t), null, null, null); return new Value[0]; }
        Responses.TimeResult r = Responses.respond(fn, p.systems.get(0).model, t); Mat x = fromRows(r.x, Lti.toSs(p.systems.get(0).model)[0].length);
        Value y = r.ym[0].length > 1 ? fromRows(r.ym, r.ym[0].length) : col(r.y);
        return p.legacy ? v(y, x, col(t)) : v(y, col(t), x);
    }
    private void timeResponses() {
        b.put("step", (a, n) -> guard(() -> respond(a, n, "step")));
        b.put("impulse", (a, n) -> guard(() -> respond(a, n, "impulse")));
        b.put("lsim", (a, n) -> guard(() -> {
            need(a, 3, "lsim"); Parsed p = parse(a, "lsim"); need(p.rest.toArray(new Value[0]), 2, "lsim");
            double[] u = vec(p.rest.get(0), "lsim"), t = vec(p.rest.get(1), "lsim"), x0 = p.rest.size() > 2 ? vec(p.rest.get(2), "lsim") : null; Named s = p.systems.get(0);
            if (n == 0) { in.plot.ltiPlot("lsim", Responses.lsimCurves(s, u, t, x0), null, null, null); return new Value[0]; }
            Responses.TimeResult r = Responses.lsim(s.model, u, t, x0); Mat x = fromRows(r.x, Lti.toSs(s.model)[0].length);
            Value y = r.ym[0].length > 1 ? fromRows(r.ym, r.ym[0].length) : col(r.y);
            return p.legacy ? v(y, x) : v(y, col(t), x);
        }));
    }

    // ================================================================ frequency responses
    private static double[] wvec(List<Value> rest, Tf t) {
        for (Value r : rest) {
            if (r instanceof CellA) { CellA c = (CellA) r; return Responses.wvec(null, new double[]{scalar(c.v[0], "bode"), scalar(c.v[1], "bode")}, t); }
            if (numeric(r) && r.size() >= 1) return Responses.wvec(vec(r, "bode"), null, t);
        }
        return Responses.autoW(t);
    }
    private void freqResponses() {
        b.put("bode", (a, n) -> guard(() -> {
            need(a, 1, "bode"); Parsed p = parse(a, "bode"); double[] w = wvec(p.rest, Lti.toTf(p.systems.get(0).model));
            if (n == 0) { in.plot.bodePlot(Responses.bodeCurves(p.systems, w), null, null); return new Value[0]; }
            Cplx[] h = Responses.freqresp(Lti.toTf(p.systems.get(0).model), w); double[] mag = new double[h.length]; for (int i = 0; i < h.length; i++) mag[i] = h[i].abs();
            return v(col(mag), col(Responses.unwrapDeg(h)), col(w));
        }));
        b.put("nyquist", (a, n) -> guard(() -> {
            need(a, 1, "nyquist"); Parsed p = parse(a, "nyquist"); Tf t0 = Lti.toTf(p.systems.get(0).model); double[] w = wvec(p.rest, t0);
            if (n == 0) { in.plot.ltiPlot("nyquist", Responses.nyquistCurves(p.systems, w), null, null, null); return new Value[0]; }
            Cplx[] h = Responses.freqresp(t0, w); double[] re = new double[h.length], im = new double[h.length]; for (int i = 0; i < h.length; i++) { re[i] = h[i].re; im[i] = h[i].im; }
            return v(col(re), col(im), col(w));
        }));
        b.put("margin", (a, n) -> guard(() -> {
            need(a, 1, "margin"); Tf t = tfArg(a, "margin"); double[] mg = Responses.margins(t);
            if (n == 0) {
                double[] w = Responses.marginGrid(t, mg); String nm = legacyArgs(a) ? "sys" : (in.argNames.length > 0 ? in.argNames[0] : "");
                List<BodeCurve> c = new ArrayList<>(); c.add(new BodeCurve(w, Responses.freqresp(t, w), nm == null || nm.isEmpty() ? "sys" : nm, null));
                in.plot.bodePlot(c, new double[]{mg[2], mg[3]}, Responses.marginTitle(mg)); return new Value[0];
            }
            return v(num(mg[0]), num(mg[1]), num(mg[2]), num(mg[3]));
        }));
        b.put("pzmap", (a, n) -> guard(() -> {
            need(a, 1, "pzmap"); Parsed p = parse(a, "pzmap"); Tf t = Lti.toTf(p.systems.get(0).model);
            Cplx[] pl = t.den.length > 1 ? Poly.roots(t.den) : new Cplx[0], zr = t.num.length > 1 ? Poly.roots(t.num) : new Cplx[0];
            if (n == 0) { in.plot.ltiPlot("pzmap", new ArrayList<Curve>(), pl, zr, null); return new Value[0]; }
            return v(cplxCol(pl), cplxCol(zr));
        }));
    }

    // ================================================================ root locus
    private void locus() {
        b.put("rlocus", (a, n) -> guard(() -> {
            need(a, 1, "rlocus"); Parsed p = parse(a, "rlocus"); Tf t = Lti.toTf(p.systems.get(0).model);
            double[] K = !p.rest.isEmpty() && numeric(p.rest.get(0)) && p.rest.get(0).size() > 0 ? vec(p.rest.get(0), "rlocus") : null;
            Responses.Locus L = Responses.locus(t, K);
            if (n == 0) {
                in.plot.ltiPlot("rlocus", Responses.locusCurves(L, p.systems.get(0)), t.den.length > 1 ? Poly.roots(t.den) : new Cplx[0], t.num.length > 1 ? Poly.roots(t.num) : new Cplx[0], new double[][]{t.num, t.den});
                return new Value[0];
            }
            return v(cplxMat(L.r, 0), row(L.k));
        }));
        b.put("rlocfind", (a, n) -> guard(() -> {
            need(a, 1, "rlocfind"); Tf t = asTf(a[0]); Cplx s0;
            if (a.length > 1) { Mat m = mat(a[1], "rlocfind"); s0 = new Cplx(m.re[0], m.im(0)); }
            else {
                in.write("Select a point in the graphics window\n");
                double[][] pts = in.host == null ? null : in.host.ginput(in.plot.cur == null ? 0 : in.plot.cur, 1);
                if (pts == null || pts.length == 0) throw new MError("Interactive point selection is not available.", "rlocfind");
                s0 = new Cplx(pts[0][0], pts[0][1]);
            }
            Object[] r = Responses.rlocfind(t, s0);
            if (n == 0 && a.length == 1) in.write("\nselected_point =\n\n   " + com.labscript.engine.num.CFmt.f(s0.re, 4) + " + " + com.labscript.engine.num.CFmt.f(s0.im, 4) + "i\n\n");
            return v(cplx((Cplx) r[0]), cplxCol((Cplx[]) r[1]));
        }));
    }

    // ================================================================ ode45
    private void ode() {
        b.put("odeset", (a, n) -> {
            Struct s = new Struct(); for (int k = 0; k + 1 < a.length; k += 2) s.f.put(str(a[k]), a[k + 1]); return v(s);
        });
        b.put("ode45", (a, n) -> guard(() -> solveOde(a, n, "ode45")));
        b.put("ode23", (a, n) -> guard(() -> solveOde(a, n, "ode23")));
    }
    private Value[] solveOde(Value[] a, int n, String fn) {
        need(a, 3, fn); Value f = a[0]; Struct o = a.length > 3 && a[3] instanceof Struct ? (Struct) a[3] : null; Ode45.Options opt = new Ode45.Options();
        if (fn.equals("ode23")) opt.refine = 1;
        if (o != null) {
            opt.rtol = opt(o, "RelTol", opt.rtol); opt.atol = opt(o, "AbsTol", opt.atol); opt.hmax = opt(o, "MaxStep", Double.NaN); opt.h0 = opt(o, "InitialStep", Double.NaN); opt.refine = (int) opt(o, "Refine", opt.refine);
        }
        Ode45.Rhs rhs = (t, y) -> {
            Value[] args = {Mat.of(t), col(y)}; Value[] r = f instanceof FH ? in.callHandle((FH) f, args, 1) : in.call(str(f), args, 1);
            if (r.length == 0) throw new MError("ODE function returned no value.", fn);
            return vec(r[0], fn);
        };
        Ode45.Result r = fn.equals("ode23") ? com.labscript.engine.ode.Ode23.solve(rhs, vec(a[1], fn), vec(a[2], fn), opt) : Ode45.solve(rhs, vec(a[1], fn), vec(a[2], fn), opt);
        Mat T = col(r.t), Y = new Mat(r.t.length, r.y.length == 0 ? 0 : r.y[0].length);
        for (int i = 0; i < Y.r; i++) for (int j = 0; j < Y.c; j++) Y.re[j * Y.r + i] = r.y[i][j];
        if (n == 0) {
            List<PlotArg> args = new ArrayList<>(Arrays.asList(PlotArg.num(rowsOf(T)), PlotArg.num(rows(Y, fn)))); in.plot.plot(args, "linear", "linear"); return new Value[0];
        }
        return v(T, Y);
    }
    private static double[][] rowsOf(Mat m) { return rows(m, "ode45"); }
    private static double opt(Struct o, String k, double d) { Value x = o.f.get(k); return x != null && x.size() > 0 ? scalar(x, "ode45") : d; }
}
