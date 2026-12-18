package com.labscript.engine.num;

/** Immutable complex scalar. Used by frequency response, polynomial evaluation and eigenvalue results. */
public final class Cplx {
    public static final Cplx ZERO = new Cplx(0, 0), ONE = new Cplx(1, 0);
    public final double re, im;
    public Cplx(double re, double im) { this.re = re; this.im = im; }
    public static Cplx of(double re) { return new Cplx(re, 0); }
    public Cplx add(Cplx o) { return new Cplx(re + o.re, im + o.im); }
    public Cplx sub(Cplx o) { return new Cplx(re - o.re, im - o.im); }
    public Cplx neg() { return new Cplx(-re, -im); }
    public Cplx conj() { return new Cplx(re, -im); }
    public Cplx mul(Cplx o) { return new Cplx(re * o.re - im * o.im, re * o.im + im * o.re); }
    public Cplx scale(double k) { return new Cplx(re * k, im * k); }
    /** Smith's algorithm; division by zero gives Inf/NaN like IEEE doubles (R2010a prints Inf/NaN). */
    public Cplx div(Cplx o) {
        if (o.im == 0) return new Cplx(re / o.re, im / o.re);
        if (Math.abs(o.re) >= Math.abs(o.im)) {
            double r = o.im / o.re, d = o.re + o.im * r;
            return new Cplx((re + im * r) / d, (im - re * r) / d);
        }
        double r = o.re / o.im, d = o.re * r + o.im;
        return new Cplx((re * r + im) / d, (im * r - re) / d);
    }
    public double abs() { return Math.hypot(re, im); }
    public double arg() { return Math.atan2(im, re); }
    public static Cplx exp(Cplx z) { double e = Math.exp(z.re); return new Cplx(e * Math.cos(z.im), e * Math.sin(z.im)); }
    public static Cplx sqrt(Cplx z) {
        double m = z.abs(); if (m == 0) return ZERO;
        double a = Math.sqrt((m + Math.abs(z.re)) / 2), b = z.im / (2 * a);
        return z.re >= 0 ? new Cplx(a, b) : new Cplx(Math.abs(b), z.im >= 0 ? a : -a);
    }
    @Override public String toString() { return re + (im < 0 ? "-" : "+") + Math.abs(im) + "i"; }
}
