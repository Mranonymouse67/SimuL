package com.labscript.engine;

import static com.labscript.engine.Format.padLeft;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Port of reference-python/labscript/display.py. */
final class Display {
    boolean longFmt, compact;

    String show(String name, Value v) {
        if (v instanceof LtiValue) return ((LtiValue) v).m.display();
        String nl = compact ? "" : "\n";
        return name + " =\n" + nl + String.join("\n", body(v)) + "\n" + nl;
    }

    String disp(Value v) {
        if (v instanceof LtiValue) return ((LtiValue) v).m.display().replaceAll("^\n+|\n+$", "") + "\n";
        return String.join("\n", body(v)) + "\n"; }

    private List<String> body(Value v) {
        List<String> out = new ArrayList<>();
        if (v instanceof Mat) {
            Mat m = (Mat) v;
            if (m.isChar()) { if (m.r > 1) for (int i = 0; i < m.r; i++) out.add(m.rowString(i)); else out.add(m.string()); }
            else if (m.r == 0 && m.c == 0) out.add("     []");
            else if (m.size() == 0) out.add("   Empty matrix: " + m.r + "-by-" + m.c);
            else return matrix(m);
        } else if (v instanceof CellA) {
            CellA c = (CellA) v;
            if (c.size() == 0) out.add("     {}");
            else for (int i = 0; i < c.r; i++) {
                StringBuilder b = new StringBuilder();
                for (int j = 0; j < c.c; j++) b.append("    ").append(brief(c.v[j * c.r + i]));
                out.add(b.toString());
            }
        } else if (v instanceof StructA) {
            StructA sa = (StructA) v;
            out.add(sa.r + "x" + sa.c + " struct array with fields:");
            for (String k : sa.names) out.add("    " + k);
        } else if (v instanceof Struct) {
            for (Map.Entry<String, Value> e : ((Struct) v).f.entrySet()) out.add("    " + e.getKey() + ": " + brief(e.getValue()));
        } else {
            FH f = (FH) v;
            out.add(f.text);
        }
        return out;
    }

    private static String brief(Value e) {
        if (e instanceof Mat) {
            Mat m = (Mat) e;
            if (m.isChar()) return m.r > 1 ? "[" + m.r + "x" + m.c + " char]" : "'" + m.string() + "'";
            if (m.size() == 1 && m.im == null) return "[" + Format.general(m.re[0], 6, false) + "]";
            if (m.size() == 0) return "[]";
            return "[" + m.r + "x" + m.c + " " + m.cls() + "]";
        }
        if (e instanceof CellA) return "{" + e.r + "x" + e.c + " cell}";
        return "[" + e.r + "x" + e.c + " " + e.cls() + "]";
    }

