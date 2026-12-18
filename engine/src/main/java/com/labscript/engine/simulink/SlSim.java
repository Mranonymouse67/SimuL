package com.labscript.engine.simulink;

import com.labscript.engine.control.ControlException;
import com.labscript.engine.control.Lti;
import com.labscript.engine.num.Cplx;
import com.labscript.engine.num.Poly;
import com.labscript.engine.ode.Ode45;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compiles a {@link SlModel} (flattens subsystems, resolves Goto/From, infers signal widths, orders blocks, finds states) and simulates it.
 * Continuous-time signal-flow models only: no discrete sample times, no zero-crossing detection, no physical-modelling blocks.
 */
public final class SlSim {
    private SlSim() {}

    /** Evaluates a MATLAB expression in the base workspace; {@code where} names the block parameter for error text. */
    public interface Eval { SlNum num(String expr, String where); }

    /** Overrides for the model's configuration (null = use the model's own setting). */
    public static final class Options { public Double start, stop, rtol, atol, maxStep, fixedStep, initialStep; public String solver; }

    /** What one Scope, To Workspace or root Outport block saw: {@code v[port][sample][component]}. */
    public static final class Rec {
        public String path, type; public Map<String, String> p; public int nin; public int[] width; public double[][][] v; public int portNo;
    }
    public static final class Result {
        public double[] t; public double[][] x, y; public final List<Rec> recs = new ArrayList<>(); public String solver; public int steps;
    }

    // ================================================================ compiled network
    private static final class FB {
        String path, name, type; Map<String, String> p; int idx;
        int nin, nout = 1; int[] srcB, srcP, iw, ow; double[][] in, out;
        double s0, s1, s2, s3; double[] v0; int[] sg; String op; double[][] A, B, C, D, M; int xo, nx; double[] x0; SlExpr ex; boolean flag; int portNo;
        double tp; double[] up, yp; boolean seen;   // Derivative: last accepted point (time, input, output)
        boolean sink() { return type.equals("Scope") || type.equals("ToWorkspace") || type.equals("Outport") || type.equals("Terminator") || type.equals("Display"); }
        boolean stateful() { return type.equals("Integrator") || type.equals("TransferFcn") || type.equals("ZeroPole") || type.equals("StateSpace") || type.equals("PID"); }
    }
    private static final class Ctx {
        SlModel.Sys sys; String path; Ctx parent; String owner;
        final Map<String, SlModel.Block> blocks = new LinkedHashMap<>(); final Map<String, Integer> idx = new HashMap<>();
        final Map<String, Ctx> subs = new HashMap<>(); final Map<String, SlModel.Link> in = new HashMap<>(); final Map<String, Integer> portNo = new HashMap<>();
    }

    private static final class Net {
        final SlModel m; final Eval ev; final List<FB> fbs = new ArrayList<>(); final Map<String, Object[]> gotos = new HashMap<>(); List<FB> order, states = new ArrayList<>(), outports = new ArrayList<>();
        int nx; Ctx top; boolean hasDeriv;
        Net(SlModel m, Eval ev) { this.m = m; this.ev = ev; }
        String full(String path) { return m.name + "/" + path; }

        // ---------- flatten
        Ctx build(SlModel.Sys sys, String path, Ctx parent, String owner) {
            Ctx c = new Ctx(); c.sys = sys; c.path = path; c.parent = parent; c.owner = owner;
            for (SlModel.Link l : sys.links) c.in.put(l.dst + "#" + l.dp, l);
            int inN = 0, outN = 0;
            for (SlModel.Block b : sys.blocks.values()) {
                String bp = path.isEmpty() ? b.name : path + "/" + b.name; c.blocks.put(b.name, b);
                switch (b.type) {
                    case "SubSystem":
                        if (b.sub == null) throw new SlException("Subsystem '" + full(bp) + "' has no contents.");
                        c.subs.put(b.name, build(b.sub, bp, c, b.name)); break;
                    case "Inport": { c.portNo.put(b.name, portNum(b, ++inN)); if (parent == null) real(c, b, bp); break; }
                    case "Outport": { c.portNo.put(b.name, portNum(b, ++outN)); if (parent == null) real(c, b, bp); break; }
                    case "Goto": gotos.put(par(b, "GotoTag"), new Object[]{c, b}); break;
                    case "From": break;
                    default:
                        if (!SlModel.supported(b.type)) throw new SlException("Block '" + full(bp) + "' of type '" + b.type + "' is not supported by this build"
                            + " (supported blocks are listed in engine/.../simulink/FUNCTIONALITY.md).");
                        real(c, b, bp);
                }
            }
            return c;
        }
        int portNum(SlModel.Block b, int dflt) { String s = b.p.get("Port"); if (s == null) return dflt; try { return Integer.parseInt(s.trim()); } catch (RuntimeException e) { return dflt; } }
        void real(Ctx c, SlModel.Block b, String bp) {
            FB f = new FB(); f.path = full(bp); f.name = b.name; f.type = b.type; f.p = b.p; f.idx = fbs.size(); f.portNo = c.portNo.getOrDefault(b.name, 0);
            fbs.add(f); c.idx.put(b.name, f.idx);
        }
        String par(SlModel.Block b, String k) { String v = b.p.get(k); return v != null ? v : SlModel.def(b.type, k); }

