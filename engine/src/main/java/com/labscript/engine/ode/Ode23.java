package com.labscript.engine.ode;

import java.util.ArrayList;
import java.util.List;

/** Bogacki-Shampine 3(2) integrator following MATLAB's ode23 step-size control. Shares {@link Ode45}'s Rhs, Options and Result types. */
public final class Ode23 {
    private Ode23() {}

    private static double normInf(double[] v) { double m = 0; for (double x : v) { double a = Math.abs(x); if (a > m || Double.isNaN(a)) m = a; } return m; }

    public static Ode45.Result solve(Ode45.Rhs fun, double[] tspan, double[] y0, Ode45.Options o) {
        final double[] A = {1.0 / 2, 3.0 / 4, 1};
        final double[][] B = {{1.0 / 2, 0, 2.0 / 9}, {0, 3.0 / 4, 1.0 / 3}, {0, 0, 4.0 / 9}};
        final double[] E = {-5.0 / 72, 1.0 / 12, 1.0 / 9, -1.0 / 8};
        double t0 = tspan[0], tf = tspan[tspan.length - 1], tdir = tf - t0 > 0 ? 1.0 : tf - t0 < 0 ? -1.0 : 1.0;
        double[] y = y0.clone(); int neq = y.length; double t = t0, pw = 1.0 / 3;
        double hmax = Double.isNaN(o.hmax) ? Math.abs(0.1 * (tf - t0)) : o.hmax, htspan = Math.abs(tf - t0), thr = o.atol / o.rtol, rtol = o.rtol;
        double[][] f = new double[neq][4]; double[] f0 = fun.f(t, y); for (int i = 0; i < neq; i++) f[i][0] = f0[i];
        double hmin = 16 * Math.ulp(Math.abs(t)), absh = Math.min(hmax, htspan);
        if (!Double.isNaN(o.h0) && o.h0 != 0) absh = Math.min(hmax, Math.abs(o.h0));
        else {
            double[] q = new double[neq]; for (int i = 0; i < neq; i++) q[i] = f[i][0] / Math.max(Math.abs(y[i]), thr);
            double rh = normInf(q) / (0.8 * Math.pow(rtol, pw)); if (absh * rh > 1) absh = 1 / rh;
        }
        absh = Math.max(absh, hmin);
        List<Double> T = new ArrayList<>(); List<double[]> Y = new ArrayList<>(); T.add(t); Y.add(y.clone());
        boolean multi = tspan.length > 2, done = false; int nxt = 1, steps = 0;
        while (!done && steps < 200000) {
            hmin = 16 * Math.ulp(Math.abs(t)); absh = Math.min(hmax, Math.max(hmin, absh)); double h = tdir * absh;
            if (1.1 * absh >= Math.abs(tf - t)) { h = tf - t; absh = Math.abs(h); done = true; }
            boolean nofailed = true; double tnew, err; double[] ynew = new double[neq];
            while (true) {
                for (int k = 0; k < 2; k++) {
                    double[] yy = new double[neq];
                    for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j < 3; j++) s += f[i][j] * h * B[j][k]; yy[i] = y[i] + s; }
                    double[] fk = fun.f(t + h * A[k], yy); for (int i = 0; i < neq; i++) f[i][k + 1] = fk[i];
                }
                tnew = done ? tf : t + h * A[2]; h = tnew - t;
                for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j < 3; j++) s += f[i][j] * h * B[j][2]; ynew[i] = y[i] + s; }
                double[] fn = fun.f(tnew, ynew); for (int i = 0; i < neq; i++) f[i][3] = fn[i];
                double[] q = new double[neq];
                for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j < 4; j++) s += f[i][j] * E[j]; q[i] = s / Math.max(Math.max(Math.abs(y[i]), Math.abs(ynew[i])), thr); }
                err = absh * normInf(q);
                if (err <= rtol) break;
                if (absh <= hmin) break;
                if (nofailed) { nofailed = false; absh = Math.max(hmin, absh * Math.max(0.1, 0.8 * Math.pow(rtol / err, pw))); }
                else absh = Math.max(hmin, 0.5 * absh);
                h = tdir * absh; done = false;
            }
            steps++;
            if (multi) {
                while (nxt < tspan.length && tdir * (tspan[nxt] - tnew) <= 0) { T.add(tspan[nxt]); Y.add(hermite(tspan[nxt], t, y, tnew, ynew, f)); nxt++; }
            } else {
                if (o.refine > 1) for (int r = 1; r < o.refine; r++) { double tr = t + (tnew - t) * r / o.refine; T.add(tr); Y.add(hermite(tr, t, y, tnew, ynew, f)); }
                T.add(tnew); Y.add(ynew.clone());
            }
            if (nofailed) { double temp = 1.25 * Math.pow(err / rtol, pw); absh = temp > 0.2 ? absh / temp : 5.0 * absh; }
            t = tnew; y = ynew.clone(); for (int i = 0; i < neq; i++) f[i][0] = f[i][3];
        }
        Ode45.Result r = new Ode45.Result(); r.t = new double[T.size()]; r.y = new double[T.size()][];
        for (int i = 0; i < r.t.length; i++) { r.t[i] = T.get(i); r.y[i] = Y.get(i); }
        return r;
    }

    /** Cubic Hermite interpolation between (t, y, f[.][0]) and (tnew, ynew, f[.][3]) (MATLAB's ntrp3h). */
    private static double[] hermite(double ti, double t, double[] y, double tnew, double[] ynew, double[][] f) {
        double h = tnew - t, s = (ti - t) / h; double[] o = new double[y.length];
        for (int i = 0; i < o.length; i++) {
            double yp = f[i][0], ynp = f[i][3], slope = (ynew[i] - y[i]) / h, c = 3 * slope - 2 * yp - ynp, d = yp + ynp - 2 * slope;
            o[i] = y[i] + h * (((d * s + c) * s + yp) * s);
        }
        return o;
    }
}
