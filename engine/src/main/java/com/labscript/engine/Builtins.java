package com.labscript.engine;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleBinaryOperator;
import java.util.function.DoubleUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Core builtins (port of builtins.py, stage 1 subset). */
final class Builtins {
    interface Fn { Value[] call(Value[] a, int nargout); }
    private interface One { Value call(Value[] a); }

    private final Interp in;
    private final Map<String, Fn> map = new HashMap<>();

    Builtins(Interp in) {
        this.in = in;
        constants(); math(); arrays(); numerics(); queries(); strings(); workspace();
        new ControlLib(in, this).install(); new PlotLib(in, this).install(); new HostLib(in, this).install(); new MoreLib(in, this).install(); new ExtraLib(in, this).install(); new OptLib(in, this).install(); new StrLib(in, this).install(); new SimLib(in, this).install();
        new PortNumerics(in, this).install(); new PortControl(in, this).install(); new PortArrays(in, this).install(); new PortLab(in, this).install(); new PortCompat(in, this).install();
    }

    /** Registers (or replaces) a builtin; used by ControlLib and PlotLib. */
    void put(String name, Fn f) { map.put(name, f); }

    /** The registered builtin of this name, or null (lets a later library wrap an earlier one). */
    Fn get(String name) { return map.get(name); }

    /** Functions that arrived after R2010a: registered always, but invisible in strict mode. (`in.strict` is not yet set while this class is constructed, so this is checked at lookup time.) */
    private static final java.util.Set<String> STRICT_UNDEFINED = new java.util.HashSet<>(java.util.Arrays.asList("isrow", "iscolumn"));

    private boolean hidden(String name) { return in.strict && STRICT_UNDEFINED.contains(name); }

    boolean has(String name) { return map.containsKey(name) && !hidden(name); }

    /** null if there is no builtin of this name. */
    Value[] call(String name, Value[] args, int nargout) {
        Fn f = map.get(name);
        if (f == null || hidden(name)) return null;
        try { return f.call(args, nargout); }
        catch (ArrayIndexOutOfBoundsException e) {
            if (args.length < 3) throw new MError("Not enough input arguments.", name);
            throw e;
        }
    }

    private void def(String name, One f) { map.put(name, (a, n) -> new Value[]{f.call(a)}); }
    private void cmd(String name, java.util.function.Consumer<Value[]> f) {
        map.put(name, (a, n) -> { f.accept(a); return new Value[0]; });
    }

    private static Mat mat(Value v, String fn) { return Ops.num(v, fn); }
    private static double scalar(Value v, String fn) {
        Mat m = mat(v, fn);
        if (m.size() == 0) throw new MError("Input must not be empty.", fn);
        return m.re[0];
    }
    private static String str(Value v) { return v instanceof Mat ? ((Mat) v).string() : ""; }
    /** char(a,b,...) / strvcat: one row per row of every argument (cell elements too), padded with blanks; strvcat drops empty strings. */
    static Mat charRows(Value[] a, boolean dropEmpty) {
        if (a.length == 1 && !(a[0] instanceof CellA) && !dropEmpty) { Mat m = mat(a[0], "char").copy(); m.type = Mat.CHAR; return m; }
        List<String> rows = new ArrayList<>();
        for (Value v : a) {
            List<Value> items = new ArrayList<>();
            if (v instanceof CellA) { for (Value e : ((CellA) v).v) items.add(e); } else items.add(v);
            for (Value e : items) {
                Mat m = mat(e, "char");
                if (m.r > 1) { for (int i = 0; i < m.r; i++) rows.add(m.rowString(i)); }
                else if (!(dropEmpty && m.size() == 0)) rows.add(m.string());
            }
        }
        int w = 0; for (String t : rows) w = Math.max(w, t.length());
        Mat o = new Mat(rows.size(), w); o.type = Mat.CHAR;
        for (int i = 0; i < rows.size(); i++) for (int j = 0; j < w; j++) o.re[j * o.r + i] = j < rows.get(i).length() ? rows.get(i).charAt(j) : ' ';
        return o;
    }

    private static boolean isStr(Value v) { return v instanceof Mat && ((Mat) v).isChar(); }
    private static int[] dims(Value[] a) {
        List<Value> n = new ArrayList<>();
        for (Value v : a) if (!isStr(v)) n.add(v);
        double r = 1, c = 1;
        if (n.size() == 1) {
            Mat x = mat(n.get(0), "size");
            r = x.re[0]; c = x.size() == 1 ? r : x.re[1];
        } else if (n.size() > 1) { r = scalar(n.get(0), "size"); c = scalar(n.get(1), "size"); }
        r = Math.max(r, 0); c = Math.max(c, 0);
        if (r * c > 10_000_000) throw new MError("Maximum variable size allowed by the program is exceeded.");
        return new int[]{(int) r, (int) c};
    }
    private static Mat filled(int[] d, double v) {
        Mat m = new Mat(d[0], d[1]); Arrays.fill(m.re, v); return m;
    }

    private void constants() {
        String[] names = {"pi", "Inf", "inf", "NaN", "nan", "eps"};
        double[] vals = {Math.PI, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.NaN, Double.NaN, Math.ulp(1.0)};
        for (int i = 0; i < names.length; i++) {
            double v = vals[i];
            def(names[i], a -> filled(dims(a), v));
        }
        for (String s : new String[]{"i", "j", "I"}) def(s, a -> { Mat m = Mat.of(0); m.im = new double[]{1}; return m; });
        def("zeros", a -> filled(dims(a), 0));
        def("ones", a -> filled(dims(a), 1));
        def("true", a -> { Mat m = filled(dims(a), 1); m.type = Mat.LOGICAL; return m; });
        def("false", a -> { Mat m = filled(dims(a), 0); m.type = Mat.LOGICAL; return m; });
        def("eye", a -> {
            int[] d = dims(a); Mat m = new Mat(d[0], d[1]);
            for (int i = 0; i < Math.min(d[0], d[1]); i++) m.re[i * d[0] + i] = 1;
            return m;
        });
        def("cell", a -> { int[] d = dims(a); return new CellA(d[0], d[1]); });
    }

