package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.List;

/** Session S3 (sessions/S3_ARRAYS_STRINGS.md): array, set and string helpers fixed or added after comparison with Octave and R2010a rules.
 *  Installed last by Builtins, so a function registered here overrides an older one of the same name.
 *  Add regression cases for each new builtin to engine/src/test/resources/extras_S3.txt (same format as extras.txt). */
final class PortArrays {
    private final Interp in; private final Builtins b;
    PortArrays(Interp in, Builtins b) { this.in = in; this.b = b; }

    void install() {
        b.put("num2str", (a, n) -> new Value[]{num2str(a)});
        b.put("int2str", (a, n) -> {
            need(a, 1, "int2str"); Mat x = mat(a[0], "int2str"), o = new Mat(x.r, x.c);
            for (int i = 0; i < o.size(); i++) o.re[i] = Math.signum(x.re[i]) * Math.floor(Math.abs(x.re[i]) + 0.5);
            return new Value[]{num2str(new Value[]{o})};
        });
        b.put("strtrim", (a, n) -> { need(a, 1, "strtrim"); return new Value[]{strtrim(a[0])}; });
        b.put("strcat", (a, n) -> new Value[]{strcat(a)});
        b.put("unique", (a, n) -> unique(a));
        b.put("ismember", (a, n) -> ismember(a));
        b.put("circshift", (a, n) -> new Value[]{circshift(a)});
        b.put("logspace", (a, n) -> new Value[]{logspace(a)});
        b.put("cell2mat", (a, n) -> new Value[]{cell2mat(a)});
    }

    // ---- char-matrix helpers (2-D, column-major) ----

    /** Char matrix from rows, right-padded with blanks. One non-empty row gives a plain string. */
    static Mat charRows(List<String> rows) {
        int w = 0; for (String s : rows) w = Math.max(w, s.length());
        if (rows.size() == 1) return Mat.str(rows.get(0));
        Mat m = new Mat(rows.size(), w); m.type = Mat.CHAR;
        for (int i = 0; i < rows.size(); i++) {
            String s = rows.get(i);
            for (int j = 0; j < w; j++) m.re[j * m.r + i] = j < s.length() ? s.charAt(j) : ' ';
        }
        return m;
    }