        // ---------- connectivity
        int[] follow(Ctx c, String name, int port, int depth) {
            if (depth > 500) throw new SlException("Goto/From tags form a loop in '" + m.name + "'.");
            SlModel.Block b = c.blocks.get(name);
            if (b == null) throw new SlException("Block '" + name + "' is not in system '" + full(c.path) + "'.");
            switch (b.type) {
                case "SubSystem": {
                    Ctx ic = c.subs.get(name); String on = null;
                    for (Map.Entry<String, Integer> e : ic.portNo.entrySet()) if (ic.blocks.get(e.getKey()).type.equals("Outport") && e.getValue() == port) on = e.getKey();
                    if (on == null) throw new SlException("Subsystem '" + full(ic.path) + "' has no output port " + port + ".");
                    SlModel.Link l = ic.in.get(on + "#1"); return l == null ? null : follow(ic, l.src, l.sp, depth + 1);
                }
                case "Inport":
                    if (c.parent != null) {
                        SlModel.Link l = c.parent.in.get(c.owner + "#" + c.portNo.get(name)); return l == null ? null : follow(c.parent, l.src, l.sp, depth + 1);
                    }
                    return new int[]{c.idx.get(name), port};
                case "From": {
                    String tag = par(b, "GotoTag"); Object[] g = gotos.get(tag);
                    if (g == null) throw new SlException("No Goto block with tag '" + tag + "' for From block '" + full(c.path.isEmpty() ? name : c.path + "/" + name) + "'.");
                    Ctx gc = (Ctx) g[0]; SlModel.Block gb = (SlModel.Block) g[1]; SlModel.Link l = gc.in.get(gb.name + "#1"); return l == null ? null : follow(gc, l.src, l.sp, depth + 1);
                }
                default: return new int[]{c.idx.get(name), port};
            }
        }
        void connect(Ctx c) {
            for (Map.Entry<String, Integer> e : c.idx.entrySet()) {
                FB f = fbs.get(e.getValue()); f.nin = nin(f); f.srcB = new int[f.nin]; f.srcP = new int[f.nin]; Arrays.fill(f.srcB, -1);
                for (int k = 1; k <= f.nin; k++) {
                    SlModel.Link l = c.in.get(f.name + "#" + k); if (l == null) continue;
                    int[] s = follow(c, l.src, l.sp, 0); if (s != null) { f.srcB[k - 1] = s[0]; f.srcP[k - 1] = s[1]; }
                }
            }
            for (Ctx s : c.subs.values()) connect(s);
        }

