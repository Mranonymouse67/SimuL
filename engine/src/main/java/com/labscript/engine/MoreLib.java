package com.labscript.engine;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Array shaping, elementary maths, strings, cells, structs and who/whos. */
final class MoreLib {
    private interface One { Value call(Value[] a); }

    private final Interp in;
    private final Builtins b;
    private final Random random = new Random(0);

    MoreLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    private void def(String name, One f) { b.put(name, (a, n) -> new Value[]{f.call(a)}); }

    private static Mat mat(Value v, String fn) { return Ops.num(v, fn); }
    private static double scalar(Value v, String fn) {
        Mat m = mat(v, fn);
        if (m.size() == 0) throw new MError("Input must not be empty.", fn);
        return m.re[0];
    }
    private static Mat real(Value v, String fn) {
        Mat m = mat(v, fn);
        if (m.im != null) throw new MError("Complex input to '" + fn + "' is not supported in this build.", fn);
        return m;
    }
    private static String str(Value v) { return v instanceof Mat ? ((Mat) v).string() : ""; }
    private static int count(double d, String fn) {
        if (d > 10_000_000) throw new MError("Maximum variable size allowed by the program is exceeded.", fn);
        return d > 0 ? (int) d : 0;
    }

    void install() { maths(); shapes(); statistics(); strings(); containers(); workspace(); }

