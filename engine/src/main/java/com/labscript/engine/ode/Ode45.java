package com.labscript.engine.ode;

import java.util.ArrayList;
import java.util.List;

/** Dormand-Prince 5(4) integrator following MATLAB's ode45 step-size control (port of reference-python/labscript/ode.py). */
public final class Ode45 {
    private Ode45() {}
    /** Right-hand side y' = f(t, y); may throw a RuntimeException to abort. */
    public interface Rhs { double[] f(double t, double[] y); }
    /** Called once for every accepted step with the new time and state (not for rejected trial steps). */
    public interface StepListener { void accepted(double t, double[] y); }
    public static final class Options {
        public double rtol = 1e-3, atol = 1e-6, hmax = Double.NaN, h0 = Double.NaN; public int refine = 4; public StepListener onStep;
    }
    public static final class Result { public double[] t; public double[][] y; }

    private static final double[][] AC = {{1.0 / 5}, {3.0 / 40, 9.0 / 40}, {44.0 / 45, -56.0 / 15, 32.0 / 9}, {19372.0 / 6561, -25360.0 / 2187, 64448.0 / 6561, -212.0 / 729},
        {9017.0 / 3168, -355.0 / 33, 46732.0 / 5247, 49.0 / 176, -5103.0 / 18656}, {35.0 / 384, 0, 500.0 / 1113, 125.0 / 192, -2187.0 / 6784, 11.0 / 84}};
    private static final double[] CC = {1.0 / 5, 3.0 / 10, 4.0 / 5, 8.0 / 9, 1, 1};
    private static final double[] E = {71.0 / 57600, 0, -71.0 / 16695, 71.0 / 1920, -17253.0 / 339200, 22.0 / 525, -1.0 / 40};
    private static final double[][] BI = {{1, -183.0 / 64, 37.0 / 12, -145.0 / 128}, {0, 0, 0, 0}, {0, 1500.0 / 371, -1000.0 / 159, 1000.0 / 371}, {0, -125.0 / 32, 125.0 / 12, -375.0 / 64},
        {0, 9477.0 / 3392, -729.0 / 106, 25515.0 / 6784}, {0, -11.0 / 7, 11.0 / 3, -55.0 / 28}, {0, 3.0 / 2, -4, 5.0 / 2}};

    /** Continuous extension at time ti within the step that started at t with size h. */
    private static double[] ntrp(double ti, double t, double[] y, double h, double[][] f) {
        double s = (ti - t) / h; double[] P = {s, s * s, s * s * s, s * s * s * s}; int n = y.length; double[] o = new double[n];
        for (int i = 0; i < n; i++) {
            double acc = 0;
            for (int q = 0; q < 4; q++) { double c = 0; for (int k = 0; k < 7; k++) c += f[i][k] * (h * BI[k][q]); acc += c * P[q]; }
            o[i] = y[i] + acc;
        }
        return o;
    }
    private static double normInf(double[] v) { double m = 0; for (double x : v) { double a = Math.abs(x); if (a > m || Double.isNaN(a)) m = a; } return m; }

    public static Result solve(Rhs fun, double[] tspan, double[] y0, Options o) {
        double t0 = tspan[0], tf = tspan[tspan.length - 1], tdir = tf - t0 > 0 ? 1.0 : tf - t0 < 0 ? -1.0 : 1.0;
        double[] y = y0.clone(); int neq = y.length; double t = t0;
        double hmax = Double.isNaN(o.hmax) ? Math.abs(0.1 * (tf - t0)) : o.hmax, htspan = Math.abs(tf - t0), thr = o.atol / o.rtol, pw = 1.0 / 5, rtol = o.rtol;
        double[][] f = new double[neq][7]; double[] f0 = fun.f(t, y); for (int i = 0; i < neq; i++) f[i][0] = f0[i];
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
            com.labscript.engine.Cancel.check();
            hmin = 16 * Math.ulp(Math.abs(t)); absh = Math.min(hmax, Math.max(hmin, absh)); double h = tdir * absh;
            if (1.1 * absh >= Math.abs(tf - t)) { h = tf - t; absh = Math.abs(h); done = true; }
            boolean nofailed = true; double tnew, err; double[] ynew = new double[neq];
            while (true) {
                for (int k = 0; k < 6; k++) {
                    double[] yy = new double[neq]; for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j <= k; j++) s += f[i][j] * AC[k][j]; yy[i] = y[i] + h * s; }
                    double[] fk = fun.f(t + CC[k] * h, yy); for (int i = 0; i < neq; i++) f[i][k + 1] = fk[i];
                }
                tnew = done ? tf : t + h; h = tnew - t;
                for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j < 6; j++) s += f[i][j] * AC[5][j]; ynew[i] = y[i] + h * s; }
                double[] fn = fun.f(tnew, ynew); for (int i = 0; i < neq; i++) f[i][6] = fn[i];
                double[] q = new double[neq];
                for (int i = 0; i < neq; i++) { double s = 0; for (int j = 0; j < 7; j++) s += f[i][j] * E[j]; q[i] = s / Math.max(Math.max(Math.abs(y[i]), Math.abs(ynew[i])), thr); }
                err = absh * normInf(q);
                if (err <= rtol) break;
                if (absh <= hmin) break;
                if (nofailed) { nofailed = false; absh = Math.max(hmin, absh * Math.max(0.1, 0.8 * Math.pow(rtol / err, pw))); }
                else absh = Math.max(hmin, 0.5 * absh);
                h = tdir * absh; done = false;
            }
            steps++;
            if (multi) {
                while (nxt < tspan.length && tdir * (tspan[nxt] - tnew) <= 0) { T.add(tspan[nxt]); Y.add(ntrp(tspan[nxt], t, y, h, f)); nxt++; }
            } else {
                if (o.refine > 1) for (int r = 1; r < o.refine; r++) { double tr = t + (tnew - t) * r / o.refine; T.add(tr); Y.add(ntrp(tr, t, y, h, f)); }
                T.add(tnew); Y.add(ynew.clone());
            }
            if (nofailed) { double temp = 1.25 * Math.pow(err / rtol, pw); absh = temp > 0.2 ? absh / temp : 5.0 * absh; }
            t = tnew; y = ynew.clone(); for (int i = 0; i < neq; i++) f[i][0] = f[i][6];
            if (o.onStep != null) o.onStep.accepted(t, y);
        }
        Result r = new Result(); r.t = new double[T.size()]; r.y = new double[T.size()][];
        for (int i = 0; i < r.t.length; i++) { r.t[i] = T.get(i); r.y[i] = Y.get(i); }
        return r;
    }
}