        // ---------- parameters
        String par(FB b, String k) { String v = b.p.get(k); return v != null ? v : SlModel.def(b.type, k); }
        SlNum num(FB b, String k) {
            String s = par(b, k); if (s == null) throw new SlException("Block '" + b.path + "' has no parameter '" + k + "'.");
            return ev.num(s, "'" + b.path + "' parameter '" + k + "'");
        }
        double scalar(FB b, String k) { return num(b, k).scalar(); }
        int[] signs(FB b, String allowed) {
            String s = par(b, "Inputs").replace("|", "").replace(" ", "");
            if (s.matches("\\d+")) { int n = Integer.parseInt(s); int[] o = new int[n]; Arrays.fill(o, 1); return o; }
            int[] o = new int[s.length()];
            for (int i = 0; i < o.length; i++) { int k = allowed.indexOf(s.charAt(i)); if (k < 0) throw new SlException("Invalid 'Inputs' list '" + s + "' for block '" + b.path + "'."); o[i] = k == 0 ? 1 : -1; }
            if (o.length == 0) throw new SlException("Block '" + b.path + "' needs at least one input.");
            return o;
        }
        int nin(FB b) {
            switch (b.type) {
                case "Step": case "Constant": case "Sin": case "Clock": case "Ramp": case "Ground": case "Inport": return 0;
                case "Sum": b.sg = signs(b, "+-"); return b.sg.length;
                case "Product": b.sg = signs(b, "*/"); return b.sg.length;
                case "Mux": { SlNum n = num(b, "Inputs"); return n.size() == 1 ? (int) n.scalar() : n.size(); }
                case "Switch": return 3;
                case "Math": { String o = par(b, "Operator"); return o.equals("pow") || o.equals("hypot") || o.equals("rem") || o.equals("mod") ? 2 : 1; }
                case "Trigonometry": return par(b, "Operator").equals("atan2") ? 2 : 1;
                case "Scope": { int n = (int) scalar(b, "NumInputPorts"); return Math.max(n, 1); }
                default: return 1;
            }
        }
        double[] polyRe(Cplx[] r) { Cplx[] a = Poly.fromRoots(r); double[] o = new double[a.length]; for (int i = 0; i < o.length; i++) o[i] = a[i].re; return o; }
        void resolve(FB b) {
            switch (b.type) {
                case "Step": b.s0 = scalar(b, "Time"); b.s1 = scalar(b, "Before"); b.s2 = scalar(b, "After"); break;
                case "Constant": b.v0 = num(b, "Value").vec(); if (b.v0.length == 0) throw new SlException("Constant block '" + b.path + "' has an empty value."); break;
                case "Sin": b.s0 = scalar(b, "Amplitude"); b.s1 = scalar(b, "Frequency"); b.s2 = scalar(b, "Phase"); b.s3 = scalar(b, "Bias");
                    if (!par(b, "SineType").equals("Time based")) throw new SlException("Sine Wave block '" + b.path + "': only 'Time based' sine type is supported."); break;
                case "Ramp": b.s0 = scalar(b, "Slope"); b.s1 = scalar(b, "Start"); b.s2 = scalar(b, "X0"); break;
                case "Gain": { SlNum k = num(b, "Gain"); b.M = k.rows(); b.flag = par(b, "Multiplication").startsWith("Matrix") && k.size() > 1; break; }
                case "Integrator": {
                    b.v0 = num(b, "InitialCondition").vec(); b.flag = par(b, "LimitOutput").equals("on"); if (b.flag) { b.s0 = scalar(b, "LowerSaturationLimit"); b.s1 = scalar(b, "UpperSaturationLimit"); }
                    if (!par(b, "ExternalReset").equals("none")) throw new SlException("Integrator '" + b.path + "': external reset is not supported.");
                    if (!par(b, "InitialConditionSource").equals("internal")) throw new SlException("Integrator '" + b.path + "': external initial condition is not supported.");
                    break;
                }
                case "TransferFcn": {
                    double[] n = num(b, "Numerator").vec(), d = num(b, "Denominator").vec(); realise(b, n, d); break;
                }
                case "ZeroPole": {
                    Cplx[] z = num(b, "Zeros").cplx(), p = num(b, "Poles").cplx(); double k = scalar(b, "Gain");
                    if (z.length > p.length) throw new SlException("Zero-Pole block '" + b.path + "' has more zeros than poles.");
                    double[] n = polyRe(z), d = polyRe(p); for (int i = 0; i < n.length; i++) n[i] *= k; realise(b, n, d); break;
                }
                case "StateSpace": {
                    SlNum a = num(b, "A"), bb = num(b, "B"), c = num(b, "C"), dd = num(b, "D"), x0 = num(b, "X0"); int n = a.r;
                    if (a.r != a.c) throw new SlException("State-Space block '" + b.path + "': A must be square.");
                    if (bb.r != n || c.c != n) throw new SlException("State-Space block '" + b.path + "': A, B and C have inconsistent dimensions.");
                    b.A = a.rows(); b.B = bb.rows(); b.C = c.rows();
                    if (dd.r == c.r && dd.c == bb.c) b.D = dd.rows();
                    else if (dd.size() == 1 && dd.scalar() == 0) b.D = new double[c.r][bb.c];
                    else throw new SlException("State-Space block '" + b.path + "': D must be " + c.r + "-by-" + bb.c + ".");
                    b.nx = n; b.x0 = new double[n]; if (x0.size() == 1) Arrays.fill(b.x0, x0.scalar()); else if (x0.size() == n) b.x0 = x0.vec(); else throw new SlException("State-Space block '" + b.path + "': X0 must have " + n + " elements.");
                    break;
                }
                case "Saturation": b.s0 = scalar(b, "LowerLimit"); b.s1 = scalar(b, "UpperLimit"); if (b.s0 > b.s1) throw new SlException("Saturation '" + b.path + "': upper limit must be at least the lower limit."); break;
                case "DeadZone": b.s0 = scalar(b, "LowerValue"); b.s1 = scalar(b, "UpperValue"); break;
                case "Math": b.op = par(b, "Operator"); break;
                case "Trigonometry": b.op = par(b, "Operator"); break;
                case "Fcn": {
                    final FB fb = b;
                    b.ex = SlExpr.compile(par(b, "Expr"), nm -> { try { return ev.num(nm, "'" + fb.path + "' parameter 'Expr'").scalar(); } catch (SlException e) { return null; } });
                    break;
                }
                case "Switch": {
                    b.s0 = scalar(b, "Threshold"); String c = par(b, "Criteria").replace(" ", "");
                    b.op = c.equals("u2>=Threshold") ? ">=" : c.equals("u2>Threshold") ? ">" : c.equals("u2~=0") ? "!=" : null;
                    if (b.op == null) throw new SlException("Switch '" + b.path + "': unsupported criteria '" + par(b, "Criteria") + "'."); break;
                }
                case "Demux": { SlNum n = num(b, "Outputs"); b.nout = n.size() == 1 ? (int) n.scalar() : n.size(); b.v0 = n.size() == 1 ? null : n.vec(); break; }
                case "Mux": { SlNum n = num(b, "Inputs"); b.v0 = n.size() == 1 ? null : n.vec(); break; }
                case "PID": pid(b); break;
                case "Outport": case "Inport": break;
                case "Scope": case "ToWorkspace": case "Terminator": case "Display": case "Abs": case "Sign": case "Ground": case "Clock": break;
                default: break;
            }
            if (b.sink()) b.nout = 0;
        }
        /** Parallel PID with a filtered derivative, as state space: u = P e + I xI + D N (e - xF), xI' = e, xF' = N (e - xF). */
        void pid(FB b) {
            String ctl = par(b, "Controller").trim(); String td = par(b, "TimeDomain");
            if (!td.startsWith("Continuous")) throw new SlException("PID Controller '" + b.path + "': only the continuous-time form is supported.");
            boolean hp = ctl.contains("P"), hi = ctl.contains("I"), hd = ctl.contains("D");
            if (!(ctl.equals("PID") || ctl.equals("PI") || ctl.equals("PD") || ctl.equals("P") || ctl.equals("I") || ctl.equals("D")))
                throw new SlException("PID Controller '" + b.path + "': controller type '" + ctl + "' is not supported.");
            double kp = hp ? scalar(b, "P") : 0, ki = hi ? scalar(b, "I") : 0, kd = hd ? scalar(b, "D") : 0, nf = hd ? scalar(b, "N") : 0;
            if (hd && !(nf > 0)) throw new SlException("PID Controller '" + b.path + "': the filter coefficient N must be positive.");
            int n = (hi ? 1 : 0) + (hd ? 1 : 0); b.nx = n; b.A = new double[n][n]; b.B = new double[n][1]; b.C = new double[1][n]; b.x0 = new double[n];
            double d = kp; int k = 0;
            if (hi) { b.B[k][0] = 1; b.C[0][k] = ki; b.x0[k] = scalar(b, "InitialConditionForIntegrator"); k++; }
            if (hd) { b.A[k][k] = -nf; b.B[k][0] = nf; b.C[0][k] = -kd * nf; d += kd * nf; b.x0[k] = scalar(b, "InitialConditionForFilter"); }
            b.D = new double[][]{{d}};
        }
        void realise(FB b, double[] num, double[] den) {
            try {
                double[][][] s = Lti.tf2ss(num, den); b.A = s[0]; b.B = s[1]; b.C = s[2]; b.D = s[3]; b.nx = b.A.length; b.x0 = new double[b.nx];
            } catch (ControlException e) {
                throw new SlException("Error in '" + b.path + "': " + (e.getMessage().contains("proper") ? "The order of the denominator must be greater than or equal to the order of the numerator." : e.getMessage()));
            }
        }

