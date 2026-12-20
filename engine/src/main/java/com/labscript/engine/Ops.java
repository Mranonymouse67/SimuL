package com.labscript.engine;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Port of reference-python/labscript/ops.py: arithmetic, indexing, assignment, concatenation. */
final class Ops {
    private static final String BADSUB = "Subscript indices must either be real positive integers or logicals.";
    private static final String BOUNDS = "Index exceeds matrix dimensions.";
    private static final double EPS = Math.ulp(1.0);

    private final boolean strict;
    private final Consumer<String> warn;
    Ops(boolean strict, Consumer<String> warn) { this.strict = strict; this.warn = warn; }

    static Mat num(Value v, String fn) {
        if (v instanceof Mat) return (Mat) v;
        throw new MError("Undefined function or method '" + fn + "' for input arguments of type '" + v.cls() + "'.");
    }

    private static String name(String op) {
        switch (op) {
            case "+": return "plus"; case "-": return "minus"; case ".*": return "times"; case "./": return "rdivide";
            case ".\\": return "ldivide"; case ".^": return "power"; case "*": return "mtimes"; case "/": return "mrdivide";
            case "\\": return "mldivide"; case "^": return "mpower"; case "<": return "lt"; case ">": return "gt";
            case "<=": return "le"; case ">=": return "ge"; case "==": return "eq"; case "~=": return "ne";
            case "&": return "and"; default: return "or";
        }
    }

    Mat binop(String op, Value a, Value b) {
        String fn = name(op);
        Mat x = num(a, fn), y = num(b, fn);
        boolean sx = x.size() == 1, sy = y.size() == 1;
        switch (op) {
            case "*":
                if (sx || sy) return elem(".*", x, y, fn);
                if (x.c != y.r) throw new MError("Inner matrix dimensions must agree.", fn);
                return mul(x, y);
            case "/":
                if (sy) return elem("./", x, y, fn);
                if (x.c != y.c) throw new MError("Matrix dimensions must agree.", fn);
                return transpose(solve(transpose(y, false), transpose(x, false)), false);
            case "\\":
                if (sx) return elem("./", y, x, fn);
                if (x.r != y.r) throw new MError("Matrix dimensions must agree.", fn);
                return solve(x, y);
            case "^":
                if (sx && sy) return elem(".^", x, y, fn);
                if (sy && x.r == x.c && y.re[0] == Math.rint(y.re[0])) {
                    int k = (int) y.re[0];
                    Mat base = k < 0 ? inverse(x) : x, out = eye(x.r);
                    for (int i = 0; i < Math.abs(k); i++) out = mul(out, base);
                    return out;
                }
                if (sy && x.r != x.c) throw new MError("Matrix must be square.", fn);
                throw new MError("Unsupported matrix power in this build.", fn);
            default:
                return elem(op, x, y, fn);
        }
    }

