package com.labscript.engine.control;

import com.labscript.engine.num.CFmt;
import com.labscript.engine.num.Poly;
import java.util.ArrayList;
import java.util.List;

/** Transfer function num(s)/den(s), coefficients in descending powers, real only. */
public final class Tf extends Model {
    public final double[] num, den;
    public Tf(double[] num, double[] den) { this(num, den, 0.0); }
    public Tf(double[] n0, double[] d0, double ts) {
        double[] n = Poly.trim(n0), d = Poly.trim(d0);
        if (d.length == 0) throw new ControlException("Denominator must not be zero.", "tf");
        this.num = n.length > 0 ? n : new double[]{0}; this.den = d; this.ts = ts;
    }
    public static Tf gain(double k) { return new Tf(new double[]{k}, new double[]{1}); }

    /** Polynomial text such as "s^2 + 3 s + 2", coefficients with %.4g. */
    public static String polystr(double[] c0, String var) {
        double[] c = Poly.trim(c0); int n = c.length - 1;
        if (n < 0) return "0";
        StringBuilder out = new StringBuilder();
        for (int k = 0; k < c.length; k++) {
            double a = c[k]; int p = n - k;
            if (a == 0 && n > 0) continue;
            double mag = Math.abs(a); String co = (mag == 1 && p > 0) ? "" : CFmt.g(mag, 4);
            String t = co + (!co.isEmpty() && p > 0 ? " " : "") + (p >= 1 ? var : "") + (p > 1 ? "^" + p : "");
            boolean neg = a < 0;
            if (out.length() == 0) out.append(neg ? "-" : "").append(t); else out.append(' ').append(neg ? '-' : '+').append(' ').append(t);
        }
        return out.length() == 0 ? "0" : out.toString();
    }
    /** Factored text such as "4 (s+2)" or "(s^2 + 2s + 5)" for display as zero/pole/gain; k is printed only when it is not 1 (or there is no factor). */
    static String factored(double[] poly, double k, String var, boolean withGain) {
        double[] p = Poly.trim(poly); StringBuilder out = new StringBuilder();
        if (withGain && (k != 1 || p.length <= 1)) out.append(CFmt.g(k, 4));
        if (p.length <= 1) return out.length() == 0 ? CFmt.g(k, 4) : out.toString();
        com.labscript.engine.num.Cplx[] r = Poly.roots(p); boolean[] used = new boolean[r.length];
        List<Object[]> parts = new ArrayList<>();
        for (int i = 0; i < r.length; i++) {
            if (used[i]) continue; used[i] = true; double tol = 1e-6 * Math.max(1, Math.hypot(r[i].re, r[i].im));
            boolean cplx = Math.abs(r[i].im) > tol; int mult = 1; String f;
            if (cplx) {
                for (int j = i + 1; j < r.length; j++) if (!used[j] && Math.abs(r[j].re - r[i].re) < tol && Math.abs(r[j].im + r[i].im) < tol) { used[j] = true; break; }
                for (int j = i + 1; j < r.length; j++) if (!used[j] && Math.abs(r[j].re - r[i].re) < tol && Math.abs(r[j].im - r[i].im) < tol) {
                    for (int q = j + 1; q < r.length; q++) if (!used[q] && Math.abs(r[q].re - r[i].re) < tol && Math.abs(r[q].im + r[i].im) < tol) { used[q] = true; break; }
                    used[j] = true; mult++;
                }
                double bq = -2 * r[i].re, cq = r[i].re * r[i].re + r[i].im * r[i].im;
                f = "(" + var + "^2" + (bq == 0 ? "" : (bq < 0 ? " - " : " + ") + CFmt.g(Math.abs(bq), 4) + var) + " + " + CFmt.g(cq, 4) + ")";
            } else {
                double re = r[i].re;
                for (int j = i + 1; j < r.length; j++) if (!used[j] && Math.abs(r[j].im) <= tol && Math.abs(r[j].re - re) < tol) { used[j] = true; mult++; }
                f = Math.abs(re) < 1e-12 ? var : "(" + var + (re < 0 ? "+" : "-") + CFmt.g(Math.abs(re), 4) + ")";
            }
            double key = cplx ? 1e18 + Math.hypot(r[i].re, r[i].im) : Math.abs(r[i].re);
            parts.add(new Object[]{key, f + (mult > 1 && !(cplx && false) ? "^" + mult : "")});
        }
        parts.sort((x, y) -> Double.compare((Double) x[0], (Double) y[0]));
        for (Object[] x : parts) { if (out.length() > 0) out.append(' '); out.append((String) x[1]); }
        return out.toString();
    }
    private String zpkDisplay() {
        String v = ts != 0 ? "z" : "s"; double k = num[0] / den[0];
        double[] nn = Poly.trim(num), dd = den; double kk = nn.length == 0 ? 0 : nn[0] / dd[0];
        String n = factored(num, kk, v, true), d = factored(den, 1, v, false); int w = Math.max(n.length(), d.length());
        StringBuilder t = new StringBuilder("\nZero/pole/gain:\n");
        for (int i = 0; i < (w - n.length()) / 2; i++) t.append(' ');
        t.append(n).append('\n');
        for (int i = 0; i < w; i++) t.append('-');
        t.append('\n'); for (int i = 0; i < (w - d.length()) / 2; i++) t.append(' ');
        t.append(d).append('\n');
        if (ts != 0) t.append("\nSampling time: ").append(CFmt.g(ts, 6)).append('\n');
        return t.append('\n').toString();
    }
    @Override public String display() {
        if (zpk) return zpkDisplay();
        String v = ts != 0 ? "z" : "s", n = polystr(num, v), d = polystr(den, v); int w = Math.max(n.length(), d.length());
        StringBuilder t = new StringBuilder("\nTransfer function:\n");
        for (int i = 0; i < (w - n.length()) / 2; i++) t.append(' ');
        t.append(n).append('\n');
        for (int i = 0; i < w; i++) t.append('-');
        t.append('\n').append(d).append('\n');
        if (ts != 0) t.append("\nSampling time: ").append(CFmt.g(ts, 6)).append('\n');
        return t.append('\n').toString();
    }
}