        // ---------- widths
        void widths() {
            for (FB b : fbs) { b.ow = new int[b.nout]; b.iw = new int[b.nin]; }
            int unknown = 0; for (FB b : fbs) for (int k = 0; k < b.nout; k++) { b.ow[k] = fixedWidth(b); if (b.ow[k] == 0) unknown++; }
            while (unknown > 0) {
                boolean progress = false;
                for (FB b : fbs) {
                    if (b.nout == 0 || b.ow[0] != 0) continue;
                    boolean all = true; for (int k = 0; k < b.nin; k++) if (b.srcB[k] >= 0 && fbs.get(b.srcB[k]).ow[b.srcP[k] - 1] == 0) all = false;
                    if (all) { setWidth(b, false); progress = true; unknown--; }
                }
                if (!progress) {   // feedback loop with no fixed width: take the widest known input
                    for (FB b : fbs) if (b.nout > 0 && b.ow[0] == 0) { setWidth(b, true); unknown--; break; }
                }
            }
            for (FB b : fbs) for (int k = 0; k < b.nin; k++) {
                if (b.srcB[k] < 0) { b.iw[k] = 1; continue; }
                FB s = fbs.get(b.srcB[k]);
                if (b.srcP[k] > s.nout || b.srcP[k] < 1) throw new SlException("Block '" + s.path + "' has no output port " + b.srcP[k] + ".");
                b.iw[k] = s.ow[b.srcP[k] - 1];
            }
        }
        int fixedWidth(FB b) {
            switch (b.type) {
                case "Step": case "Sin": case "Clock": case "Ramp": case "Ground": case "Inport": case "TransferFcn": case "ZeroPole": case "Fcn": case "PID": return 1;
                case "Constant": return b.v0.length;
                case "StateSpace": return b.C.length;
                case "Gain": return b.flag ? b.M.length : 0;
                case "Integrator": return b.v0.length > 1 ? b.v0.length : 0;
                case "Demux": return 1;
                default: return b.nout == 0 ? 1 : 0;
            }
        }
        int inW(FB b, int k) { if (b.srcB[k] < 0) return 1; return fbs.get(b.srcB[k]).ow[b.srcP[k] - 1]; }
        void setWidth(FB b, boolean fallback) {
            if (b.type.equals("Demux")) return;
            int w = 1;
            if (b.type.equals("Mux")) { w = 0; for (int k = 0; k < b.nin; k++) w += Math.max(inW(b, k), 1); }
            else for (int k = 0; k < b.nin; k++) w = Math.max(w, inW(b, k));
            if (b.type.equals("Switch")) w = Math.max(inW(b, 0), inW(b, 2));
            b.ow[0] = w;
        }
        void demuxWidths() {
            for (FB b : fbs) if (b.type.equals("Demux")) {
                int w = b.srcB[0] < 0 ? 1 : fbs.get(b.srcB[0]).ow[b.srcP[0] - 1]; b.iw[0] = w; b.ow = new int[b.nout];
                if (b.v0 != null) {
                    int sum = 0; for (double d : b.v0) sum += (int) d;
                    if (sum != w) throw new SlException("Demux '" + b.path + "': input width " + w + " does not match the output widths (total " + sum + ").");
                    for (int i = 0; i < b.nout; i++) b.ow[i] = (int) b.v0[i];
                } else {
                    if (w % b.nout != 0) throw new SlException("Demux '" + b.path + "': input width " + w + " cannot be split into " + b.nout + " equal outputs.");
                    Arrays.fill(b.ow, w / b.nout);
                }
            }
        }
        void checkWidths() {
            for (FB b : fbs) {
                if (b.type.equals("StateSpace") && b.iw[0] != b.B[0].length) throw new SlException("Input port 1 of '" + b.path + "' has width " + b.iw[0] + " but the block expects " + b.B[0].length + ".");
                if ((b.type.equals("TransferFcn") || b.type.equals("ZeroPole") || b.type.equals("PID")) && b.iw[0] != 1) throw new SlException("Input port 1 of '" + b.path + "' must be scalar (width is " + b.iw[0] + ").");
                if (b.type.equals("Gain") && b.flag && b.iw[0] != b.M[0].length) throw new SlException("Input port 1 of '" + b.path + "' has width " + b.iw[0] + " but the gain matrix has " + b.M[0].length + " columns.");
                if (b.type.equals("Mux") && b.v0 != null) for (int k = 0; k < b.nin; k++) if (b.iw[k] != (int) b.v0[k]) throw new SlException("Mux '" + b.path + "': input " + (k + 1) + " has width " + b.iw[k] + " but " + (int) b.v0[k] + " is expected.");
                if (b.type.equals("Scope") || b.type.equals("ToWorkspace") || b.type.equals("Outport")) { /* any width */ }
                for (int k = 0; k < b.nin; k++) if (b.iw[k] != 1 && elementwise(b)) for (int j = 0; j < b.nin; j++) if (b.iw[j] != 1 && b.iw[j] != b.iw[k])
                    throw new SlException("Input widths of '" + b.path + "' do not match (" + b.iw[k] + " and " + b.iw[j] + ").");
            }
        }
        boolean elementwise(FB b) { return b.type.equals("Sum") || b.type.equals("Product"); }

