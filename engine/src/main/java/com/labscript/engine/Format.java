package com.labscript.engine;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** C-style number formatting with the same rounding as C printf (java.util.Formatter rounds differently). */
final class Format {
    private Format() { }

    static String special(double x) { return Double.isNaN(x) ? "NaN" : x > 0 ? "Inf" : "-Inf"; }

    private static boolean negative(double x) { return Double.doubleToRawLongBits(x) < 0; }

    static String fixed(double x, int dec) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        String s = new BigDecimal(Math.abs(x)).setScale(dec, RoundingMode.HALF_EVEN).toPlainString();
        return negative(x) ? "-" + s : s;
    }

    static String exp(double x, int dec) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        String digits;
        int e = 0;
        if (x == 0) digits = "0";
        else {
            BigDecimal b = new BigDecimal(Math.abs(x)).round(new MathContext(dec + 1, RoundingMode.HALF_EVEN));
            digits = b.unscaledValue().toString();
            e = b.precision() - b.scale() - 1;
        }
        StringBuilder d = new StringBuilder(digits);
        while (d.length() < dec + 1) d.append('0');
        d.setLength(dec + 1);
        if (dec > 0) d.insert(1, '.');
        if (negative(x)) d.insert(0, '-');
        d.append('e').append(e < 0 ? '-' : '+');
        if (Math.abs(e) < 10) d.append('0');
        return d.append(Math.abs(e)).toString();
    }

    /** %g */
    static String general(double x, int precision, boolean alternate) {
        if (Double.isNaN(x) || Double.isInfinite(x)) return special(x);
        int p = precision == 0 ? 1 : precision;
        int e = 0;
        if (x != 0) {
            BigDecimal b = new BigDecimal(Math.abs(x)).round(new MathContext(p, RoundingMode.HALF_EVEN));
            e = b.precision() - b.scale() - 1;
        }
        String s = e < -4 || e >= p ? exp(x, p - 1) : fixed(x, p - 1 - e);
        if (alternate || s.indexOf('.') < 0) return s;
        int at = s.indexOf('e');
        String mant = at < 0 ? s : s.substring(0, at), tail = at < 0 ? "" : s.substring(at);
        int end = mant.length();
        while (mant.charAt(end - 1) == '0') end--;
        if (mant.charAt(end - 1) == '.') end--;
        return mant.substring(0, end) + tail;
    }

    static String padLeft(String s, int w) {
        StringBuilder b = new StringBuilder();
        for (int i = s.length(); i < w; i++) b.append(' ');
        return b.append(s).toString();
    }
    static String padRight(String s, int w) {
        StringBuilder b = new StringBuilder(s);
        while (b.length() < w) b.append(' ');
        return b.toString();
    }
}