    private void map(String name, DoubleUnaryOperator f) {
        def(name, a -> {
            Mat x = real(a[0], name), o = new Mat(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = f.applyAsDouble(x.re[i]);
            return o;
        });
    }

    private static double gamma(double x) {
        if (Double.isNaN(x) || x == Double.NEGATIVE_INFINITY) return Double.NaN;
        if (x == Math.rint(x)) {
            if (x <= 0) return Double.POSITIVE_INFINITY;
            double p = 1;
            for (int k = 2; k < x && !Double.isInfinite(p); k++) p *= k;
            return p;
        }
        if (x < 0.5) return Math.PI / (Math.sin(Math.PI * x) * gamma(1 - x));
        double[] c = {0.99999999999980993, 676.5203681218851, -1259.1392167224028, 771.32342877765313,
            -176.61502916214059, 12.507343278686905, -0.13857109526572012, 9.9843695780195716e-6, 1.5056327351493116e-7};
        x -= 1;
        double s = c[0], t = x + 7.5;
        for (int i = 1; i < c.length; i++) s += c[i] / (x + i);
        return Math.sqrt(2 * Math.PI) * Math.pow(t, x + 0.5) * Math.exp(-t) * s;
    }

    private void maths() {
        // Outside [-1, 1] MATLAB returns complex values, which this build does not compute.
        map("asin", x -> domain(x, "asin", Math.asin(x)));
        map("acos", x -> domain(x, "acos", Math.acos(x)));
        map("gamma", MoreLib::gamma);
        map("factorial", x -> {
            if (x < 0 || x != Math.rint(x)) throw new MError("N must be a matrix of non-negative integers.", "factorial");
            return gamma(x + 1);
        });
        // Integer classes are not separate types: values are rounded and saturated, class stays double.
        for (int bits = 8; bits <= 64; bits *= 2) {
            double top = Math.pow(2, bits);
            intType("int" + bits, -top / 2, top / 2 - 1);
            intType("uint" + bits, 0, top - 1);
        }
        def("rand", a -> randoms(a, false));
        def("randn", a -> randoms(a, true));
    }
    private static double domain(double x, String fn, double y) {
        if (Math.abs(x) > 1) throw new MError("Complex results from '" + fn + "' are not supported in this build.", fn);
        return y;
    }
    private void intType(String name, double lo, double hi) {
        map(name, x -> Double.isNaN(x) ? 0 : Math.max(lo, Math.min(hi, Math.signum(x) * Math.floor(Math.abs(x) + 0.5))));
    }
    private Value randoms(Value[] a, boolean normal) {
        int r = 1, c = 1;
        if (a.length == 1) {
            Mat d = mat(a[0], "rand");
            r = count(d.re[0], "rand"); c = d.size() > 1 ? count(d.re[1], "rand") : r;
        } else if (a.length > 1) { r = count(scalar(a[0], "rand"), "rand"); c = count(scalar(a[1], "rand"), "rand"); }
        count((double) r * c, "rand");
        Mat o = new Mat(r, c);
        for (int i = 0; i < o.size(); i++) o.re[i] = normal ? random.nextGaussian() : random.nextDouble();
        return o;
    }

    private static List<Value> indexList(int[] at) {
        Mat m = new Mat(1, at.length);
        for (int i = 0; i < at.length; i++) m.re[i] = at[i] + 1;
        return Collections.singletonList((Value) m);
    }
    /** Elements of v at the given linear positions, arranged r by c. Works for numeric, char and cell arrays. */
    private static Value arrange(Value v, int[] at, int r, int c) {
        Value o = Ops.index(v, indexList(at));
        o.r = r; o.c = c;
        return o;
    }

    private void shapes() {
        def("reshape", a -> {
            Value v = a[0];
            int[] d;
            if (a.length == 2) {
                Mat s = mat(a[1], "reshape");
                d = new int[s.size()];
                for (int i = 0; i < d.length; i++) d[i] = count(s.re[i], "reshape");
            } else {
                d = new int[a.length - 1];
                int unknown = -1;
                long known = 1;
                for (int i = 0; i < d.length; i++) {
                    if (mat(a[i + 1], "reshape").size() == 0) unknown = i;
                    else { d[i] = count(scalar(a[i + 1], "reshape"), "reshape"); known *= d[i]; }
                }
                if (unknown >= 0) d[unknown] = known == 0 ? 0 : (int) (v.size() / known);
            }
            long r = d.length > 0 ? d[0] : 0, c = 1;
            for (int i = 1; i < d.length; i++) c *= d[i];
            if (d.length < 2 || r * c != v.size()) throw new MError("To RESHAPE the number of elements must not change.", "reshape");
            int[] at = new int[v.size()];
            for (int i = 0; i < at.length; i++) at[i] = i;
            return arrange(v, at, (int) r, (int) c);
        });
        def("repmat", a -> {
            Value v = a[0];
            int m, n;
            if (a.length == 2) {
                Mat s = mat(a[1], "repmat");
                m = count(s.re[0], "repmat"); n = s.size() > 1 ? count(s.re[1], "repmat") : m;
            } else { m = count(scalar(a[1], "repmat"), "repmat"); n = count(scalar(a[2], "repmat"), "repmat"); }
            count((double) v.r * m * v.c * n, "repmat");
            int r = v.r * m, c = v.c * n;
            int[] at = new int[r * c];
            for (int j = 0; j < c; j++) for (int i = 0; i < r; i++) at[j * r + i] = j % v.c * v.r + i % v.r;
            return arrange(v, at, r, c);
        });
        b.put("meshgrid", (a, n) -> {
            Mat x = mat(a[0], "meshgrid"), y = a.length > 1 ? mat(a[1], "meshgrid") : x;
            count((double) x.size() * y.size(), "meshgrid");
            Mat gx = new Mat(y.size(), x.size()), gy = new Mat(y.size(), x.size());
            for (int j = 0; j < x.size(); j++)
                for (int i = 0; i < y.size(); i++) { gx.re[j * y.size() + i] = x.re[j]; gy.re[j * y.size() + i] = y.re[i]; }
            return new Value[]{gx, gy};
        });
        def("horzcat", a -> Ops.cat(Arrays.asList(a), true));
        def("vertcat", a -> Ops.cat(Arrays.asList(a), false));
        def("cat", a -> {
            int d = (int) scalar(a[0], "cat");
            if (d != 1 && d != 2) throw new MError("N-dimensional arrays are not supported in this build.", "cat");
            return Ops.cat(Arrays.asList(a).subList(1, a.length), d == 2);
        });
        def("fliplr", a -> flip(a[0], true));
        def("flipud", a -> flip(a[0], false));
        def("triu", a -> triangle(a, true));
        def("tril", a -> triangle(a, false));
        def("transpose", a -> Ops.transpose(a[0], false));
        def("ctranspose", a -> Ops.transpose(a[0], true));
        def("logspace", a -> {
            double lo = scalar(a[0], "logspace"), hi = scalar(a[1], "logspace");
            Mat o = new Mat(1, count(a.length > 2 ? scalar(a[2], "logspace") : 50, "logspace"));
            for (int i = 0; i < o.c; i++) o.re[i] = Math.pow(10, i == o.c - 1 ? hi : lo + (hi - lo) * i / (o.c - 1));
            return o;
        });
    }
    private static Value flip(Value v, boolean leftRight) {
        int[] at = new int[v.size()];
        for (int j = 0; j < v.c; j++)
            for (int i = 0; i < v.r; i++) at[j * v.r + i] = (leftRight ? v.c - 1 - j : j) * v.r + (leftRight ? i : v.r - 1 - i);
        return arrange(v, at, v.r, v.c);
    }
    private static Value triangle(Value[] a, boolean upper) {
        Mat o = mat(a[0], upper ? "triu" : "tril").copy();
        int k = a.length > 1 ? (int) scalar(a[1], "triu") : 0;
        for (int j = 0; j < o.c; j++)
            for (int i = 0; i < o.r; i++)
                if (upper ? j - i < k : j - i > k) { o.re[j * o.r + i] = 0; if (o.im != null) o.im[j * o.r + i] = 0; }
        return o.simplify();
    }

    private void statistics() {
        def("var", a -> spread(a, "var", false));
        def("std", a -> spread(a, "std", true));
        def("diff", a -> {
            Mat x = real(a[0], "diff");
            int times = a.length > 1 ? (int) scalar(a[1], "diff") : 1;
            for (int k = 0; k < times && x.size() > 0; k++) {
                boolean row = x.r == 1;
                Mat o = row ? new Mat(1, x.c - 1) : new Mat(x.r - 1, x.c);
                if (row) for (int j = 0; j < o.c; j++) o.re[j] = x.re[j + 1] - x.re[j];
                else for (int j = 0; j < o.c; j++)
                    for (int i = 0; i < o.r; i++) o.re[j * o.r + i] = x.re[j * x.r + i + 1] - x.re[j * x.r + i];
                x = o;
            }
            return x;
        });
        def("trapz", a -> {
            Mat y = real(a[a.length > 1 ? 1 : 0], "trapz"), x = a.length > 1 ? real(a[0], "trapz") : null;
            if (y.r > 1 && y.c > 1) throw new MError("Matrix input to 'trapz' is not supported in this build.", "trapz");
            if (x != null && x.size() != y.size()) throw new MError("LENGTH(X) must equal the length of the first non-singleton dimension of Y.", "trapz");
            double s = 0;
            for (int i = 1; i < y.size(); i++) s += (x == null ? 1 : x.re[i] - x.re[i - 1]) * (y.re[i] + y.re[i - 1]) / 2;
            return Mat.of(s);
        });
        def("interp1", a -> {
            Mat x = real(a[0], "interp1"), y = real(a[1], "interp1"), at = real(a[2], "interp1");
            if (x.size() != y.size() || x.size() < 2) throw new MError("X and Y must be vectors of the same length (at least 2).", "interp1");
            Integer[] order = new Integer[x.size()];
            for (int i = 0; i < order.length; i++) order[i] = i;
            Arrays.sort(order, (p, q) -> Double.compare(x.re[p], x.re[q]));
            Mat o = new Mat(at.r, at.c);
            for (int k = 0; k < o.size(); k++) {
                double v = at.re[k];
                o.re[k] = Double.NaN;
                for (int i = 1; i < order.length; i++) {
                    double lo = x.re[order[i - 1]], hi = x.re[order[i]];
                    if (v >= lo && v <= hi) {
                        double t = hi == lo ? 0 : (v - lo) / (hi - lo);
                        o.re[k] = y.re[order[i - 1]] * (1 - t) + y.re[order[i]] * t;
                        break;
                    }
                }
            }
            return o;
        });
        def("dot", a -> {
            Mat x = real(a[0], "dot"), y = real(a[1], "dot");
            if (x.size() != y.size()) throw new MError("A and B must be same size.", "dot");
            double s = 0;
            for (int i = 0; i < x.size(); i++) s += x.re[i] * y.re[i];
            return Mat.of(s);
        });
        def("cross", a -> {
            Mat x = real(a[0], "cross"), y = real(a[1], "cross");
            if (x.size() != 3 || y.size() != 3) throw new MError("A and B must be 3-element vectors.", "cross");
            Mat o = new Mat(x.r, x.c);
            for (int i = 0; i < 3; i++) {
                int j = (i + 1) % 3, k = (i + 2) % 3;
                o.re[i] = x.re[j] * y.re[k] - x.re[k] * y.re[j];
            }
            return o;
        });
    }
    private static Value spread(Value[] a, String fn, boolean root) {
        Mat x = real(a[0], fn);
        boolean population = a.length > 1 && mat(a[1], fn).size() > 0 && scalar(a[1], fn) == 1;
        if (x.r == 0 && x.c == 0) return Mat.of(Double.NaN);
        int d = a.length > 2 ? (int) scalar(a[2], fn) : x.r == 1 ? 2 : 1;
        int n = d == 1 ? x.r : x.c, lines = d == 1 ? x.c : x.r;
        Mat o = d == 1 ? new Mat(1, lines) : new Mat(lines, 1);
        for (int k = 0; k < lines; k++) {
            double mean = 0, s = 0;
            for (int i = 0; i < n; i++) mean += x.re[d == 1 ? k * x.r + i : i * x.r + k] / n;
            for (int i = 0; i < n; i++) {
                double e = x.re[d == 1 ? k * x.r + i : i * x.r + k] - mean;
                s += e * e;
            }
            double v = n == 1 ? 0 : s / (population ? n : n - 1);
            o.re[k] = root ? Math.sqrt(v) : v;
        }
        return o;
    }

    private static String number(double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) return Format.special(d);
        String s = Format.general(d, 15, false);
        return s.equals("-0") ? "0" : s;
    }