    private interface CFn { double[] apply(double re, double im); }
    private void unary(String name, DoubleUnaryOperator f) { unary(name, f, null); }
    /** cf computes the complex result {re, im}; null means the function is real-only. */
    private void unary(String name, DoubleUnaryOperator f, CFn cf) {
        def(name, a -> {
            Mat x = mat(a[0], name);
            if (x.im != null) {
                if (cf == null) throw new MError("Complex input to '" + name + "' is not supported in this build.", name);
                Mat o = new Mat(x.r, x.c); o.im = new double[o.size()];
                for (int i = 0; i < o.size(); i++) { double[] z = cf.apply(x.re[i], x.im[i]); o.re[i] = z[0]; o.im[i] = z[1]; }
                return o.simplify();
            }
            Mat o = new Mat(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = f.applyAsDouble(x.re[i]);
            return o;
        });
    }
    private static double[] cdiv(double[] n, double[] d) {
        double q = d[0] * d[0] + d[1] * d[1];
        return new double[]{(n[0] * d[0] + n[1] * d[1]) / q, (n[1] * d[0] - n[0] * d[1]) / q};
    }
    private static double[] csin(double a, double b) { return new double[]{Math.sin(a) * Math.cosh(b), Math.cos(a) * Math.sinh(b)}; }
    private static double[] ccos(double a, double b) { return new double[]{Math.cos(a) * Math.cosh(b), -Math.sin(a) * Math.sinh(b)}; }
    private static double[] csinh(double a, double b) { return new double[]{Math.sinh(a) * Math.cos(b), Math.cosh(a) * Math.sin(b)}; }
    private static double[] ccosh(double a, double b) { return new double[]{Math.cosh(a) * Math.cos(b), Math.sinh(a) * Math.sin(b)}; }
    private void binary(String name, DoubleBinaryOperator f) {
        def(name, a -> {
            Mat x = mat(a[0], name), y = mat(a[1], name);
            if (!(x.size() == 1 || y.size() == 1 || (x.r == y.r && x.c == y.c))) throw new MError("Matrix dimensions must agree.", name);
            Mat s = x.size() == 1 ? y : x, o = new Mat(s.r, s.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = f.applyAsDouble(x.re[x.size() == 1 ? 0 : i], y.re[y.size() == 1 ? 0 : i]);
            return o;
        });
    }

    private void math() {
        unary("sin", Math::sin, Builtins::csin); unary("cos", Math::cos, Builtins::ccos);
        unary("tan", Math::tan, (a, b) -> cdiv(csin(a, b), ccos(a, b))); unary("atan", Math::atan);
        unary("sinh", Math::sinh, Builtins::csinh); unary("cosh", Math::cosh, Builtins::ccosh);
        unary("tanh", Math::tanh, (a, b) -> cdiv(csinh(a, b), ccosh(a, b)));
        def("complex", a -> {
            Mat x = mat(a[0], "complex"), y = a.length > 1 ? mat(a[1], "complex") : Mat.of(0);
            if (!(x.size() == 1 || y.size() == 1 || (x.r == y.r && x.c == y.c))) throw new MError("Matrix dimensions must agree.", "complex");
            Mat s = x.size() == 1 ? y : x, o = new Mat(s.r, s.c); o.im = new double[o.size()];
            for (int i = 0; i < o.size(); i++) { o.re[i] = x.re[x.size() == 1 ? 0 : i]; o.im[i] = y.re[y.size() == 1 ? 0 : i]; }
            return o;   // stays complex even when every imaginary part is zero, as in MATLAB
        });
        unary("floor", Math::floor); unary("ceil", Math::ceil); unary("sign", Math::signum);
        unary("fix", x -> x < 0 ? Math.ceil(x) : Math.floor(x));
        unary("round", x -> Math.signum(x) * Math.floor(Math.abs(x) + 0.5));
        binary("atan2", Math::atan2); binary("hypot", Math::hypot);
        binary("mod", (x, y) -> y == 0 ? x : x - Math.floor(x / y) * y);
        binary("rem", (x, y) -> y == 0 ? Double.NaN : x % y);
        def("exp", a -> {
            Mat x = mat(a[0], "exp"), o = new Mat(x.r, x.c);
            if (x.im != null) o.im = new double[o.size()];
            for (int i = 0; i < o.size(); i++) {
                double e = Math.exp(x.re[i]);
                if (x.im == null) o.re[i] = e;
                else { o.re[i] = e * Math.cos(x.im[i]); o.im[i] = e * Math.sin(x.im[i]); }
            }
            return o;
        });
        def("sqrt", a -> {
            Mat x = mat(a[0], "sqrt"), o = new Mat(x.r, x.c);
            o.im = new double[o.size()];
            for (int i = 0; i < o.size(); i++) {
                double p = x.re[i], q = x.im(i), h = Math.hypot(p, q);
                if (q == 0) { if (p < 0) o.im[i] = Math.sqrt(-p); else o.re[i] = Math.sqrt(p); }
                else { o.re[i] = Math.sqrt((h + p) / 2); o.im[i] = Math.copySign(Math.sqrt((h - p) / 2), q); }
            }
            return o.simplify();
        });
        String[] logs = {"log", "log10", "log2"};
        double[] scale = {1, Math.log(10), Math.log(2)};
        for (int k = 0; k < logs.length; k++) {
            String name = logs[k];
            double s = scale[k];
            def(name, a -> {
                Mat x = mat(a[0], name), o = new Mat(x.r, x.c);
                o.im = new double[o.size()];
                for (int i = 0; i < o.size(); i++) {
                    double p = x.re[i], q = x.im(i), h = Math.hypot(p, q);
                    o.re[i] = name.equals("log10") && q == 0 ? Math.log10(Math.abs(p)) : Math.log(h) / s;
                    o.im[i] = q == 0 && p >= 0 ? 0 : Math.atan2(q, p) / s;
                }
                return o.simplify();
            });
        }
        parts("abs", (p, q) -> Math.hypot(p, q));
        parts("angle", (p, q) -> Math.atan2(q, p));
        parts("real", (p, q) -> p);
        parts("imag", (p, q) -> q);
        parts("isnan", (p, q) -> Double.isNaN(p) || Double.isNaN(q) ? 1 : 0);
        parts("isinf", (p, q) -> Double.isInfinite(p) || Double.isInfinite(q) ? 1 : 0);
        parts("isfinite", (p, q) -> Double.isFinite(p) && Double.isFinite(q) ? 1 : 0);
        for (String n : new String[]{"isnan", "isinf", "isfinite"}) {
            Fn f = map.get(n);
            map.put(n, (a, k) -> { Value[] r = f.call(a, k); ((Mat) r[0]).type = Mat.LOGICAL; return r; });
        }
        def("conj", a -> {
            Mat x = mat(a[0], "conj").copy();
            if (x.im != null) for (int i = 0; i < x.size(); i++) x.im[i] = -x.im[i];
            return x;
        });
        String[][] alias = {{"plus", "+"}, {"minus", "-"}, {"times", ".*"}, {"mtimes", "*"}, {"rdivide", "./"}, {"power", ".^"}};
        for (String[] p : alias) def(p[0], a -> in.ops.binop(p[1], a[0], a[1]));
    }
    private void parts(String name, DoubleBinaryOperator f) {
        def(name, a -> {
            Mat x = mat(a[0], name), o = new Mat(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = f.applyAsDouble(x.re[i], x.im(i));
            return o;
        });
    }

    // ---- arrays, reductions, linear algebra
    private interface Reduce { double apply(double[] v); }
    private static int dimension(Mat x, Value[] a, int at) {
        return a.length > at ? (int) scalar(a[at], "dim") : x.r == 1 ? 2 : 1;
    }
    /** The k-th vector of x along dimension d. */
    private static int[] line(Mat x, int d, int k) {
        int[] o = new int[d == 1 ? x.r : x.c];
        for (int i = 0; i < o.length; i++) o[i] = d == 1 ? k * x.r + i : i * x.r + k;
        return o;
    }
    private static double[] pick(Mat x, int[] at) {
        double[] v = new double[at.length];
        for (int i = 0; i < at.length; i++) v[i] = x.re[at[i]];
        return v;
    }
    private void reduce(String name, double empty, Reduce f) {
        def(name, a -> {
            Mat x = mat(a[0], name);
            if (x.im != null) return reduceComplex(name, x, a, f);
            if (x.r == 0 && x.c == 0) return Mat.of(empty);
            int d = dimension(x, a, 1), n = d == 1 ? x.c : x.r;
            Mat o = d == 1 ? new Mat(1, n) : new Mat(n, 1);
            for (int k = 0; k < n; k++) o.re[k] = f.apply(pick(x, line(x, d, k)));
            return o;
        });
    }
    /** Complex sum/mean (linear), prod (complex product), any/all (non-zero test); other reductions are real-only. */
    private static Mat reduceComplex(String name, Mat x, Value[] a, Reduce f) {
        int d = dimension(x, a, 1), n = d == 1 ? x.c : x.r;
        Mat o = d == 1 ? new Mat(1, n) : new Mat(n, 1);
        if (name.equals("sum") || name.equals("mean")) {
            o.im = new double[n];
            for (int k = 0; k < n; k++) {
                int[] at = line(x, d, k); double[] re = pick(x, at), im = new double[at.length];
                for (int i = 0; i < at.length; i++) im[i] = x.im[at[i]];
                o.re[k] = f.apply(re); o.im[k] = f.apply(im);
            }
            return o.simplify();
        }
        if (name.equals("prod")) {
            o.im = new double[n];
            for (int k = 0; k < n; k++) {
                int[] at = line(x, d, k); double pr = 1, pi = 0;
                for (int i : at) { double t = pr * x.re[i] - pi * x.im[i]; pi = pr * x.im[i] + pi * x.re[i]; pr = t; }
                o.re[k] = pr; o.im[k] = pi;
            }
            return o.simplify();
        }
        if (name.equals("any") || name.equals("all")) {
            o.type = Mat.LOGICAL;
            for (int k = 0; k < n; k++) {
                int[] at = line(x, d, k); double[] m = new double[at.length];
                for (int i = 0; i < at.length; i++) m[i] = Math.hypot(x.re[at[i]], x.im[at[i]]);
                o.re[k] = f.apply(m);
            }
            return o;
        }
        throw new MError("Complex input to '" + name + "' is not supported in this build.", name);
    }
    private void minMax(String name, boolean max) {
        map.put(name, (a, n) -> {
            Mat x = mat(a[0], name);
            if (a.length >= 2 && mat(a[1], name).size() > 0) {
                Mat y = mat(a[1], name);
                if (!(x.size() == 1 || y.size() == 1 || (x.r == y.r && x.c == y.c))) throw new MError("Matrix dimensions must agree.", name);
                Mat s = x.size() == 1 ? y : x, o = new Mat(s.r, s.c);
                for (int i = 0; i < o.size(); i++) {
                    double p = x.re[x.size() == 1 ? 0 : i], q = y.re[y.size() == 1 ? 0 : i];
                    o.re[i] = Double.isNaN(p) ? q : Double.isNaN(q) ? p : max ? Math.max(p, q) : Math.min(p, q);
                }
                return new Value[]{o};
            }
            if (x.size() == 0) return new Value[]{Mat.empty(), Mat.empty()};
            int d = dimension(x, a, 2), count = d == 1 ? x.c : x.r;
            Mat val = d == 1 ? new Mat(1, count) : new Mat(count, 1), pos = new Mat(val.r, val.c);
            if (x.im != null) val.im = new double[count];
            for (int k = 0; k < count; k++) {
                int[] at = line(x, d, k);
                int best = -1;
                double bv = 0;
                for (int i = 0; i < at.length; i++) {
                    double v = x.im == null ? x.re[at[i]] : Math.hypot(x.re[at[i]], x.im[at[i]]);
                    if (!Double.isNaN(v) && (best < 0 || (max ? v > bv : v < bv))) { best = i; bv = v; }
                }
                best = Math.max(best, 0);
                val.re[k] = x.re[at[best]];
                if (x.im != null) val.im[k] = x.im[at[best]];
                pos.re[k] = best + 1;
            }
            return new Value[]{val, pos};
        });
    }
    private void cumulative(String name, DoubleBinaryOperator f) {
        def(name, a -> {
            Mat x = mat(a[0], name), o = new Mat(x.r, x.c);
            int d = dimension(x, a, 1), n = d == 1 ? x.c : x.r;
            if (x.im != null) {
                o.im = new double[o.size()]; boolean prod = name.equals("cumprod");
                for (int k = 0; k < n; k++) {
                    int[] at = line(x, d, k); double ar = 0, ai = 0;
                    for (int i = 0; i < at.length; i++) {
                        double br = x.re[at[i]], bi = x.im[at[i]];
                        if (i == 0) { ar = br; ai = bi; }
                        else if (prod) { double t = ar * br - ai * bi; ai = ar * bi + ai * br; ar = t; }
                        else { ar += br; ai += bi; }
                        o.re[at[i]] = ar; o.im[at[i]] = ai;
                    }
                }
                return o.simplify();
            }
            for (int k = 0; k < n; k++) {
                int[] at = line(x, d, k);
                double acc = 0;
                for (int i = 0; i < at.length; i++) { acc = i == 0 ? x.re[at[0]] : f.applyAsDouble(acc, x.re[at[i]]); o.re[at[i]] = acc; }
            }
            return o;
        });
    }

    private void arrays() {
        reduce("sum", 0, v -> { double s = 0; for (double d : v) s += d; return s; });
        reduce("prod", 1, v -> { double s = 1; for (double d : v) s *= d; return s; });
        reduce("mean", Double.NaN, v -> { double s = 0; for (double d : v) s += d; return s / v.length; });
        reduce("median", Double.NaN, v -> {
            for (double d : v) if (Double.isNaN(d)) return d;
            Arrays.sort(v);
            int n = v.length;
            return n == 0 ? Double.NaN : (v[(n - 1) / 2] + v[n / 2]) / 2;
        });
        reduce("any", 0, v -> { for (double d : v) if (d != 0) return 1; return 0; });
        reduce("all", 1, v -> { for (double d : v) if (d == 0) return 0; return 1; });
        for (String n : new String[]{"any", "all"}) {
            Fn f = map.get(n);
            map.put(n, (a, k) -> { Value[] r = f.call(a, k); ((Mat) r[0]).type = Mat.LOGICAL; return r; });
        }
        minMax("max", true); minMax("min", false);
        cumulative("cumsum", Double::sum); cumulative("cumprod", (p, q) -> p * q);
        map.put("sort", (a, n) -> {
            Mat x = mat(a[0], "sort");
            boolean desc = false;
            for (int i = 1; i < a.length; i++) desc |= isStr(a[i]) && str(a[i]).equalsIgnoreCase("descend");
            int d = x.r == 1 ? 2 : 1, count = d == 1 ? x.c : x.r;
            Mat o = x.copy(), pos = new Mat(x.r, x.c);
            boolean down = desc;
            for (int k = 0; k < count; k++) {
                int[] at = line(x, d, k);
                Integer[] order = new Integer[at.length];
                for (int i = 0; i < order.length; i++) order[i] = i;
                Arrays.sort(order, (p, q) -> down ? Double.compare(x.re[at[q]], x.re[at[p]]) : Double.compare(x.re[at[p]], x.re[at[q]]));
                for (int i = 0; i < order.length; i++) { o.re[at[i]] = x.re[at[order[i]]]; pos.re[at[i]] = order[i] + 1; }
            }
            return new Value[]{o, pos};
        });
        map.put("find", (a, n) -> {
            Mat x = mat(a[0], "find");
            int limit = a.length > 1 ? (int) scalar(a[1], "find") : Integer.MAX_VALUE;
            List<Integer> hit = new ArrayList<>();
            for (int i = 0; i < x.size() && hit.size() < limit; i++) if (x.re[i] != 0 || x.im(i) != 0) hit.add(i);
            boolean row = x.r == 1 && (n >= 2 || x.c != 1);
            Mat p = new Mat(row ? 1 : hit.size(), row ? hit.size() : 1), q = new Mat(p.r, p.c);
            for (int k = 0; k < hit.size(); k++) {
                int i = hit.get(k);
                p.re[k] = n >= 2 ? i % x.r + 1 : i + 1;
                q.re[k] = n >= 2 ? i / x.r + 1 : 0;
            }
            return n >= 2 ? new Value[]{p, q} : new Value[]{p};
        });
        def("linspace", a -> {
            double lo = scalar(a[0], "linspace"), hi = scalar(a[1], "linspace");
            int n = a.length > 2 ? (int) scalar(a[2], "linspace") : 100;
            Mat o = new Mat(1, Math.max(n, 0));
            for (int i = 0; i < o.c; i++) o.re[i] = i == n - 1 ? hi : lo + (hi - lo) * i / (n - 1);
            return o;
        });
        def("diag", a -> {
            Mat x = mat(a[0], "diag");
            if (x.r == 1 || x.c == 1) {
                Mat o = new Mat(x.size(), x.size());
                for (int i = 0; i < x.size(); i++) o.re[i * x.size() + i] = x.re[i];
                return o;
            }
            Mat o = new Mat(Math.min(x.r, x.c), 1);
            for (int i = 0; i < o.r; i++) o.re[i] = x.re[i * x.r + i];
            return o;
        });
        def("inv", a -> in.ops.inverse(mat(a[0], "inv")));
        def("det", a -> {
            Mat x = mat(a[0], "det");
            if (x.r != x.c) throw new MError("Matrix must be square.", "det");
            if (x.im != null) { double[] d = CLinalg.det(x); Mat o = Mat.of(d[0]); o.im = new double[]{d[1]}; return o.simplify(); }
            int n = x.r;
            double[] m = x.re.clone();
            double sign = 1, logs = 0;
            for (int k = 0; k < n; k++) {
                int p = k;
                for (int i = k + 1; i < n; i++) if (Math.abs(m[k * n + i]) > Math.abs(m[k * n + p])) p = i;
                if (m[k * n + p] == 0) return Mat.of(0);
                if (p != k) {
                    sign = -sign;
                    for (int j = 0; j < n; j++) { double t = m[j * n + k]; m[j * n + k] = m[j * n + p]; m[j * n + p] = t; }
                }
                if (m[k * n + k] < 0) sign = -sign;
                logs += Math.log(Math.abs(m[k * n + k]));
                for (int i = k + 1; i < n; i++) {
                    double f = m[k * n + i] / m[k * n + k];
                    for (int j = k; j < n; j++) m[j * n + i] -= f * m[j * n + k];
                }
            }
            return Mat.of(sign * Math.exp(logs));
        });
        def("conv", a -> {
            Mat x = mat(a[0], "conv"), y = mat(a[1], "conv");
            if (x.size() == 0 || y.size() == 0) throw new MError("Inputs must not be empty.", "conv");
            double[] o = new double[x.size() + y.size() - 1];
            for (int i = 0; i < x.size(); i++) for (int j = 0; j < y.size(); j++) o[i + j] += x.re[i] * y.re[j];
            return Mat.row(o);
        });
        map.put("deconv", (a, n) -> {
            double[] b = mat(a[0], "deconv").re.clone(), d = mat(a[1], "deconv").re;
            if (d.length == 0 || d[0] == 0) throw new MError("First coefficient of the divisor must be nonzero.", "deconv");
            double[] q = new double[Math.max(b.length - d.length + 1, 1)];
            for (int i = 0; i + d.length <= b.length; i++) {
                q[i] = b[i] / d[0];
                for (int j = 0; j < d.length; j++) b[i + j] -= q[i] * d[j];
            }
            return new Value[]{Mat.row(q), Mat.row(b)};
        });
        def("polyval", a -> {
            Mat p = mat(a[0], "polyval"), x = mat(a[1], "polyval"), o = new Mat(x.r, x.c);
            o.im = new double[o.size()];
            for (int i = 0; i < o.size(); i++) {
                double re = 0, im = 0;
                for (int k = 0; k < p.size(); k++) {
                    double t = re * x.re[i] - im * x.im(i) + p.re[k];
                    im = re * x.im(i) + im * x.re[i] + p.im(k);
                    re = t;
                }
                o.re[i] = re; o.im[i] = im;
            }
            return o.simplify();
        });
    }

    private static Mat square(Value v, String fn) {
        Mat a = mat(v, fn);
        if (a.r != a.c) throw new MError("Matrix must be square.", fn);
        Linalg.requireFinite(a, fn);
        return a;
    }

    private void numerics() {
        map.put("eig", (a, n) -> {
            Mat x = square(a[0], "eig"), vec = new Mat(x.r, x.r), val;
            if (Linalg.symmetric(x)) {
                double[] w = Linalg.symEig(x, vec);
                val = new Mat(w.length, 1);
                System.arraycopy(w, 0, val.re, 0, w.length);
            } else {
                val = Linalg.eigValues(x);
                if (n >= 2) vec = Linalg.eigVectors(x, val);
            }
            if (n < 2) return new Value[]{val};
            Mat d = new Mat(x.r, x.r);
            if (val.im != null) d.im = new double[d.size()];
            for (int i = 0; i < x.r; i++) {
                d.re[i * x.r + i] = val.re[i];
                if (val.im != null) d.im[i * x.r + i] = val.im[i];
            }
            return new Value[]{vec, d};
        });
        def("roots", a -> {
            Mat p = mat(a[0], "roots");
            Linalg.requireFinite(p, "roots");
            return Linalg.roots(p.re);
        });
        def("poly", a -> {
            Mat x = mat(a[0], "poly");
            boolean matrix = x.r == x.c && x.size() > 1;
            return Linalg.fromRoots(matrix ? Linalg.eigValues(square(x, "poly")) : x);
        });
        def("polyfit", a -> {
            Mat x = mat(a[0], "polyfit"), y = mat(a[1], "polyfit");
            Linalg.requireFinite(x, "polyfit"); Linalg.requireFinite(y, "polyfit");
            int deg = (int) scalar(a[2], "polyfit"), m = x.size();
            if (y.size() != m) throw new MError("X and Y vectors must be the same size.", "polyfit");
            Mat v = new Mat(m, deg + 1), b = new Mat(m, 1);
            for (int i = 0; i < m; i++) {
                b.re[i] = y.re[i];
                for (int j = 0; j <= deg; j++) v.re[j * m + i] = Math.pow(x.re[i], deg - j);
            }
            Mat c = Linalg.leastSquares(v, b);
            return Mat.row(c.re);
        });
        def("rank", a -> {
            Mat x = mat(a[0], "rank");
            Linalg.requireFinite(x, "rank");
            return Mat.of(x.size() == 0 ? 0 : a.length > 1 ? Linalg.rank(x, scalar(a[1], "rank")) : Linalg.rank(x));
        });
        def("trace", a -> {
            Mat x = square(a[0], "trace");
            double s = 0;
            for (int i = 0; i < x.r; i++) s += x.re[i * x.r + i];
            return Mat.of(s);
        });
        def("norm", a -> {
            Mat x = mat(a[0], "norm");
            boolean vector = x.r == 1 || x.c == 1;
            if (x.im != null) {
                double pp = 2;
                if (a.length > 1) pp = isStr(a[1]) ? (str(a[1]).equalsIgnoreCase("fro") ? -2 : Double.POSITIVE_INFINITY) : scalar(a[1], "norm");
                if (x.size() == 0) return Mat.of(0);
                double[] m = new double[x.size()];
                for (int i = 0; i < m.length; i++) { m[i] = Math.hypot(x.re[i], x.im[i]); if (!Double.isFinite(m[i])) throw new MError("Input to NORM must not contain NaN or Inf.", "norm"); }
                if (pp == -2 || (vector && pp == 2)) { double q = 0; for (double v : m) q = Math.hypot(q, v); return Mat.of(q); }
                if (vector && pp == Double.POSITIVE_INFINITY) { double q = 0; for (double v : m) q = Math.max(q, v); return Mat.of(q); }
                if (vector && pp >= 1) { double q = 0; for (double v : m) q += Math.pow(v, pp); return Mat.of(Math.pow(q, 1 / pp)); }
                if (!vector && pp == 1) return Mat.of(CLinalg.norm1(x));
                if (!vector && pp == Double.POSITIVE_INFINITY) return Mat.of(CLinalg.norm1(Ops.transpose(x, false)));
                throw new MError("Complex matrix 2-norm is not supported in this build.", "norm");
            }
            Linalg.requireFinite(x, "norm");
            double p = 2;
            if (a.length > 1) p = isStr(a[1]) ? (str(a[1]).equalsIgnoreCase("fro") ? -2 : Double.POSITIVE_INFINITY) : scalar(a[1], "norm");
            if (x.size() == 0) return Mat.of(0);
            if (p == -2 || (vector && p == 2)) {
                double s = 0;
                for (double d : x.re) s = Math.hypot(s, d);
                return Mat.of(s);
            }
            if (p == 2) return Mat.of(Linalg.singular(x)[0]);
            double best = 0;
            if (vector) {
                if (p == Double.POSITIVE_INFINITY) for (double d : x.re) best = Math.max(best, Math.abs(d));
                else {
                    for (double d : x.re) best += Math.pow(Math.abs(d), p);
                    best = Math.pow(best, 1 / p);
                }
            } else {
                if (p != 1 && p != Double.POSITIVE_INFINITY) throw new MError("The only matrix norms available are 1, 2, inf, and 'fro'.", "norm");
                Mat t = p == 1 ? x : Ops.transpose(x, false);
                for (int j = 0; j < t.c; j++) {
                    double s = 0;
                    for (int i = 0; i < t.r; i++) s += Math.abs(t.re[j * t.r + i]);
                    best = Math.max(best, s);
                }
            }
            return Mat.of(best);
        });
        def("kron", a -> {
            Mat x = mat(a[0], "kron"), y = mat(a[1], "kron"), o = new Mat(x.r * y.r, x.c * y.c);
            for (int i = 0; i < o.r; i++)
                for (int j = 0; j < o.c; j++) o.re[j * o.r + i] = x.re[j / y.c * x.r + i / y.r] * y.re[j % y.c * y.r + i % y.r];
            return o;
        });
    }

    private void queries() {
        map.put("size", (a, n) -> {
            Value v = a[0];
            if (a.length > 1) {
                int d = (int) scalar(a[1], "size");
                return new Value[]{Mat.of(d == 1 ? v.r : d == 2 ? v.c : 1)};
            }
            if (n >= 2) return new Value[]{Mat.of(v.r), Mat.of(v.c)};
            return new Value[]{Mat.row(new double[]{v.r, v.c})};
        });
        def("numel", a -> Mat.of(a[0].size()));
        def("length", a -> Mat.of(a[0].size() == 0 ? 0 : Math.max(a[0].r, a[0].c)));
        def("ndims", a -> Mat.of(2));
        def("isempty", a -> Mat.bool(a[0].size() == 0));
        def("isscalar", a -> Mat.bool(a[0].r == 1 && a[0].c == 1));
        def("isvector", a -> Mat.bool((a[0].r == 1 || a[0].c == 1) && a[0].size() >= 1));
        def("ismatrix", a -> Mat.bool(true));
        // isrow/iscolumn arrived in R2010b: defined here, hidden in strict mode (STRICT_UNDEFINED).
        def("isrow", a -> Mat.bool(a[0].r == 1));
        def("iscolumn", a -> Mat.bool(a[0].c == 1));
        def("class", a -> Mat.str(a[0].cls()));
        def("isnumeric", a -> Mat.bool(a[0] instanceof Mat && ((Mat) a[0]).type == Mat.DOUBLE));
        def("isreal", a -> Mat.bool(a[0] instanceof Mat && ((Mat) a[0]).im == null));
        def("ischar", a -> Mat.bool(isStr(a[0])));
        def("iscell", a -> Mat.bool(a[0] instanceof CellA));
        def("isstruct", a -> Mat.bool(a[0] instanceof Struct || a[0] instanceof StructA));
        def("islogical", a -> Mat.bool(a[0] instanceof Mat && ((Mat) a[0]).type == Mat.LOGICAL));
        def("double", a -> { Mat m = mat(a[0], "double").copy(); m.type = Mat.DOUBLE; return m; });
        def("logical", a -> {
            Mat x = mat(a[0], "logical"), o = new Mat(x.r, x.c);
            o.type = Mat.LOGICAL;
            for (int i = 0; i < o.size(); i++) o.re[i] = x.re[i] != 0 ? 1 : 0;
            return o;
        });
        def("char", a -> charRows(a, false));
        def("strvcat", a -> charRows(a, true));
    }

    // ---- strings and output
    private static final Pattern SPEC = Pattern.compile("%%|%[-+ 0#]*\\d*(?:\\.\\d+)?[diouxXeEfgGcs]");

    private static String escapes(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 == s.length()) { b.append(c); continue; }
            char d = s.charAt(++i);
            int k = "ntrabfv\\\"'".indexOf(d);
            if (k < 0) b.append('\\').append(d); else b.append("\n\t\r\007\b\f\013\\\"'".charAt(k));
        }
        return b.toString();
    }

    private static String convert(String spec, Object item) {
        Matcher m = Pattern.compile("%([-+ 0#]*)(\\d*)(?:\\.(\\d+))?(\\w)").matcher(spec);
        if (!m.matches()) return spec;
        String flags = m.group(1), body;
        int width = m.group(2).isEmpty() ? 0 : Integer.parseInt(m.group(2));
        int prec = m.group(3) == null ? -1 : Integer.parseInt(m.group(3));
        char t = m.group(4).charAt(0);
        boolean numeric = false;
        if (item instanceof String) {
            body = (String) item;
            if (t == 's' && prec >= 0 && prec < body.length()) body = body.substring(0, prec);
        } else {
            double x = (Double) item;
            boolean whole = x == Math.rint(x);
            numeric = Double.isFinite(x);
            if (!numeric) body = Format.special(x);
            else if (t == 'c' || t == 's') { body = whole && x >= 0 ? String.valueOf((char) x) : Format.general(x, 6, false); numeric = false; }
            else if ("diu".indexOf(t) >= 0) body = whole ? Format.fixed(x, 0) : Format.exp(x, prec < 0 ? 6 : prec);
            else if (t == 'x' || t == 'X' || t == 'o') {
                body = t == 'o' ? Long.toOctalString((long) x) : Long.toHexString((long) x);
                if (t == 'X') body = body.toUpperCase(Locale.ROOT);
            } else if (t == 'f') body = Format.fixed(x, prec < 0 ? 6 : prec);
            else if (t == 'e' || t == 'E') body = Format.exp(x, prec < 0 ? 6 : prec);
            else body = Format.general(x, prec < 0 ? 6 : prec, flags.indexOf('#') >= 0);
            if (t == 'E' || t == 'G') body = body.toUpperCase(Locale.ROOT);
            if (numeric && x >= 0) {
                if (flags.indexOf('+') >= 0) body = "+" + body;
                else if (flags.indexOf(' ') >= 0) body = " " + body;
            }
        }
        if (body.length() >= width) return body;
        if (flags.indexOf('-') >= 0) return Format.padRight(body, width);
        if (numeric && flags.indexOf('0') >= 0) {
            int sign = body.startsWith("-") || body.startsWith("+") ? 1 : 0;
            return body.substring(0, sign) + Format.padLeft(body.substring(sign), width - sign).replace(' ', '0');
        }
        return Format.padLeft(body, width);
    }

    private static String sprintf(Value fmt, Value[] a, int from) {
        String f = escapes(str(fmt));
        List<Object> items = new ArrayList<>();
        for (int i = from; i < a.length; i++) {
            if (!(a[i] instanceof Mat)) throw new MError("Function is not defined for inputs of class " + a[i].cls() + ".", "sprintf");
            Mat m = (Mat) a[i];
            if (m.isChar()) items.add(m.string());
            else for (double d : m.re) items.add(d);
        }
        List<String> literals = new ArrayList<>(), specs = new ArrayList<>();
        Matcher m = SPEC.matcher(f);
        int last = 0, real = 0;
        while (m.find()) {
            literals.add(f.substring(last, m.start())); specs.add(m.group()); last = m.end();
            if (!m.group().equals("%%")) real++;
        }
        StringBuilder out = new StringBuilder();
        int k = 0;
        do {
            for (int i = 0; i < specs.size(); i++) {
                out.append(literals.get(i));
                if (specs.get(i).equals("%%")) { out.append('%'); continue; }
                if (k >= items.size()) {
                    if (!items.isEmpty()) return out.toString();
                    continue;
                }
                out.append(convert(specs.get(i), items.get(k++)));
            }
            out.append(f.substring(last));
        } while (k < items.size() && real > 0);
        return out.toString();
    }

    private static String num2str(Value v, Integer precision) {
        Mat x = mat(v, "num2str");
        if (x.isChar()) return x.string();
        int digits = 0;
        boolean whole = true;
        double mx = 0;
        for (double d : x.re) {
            whole &= d == Math.rint(d);
            if (Double.isFinite(d)) mx = Math.max(mx, Math.abs(d));
        }
        if (precision != null) { digits = precision; whole = false; }
        else digits = mx > 0 ? Math.max((int) Math.floor(Math.log10(mx)) + 5, 5) : 5;
        String[] s = new String[x.size()];
        int w = 0;
        for (int i = 0; i < s.length; i++) {
            s[i] = whole ? Format.fixed(x.re[i], 0) : Format.general(x.re[i], digits, false);
            w = Math.max(w, s[i].length() + 2);
        }
        if (s.length == 1) return s[0];
        StringBuilder b = new StringBuilder();
        for (String t : s) b.append(Format.padLeft(t, w));
        return b.toString().trim();
    }

    private void strings() {
        def("sprintf", a -> Mat.str(sprintf(a[0], a, 1)));
        cmd("fprintf", a -> {
            int at = !isStr(a[0]) && a.length > 1 && isStr(a[1]) ? 1 : 0;
            in.write(sprintf(a[at], a, at + 1));
        });
        cmd("disp", a -> in.write(in.display.disp(a[0])));
        cmd("display", a -> in.write(in.display.show("ans", a[0])));
        def("num2str", a -> {
            if (a.length > 1 && isStr(a[1])) return Mat.str(sprintf(a[1], new Value[]{a[0]}, 0));
            return Mat.str(num2str(a[0], a.length > 1 ? (int) scalar(a[1], "num2str") : null));
        });
        def("int2str", a -> {
            Mat x = mat(a[0], "int2str"), o = new Mat(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = Math.signum(x.re[i]) * Math.floor(Math.abs(x.re[i]) + 0.5);
            return Mat.str(num2str(o, null));
        });
        def("upper", a -> Mat.str(str(a[0]).toUpperCase(Locale.ROOT)));
        def("lower", a -> Mat.str(str(a[0]).toLowerCase(Locale.ROOT)));
        def("strtrim", a -> Mat.str(str(a[0]).trim()));
        def("strrep", a -> Mat.str(str(a[0]).replace(str(a[1]), str(a[2]))));
        def("strcat", a -> {
            StringBuilder b = new StringBuilder();
            for (Value v : a) {
                String s = str(v);
                if (isStr(v)) { int e = s.length(); while (e > 0 && Character.isWhitespace(s.charAt(e - 1))) e--; s = s.substring(0, e); }
                b.append(s);
            }
            return Mat.str(b.toString());
        });
        compare("strcmp", false); compare("strcmpi", true);
    }
    private void compare(String name, boolean ignoreCase) {
        def(name, a -> {
            Value cell = a[0] instanceof CellA ? a[0] : a[1] instanceof CellA ? a[1] : null;
            if (cell == null) return Mat.bool(same(a[0], a[1], ignoreCase));
            Value other = cell == a[0] ? a[1] : a[0];
            Mat o = new Mat(cell.r, cell.c);
            o.type = Mat.LOGICAL;
            for (int i = 0; i < o.size(); i++) o.re[i] = same(((CellA) cell).v[i], other, ignoreCase) ? 1 : 0;
            return o;
        });
    }
    private static boolean same(Value x, Value y, boolean ignoreCase) {
        if (!isStr(x) || !isStr(y)) return false;
        return ignoreCase ? str(x).equalsIgnoreCase(str(y)) : str(x).equals(str(y));
    }

    // ---- cells, structs, handles, workspace
    private void workspace() {
        def("struct", a -> {
            if (a.length == 1 && (a[0] instanceof Struct || a[0] instanceof StructA)) return a[0];
            if (a.length == 1 && a[0] instanceof Mat && a[0].r == 0 && a[0].c == 0) return new StructA(0, 0, new ArrayList<String>());
            if (a.length % 2 != 0) throw new MError("Wrong number of arguments.", "struct");
            int r = 1, c = 1; boolean sized = false;
            List<String> names = new ArrayList<>();
            for (int k = 0; k + 1 < a.length; k += 2) {
                String nm = str(a[k]); if (!names.contains(nm)) names.add(nm);
                Value v = a[k + 1];
                if (v instanceof CellA && v.size() != 1) {
                    if (!sized) { r = v.r; c = v.c; sized = true; }
                    else if (v.r != r || v.c != c) throw new MError("Array dimensions of the cell array value arguments must match.", "struct");
                }
            }
            if (!sized) {
                Struct s = new Struct(new LinkedHashMap<String, Value>());
                for (int k = 0; k + 1 < a.length; k += 2) {
                    Value v = a[k + 1];
                    s.f.put(str(a[k]), v instanceof CellA && v.size() == 1 ? ((CellA) v).v[0] : v);
                }
                return s;
            }
            StructA o = new StructA(r, c, names);
            for (int i = 0; i < o.el.length; i++)
                for (int k = 0; k + 1 < a.length; k += 2) {
                    Value v = a[k + 1];
                    o.el[i].f.put(str(a[k]), v instanceof CellA ? (v.size() == 1 ? ((CellA) v).v[0] : ((CellA) v).v[i]) : v);
                }
            return o.norm();
        });
        def("isfield", a -> {
            if (a[0] instanceof Struct) return Mat.bool(((Struct) a[0]).f.containsKey(str(a[1])));
            if (a[0] instanceof StructA) return Mat.bool(((StructA) a[0]).names.contains(str(a[1])));
            return Mat.bool(false);
        });
        map.put("cellfun", (a, n) -> apply(a, true));
        map.put("arrayfun", (a, n) -> apply(a, false));
        map.put("feval", (a, n) -> a[0] instanceof FH
                ? in.callHandle((FH) a[0], Arrays.copyOfRange(a, 1, a.length), n)
                : in.call(str(a[0]), Arrays.copyOfRange(a, 1, a.length), n));
        cmd("error", a -> {
            String id = "";
            int at = 0;
            if (a.length > 1 && str(a[0]).matches("[A-Za-z]\\w*(:\\w+)+")) { id = str(a[0]); at = 1; }
            String f = str(a[at]);
            String msg = a.length - at > 1 || f.indexOf('%') >= 0 || f.indexOf('\\') >= 0 ? sprintf(a[at], a, at + 1) : f;
            throw new MError(msg, null, id);
        });
        cmd("warning", a -> {
            if (a.length == 0) return;
            String first = str(a[0]);
            if (first.equalsIgnoreCase("on") || first.equalsIgnoreCase("off") || first.equalsIgnoreCase("query")) return;
            int at = a.length > 1 && first.matches("[A-Za-z]\\w*(:\\w+)+") ? 1 : 0;
            in.warn(sprintf(a[at], a, at + 1));
        });
        def("lasterr", a -> Mat.str(in.lastError));
        def("nargin", a -> Mat.of(in.scope().nargin));
        def("nargout", a -> Mat.of(in.scope().nargout));
        def("exist", a -> {
            String n = str(a[0]);
            if (in.get(in.scope(), n) != null) return Mat.of(1);
            if (in.hasFile(n)) return Mat.of(2);
            return Mat.of(in.isBuiltin(n) ? 5 : 0);
        });
        cmd("eval", a -> {
            try { in.run(str(a[0])); }
            catch (MError e) {
                if (a.length < 2) throw e;
                in.lastError = e.msg;
                in.run(str(a[1]));
            }
        });
        cmd("clear", a -> {
            Interp.Scope sc = in.scope();
            String first = a.length == 0 ? "" : str(a[0]);
            if (a.length == 0 || first.equals("all") || first.equals("variables") || first.equals("-all")) {
                sc.v.clear(); sc.g.clear();
                if (first.equals("all")) in.clearFunctions();
            } else if (first.equals("functions")) in.clearFunctions();
            else for (Value v : a) { sc.v.remove(str(v)); sc.g.remove(str(v)); }
        });
        cmd("clc", a -> in.write("\f"));
        cmd("format", a -> {
            if (a.length == 0) { in.display.longFmt = false; in.display.compact = false; }
            for (Value v : a) {
                String w = str(v).toLowerCase(Locale.ROOT);
                if (w.equals("long")) in.display.longFmt = true;
                else if (w.equals("short")) in.display.longFmt = false;
                else if (w.equals("compact")) in.display.compact = true;
                else if (w.equals("loose")) in.display.compact = false;
            }
        });
        for (String s : new String[]{"more", "echo", "shg", "drawnow", "beep", "rehash", "keyboard"}) cmd(s, a -> { });
    }

    private Value[] apply(Value[] a, boolean cells) {
        FH f = a[0] instanceof FH ? (FH) a[0] : new FH(str(a[0]), null, null, null, str(a[0]));
        boolean uniform = true;
        List<Value> data = new ArrayList<>();
        for (int k = 1; k < a.length; k++) {
            if (isStr(a[k]) && str(a[k]).equalsIgnoreCase("uniformoutput")) uniform = scalar(a[++k], "cellfun") != 0;
            else if (isStr(a[k]) && str(a[k]).equalsIgnoreCase("errorhandler")) k++;
            else data.add(a[k]);
        }
        Value shape = data.get(0);
        CellA res = new CellA(shape.r, shape.c);
        Mat flat = new Mat(shape.r, shape.c);
        for (int i = 0; i < shape.size(); i++) {
            Value[] args = new Value[data.size()];
            for (int d = 0; d < args.length; d++)
                args[d] = cells ? ((CellA) data.get(d)).v[i] : Ops.index(data.get(d), Arrays.asList((Value) Mat.of(i + 1)));
            Value[] r = in.callHandle(f, args, 1);
            if (r.length == 0) return new Value[0];
            if (uniform) flat.re[i] = mat(r[0], "cellfun").re[0];
            else res.v[i] = r[0];
        }
        return new Value[]{uniform ? flat : res};
    }
}