        // ---------- states
        void allocate() {
            int off = 0;
            for (FB b : fbs) {
                if (b.type.equals("Integrator")) {
                    b.nx = b.ow[0]; b.x0 = new double[b.nx];
                    if (b.v0.length == 1) Arrays.fill(b.x0, b.v0[0]); else if (b.v0.length == b.nx) b.x0 = b.v0.clone();
                    else throw new SlException("Integrator '" + b.path + "': initial condition has " + b.v0.length + " elements but the signal has width " + b.nx + ".");
                }
                if (b.stateful()) { b.xo = off; off += b.nx; states.add(b); }
            }
            nx = off;
        }

        // ---------- order
        void sort() {
            int n = fbs.size(); int[] indeg = new int[n]; List<List<Integer>> adj = new ArrayList<>(); for (int i = 0; i < n; i++) adj.add(new ArrayList<Integer>());
            for (FB b : fbs) for (int k = 0; k < b.nin; k++) {
                if (b.srcB[k] < 0 || !feedthrough(b)) continue;
                adj.get(b.srcB[k]).add(b.idx); indeg[b.idx]++;
            }
            List<Integer> q = new ArrayList<>(); for (int i = 0; i < n; i++) if (indeg[i] == 0) q.add(i);
            order = new ArrayList<>();
            for (int h = 0; h < q.size(); h++) { int i = q.get(h); order.add(fbs.get(i)); for (int j : adj.get(i)) if (--indeg[j] == 0) q.add(j); }
            if (order.size() < n) {
                boolean[] left = new boolean[n]; for (int i = 0; i < n; i++) left[i] = indeg[i] > 0;
                boolean changed = true;   // peel blocks that only lead out of the cycle
                while (changed) { changed = false; for (int i = 0; i < n; i++) if (left[i]) { boolean out = false; for (int j : adj.get(i)) if (left[j]) out = true; if (!out) { left[i] = false; changed = true; } } }
                StringBuilder sb = new StringBuilder("Block diagram '" + m.name + "' contains 1 algebraic loop(s).\nFound algebraic loop containing block(s):");
                for (int i = 0; i < n; i++) if (left[i]) sb.append("\n    '").append(fbs.get(i).path).append('\'');
                throw new SlException(sb.toString());
            }
            for (FB b : fbs) if (b.type.equals("Outport")) outports.add(b);
            outports.sort((a, c) -> Integer.compare(a.portNo, c.portNo));
        }
        boolean feedthrough(FB b) {
            switch (b.type) {
                case "Integrator": return false;
                case "TransferFcn": case "ZeroPole": case "StateSpace": case "PID": for (double[] r : b.D) for (double v : r) if (v != 0) return true; return false;
                default: return true;
            }
        }
    }