    private void strings() {
        def("blanks", a -> {
            char[] s = new char[count(scalar(a[0], "blanks"), "blanks")];
            Arrays.fill(s, ' ');
            return Mat.str(new String(s));
        });
        def("mat2str", a -> {
            Mat x = mat(a[0], "mat2str");
            if (x.isChar()) return Mat.str("'" + x.string().replace("'", "''") + "'");
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < x.r; i++) {
                if (i > 0) s.append(';');
                for (int j = 0; j < x.c; j++) {
                    int k = j * x.r + i;
                    if (j > 0) s.append(' ');
                    if (x.type == Mat.LOGICAL) s.append(x.re[k] != 0 ? "true" : "false");
                    else {
                        s.append(number(x.re[k]));
                        if (x.im != null) s.append(x.im[k] < 0 ? "-" : "+").append(number(Math.abs(x.im[k]))).append('i');
                    }
                }
            }
            return Mat.str(x.r == 1 && x.c == 1 ? s.toString() : "[" + s + "]");
        });
        def("str2double", a -> {
            if (a[0] instanceof CellA) {
                CellA c = (CellA) a[0];
                Mat o = new Mat(c.r, c.c);
                for (int i = 0; i < o.size(); i++) o.re[i] = parse(c.v[i]);
                return o;
            }
            return Mat.of(parse(a[0]));
        });
        b.put("str2num", (a, n) -> {
            Value v = null;
            try {
                in.run("str2num__tmp = [" + str(a[0]) + "];");
                v = in.scope().v.remove("str2num__tmp");
            } catch (MError invalid) { v = null; }
            return new Value[]{v != null ? v : Mat.empty(), Mat.bool(v != null)};
        });
        def("strfind", a -> {
            String s = str(a[0]), p = str(a[1]);
            List<Integer> hits = new ArrayList<>();
            for (int i = s.indexOf(p); !p.isEmpty() && i >= 0; i = s.indexOf(p, i + 1)) hits.add(i + 1);
            if (hits.isEmpty()) return Mat.empty();
            Mat o = new Mat(1, hits.size());
            for (int i = 0; i < o.c; i++) o.re[i] = hits.get(i);
            return o;
        });
        def("regexprep", a -> {
            try {
                Matcher m = Pattern.compile(str(a[1])).matcher(str(a[0]));
                return Mat.str(m.replaceAll(str(a[2])));
            } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
                throw new MError("Invalid regular expression or replacement.", "regexprep");
            }
        });
    }
    private static double parse(Value v) {
        if (!(v instanceof Mat) || !((Mat) v).isChar()) return Double.NaN;
        String s = str(v).trim();
        if (s.matches("[+-]?(Inf|inf)")) return s.startsWith("-") ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
        if (!s.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?")) return Double.NaN;
        return Double.parseDouble(s);
    }

    private static List<String> fieldKeys(Value v, String fn) {
        if (v instanceof Struct) return new ArrayList<>(((Struct) v).f.keySet());
        if (v instanceof StructA) return new ArrayList<>(((StructA) v).names);
        throw new MError("Input must be a structure.", fn);
    }

    private void containers() {
        def("fieldnames", a -> {
            List<String> keys = fieldKeys(a[0], "fieldnames");
            CellA o = new CellA(keys.size(), 1);
            for (int i = 0; i < keys.size(); i++) o.v[i] = Mat.str(keys.get(i));
            return o;
        });
        def("rmfield", a -> {
            List<String> keys = fieldKeys(a[0], "rmfield");
            Value[] names = a[1] instanceof CellA ? ((CellA) a[1]).v : new Value[]{a[1]};
            for (Value name : names)
                if (!keys.contains(str(name))) throw new MError("A field named '" + str(name) + "' doesn't exist.", "rmfield");
            if (a[0] instanceof StructA) {
                StructA o = ((StructA) a[0]).copy();
                for (Value name : names) { o.names.remove(str(name)); for (Struct e : o.el) e.f.remove(str(name)); }
                return o.norm();
            }
            Map<String, Value> f = new LinkedHashMap<>(((Struct) a[0]).f);
            for (Value name : names) f.remove(str(name));
            return new Struct(f);
        });
        def("num2cell", a -> {
            Mat x = mat(a[0], "num2cell");
            CellA o = new CellA(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.v[i] = Ops.index(x, Collections.singletonList((Value) Mat.of(i + 1)));
            return o;
        });
        def("is_function_handle", a -> Mat.bool(a[0] instanceof FH));
        def("isa", a -> {
            String c = a[0].cls(), want = str(a[1]);
            return Mat.bool(c.equals(want) || (c.equals("double") && (want.equals("numeric") || want.equals("float"))));
        });
        def("func2str", a -> {
            if (!(a[0] instanceof FH)) throw new MError("Argument must be a function handle.", "func2str");
            FH f = (FH) a[0];
            return Mat.str(f.name == null ? f.text : f.name);
        });
        def("str2func", a -> {
            String s = str(a[0]);
            if (!s.startsWith("@")) return new FH(s, null, null, null, "@" + s);
            in.run("str2func__tmp = " + s + ";");
            return in.scope().v.remove("str2func__tmp");
        });
        def("isequal", a -> {
            boolean same = true;
            for (int i = 1; i < a.length && same; i++) same = equal(a[0], a[i]);
            return Mat.bool(same);
        });
    }
    private static boolean equal(Value x, Value y) {
        if (x == y && !(x instanceof Mat)) return true;
        if (x.r != y.r || x.c != y.c) return false;
        if (x instanceof Mat && y instanceof Mat) {
            Mat p = (Mat) x, q = (Mat) y;
            for (int i = 0; i < p.size(); i++) if (p.re[i] != q.re[i] || p.im(i) != q.im(i)) return false;
            return true;
        }
        if (x instanceof CellA && y instanceof CellA) {
            for (int i = 0; i < x.size(); i++) if (!equal(((CellA) x).v[i], ((CellA) y).v[i])) return false;
            return true;
        }
        if (x instanceof StructA && y instanceof StructA) {
            StructA p = (StructA) x, q = (StructA) y;
            if (!p.names.containsAll(q.names) || !q.names.containsAll(p.names)) return false;
            for (int i = 0; i < p.el.length; i++) if (!equal(p.el[i], q.el[i])) return false;
            return true;
        }
        if (x instanceof Struct && y instanceof Struct) {
            Map<String, Value> p = ((Struct) x).f, q = ((Struct) y).f;
            if (!p.keySet().equals(q.keySet())) return false;
            for (String k : p.keySet()) if (!equal(p.get(k), q.get(k))) return false;
            return true;
        }
        return false;
    }

    private void workspace() {
        b.put("who", (a, n) -> {
            List<String> names = new ArrayList<>(in.scope().v.keySet());
            Collections.sort(names);
            if (!names.isEmpty()) in.write("\nYour variables are:\n\n" + String.join("  ", names) + "\n\n");
            return new Value[0];
        });
        b.put("whos", (a, n) -> {
            Map<String, Value> vars = in.scope().v;
            List<String> names = new ArrayList<>(vars.keySet());
            Collections.sort(names);
            if (names.isEmpty()) return new Value[0];
            int w = 4;
            for (String k : names) w = Math.max(w, k.length());
            in.write("  " + Format.padRight("Name", w) + "      Size            Bytes  Class     Attributes\n\n");
            for (String k : names) {
                Value v = vars.get(k);
                String c = v.cls();
                long each = c.equals("double") ? 8 : c.equals("logical") ? 1 : c.equals("char") ? 2 : 0;
                long bytes = each * v.size() * (v instanceof Mat && ((Mat) v).im != null ? 2 : 1);
                in.write("  " + Format.padRight(k, w) + "      " + Format.padRight(v.r + "x" + v.c, 10)
                        + Format.padLeft(Long.toString(bytes), 10) + "  " + Format.padRight(c, 10) + "\n");
            }
            in.write("\n");
            return new Value[0];
        });
    }
}