    Mat elem(String op, Mat x, Mat y, String fn) {
        int r, c;
        if (x.r == y.r && x.c == y.c) { r = x.r; c = x.c; }
        else if (x.size() == 1) { r = y.r; c = y.c; }
        else if (y.size() == 1) { r = x.r; c = x.c; }
        else {
            boolean ok = !strict && (x.r == y.r || x.r == 1 || y.r == 1) && (x.c == y.c || x.c == 1 || y.c == 1);
            if (!ok) throw new MError("Matrix dimensions must agree.", fn);
            r = x.r == 1 ? y.r : x.r; c = x.c == 1 ? y.c : x.c;
        }
        Mat o = new Mat(r, c);
        boolean cplx = x.im != null || y.im != null;
        if (op.equals(".^") && !cplx) {
            for (int i = 0; i < r * c && !cplx; i++) {
                double p = x.re[idx(x, i, r)], q = y.re[idx(y, i, r)];
                cplx = p < 0 && q != Math.rint(q);
            }
        }
        boolean logical = false;
        double[] im = cplx ? new double[r * c] : null;
        for (int i = 0; i < r * c; i++) {
            int p = idx(x, i, r), q = idx(y, i, r);
            double a = x.re[p], b = x.im(p), d = y.re[q], e = y.im(q);
            double re, m = 0;
            switch (op) {
                case "+": re = a + d; m = b + e; break;
                case "-": re = a - d; m = b - e; break;
                case ".*":
                    if (cplx) { re = a * d - b * e; m = a * e + b * d; } else re = a * d;
                    break;
                case "./": case ".\\": {
                    if (op.equals(".\\")) { double t = a; a = d; d = t; t = b; b = e; e = t; }
                    if (e == 0) { re = a / d; if (cplx) m = b == 0 ? 0 : b / d; }
                    else { double den = d * d + e * e; re = (a * d + b * e) / den; m = (b * d - a * e) / den; }
                    break;
                }
                case ".^":
                    if (!cplx) re = Math.pow(a, d);
                    else if (a == 0 && b == 0) re = d == 0 && e == 0 ? 1 : 0;
                    else {
                        double lr = Math.log(Math.hypot(a, b)), th = Math.atan2(b, a);
                        double mag = Math.exp(d * lr - e * th), ang = e * lr + d * th;
                        re = mag * Math.cos(ang); m = mag * Math.sin(ang);
                    }
                    break;
                case "<": re = a < d ? 1 : 0; logical = true; break;
                case ">": re = a > d ? 1 : 0; logical = true; break;
                case "<=": re = a <= d ? 1 : 0; logical = true; break;
                case ">=": re = a >= d ? 1 : 0; logical = true; break;
                case "==": re = a == d && b == e ? 1 : 0; logical = true; break;
                case "~=": re = a != d || b != e ? 1 : 0; logical = true; break;
                case "&": re = (a != 0 || b != 0) && (d != 0 || e != 0) ? 1 : 0; logical = true; break;
                default: re = a != 0 || b != 0 || d != 0 || e != 0 ? 1 : 0; logical = true; break;
            }
            o.re[i] = re;
            if (im != null) im[i] = m;
        }
        if (logical) o.type = Mat.LOGICAL; else { o.im = im; o.simplify(); }
        return o;
    }
    /** Linear index into an operand that may be a scalar or broadcast along a dimension. */
    private static int idx(Mat m, int i, int rows) {
        if (m.size() == 1) return 0;
        int row = i % rows, col = i / rows;
        return (m.c == 1 ? 0 : col) * m.r + (m.r == 1 ? 0 : row);
    }

    static Mat eye(int n) {
        Mat m = new Mat(n, n);
        for (int i = 0; i < n; i++) m.re[i * n + i] = 1;
        return m;
    }

    static Mat mul(Mat x, Mat y) {
        Mat o = new Mat(x.r, y.c);
        boolean cplx = x.im != null || y.im != null;
        if (cplx) o.im = new double[o.size()];
        for (int j = 0; j < y.c; j++)
            for (int i = 0; i < x.r; i++) {
                double s = 0, t = 0;
                for (int k = 0; k < x.c; k++) {
                    int p = k * x.r + i, q = j * y.r + k;
                    s += x.re[p] * y.re[q];
                    if (cplx) { s -= x.im(p) * y.im(q); t += x.re[p] * y.im(q) + x.im(p) * y.re[q]; }
                }
                o.re[j * x.r + i] = s;
                if (cplx) o.im[j * x.r + i] = t;
            }
        return o.simplify();
    }

    private static double norm1(Mat a) { return CLinalg.norm1(a); }