    // ================================================================ evaluation
    private static double g(double[] a, int i) { return a.length == 1 ? a[0] : a[i]; }
    private static final double[] ZERO = {0};

    private static void gather(Net n, FB b) {
        if (b.in == null) b.in = new double[b.nin][];
        for (int k = 0; k < b.nin; k++) b.in[k] = b.srcB[k] < 0 ? ZERO : n.fbs.get(b.srcB[k]).out[b.srcP[k] - 1];
    }
    private static void calc(FB b, double t, double[] x) {
        double[][] in = b.in; double[] y = b.nout > 0 ? b.out[0] : null;
        switch (b.type) {
            case "Step": y[0] = t >= b.s0 ? b.s2 : b.s1; break;
            case "Constant": System.arraycopy(b.v0, 0, y, 0, y.length); break;
            case "Sin": y[0] = b.s0 * Math.sin(b.s1 * t + b.s2) + b.s3; break;
            case "Clock": y[0] = t; break;
            case "Ramp": y[0] = t <= b.s1 ? b.s2 : b.s2 + b.s0 * (t - b.s1); break;
            case "Ground": case "Inport": y[0] = 0; break;
            case "Sum": for (int i = 0; i < y.length; i++) { double s = 0; for (int k = 0; k < b.nin; k++) s += b.sg[k] * g(in[k], i); y[i] = s; } break;
            case "Product": for (int i = 0; i < y.length; i++) { double s = 1; for (int k = 0; k < b.nin; k++) { if (b.sg[k] > 0) s *= g(in[k], i); else s /= g(in[k], i); } y[i] = s; } break;
            case "Gain":
                if (b.flag) { for (int r = 0; r < y.length; r++) { double s = 0; for (int c = 0; c < b.M[r].length; c++) s += b.M[r][c] * in[0][c]; y[r] = s; } }
                else { for (int i = 0; i < y.length; i++) { double k = b.M.length == 1 && b.M[0].length == 1 ? b.M[0][0] : b.M[i % b.M.length][b.M.length == 1 ? i % b.M[0].length : 0]; y[i] = k * g(in[0], i); } }
                break;
            case "Integrator":
                for (int i = 0; i < y.length; i++) { double v = x[b.xo + i]; if (b.flag) v = Math.min(Math.max(v, b.s0), b.s1); y[i] = v; } break;
            case "TransferFcn": case "ZeroPole": case "StateSpace": case "PID":
                for (int r = 0; r < y.length; r++) {
                    double s = 0; for (int c = 0; c < b.nx; c++) s += b.C[r][c] * x[b.xo + c];
                    for (int c = 0; c < b.D[r].length; c++) s += b.D[r][c] * in[0][b.D[r].length == 1 ? 0 : c];
                    y[r] = s;
                }
                break;
            case "Derivative":
                // Simulink's rule: (u - u_prev) / (t - t_prev) against the last accepted solver point; no filter state, so no error amplification.
                if (!b.seen) { b.seen = true; b.tp = t; b.up = in[0].clone(); b.yp = new double[y.length]; }
                if (t > b.tp) for (int i = 0; i < y.length; i++) y[i] = (g(in[0], i) - g(b.up, i)) / (t - b.tp);
                else System.arraycopy(b.yp, 0, y, 0, y.length);
                break;
            case "Saturation": for (int i = 0; i < y.length; i++) y[i] = Math.min(Math.max(g(in[0], i), b.s0), b.s1); break;
            case "DeadZone": for (int i = 0; i < y.length; i++) { double u = g(in[0], i); y[i] = u >= b.s1 ? u - b.s1 : u <= b.s0 ? u - b.s0 : 0; } break;
            case "Abs": for (int i = 0; i < y.length; i++) y[i] = Math.abs(g(in[0], i)); break;
            case "Sign": for (int i = 0; i < y.length; i++) y[i] = Math.signum(g(in[0], i)); break;
            case "Math": for (int i = 0; i < y.length; i++) y[i] = math(b.op, g(in[0], i), b.nin > 1 ? g(in[1], i) : 0); break;
            case "Trigonometry": for (int i = 0; i < y.length; i++) y[i] = trig(b.op, g(in[0], i), b.nin > 1 ? g(in[1], i) : 0); break;
            case "Fcn": y[0] = b.ex.eval(in[0]); break;
            case "Switch": {
                double c = in[1][0]; boolean pass = b.op.equals(">=") ? c >= b.s0 : b.op.equals(">") ? c > b.s0 : c != 0;
                for (int i = 0; i < y.length; i++) y[i] = pass ? g(in[0], i) : g(in[2], i); break;
            }
            case "Mux": { int o = 0; for (int k = 0; k < b.nin; k++) for (int i = 0; i < in[k].length; i++) y[o++] = in[k][i]; break; }
            case "Demux": { int o = 0; for (int k = 0; k < b.nout; k++) for (int i = 0; i < b.out[k].length; i++) b.out[k][i] = in[0][o++]; break; }
            default: break;   // sinks
        }
    }
    private static double math(String op, double u, double v) {
        switch (op) {
            case "exp": return Math.exp(u); case "log": return Math.log(u); case "10^u": return Math.pow(10, u); case "log10": return Math.log10(u);
            case "magnitude^2": case "square": return u * u; case "sqrt": return Math.sqrt(u); case "pow": return Math.pow(u, v); case "reciprocal": return 1 / u;
            case "hypot": return Math.hypot(u, v); case "rem": return v == 0 ? u : u % v; case "mod": return v == 0 ? u : u - Math.floor(u / v) * v;
            default: throw new SlException("Math Function operator '" + op + "' is not supported.");
        }
    }
    private static double trig(String op, double u, double v) {
        switch (op) {
            case "sin": return Math.sin(u); case "cos": return Math.cos(u); case "tan": return Math.tan(u); case "asin": return Math.asin(u); case "acos": return Math.acos(u);
            case "atan": return Math.atan(u); case "atan2": return Math.atan2(u, v); case "sinh": return Math.sinh(u); case "cosh": return Math.cosh(u); case "tanh": return Math.tanh(u);
            default: throw new SlException("Trigonometric Function operator '" + op + "' is not supported.");
        }
    }
    /** An accepted solver point: Derivative blocks take it as their new reference (inputs were gathered by the latest {@link #outputs} call at time t). */
    private static void accept(Net n, double t, double[] x) {
        if (!n.hasDeriv) return;
        outputs(n, t, x);
        for (FB b : n.fbs) if (b.type.equals("Derivative")) { b.tp = t; b.up = b.in[0].clone(); b.yp = b.out[0].clone(); }
    }
    private static void outputs(Net n, double t, double[] x) { for (FB b : n.order) { gather(n, b); calc(b, t, x); } }
    private static double[] deriv(Net n, double t, double[] x) {
        outputs(n, t, x); double[] dx = new double[n.nx];
        for (FB b : n.states) {
            gather(n, b); double[][] in = b.in;
            switch (b.type) {
                case "Integrator":
                    for (int i = 0; i < b.nx; i++) {
                        double d = g(in[0], i), xi = x[b.xo + i];
                        if (b.flag && ((xi >= b.s1 && d > 0) || (xi <= b.s0 && d < 0))) d = 0;
                        dx[b.xo + i] = d;
                    }
                    break;
                default:
                    for (int r = 0; r < b.nx; r++) {
                        double s = 0; for (int c = 0; c < b.nx; c++) s += b.A[r][c] * x[b.xo + c];
                        for (int c = 0; c < b.B[r].length; c++) s += b.B[r][c] * in[0][b.B[r].length == 1 ? 0 : c];
                        dx[b.xo + r] = s;
                    }
            }
        }
        return dx;
    }