    private String part(double x) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return Format.special(x);
        return Format.fixed(x, dec);
    }

    /** Decimals shown by the current matrix. [V] short: 4. long: 16 significant digits, so 15 decimals below 10 and fewer above
     *  (S5 fix: it used to print 15 decimals for every size, e.g. 314.159265358979326). Exact R2010a digits unconfirmed: see docs/DEVIATIONS.md D1. */
    private int dec = 4;
    private int decFor(double mx) {
        if (!longFmt) return 4;
        int digits = mx > 0 ? (int) Math.floor(Math.log10(mx)) + 1 : 0;
        return digits >= 1 ? Math.max(16 - digits, 1) : 15;
    }

    private List<String> matrix(Mat m) {
        String[] cells = new String[m.size()];
        String header = null;
        int w;
        double mxAll = 0;
        for (int i = 0; i < m.size(); i++) {
            for (double d : new double[]{m.re[i], m.im(i)}) if (!Double.isNaN(d) && !Double.isInfinite(d)) mxAll = Math.max(mxAll, Math.abs(d));
        }
        dec = decFor(mxAll);
        if (m.im != null) {
            // [V] checked against R2010a photos (pole() output): two spaces, then the real part in a field that always keeps a
            // sign slot (so positives get three spaces and negatives two), and elements whose imaginary part is zero print as
            // plain reals with the imaginary column left blank
            int wr = 0, wi = 0;
            for (int i = 0; i < m.size(); i++) {
                wr = Math.max(wr, part(Math.abs(m.re[i])).length() + 1);
                wi = Math.max(wi, part(Math.abs(m.im[i])).length());
            }
            for (int i = 0; i < m.size(); i++) {
                double a = m.re[i], b = Math.abs(m.im[i]);
                String re = "  " + padLeft(a == 0 ? "0" : part(a), wr);
                cells[i] = m.im[i] == 0 ? Format.padRight(re, re.length() + 3 + wi + 1)
                        : re + " " + (m.im[i] < 0 ? "-" : "+") + " " + padLeft(part(b), wi) + "i";
            }
            w = cells[0].length();
        } else {
            double mx = 0;
            boolean integers = true, neg = false;
            for (double d : m.re) {
                neg |= d < 0;
                if (Double.isNaN(d) || Double.isInfinite(d)) continue;
                mx = Math.max(mx, Math.abs(d));
                integers &= d == Math.rint(d);
            }
            if (integers && (mx < 1e9 || (longFmt && mx < 1e15))) {
                w = Math.max(Long.toString((long) mx).length() + (neg ? 1 : 0), 3) + 3;
                for (int i = 0; i < cells.length; i++) {
                    double d = m.re[i];
                    cells[i] = padLeft(Double.isNaN(d) || Double.isInfinite(d) ? Format.special(d) : Long.toString((long) d), w);
                }
            } else {
                int ld = Math.max(1, mx > 0 ? (int) Math.floor(Math.log10(mx)) + 1 : 1);
                w = longFmt ? ld + 1 + dec + 3 : dec + 6;
                int digits = mx > 0 ? (int) Math.floor(Math.log10(mx)) + 1 : 0;
                double scale = 1;
                if (m.size() == 1) {
                    double x = m.re[0];
                    boolean big = longFmt ? Math.abs(x) >= 1e15 : Math.abs(x) >= 1e3, small = Math.abs(x) <= 1e-3;
                    if ((big || small) && x != 0 && !(longFmt && Math.abs(x) > 1e-3 && !big)) {
                        w = longFmt ? 24 : 13;
                        cells[0] = padLeft(Format.exp(x, longFmt ? 15 : 4), w);
                    } else cells[0] = padLeft(x == 0 ? "0" : part(x), w);
                } else {
                    if (!longFmt && (digits >= 4 || digits <= -2)) {
                        scale = Math.pow(10, digits - 1);
                        header = "   " + Format.exp(scale, 1) + " *";
                    }
                    for (int i = 0; i < cells.length; i++) {
                        double d = m.re[i];
                        cells[i] = padLeft(d == 0 ? "0" : part(d / scale), w);
                    }
                }
            }
        }
        return assemble(cells, m.r, m.c, w, header);
    }

    private static List<String> assemble(String[] cells, int r, int c, int w, String header) {
        int per = Math.max(1, 80 / w);
        List<String> out = new ArrayList<>();
        if (header != null) { out.add(header); out.add(""); }
        for (int st = 0; st < c; st += per) {
            int en = Math.min(st + per, c);
            if (c > per) {
                int k = en - st;
                out.add(k == 1 ? "  Column " + (st + 1) : k == 2 ? "  Columns " + (st + 1) + " and " + en : "  Columns " + (st + 1) + " through " + en);
                out.add("");
            }
            for (int i = 0; i < r; i++) {
                StringBuilder b = new StringBuilder();
                for (int j = st; j < en; j++) b.append(cells[j * r + i]);
                out.add(b.toString());
            }
            if (c > per && en < c) out.add("");
        }
        return out;
    }
}