    /** Gaussian elimination with partial pivoting; null if exactly singular. */
    private static Mat lu(Mat a, Mat b) {
        int n = a.r;
        double[] m = a.re.clone(), x = b.re.clone();
        for (int k = 0; k < n; k++) {
            int p = k;
            for (int i = k + 1; i < n; i++) if (Math.abs(m[k * n + i]) > Math.abs(m[k * n + p])) p = i;
            if (m[k * n + p] == 0) return null;
            if (p != k) {
                for (int j = 0; j < n; j++) swap(m, j * n + k, j * n + p);
                for (int j = 0; j < b.c; j++) swap(x, j * n + k, j * n + p);
            }
            for (int i = k + 1; i < n; i++) {
                double f = m[k * n + i] / m[k * n + k];
                for (int j = k; j < n; j++) m[j * n + i] -= f * m[j * n + k];
                for (int j = 0; j < b.c; j++) x[j * n + i] -= f * x[j * n + k];
            }
        }
        Mat o = new Mat(n, b.c);
        for (int j = 0; j < b.c; j++)
            for (int i = n - 1; i >= 0; i--) {
                double s = x[j * n + i];
                for (int k = i + 1; k < n; k++) s -= m[k * n + i] * o.re[j * n + k];
                o.re[j * n + i] = s / m[i * n + i];
            }
        return o;
    }
    private static void swap(double[] a, int i, int j) { double t = a[i]; a[i] = a[j]; a[j] = t; }

    private Mat singular(int r, int c) {
        warn.accept("Matrix is singular to working precision.");
        Mat o = new Mat(r, c); Arrays.fill(o.re, Double.POSITIVE_INFINITY); return o;
    }
    private void checkCondition(Mat a, Mat inv) {
        double rc = 1 / (norm1(a) * norm1(inv));
        if (rc < EPS) warn.accept("Matrix is close to singular or badly scaled.\n         Results may be inaccurate. RCOND = "
                + String.format(Locale.ROOT, "%e", rc) + ".");
    }

    Mat inverse(Mat a) {
        if (a.r != a.c) throw new MError("Matrix must be square.", "inv");
        Mat o = a.im != null ? CLinalg.solve(a, eye(a.r)) : lu(a, eye(a.r));
        if (o == null) return singular(a.r, a.c);
        checkCondition(a, o);
        return o;
    }

    Mat solve(Mat a, Mat b) {
        if (a.im != null || b.im != null) {
            if (a.r != a.c) throw new MError("Complex least-squares solve is not supported in this build.", "mldivide");
            if (a.r != b.r) throw new MError("Matrix dimensions must agree.", "mldivide");
            Mat o = CLinalg.solve(a, b);
            if (o == null) return singular(a.c, b.c);
            checkCondition(a, CLinalg.solve(a, eye(a.r)));
            return o;
        }
        if (a.r != a.c) {
            Linalg.requireFinite(a, "mldivide");
            if (Linalg.rank(a) < Math.min(a.r, a.c)) warn.accept("Rank deficient, rank = " + Linalg.rank(a) + ".");
            return Linalg.leastSquares(a, b);
        }
        Mat o = lu(a, b);
        if (o == null) return singular(a.c, b.c);
        checkCondition(a, lu(a, eye(a.r)));
        return o;
    }

    Mat unop(String op, Value v) {
        Mat x = num(v, op.equals("-") ? "uminus" : op.equals("+") ? "uplus" : "not");
        Mat o = new Mat(x.r, x.c);
        if (op.equals("~")) {
            o.type = Mat.LOGICAL;
            for (int i = 0; i < o.size(); i++) o.re[i] = x.re[i] == 0 && x.im(i) == 0 ? 1 : 0;
            return o;
        }
        double s = op.equals("-") ? -1 : 1;
        for (int i = 0; i < o.size(); i++) o.re[i] = s * x.re[i];
        if (x.im != null) { o.im = new double[o.size()]; for (int i = 0; i < o.size(); i++) o.im[i] = s * x.im[i]; }
        return o;
    }

    static Mat transpose(Value v, boolean conj) {
        Mat x = num(v, "ctranspose");
        Mat o = new Mat(x.c, x.r); o.type = x.type;
        if (x.im != null) o.im = new double[o.size()];
        for (int i = 0; i < x.r; i++)
            for (int j = 0; j < x.c; j++) {
                o.re[i * x.c + j] = x.re[j * x.r + i];
                if (x.im != null) o.im[i * x.c + j] = (conj ? -1 : 1) * x.im[j * x.r + i];
            }
        return o;
    }