    // ================================================================ fixed-step tableaus
    private static final double[][][] FA = {
        {{}},
        {{}, {1}},
        {{}, {.5}, {0, .75}},
        {{}, {.5}, {0, .5}, {0, 0, 1}},
        {{}, {1.0 / 5}, {3.0 / 40, 9.0 / 40}, {44.0 / 45, -56.0 / 15, 32.0 / 9}, {19372.0 / 6561, -25360.0 / 2187, 64448.0 / 6561, -212.0 / 729}, {9017.0 / 3168, -355.0 / 33, 46732.0 / 5247, 49.0 / 176, -5103.0 / 18656}}};
    private static final double[][] FB_ = {{1}, {.5, .5}, {2.0 / 9, 1.0 / 3, 4.0 / 9}, {1.0 / 6, 1.0 / 3, 1.0 / 3, 1.0 / 6}, {35.0 / 384, 0, 500.0 / 1113, 125.0 / 192, -2187.0 / 6784, 11.0 / 84}};
    private static final double[][] FC = {{0}, {0, 1}, {0, .5, .75}, {0, .5, .5, 1}, {0, 1.0 / 5, 3.0 / 10, 4.0 / 5, 8.0 / 9, 1}};

    private static double[][] fixed(Net n, int order, double t0, double tf, double h, double[] x0, List<Double> ts) {
        double[][] A = FA[order - 1]; double[] w = FB_[order - 1], c = FC[order - 1]; int s = w.length;
        List<double[]> xs = new ArrayList<>(); double[] x = x0.clone(); ts.add(t0); xs.add(x.clone());
        int steps = (int) Math.ceil((tf - t0) / h - 1e-9);
        for (int k = 0; k < steps; k++) {
            com.labscript.engine.Cancel.check();
            double t = t0 + k * h, hh = Math.min(h, tf - t); double[][] f = new double[s][];
            for (int i = 0; i < s; i++) {
                double[] xi = x.clone(); for (int j = 0; j < i; j++) { double a = A[i][j]; if (a != 0) for (int q = 0; q < xi.length; q++) xi[q] += hh * a * f[j][q]; }
                f[i] = deriv(n, t + c[i] * hh, xi);
            }
            for (int i = 0; i < s; i++) for (int q = 0; q < x.length; q++) x[q] += hh * w[i] * f[i][q];
            double tn = k == steps - 1 ? tf : t0 + (k + 1) * h; ts.add(tn); xs.add(x.clone()); accept(n, tn, x);
        }
        return xs.toArray(new double[0][]);
    }

