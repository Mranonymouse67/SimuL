package com.labscript.engine.control;

import com.labscript.engine.num.CFmt;

/** State-space model x' = Ax + Bu, y = Cx + Du (SISO in this build). */
public final class Ss extends Model {
    public final double[][] a, b, c, d;
    public Ss(double[][] a, double[][] b, double[][] c, double[][] d, double ts) { this.a = a; this.b = b; this.c = c; this.d = d; this.ts = ts; }

    private static String pad(String s, int w, boolean right) { StringBuilder p = new StringBuilder(); for (int i = s.length(); i < w; i++) p.append(' '); return right ? p + s : s + p; }
    private static String block(String nm, double[][] m, String[] rl, String[] cl) {
        int rows = m.length, cols = cl.length; String[][] cells = new String[rows][cols]; int[] w = new int[cols];
        for (int j = 0; j < cols; j++) { w[j] = cl[j].length(); for (int i = 0; i < rows; i++) { cells[i][j] = CFmt.g(m[i][j], 4); w[j] = Math.max(w[j], cells[i][j].length()); } w[j] += 2; }
        int rw = 0; for (String s : rl) rw = Math.max(rw, s.length()); rw += 2;
        StringBuilder t = new StringBuilder(nm + " = \n"); for (int i = 0; i < rw + 3; i++) t.append(' ');
        for (int j = 0; j < cols; j++) t.append(pad(cl[j], w[j], true));
        t.append('\n');
        for (int i = 0; i < rows; i++) { t.append("   ").append(pad(rl[i], rw, false)); for (int j = 0; j < cols; j++) t.append(pad(cells[i][j], w[j], true)); t.append('\n'); }
        return t.append(" \n").toString();
    }
    private static String[] names(String p, int n) { String[] s = new String[n]; for (int i = 0; i < n; i++) s[i] = p + (i + 1); return s; }
    @Override public String display() {
        int n = a.length, mi = b.length == 0 ? d[0].length : b[0].length, p = c.length; String[] xs = names("x", n), us = names("u", mi), ys = names("y", p);
        String t = n > 0 ? block("a", a, xs, xs) + block("b", b, xs, us) + block("c", c, ys, xs) + block("d", d, ys, us) : block("d", d, ys, us);
        return t + (ts == 0 ? "Continuous-time model.\n\n" : "Sampling time: " + CFmt.g(ts, 6) + "\nDiscrete-time model.\n\n");
    }
}