    static Mat range(Value av, Value sv, Value bv) {
        double a = first(av), s = first(sv), b = first(bv);
        if (s == 0 || (s > 0 && a > b) || (s < 0 && a < b) || Double.isNaN(a + s + b)) return new Mat(1, 0);
        double count = Math.floor((b - a) / s + 1e-10) + 1;
        if (count > 10_000_000) throw new MError("Maximum variable size allowed by the program is exceeded.");
        Mat o = new Mat(1, (int) count);
        for (int i = 0; i < o.c; i++) o.re[i] = a + s * i;
        return o;
    }
    private static double first(Value v) {
        Mat m = num(v, "colon");
        if (m.size() == 0) throw new MError("Input must not be empty.", "colon");
        return m.re[0];
    }

    // ---- indexing. A null argument means ':'.
    private static int[] positions(Value a, int n) {
        if (a == null) { int[] o = new int[n]; for (int i = 0; i < n; i++) o[i] = i; return o; }
        Mat x = num(a, "subsref");
        if (x.type == Mat.LOGICAL) {
            int count = 0;
            for (int i = 0; i < x.size(); i++) if (x.re[i] != 0) { if (i >= n) throw new MError(BOUNDS); count++; }
            int[] o = new int[count];
            for (int i = 0, k = 0; i < x.size(); i++) if (x.re[i] != 0) o[k++] = i;
            return o;
        }
        int[] o = new int[x.size()];
        for (int i = 0; i < o.length; i++) {
            double d = x.re[i];
            if (d != Math.rint(d) || d < 1 || d > 10_000_000) throw new MError(BADSUB);
            o[i] = (int) d - 1;
        }
        return o;
    }
    private static void bounds(int[] p, int n) { for (int i : p) if (i >= n) throw new MError(BOUNDS); }

    /** An empty array of the same element kind as src. */
    private static Value blank(Value src, int r, int c) {
        if (src instanceof CellA) return new CellA(r, c);
        if (src instanceof StructA) return new StructA(r, c, ((StructA) src).names);
        Mat s = (Mat) src, o = new Mat(r, c);
        o.type = s.type;
        if (s.im != null) o.im = new double[o.size()];
        return o;
    }
    private static void put(Value dst, int di, Value src, int si) {
        if (dst instanceof CellA) ((CellA) dst).v[di] = ((CellA) src).v[si];
        else if (dst instanceof StructA) ((StructA) dst).el[di] = ((StructA) src).el[si];
        else {
            Mat d = (Mat) dst, s = (Mat) src;
            d.re[di] = s.re[si];
            if (d.im != null) d.im[di] = s.im(si);
        }
    }

    static Value index(Value v, List<Value> args) {
        if (v instanceof Struct) v = StructA.of((Struct) v);
        Value o = indexRaw(v, args);
        return o instanceof StructA ? ((StructA) o).norm() : o;
    }

    private static Value indexRaw(Value v, List<Value> args) {
        if (!(v instanceof Mat || v instanceof CellA || v instanceof StructA))
            throw new MError("Undefined function or method 'subsref' for input arguments of type '" + v.cls() + "'.");
        if (args.isEmpty()) return v;
        if (args.size() == 1) {
            Value a = args.get(0);
            int[] p = positions(a, v.size());
            bounds(p, v.size());
            int r, c;
            if (a == null) { r = p.length; c = 1; }
            else {
                if (((Mat) a).type == Mat.LOGICAL) { r = a.r == 1 ? 1 : p.length; c = a.r == 1 ? p.length : 1; }
                else { r = a.r; c = a.c; }
                if ((v.r == 1) != (v.c == 1) && Math.min(r, c) == 1) { r = v.r == 1 ? 1 : p.length; c = v.r == 1 ? p.length : 1; }
            }
            Value o = blank(v, r, c);
            for (int i = 0; i < p.length; i++) put(o, i, v, p[i]);
            return o;
        }
        for (int k = 2; k < args.size(); k++) {
            Value e = args.get(k);
            if (e != null && !(e instanceof Mat && e.size() == 1 && ((Mat) e).re[0] == 1)) throw new MError(BOUNDS);
        }
        int[] rr = positions(args.get(0), v.r), cc = positions(args.get(1), v.c);
        bounds(rr, v.r); bounds(cc, v.c);
        Value o = blank(v, rr.length, cc.length);
        for (int j = 0; j < cc.length; j++)
            for (int i = 0; i < rr.length; i++) put(o, j * rr.length + i, v, cc[j] * v.r + rr[i]);
        return o;
    }