    // ================================================================ run
    public static Result run(SlModel m, Options o, Eval ev) {
        Net n = new Net(m, ev);
        n.top = n.build(m.root, "", null, null);
        n.connect(n.top);
        for (FB b : n.fbs) n.resolve(b);
        n.widths(); n.demuxWidths(); n.checkWidths(); n.allocate();
        for (FB b : n.fbs) { b.out = new double[b.nout][]; for (int k = 0; k < b.nout; k++) b.out[k] = new double[b.ow[k]]; }
        n.sort();
        for (FB b : n.fbs) if (b.type.equals("Derivative")) n.hasDeriv = true;

        double t0 = o.start != null ? o.start : cfgNum(m, ev, "StartTime", 0), tf = o.stop != null ? o.stop : cfgNum(m, ev, "StopTime", 10);
        if (!(tf >= t0)) throw new SlException("Simulation stop time (" + tf + ") must not be less than the start time (" + t0 + ").");
        String solver = o.solver != null ? o.solver : m.cfgGet("Solver"); if (solver == null) solver = "ode45";
        double rtol = o.rtol != null ? o.rtol : cfgNum(m, ev, "RelTol", 1e-3), atol = o.atol != null ? o.atol : cfgNum(m, ev, "AbsTol", 1e-6);
        double maxStep = o.maxStep != null ? o.maxStep : cfgNum(m, ev, "MaxStep", (tf - t0) / 50);
        double h0 = o.initialStep != null ? o.initialStep : cfgNum(m, ev, "InitialStep", Double.NaN);
        double fixedStep = o.fixedStep != null ? o.fixedStep : cfgNum(m, ev, "FixedStep", (tf - t0) / 50);
        int fo = solver.matches("ode[1-5]") ? solver.charAt(3) - '0' : solver.startsWith("FixedStep") ? 3 : 0;

        double[] x0 = new double[n.nx]; for (FB b : n.states) System.arraycopy(b.x0, 0, x0, b.xo, b.nx);
        double[] T; double[][] X;
        if (tf == t0) { T = new double[]{t0}; X = new double[][]{x0}; }
        else if (n.nx == 0) {
            int k = Math.max(1, (int) Math.ceil((tf - t0) / (fo > 0 ? fixedStep : maxStep) - 1e-9)); T = new double[k + 1]; X = new double[k + 1][0];
            for (int i = 0; i <= k; i++) T[i] = i == k ? tf : t0 + i * (tf - t0) / k;
        } else if (fo > 0) {
            if (!(fixedStep > 0)) throw new SlException("The fixed step size must be positive.");
            List<Double> ts = new ArrayList<>(); X = fixed(n, fo, t0, tf, fixedStep, x0, ts); T = new double[ts.size()]; for (int i = 0; i < T.length; i++) T[i] = ts.get(i);
        } else {
            Ode45.Options oo = new Ode45.Options(); oo.rtol = rtol; oo.atol = atol; oo.hmax = maxStep; oo.h0 = h0; oo.refine = 1; oo.onStep = (tt, yy) -> accept(n, tt, yy);
            Ode45.Result r = Ode45.solve((t, y) -> deriv(n, t, y), new double[]{t0, tf}, x0, oo); T = r.t; X = r.y;
        }

        Result res = new Result(); res.t = T; res.x = X; res.solver = fo > 0 ? "ode" + fo : "ode45"; res.steps = T.length - 1;
        int ny = 0; for (FB b : n.outports) ny += b.iw[0]; res.y = new double[T.length][ny];
        List<FB> sinks = new ArrayList<>(); for (FB b : n.fbs) if (b.type.equals("Scope") || b.type.equals("ToWorkspace")) sinks.add(b);
        List<Rec> recs = new ArrayList<>();
        for (FB b : sinks) {
            Rec r = new Rec(); r.path = b.path; r.type = b.type; r.p = b.p; r.nin = b.nin; r.width = b.iw.clone(); r.v = new double[b.nin][T.length][]; recs.add(r);
        }
        for (FB b : n.fbs) b.seen = false;   // the logging pass replays the accepted points in order
        for (int s = 0; s < T.length; s++) {
            outputs(n, T[s], X[s]);
            if (n.hasDeriv) accept(n, T[s], X[s]);
            for (int q = 0; q < sinks.size(); q++) { FB b = sinks.get(q); for (int k = 0; k < b.nin; k++) recs.get(q).v[k][s] = b.in[k].clone(); }
            int col = 0; for (FB b : n.outports) { for (double v : b.in[0]) res.y[s][col++] = v; }
        }
        res.recs.addAll(recs);
        return res;
    }

    private static double cfgNum(SlModel m, Eval ev, String key, double dflt) {
        String s = m.cfgGet(key); if (s == null || s.equals("auto") || s.isEmpty()) return dflt;
        return ev.num(s, "model parameter '" + key + "'").scalar();
    }
}