    private static List<String> rowsOf(Mat m) {
        List<String> l = new ArrayList<>();
        for (int i = 0; i < m.r; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < m.c; j++) sb.append((char) Math.round(m.re[j * m.r + i]));
            l.add(sb.toString());
        }
        return l;
    }

    private static boolean blank(char ch) { return ch == ' ' || ch == '\t' || ch == '\n' || ch == '\u000B' || ch == '\f' || ch == '\r' || ch == 0; }

    /** Remove the leading and trailing columns that are blank in every row (what strtrim does to a char matrix). */
    private static Mat trimCols(List<String> rows) {
        int lead = Integer.MAX_VALUE, trail = Integer.MAX_VALUE;
        for (String s : rows) {
            int p = 0; while (p < s.length() && blank(s.charAt(p))) p++;
            int q = 0; while (q < s.length() && blank(s.charAt(s.length() - 1 - q))) q++;
            lead = Math.min(lead, p); trail = Math.min(trail, q);
        }
        List<String> o = new ArrayList<>();
        for (String s : rows) { int e = s.length() - trail; o.add(e <= lead ? "" : s.substring(lead, e)); }
        return charRows(o);
    }

    // ---- strtrim ----

    private Value strtrim(Value v) {
        if (v instanceof CellA) {
            CellA c = (CellA) v, o = new CellA(c.r, c.c);
            for (int i = 0; i < c.v.length; i++) {
                if (!isChar(c.v[i]) && !(c.v[i] instanceof Mat && c.v[i].size() == 0)) throw new MError("Input should be a string or a cell array of strings.", "strtrim");
                o.v[i] = strtrim(c.v[i]);
            }
            return o;
        }
        if (!isChar(v)) { if (v instanceof Mat && v.size() == 0) return v; throw new MError("Input should be a string or a cell array of strings.", "strtrim"); }
        Mat m = (Mat) v;
        if (m.r <= 1) {
            String s = m.string(); int p = 0, e = s.length();
            while (p < e && blank(s.charAt(p))) p++;
            while (e > p && blank(s.charAt(e - 1))) e--;
            return Mat.str(s.substring(p, e)); // all-blank input gives 0x0 '' as before; R2010a size unknown [V]
        }
        return trimCols(rowsOf(m));
    }

    // ---- strcat ----

    private Value strcat(Value[] a) {
        boolean anyCell = false; for (Value v : a) if (v instanceof CellA) anyCell = true;
        int rowsN = 1;
        for (Value v : a) if (v instanceof Mat && ((Mat) v).isChar() && v.r > 1) {
            if (rowsN > 1 && v.r != rowsN) throw new MError("All the input arguments must have the same number of rows.", "strcat");
            rowsN = v.r;
        }
        if (!anyCell && rowsN > 1) {   // char matrices [V]: every row is trimmed of trailing blanks, joined, then padded to the widest row
            String[] rowText = new String[rowsN]; int w = 0;
            for (int i = 0; i < rowsN; i++) {
                StringBuilder sb = new StringBuilder();
                for (Value v : a) {
                    Mat m = (Mat) v; String s = m.r > 1 ? m.rowString(i) : m.string();
                    if (m.isChar()) { int e = s.length(); while (e > 0 && blank(s.charAt(e - 1)) && s.charAt(e - 1) != 0) e--; s = s.substring(0, e); }
                    sb.append(s);
                }
                rowText[i] = sb.toString(); w = Math.max(w, rowText[i].length());
            }
            Mat o = new Mat(rowsN, w); o.type = Mat.CHAR;
            for (int i = 0; i < rowsN; i++) for (int j = 0; j < w; j++) o.re[j * rowsN + i] = j < rowText[i].length() ? rowText[i].charAt(j) : ' ';
            return o;
        }
        if (!anyCell) {
            StringBuilder sb = new StringBuilder();
            for (Value v : a) {
                String s = str(v);
                if (isChar(v)) { int e = s.length(); while (e > 0 && blank(s.charAt(e - 1)) && s.charAt(e - 1) != 0) e--; s = s.substring(0, e); }
                sb.append(s);
            }
            return Mat.str(sb.toString());
        }
        // Cell inputs: cell result, nothing is trimmed, 1x1 cells and strings expand to the common size.
        int r = 1, c = 1;
        for (Value v : a) if (v instanceof CellA && v.size() != 1) { r = v.r; c = v.c; }
        for (Value v : a) if (v instanceof CellA && v.size() != 1 && (v.r != r || v.c != c)) throw new MError("Inputs must be the same size or scalars.", "strcat");
        CellA o = new CellA(r, c);
        for (int i = 0; i < r * c; i++) {
            StringBuilder sb = new StringBuilder();
            for (Value v : a) {
                if (v instanceof CellA) { Value e = v.size() == 1 ? ((CellA) v).v[0] : ((CellA) v).v[i]; sb.append(str(e)); }
                else sb.append(str(v));
            }
            o.v[i] = Mat.str(sb.toString());
        }
        return o;
    }

    // ---- num2str (R2010a rules) ----

    private static boolean isInt(double d) { return Double.isInfinite(d) || d == Math.rint(d); }

    private static String g(double x, int prec) { return Format.general(x, prec, false); }

    private Value num2str(Value[] a) {
        need(a, 1, "num2str");
        if (!(a[0] instanceof Mat)) throw new MError("Input must be numeric or a character array.", "num2str");
        Mat x = (Mat) a[0];
        if (x.isChar()) return x;
        if (x.size() == 0) return Mat.str("");
        if (a.length > 1 && isChar(a[1])) return withFormat(x, str(a[1]));
        Integer prec = null;
        if (a.length > 1) {
            double p = scalar(a[1], "num2str");
            if (p < 0 || p != Math.rint(p)) throw new MError("Second argument must be a positive integer or a format string.", "num2str");
            prec = (int) p;
        }
        if (x.im != null) return complex(x, prec);
        boolean neg = false, allInt = true, nonfinite = false; double mx = 0;
        for (double d : x.re) {
            if (d < 0) neg = true;
            if (Double.isNaN(d)) { nonfinite = true; continue; }
            if (Double.isInfinite(d)) { nonfinite = true; continue; }
            if (d != Math.rint(d)) allInt = false;
            mx = Math.max(mx, Math.abs(d));
        }
        int ndgt = mx > 0 ? (int) Math.floor(Math.log10(mx)) : 0;
        int width; boolean asInt;
        if (prec != null) { width = prec + 7 + (neg ? 1 : 0); asInt = false; }
        else if (allInt) { width = ndgt + (neg ? 1 : 0) + 3; if (nonfinite) width = Math.max(width, 5); asInt = true; prec = 0; }
        else { prec = Math.min(Math.max(ndgt + 5, 5), 16); width = prec + 7 + (neg ? 1 : 0); asInt = false; }
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < x.r; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < x.c; j++) {
                double d = x.re[j * x.r + i];
                String s = asInt ? (Double.isNaN(d) || Double.isInfinite(d) ? Format.special(d) : Format.fixed(d, 0)) : g(d, prec);
                sb.append(Format.padLeft(s, width));
            }
            rows.add(sb.toString());
        }
        return trimCols(rows);
    }

    private Value withFormat(Mat x, String fmt) {
        List<String> rows = new ArrayList<>();
        StringBuilder rep = new StringBuilder(); for (int j = 0; j < x.c; j++) rep.append(fmt);
        for (int i = 0; i < x.r; i++) {
            Mat row = new Mat(1, x.c); for (int j = 0; j < x.c; j++) row.re[j] = x.re[j * x.r + i];
            Value[] r = b.call("sprintf", new Value[]{Mat.str(rep.toString()), row}, 1);
            rows.add(str(r[0]));
        }
        return trimCols(rows);
    }

    /** Complex input: "re+imi" per element, as in R2010a for scalars; matrices are right-aligned in a common width [V]. */
    private Value complex(Mat x, Integer prec) {
        boolean allInt = true; double mx = 0;
        for (int i = 0; i < x.size(); i++) {
            for (double d : new double[]{x.re[i], x.im(i)}) {
                if (Double.isNaN(d) || Double.isInfinite(d)) continue;
                if (d != Math.rint(d)) allInt = false;
                mx = Math.max(mx, Math.abs(d));
            }
        }
        int ndgt = mx > 0 ? (int) Math.floor(Math.log10(mx)) : 0;
        int p = prec != null ? prec : Math.min(Math.max(ndgt + 5, 5), 16);
        boolean asInt = prec == null && allInt;
        String[] el = new String[x.size()]; int w = 0;
        for (int i = 0; i < el.length; i++) {
            double re = x.re[i], im = x.im(i);
            String rs = asInt ? (Double.isNaN(re) || Double.isInfinite(re) ? Format.special(re) : Format.fixed(re, 0)) : g(re, p);
            String is = asInt ? (Double.isNaN(im) || Double.isInfinite(im) ? Format.special(Math.abs(im)) : Format.fixed(Math.abs(im), 0)) : g(Math.abs(im), p);
            if (Double.isInfinite(im)) is = "Inf";
            el[i] = rs + (im < 0 || (im == 0 && 1 / im < 0) ? "-" : "+") + is + "i";
            w = Math.max(w, el[i].length() + 2);
        }
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < x.r; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < x.c; j++) sb.append(Format.padLeft(el[j * x.r + i], w));
            rows.add(sb.toString());
        }
        return trimCols(rows);
    }

    // ---- unique / ismember ----

    private static List<String> cellStrings(CellA c, String fn) {
        List<String> l = new ArrayList<>();
        for (Value e : c.v) {
            if (!(e instanceof Mat) || (!((Mat) e).isChar() && e.size() > 0)) throw new MError("Input must be a cell array of strings.", fn);
            l.add(str(e));
        }
        return l;
    }

    private static int cmpD(double p, double q) { // NaN sorts last
        boolean np = Double.isNaN(p), nq = Double.isNaN(q);
        if (np || nq) return np == nq ? 0 : np ? 1 : -1;
        return p < q ? -1 : p > q ? 1 : 0;
    }

    /** Sorted unique values with i (last occurrence by default in R2010a [V]; first with 'first') and j. 'stable' is not in R2010a. */
    private Value[] unique(Value[] a) {
        need(a, 1, "unique");
        boolean first = false, rows = false, stable = false;
        for (int i = 1; i < a.length; i++) {
            if (!isChar(a[i])) throw new MError("Unknown flag.", "unique");
            String o = str(a[i]);
            if (o.equals("first")) first = true; else if (o.equals("last")) first = false; else if (o.equals("rows")) rows = true;
            else if (o.equals("stable") && !in.strict) stable = true;
            else if (o.equals("legacy") && !in.strict) first = false; // Octave name for the R2010a last-occurrence behaviour

            else throw new MError("Unknown flag.", "unique");
        }
        if (stable) first = true; // stable order is by first occurrence
        final boolean fFirst = first;
        if (a[0] instanceof CellA) {
            CellA c = (CellA) a[0]; List<String> st = cellStrings(c, "unique"); int m = st.size();
            if (m == 0) { CellA e = c.r == 1 && c.c == 0 ? new CellA(0, 1) : new CellA(c.r, c.c); return new Value[]{e, new Mat(e.r, e.c), new Mat(e.r, e.c)}; }
            Integer[] ord = new Integer[m]; for (int i = 0; i < m; i++) ord[i] = i;
            java.util.Arrays.sort(ord, (p, q) -> { int k = st.get(p).compareTo(st.get(q)); return k != 0 ? k : Integer.compare(p, q); });
            List<Integer> grp = new ArrayList<>(); int[] jj = new int[m]; List<Integer> idx = new ArrayList<>();
            for (int k = 0; k < m; k++) {
                int e = ord[k];
                if (idx.isEmpty() || !st.get(idx.get(idx.size() - 1)).equals(st.get(e)) ) { idx.add(e); grp.add(idx.size()); }
                else if (!fFirst) idx.set(idx.size() - 1, e);
                jj[e] = idx.size();
            }
            return finish(idx, jj, c.r == 1 && c.c >= 1 || (c.r == 1 && c.c == 0), stable, m, (k) -> Mat.str(st.get(k)), true);
        }
        Mat x = mat(a[0], "unique");
        if (x.im != null) throw new MError("Complex input to 'unique' is not supported in this build.", "unique");
        if (rows && x.r > 0) {
            final int R = x.r, C = x.c;
            Integer[] ord = new Integer[R]; for (int i = 0; i < R; i++) ord[i] = i;
            java.util.Comparator<Integer> cmp = (p, q) -> { for (int j = 0; j < C; j++) { int k = cmpD(x.re[j * R + p], x.re[j * R + q]); if (k != 0) return k; } return 0; };
            java.util.Arrays.sort(ord, (p, q) -> { int k = cmp.compare(p, q); return k != 0 ? k : Integer.compare(p, q); });
            List<Integer> idx = new ArrayList<>(); int[] jj = new int[R];
            for (int k = 0; k < R; k++) {
                int e = ord[k];
                if (idx.isEmpty() || cmp.compare(idx.get(idx.size() - 1), e) != 0) idx.add(e); else if (!fFirst) idx.set(idx.size() - 1, e);
                jj[e] = idx.size();
            }
            int u = idx.size(); Mat o = new Mat(u, C); o.type = x.type;
            for (int k = 0; k < u; k++) for (int j = 0; j < C; j++) o.re[j * u + k] = x.re[j * R + idx.get(k)];
            Mat oi = new Mat(u, 1), oj = new Mat(R, 1); for (int k = 0; k < u; k++) oi.re[k] = idx.get(k) + 1; for (int k = 0; k < R; k++) oj.re[k] = jj[k];
            return new Value[]{o, oi, oj};
        }
        final int m = x.size();
        if (m == 0) { Mat o = new Mat(x.r == 1 && x.c == 0 ? 0 : x.r, x.r == 1 && x.c == 0 ? 1 : x.c); if (x.r == 0 && x.c == 0) o = new Mat(0, 0); o.type = x.type; return new Value[]{o, new Mat(o.r, o.c), new Mat(o.r, o.c)}; }
        Integer[] ord = new Integer[m]; for (int i = 0; i < m; i++) ord[i] = i;
        java.util.Arrays.sort(ord, (p, q) -> { int k = cmpD(x.re[p], x.re[q]); return k != 0 ? k : Integer.compare(p, q); });
        List<Integer> idx = new ArrayList<>(); int[] jj = new int[m];
        for (int k = 0; k < m; k++) {
            int e = ord[k]; boolean same = !idx.isEmpty() && !Double.isNaN(x.re[e]) && x.re[idx.get(idx.size() - 1)] == x.re[e];
            if (!same) idx.add(e); else if (!fFirst) idx.set(idx.size() - 1, e);
            jj[e] = idx.size();
        }
        boolean rowOut = x.r == 1 && x.c >= 1;
        final Mat xx = x;
        return finish(idx, jj, rowOut, stable, m, (k) -> { Mat o = Mat.of(xx.re[k]); o.type = xx.type; return o; }, false);
    }

    private interface Elem { Mat at(int k); }

    private Value[] finish(List<Integer> idx, int[] jj, boolean rowOut, boolean stable, int m, Elem el, boolean cell) {
        List<Integer> order = new ArrayList<>(); for (int k = 0; k < idx.size(); k++) order.add(k);
        if (stable) { final List<Integer> ix = idx; order.sort((p, q) -> Integer.compare(ix.get(p), ix.get(q))); }
        int u = idx.size(); int[] newPos = new int[u]; for (int k = 0; k < u; k++) newPos[order.get(k)] = k + 1;
        Value out; Mat oi = rowOut ? new Mat(1, u) : new Mat(u, 1), oj = rowOut ? new Mat(1, m) : new Mat(m, 1);
        for (int k = 0; k < u; k++) oi.re[k] = idx.get(order.get(k)) + 1;
        for (int k = 0; k < m; k++) oj.re[k] = newPos[jj[k] - 1];
        if (cell) {
            CellA c = rowOut ? new CellA(1, u) : new CellA(u, 1);
            for (int k = 0; k < u; k++) c.v[k] = el.at(idx.get(order.get(k)));
            out = c;
        } else {
            Mat o = rowOut ? new Mat(1, u) : new Mat(u, 1);
            for (int k = 0; k < u; k++) { Mat e = el.at(idx.get(order.get(k))); o.re[k] = e.re[0]; o.type = e.type; }
            out = o;
        }
        return new Value[]{out, oi, oj};
    }

    /** [tf, loc] = ismember(a, s): numbers, 'rows', strings in cellstr, cellstr in cellstr. loc is the lowest index in s. */
    private Value[] ismember(Value[] a) {
        need(a, 2, "ismember");
        boolean rows = false;
        for (int i = 2; i < a.length; i++) {
            if (isChar(a[i]) && str(a[i]).equals("rows")) rows = true; else throw new MError("Unknown flag.", "ismember");
        }
        if (a[0] instanceof CellA || a[1] instanceof CellA) {
            List<String> set;
            if (a[1] instanceof CellA) set = cellStrings((CellA) a[1], "ismember");
            else { set = new ArrayList<>(); set.add(str(a[1])); }
            if (a[0] instanceof CellA) {
                CellA c = (CellA) a[0]; List<String> el = cellStrings(c, "ismember");
                Mat tf = new Mat(c.r, c.c), loc = new Mat(c.r, c.c); tf.type = Mat.LOGICAL;
                for (int i = 0; i < el.size(); i++) { int k = set.indexOf(el.get(i)); if (k >= 0) { tf.re[i] = 1; loc.re[i] = k + 1; } }
                return new Value[]{tf, loc};
            }
            if (!(a[0] instanceof Mat) || (a[0].size() > 0 && !isChar(a[0]))) throw new MError("Input must be a string or cell array of strings.", "ismember");
            if (((Mat) a[0]).r > 1) { Mat t = new Mat(a[0].r, 1); t.type = Mat.LOGICAL; return new Value[]{t, new Mat(a[0].r, 1)}; }
            int k = set.indexOf(str(a[0]));
            return new Value[]{Mat.bool(k >= 0), Mat.of(k + 1)};
        }
        Mat x = mat(a[0], "ismember"), s = mat(a[1], "ismember");
        if (rows) {
            if (x.c != s.c) throw new MError("A and S must have the same number of columns.", "ismember");
            Mat tf = new Mat(x.r, 1), loc = new Mat(x.r, 1); tf.type = Mat.LOGICAL;
            for (int i = 0; i < x.r; i++) for (int k = 0; k < s.r; k++) {
                boolean eq = true; for (int j = 0; j < x.c && eq; j++) eq = x.re[j * x.r + i] == s.re[j * s.r + k];
                if (eq) { tf.re[i] = 1; loc.re[i] = k + 1; break; }
            }
            return new Value[]{tf, loc};
        }
        Mat o = new Mat(x.r, x.c), loc = new Mat(x.r, x.c); o.type = Mat.LOGICAL;
        for (int i = 0; i < x.size(); i++) for (int k = 0; k < s.size(); k++)
            if (x.re[i] == s.re[k] && x.im(i) == s.im(k)) { o.re[i] = 1; loc.re[i] = k + 1; break; }
        return new Value[]{o, loc};
    }

    // ---- circshift ----

    private Value circshift(Value[] a) {
        need(a, 2, "circshift");
        Mat x = mat(a[0], "circshift"), sh = mat(a[1], "circshift");
        int dim = a.length > 2 ? (int) scalar(a[2], "circshift") : 0;
        if (x.size() == 0) return x;
        int[] s = {0, 0};
        if (dim == 0) {
            if (sh.size() == 1) { s[x.r != 1 ? 0 : 1] = (int) sh.re[0]; }
            else { s[0] = (int) sh.re[0]; s[1] = (int) sh.re[1]; }
        } else if (dim == 1 || dim == 2) s[dim - 1] = (int) scalar(a[1], "circshift");
        else return x;
        Mat o = new Mat(x.r, x.c); o.type = x.type; if (x.im != null) o.im = new double[x.size()];
        for (int i = 0; i < x.r; i++) for (int j = 0; j < x.c; j++) {
            int ni = Math.floorMod(i + s[0], x.r), nj = Math.floorMod(j + s[1], x.c);
            o.re[nj * x.r + ni] = x.re[j * x.r + i]; if (x.im != null) o.im[nj * x.r + ni] = x.im[j * x.r + i];
        }
        return o;
    }

    // ---- logspace / cell2mat ----

    /** logspace(a,b,n): n is floored; n < 2 gives 10^b; b == pi means the upper end is pi itself (documented R2010a special case). */
    private Value logspace(Value[] a) {
        need(a, 2, "logspace");
        double lo = scalar(a[0], "logspace"), hi = scalar(a[1], "logspace");
        double nn = a.length > 2 ? Math.floor(scalar(a[2], "logspace")) : 50;
        if (nn > 10_000_000) throw new MError("Maximum variable size allowed by the program is exceeded.", "logspace");
        if (hi == Math.PI) hi = Math.log10(Math.PI);
        int n = nn < 1 ? 1 : (int) nn;
        Mat o = new Mat(1, n);
        if (n < 2) { o.re[0] = Math.pow(10, hi); return o; }
        for (int i = 0; i < n; i++) o.re[i] = Math.pow(10, i == n - 1 ? hi : lo + (hi - lo) * i / (n - 1));
        return o;
    }

    /** cell2mat: contents must all be of one kind (numeric/logical/char, or all cells); concatenated by rows then columns. */
    private Value cell2mat(Value[] a) {
        need(a, 1, "cell2mat");
        if (!(a[0] instanceof CellA)) {
            if (a[0] instanceof Mat && a[0].size() == 0) return a[0]; // [V]: R2010a may reject a non-cell
            throw new MError("Input argument must be a cell array.", "cell2mat");
        }
        CellA c = (CellA) a[0];
        if (c.size() == 0) return c.r == 0 || c.c == 0 ? new Mat(c.r, c.c) : Mat.empty();
        boolean cells = c.v[0] instanceof CellA;
        String cls = c.v[0].cls();
        for (Value e : c.v) {
            if (!(e instanceof Mat) && !(e instanceof CellA)) throw new MError("CELL2MAT does not support cell arrays containing cell arrays or objects.", "cell2mat");
            if ((e instanceof CellA) != cells || (!cells && !e.cls().equals(cls) && !(numericLike(e) && numericLike(c.v[0]))))
                throw new MError("All contents of the input cell array must be of the same data type.", "cell2mat");
        }
        List<Value> rowsOut = new ArrayList<>();
        for (int i = 0; i < c.r; i++) {
            List<Value> items = new ArrayList<>();
            for (int j = 0; j < c.c; j++) items.add(c.v[j * c.r + i]);
            rowsOut.add(Ops.cat(items, true));
        }
        return rowsOut.size() == 1 ? rowsOut.get(0) : Ops.cat(rowsOut, false);
    }

    private static boolean numericLike(Value v) { return v instanceof Mat && !((Mat) v).isChar(); }
}