    private static Value grow(Value a, int r, int c) {
        r = Math.max(r, a.r); c = Math.max(c, a.c);
        if ((long) r * c > 10_000_000) throw new MError("Maximum variable size allowed by the program is exceeded.");
        Value o = blank(a, r, c);
        for (int j = 0; j < a.c; j++) for (int i = 0; i < a.r; i++) put(o, j * r + i, a, j * a.r + i);
        return o;
    }

    /** a(args) = src, where a is a private copy. */
    private static Value store(Value a, List<Value> args, Value src) {
        if (args.size() == 1) {
            int[] p = positions(args.get(0), a.size());
            if (src.size() != 1 && src.size() != p.length)
                throw new MError("In an assignment  A(I) = B, the number of elements in B and I must be the same.");
            int need = 0;
            for (int i : p) need = Math.max(need, i + 1);
            if (need > a.size()) {
                if (a.size() == 0) a = grow(blank(a, 1, 0), 1, need);
                else if (a.r == 1) a = grow(a, 1, need);
                else if (a.c == 1) a = grow(a, need, 1);
                else throw new MError("Attempt to grow array along ambiguous dimension.");
            }
            for (int i = 0; i < p.length; i++) put(a, p[i], src, src.size() == 1 ? 0 : i);
            return a;
        }
        if (args.size() != 2) throw new MError("N-dimensional arrays are not supported in this build.");
        int[] rr = args.get(0) == null && a.r == 0 ? positions(null, src.size() > 1 ? src.r : 1) : positions(args.get(0), a.r);
        int[] cc = args.get(1) == null && a.c == 0 ? positions(null, src.size() > 1 ? src.c : 1) : positions(args.get(1), a.c);
        int nr = a.r, nc = a.c;
        for (int i : rr) nr = Math.max(nr, i + 1);
        for (int i : cc) nc = Math.max(nc, i + 1);
        a = grow(a, nr, nc);
        boolean fits = src.size() == 1 || (src.r == rr.length && src.c == cc.length)
                || (src.size() == rr.length * cc.length && (rr.length == 1 || cc.length == 1));
        if (!fits) throw new MError("Subscripted assignment dimension mismatch.");
        for (int j = 0; j < cc.length; j++)
            for (int i = 0; i < rr.length; i++) put(a, cc[j] * a.r + rr[i], src, src.size() == 1 ? 0 : j * rr.length + i);
        return a;
    }

    static Value assign(Value cur, List<Value> args, Value rhs) {
        Mat r = num(rhs, "subsasgn");
        Mat a = cur == null ? Mat.empty() : num(cur, "subsasgn").copy();
        boolean chars = a.isChar() && r.isChar();
        if (!(a.type == Mat.LOGICAL && r.type == Mat.LOGICAL)) a.type = Mat.DOUBLE;
        if (r.im != null && a.im == null) a.im = new double[a.size()];
        Mat o = (Mat) store(a, args, r);
        if (chars && o.r <= 1) o.type = Mat.CHAR;
        return o;
    }


    private static StructA asStructArray(Value v, String what) {
        if (v == null || (v instanceof Mat && v.size() == 0)) return null;
        if (v instanceof Struct) return StructA.of((Struct) v).copy();
        if (v instanceof StructA) return ((StructA) v).copy();
        throw new MError("Conversion to " + what + " from struct is not possible.");
    }

    /** Element {@code e} rewritten with the fields of {@code names} in that order. */
    private static Struct fitFields(Struct e, List<String> names) {
        Struct o = new Struct();
        for (String n : names) o.f.put(n, e.f.get(n));
        return o;
    }

    private static boolean sameFields(List<String> a, java.util.Collection<String> b) {
        return a.size() == b.size() && a.containsAll(b);
    }

