package com.labscript.engine.num;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** C-library style number formatting (%g, %e) with exact round-half-even on the binary value, as glibc/MATLAB do. */
public final class CFmt {
    private CFmt() {}

    private static String special(double x) { return Double.isNaN(x) ? "NaN" : (x > 0 ? "Inf" : "-Inf"); }
    private static String pad2(int e) { String a = Integer.toString(Math.abs(e)); return (e < 0 ? "-" : "+") + (a.length() < 2 ? "0" + a : a); }

    /** printf("%.{p}g") with MATLAB spelling of Inf/NaN. */
    public static String g(double x, int p) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        if (p <= 0) p = 1;
        if (x == 0) return (1 / x < 0) ? "-0" : "0";
        BigDecimal bd = new BigDecimal(Math.abs(x)).round(new MathContext(p, RoundingMode.HALF_EVEN));
        int ex = bd.precision() - bd.scale() - 1;
        StringBuilder dg = new StringBuilder(bd.unscaledValue().toString());
        while (dg.length() < p) dg.append('0');
        dg.setLength(p);
        String sign = x < 0 ? "-" : "";
        if (ex < -4 || ex >= p) {
            String frac = strip(dg.substring(1));
            return sign + dg.charAt(0) + (frac.isEmpty() ? "" : "." + frac) + "e" + pad2(ex);
        }
        String ip, fp;
        if (ex >= 0) { ip = dg.substring(0, ex + 1); fp = dg.substring(ex + 1); }
        else { StringBuilder z = new StringBuilder("0"); ip = z.toString(); StringBuilder f = new StringBuilder(); for (int i = 0; i < -ex - 1; i++) f.append('0'); fp = f.append(dg).toString(); }
        fp = strip(fp);
        return sign + ip + (fp.isEmpty() ? "" : "." + fp);
    }
    /** printf("%.{d}e"). */
    public static String e(double x, int d) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        String sign = (x < 0 || (x == 0 && 1 / x < 0)) ? "-" : "";
        if (x == 0) { StringBuilder s = new StringBuilder("0"); if (d > 0) { s.append('.'); for (int i = 0; i < d; i++) s.append('0'); } return sign + s + "e+00"; }
        BigDecimal bd = new BigDecimal(Math.abs(x)).round(new MathContext(d + 1, RoundingMode.HALF_EVEN));
        int ex = bd.precision() - bd.scale() - 1;
        StringBuilder dg = new StringBuilder(bd.unscaledValue().toString());
        while (dg.length() < d + 1) dg.append('0');
        dg.setLength(d + 1);
        return sign + dg.charAt(0) + (d > 0 ? "." + dg.substring(1) : "") + "e" + pad2(ex);
    }
    /** printf("%.{d}f"). */
    public static String f(double x, int d) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        BigDecimal bd = new BigDecimal(x).setScale(d, RoundingMode.HALF_EVEN);
        String s = bd.toPlainString();
        if (x < 0 || (x == 0 && 1 / x < 0)) { if (!s.startsWith("-")) s = "-" + s; }
        return s;
    }
    private static String strip(String f) { int n = f.length(); while (n > 0 && f.charAt(n - 1) == '0') n--; return f.substring(0, n); }
}
