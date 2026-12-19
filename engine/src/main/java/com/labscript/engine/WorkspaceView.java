package com.labscript.engine;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Rows for the Workspace panel: name, value summary, min, max, class. The summary follows the R2010a Workspace window
 * (checked against photographs): a scalar shows its value, a small array shows its elements as [2,5;6,7], anything
 * larger shows <13x1 double>, a transfer function shows <1x1 tf>. Min and Max are filled for real numeric arrays only.
 * [V] The largest array that is still written out is a guess (the photos show 6 elements written out and 13 not).
 */
final class WorkspaceView {
    private WorkspaceView() { }

    static final int SHOW_ELEMENTS = 10;

    static String[][] rows(Map<String, Value> vars) {
        List<String> names = new ArrayList<>(vars.keySet());
        Collections.sort(names);
        String[][] out = new String[names.size()][];
        for (int i = 0; i < out.length; i++) {
            Value v = vars.get(names.get(i));
            String lo = "", hi = "";
            if (v instanceof Mat) {
                Mat m = (Mat) v;
                if (!m.isChar() && m.im == null && m.size() > 0) {
                    double mn = Double.POSITIVE_INFINITY, mx = Double.NEGATIVE_INFINITY;
                    boolean any = false;
                    for (double d : m.re) {
                        if (Double.isNaN(d)) continue;
                        any = true;
                        mn = Math.min(mn, d);
                        mx = Math.max(mx, d);
                    }
                    if (any) { lo = num(mn); hi = num(mx); }
                }
            }
            out[i] = new String[]{names.get(i), summary(v), lo, hi, v.cls()};
        }
        return out;
    }

    private static String num(double d) {
        if (Double.isNaN(d)) return "NaN";
        if (Double.isInfinite(d)) return d > 0 ? "Inf" : "-Inf";
        if (d == Math.rint(d) && Math.abs(d) < 1e9) return Long.toString((long) d);
        return Format.general(d, 5, false);
    }

    static String summary(Value v) {
        String generic = "<" + v.r + "x" + v.c + " " + v.cls() + ">";
        if (v instanceof FH) return ((FH) v).text == null ? generic : ((FH) v).text;
        if (!(v instanceof Mat)) return generic;
        Mat m = (Mat) v;
        if (m.isChar()) return m.r <= 1 && m.size() <= 40 ? "'" + m.string() + "'" : generic;
        if (m.size() == 0) return "[]";
        if (m.im != null) {
            if (m.size() != 1) return generic;
            double b = m.im[0];
            return num(m.re[0]) + (b < 0 || (b == 0 && 1 / b < 0) ? "-" : "+") + num(Math.abs(b)) + "i";
        }
        if (m.size() == 1) return num(m.re[0]);
        if (m.size() > SHOW_ELEMENTS) return generic;
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < m.r; i++) {
            if (i > 0) sb.append(';');
            for (int j = 0; j < m.c; j++) {
                if (j > 0) sb.append(',');
                sb.append(num(m.re[i + j * m.r]));
            }
        }
        return sb.append(']').toString();
    }
}