    /** a(args) = rhs where rhs is a struct or struct array (whole-element assignment). */
    static Value structSet(Value cur, List<Value> args, Value rhs) {
        if (!(rhs instanceof Struct || rhs instanceof StructA))
            throw new MError("Conversion to struct from " + rhs.cls() + " is not possible.");
        StructA src = rhs instanceof Struct ? StructA.of((Struct) rhs) : (StructA) rhs;
        StructA a = asStructArray(cur, "double");
        if (a == null || (a.size() == 0 && a.names.isEmpty())) a = new StructA(a == null ? 0 : a.r, a == null ? 0 : a.c, new ArrayList<>(src.names));
        if (!sameFields(a.names, src.names)) throw new MError("Subscripted assignment between dissimilar structures.");
        StructA fitted = new StructA(src.r, src.c, a.names);
        for (int i = 0; i < src.el.length; i++) fitted.el[i] = fitFields(src.el[i], a.names);
        Value o = store(a, args, fitted);
        return o instanceof StructA ? ((StructA) o).norm() : o;
    }

    /** a(args).field... = value: {@code elem} is the updated element; fields it adds are added to every element of a. */
    static Value structElemSet(Value cur, List<Value> args, Struct elem) {
        if (cur != null && !(cur instanceof Struct || cur instanceof StructA || (cur instanceof Mat && cur.size() == 0)))
            throw new MError("Attempt to reference field of non-structure array.");
        StructA a = asStructArray(cur, "double");
        if (a == null) a = new StructA(0, 0, new ArrayList<>());
        for (String k : elem.f.keySet()) {
            if (a.names.contains(k)) continue;
            a.names.add(k);
            for (Struct e : a.el) e.f.put(k, Mat.empty());
        }
        Struct e = new Struct();
        for (String n : a.names) e.f.put(n, elem.f.containsKey(n) ? elem.f.get(n) : Mat.empty());
        StructA one = StructA.of(e);
        Value o = store(a, args, one);
        return o instanceof StructA ? ((StructA) o).norm() : o;
    }

    /** c(idx) = {a,b,...}: the cell elements of the right side go into the selected slots one by one (S5 fix: the whole cell used to be stored in every slot). */
    static CellA cellParenSet(Value cur, List<Value> args, CellA rhs) {
        CellA a = new CellA(cur == null ? 0 : cur.r, cur == null ? 0 : cur.c);
        if (cur != null) System.arraycopy(((CellA) cur).v, 0, a.v, 0, a.v.length);
        return (CellA) store(a, args, rhs);
    }

    static CellA cellSet(Value cur, List<Value> args, Value val) {
        CellA a = new CellA(cur == null ? 0 : cur.r, cur == null ? 0 : cur.c);
        if (cur != null) System.arraycopy(((CellA) cur).v, 0, a.v, 0, a.v.length);
        CellA one = new CellA(1, 1); one.v[0] = val;
        return (CellA) store(a, args, one);
    }

    static Value delete(Value v, List<Value> args) {
        if (v instanceof Struct) v = StructA.of((Struct) v);
        Value d = deleteRaw(v, args);
        return d instanceof StructA ? ((StructA) d).norm() : d;
    }

    private static Value deleteRaw(Value v, List<Value> args) {
        if (args.size() == 1) {
            boolean[] drop = new boolean[v.size()];
            int[] p = positions(args.get(0), v.size());
            bounds(p, v.size());
            int left = v.size();
            for (int i : p) if (!drop[i]) { drop[i] = true; left--; }
            boolean column = v.c == 1 && v.r != 1;
            Value o = blank(v, column ? left : 1, column ? 1 : left);
            for (int i = 0, k = 0; i < v.size(); i++) if (!drop[i]) put(o, k++, v, i);
            return o;
        }
        boolean allRows = args.get(0) == null || (positions(args.get(0), v.r).length == v.r && args.get(1) != null);
        boolean allCols = args.get(1) == null || positions(args.get(1), v.c).length == v.c;
        if (!allRows && !allCols) throw new MError("A null assignment can have only one non-colon index.");
        boolean columns = allRows;
        int n = columns ? v.c : v.r;
        int[] p = positions(args.get(columns ? 1 : 0), n);
        bounds(p, n);
        boolean[] drop = new boolean[n];
        for (int i : p) drop[i] = true;
        List<Integer> keep = new ArrayList<>();
        for (int i = 0; i < n; i++) if (!drop[i]) keep.add(i);
        int r = columns ? v.r : keep.size(), c = columns ? keep.size() : v.c;
        Value o = blank(v, r, c);
        for (int j = 0; j < c; j++)
            for (int i = 0; i < r; i++) put(o, j * r + i, v, (columns ? keep.get(j) : j) * v.r + (columns ? i : keep.get(i)));
        return o;
    }

    static Value cat(List<Value> vals, boolean horizontal) {
        String fn = horizontal ? "horzcat" : "vertcat";
        boolean cell = false, chars = false, cplx = false, logical = true, structs = false;
        for (Value v : vals) {
            if (v instanceof Struct || v instanceof StructA) structs = true;
            if (v instanceof CellA) cell = true;
            else if (v instanceof Mat) {
                Mat m = (Mat) v;
                chars |= m.isChar(); cplx |= m.im != null; logical &= m.type == Mat.LOGICAL;
            }
        }
        List<Value> parts = new ArrayList<>();
        for (Value v : vals) {
            if (cell) {
                if (!(v instanceof CellA)) {
                    if (v instanceof Mat && v.size() == 0) continue;
                    CellA w = new CellA(1, 1); w.v[0] = v; v = w;
                }
                if (v.size() > 0) parts.add(v);
            } else if (structs) {
                if (v instanceof Mat && v.size() == 0) continue;
                if (!(v instanceof Struct || v instanceof StructA)) throw new MError("CAT arguments are not consistent: cannot concatenate struct and " + v.cls() + ".", fn);
                StructA w = v instanceof Struct ? StructA.of((Struct) v) : (StructA) v;
                if (!parts.isEmpty() && !sameFields(((StructA) parts.get(0)).names, w.names))
                    throw new MError("Concatenation operator is not allowed for structures with different field names.", fn);
                if (w.size() > 0) parts.add(w);
            } else {
                if (!(v instanceof Mat)) {
                    if (vals.size() == 1) return v;
                    throw new MError(fn + ": unsupported operand of class " + v.cls() + ".", fn);
                }
                if (v.r != 0 || v.c != 0) parts.add(v);
            }
        }
        if (parts.isEmpty()) return cell ? new CellA(0, 0) : chars ? Mat.str("") : Mat.empty();
        if (!cell && vals.size() == 1) return vals.get(0);
        int r = 0, c = 0;
        Value head = parts.get(0);
        for (Value p : parts) {
            if (horizontal ? p.r != head.r : p.c != head.c) throw new MError("CAT arguments dimensions are not consistent.", fn);
            if (horizontal) { r = p.r; c += p.c; } else { r += p.r; c = p.c; }
        }
        Value o;
        if (structs) {
            StructA h = (StructA) head; o = new StructA(r, c, h.names);
            for (int i = 0; i < parts.size(); i++) {
                StructA w = (StructA) parts.get(i), fitted = new StructA(w.r, w.c, h.names);
                for (int k = 0; k < w.el.length; k++) fitted.el[k] = fitFields(w.el[k], h.names);
                parts.set(i, fitted);
            }
        }
        else if (cell) o = new CellA(r, c);
        else {
            Mat m = new Mat(r, c);
            if (cplx) m.im = new double[m.size()];
            m.type = chars ? Mat.CHAR : logical ? Mat.LOGICAL : Mat.DOUBLE;
            o = m;
        }
        int off = 0;
        for (Value p : parts) {
            for (int j = 0; j < p.c; j++)
                for (int i = 0; i < p.r; i++)
                    put(o, (horizontal ? off + j : j) * r + (horizontal ? i : off + i), p, j * p.r + i);
            off += horizontal ? p.c : p.r;
        }
        return o instanceof StructA ? ((StructA) o).norm() : o;
    }
}
