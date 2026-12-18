package com.labscript.engine;

import com.labscript.engine.num.CFmt;
import com.labscript.engine.num.Cplx;
import com.labscript.engine.num.Linalg;
import com.labscript.engine.num.Poly;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Checks the pure-Java kernels (num, control, ode, plot packages) against values computed by the Python reference.
 *  Cases: engine/src/test/resources/kernels.txt (tools/export_kernels.py). Run with tools/check_kernels.sh. */
public final class KernelCheck {
    /** One value: a real/complex matrix (row-major), a string, or a JSON text. */
    static final class Tok {
        int r, c; double[] re, im; String s, json;
        static Tok mat(int r, int c, double[] re, double[] im) { Tok t = new Tok(); t.r = r; t.c = c; t.re = re; t.im = im; return t; }
        static Tok num(double v) { return mat(1, 1, new double[]{v}, null); }
        static Tok row(double[] v) { return mat(1, v.length, v, null); }
        static Tok crow(Cplx[] v) { double[] a = new double[v.length], b = new double[v.length]; for (int i = 0; i < v.length; i++) { a[i] = v[i].re; b[i] = v[i].im; } return mat(1, v.length, a, b); }
        static Tok of(double[][] m) {
            int r = m.length, c = Linalg.cols(m); double[] d = new double[r * c];
            for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) d[i * c + j] = m[i][j];
            return mat(r, c, d, null);
        }
        static Tok str(String s) { Tok t = new Tok(); t.s = s; return t; }
        double[][] m() { double[][] o = new double[r][c]; for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) o[i][j] = re[i * c + j]; return o; }
        double[] v() { return re; }
        double d() { return re[0]; }
        int n() { return (int) Math.round(re[0]); }
        Cplx[] cv() { Cplx[] o = new Cplx[re.length]; for (int i = 0; i < o.length; i++) o[i] = new Cplx(re[i], im == null ? 0 : im[i]); return o; }
    }
    static double parseD(String x) { return x.equals("inf") ? Double.POSITIVE_INFINITY : x.equals("-inf") ? Double.NEGATIVE_INFINITY : x.equals("nan") ? Double.NaN : Double.parseDouble(x); }
    static String unesc(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) { b.append(c); continue; }
            char n = s.charAt(++i); b.append(n == 'n' ? '\n' : n == 'p' ? '|' : n == 's' ? ';' : n);
        }
        return b.toString();
    }
    static Tok parse(String t) {
        if (t.startsWith("s:")) return Tok.str(unesc(t.substring(2)));
        if (t.startsWith("j:")) { Tok k = new Tok(); k.json = unesc(t.substring(2)); return k; }
        int colon = t.indexOf(':'), x = t.indexOf('x'); int r = Integer.parseInt(t.substring(0, x)), c = Integer.parseInt(t.substring(x + 1, colon));
        String body = t.substring(colon + 1); String[] p = body.isEmpty() ? new String[0] : body.split(","); double[] re = new double[p.length], im = null;
        for (int i = 0; i < p.length; i++) {
            int w = p[i].indexOf('~', 1);
            if (w > 0) { if (im == null) im = new double[p.length]; re[i] = parseD(p[i].substring(0, w)); im[i] = parseD(p[i].substring(w + 1)); } else re[i] = parseD(p[i]);
        }
        return Tok.mat(r, c, re, im);
    }
    static List<Tok> parseList(String s) { List<Tok> l = new ArrayList<>(); if (!s.isEmpty()) for (String t : s.split(";")) l.add(parse(t)); return l; }

    static boolean close(double a, double b, double rtol, double atol) {
        if (Double.isNaN(a) || Double.isNaN(b)) return Double.isNaN(a) && Double.isNaN(b);
        if (Double.isInfinite(a) || Double.isInfinite(b)) return a == b;
        return Math.abs(a - b) <= atol + rtol * Math.abs(b);
    }
    static String compare(Tok got, Tok exp, boolean sorted, double rtol, double atol) {
        if (exp.s != null) return exp.s.equals(got.s) ? null : "expected '" + exp.s + "' got '" + got.s + "'";
        if (exp.json != null) return Kernels.compareJson(got.json, exp.json, rtol, atol);
        if (got.re == null) return "no numeric output";
        if (got.re.length != exp.re.length) return "size: expected " + exp.re.length + " values, got " + got.re.length;
        int n = exp.re.length; double[] gr = got.re.clone(), gi = got.im == null ? new double[n] : got.im.clone(), er = exp.re.clone(), ei = exp.im == null ? new double[n] : exp.im.clone();
        if (sorted) { sortC(gr, gi); sortC(er, ei); }
        for (int i = 0; i < n; i++) if (!close(gr[i], er[i], rtol, atol) || !close(gi[i], ei[i], rtol, atol)) return "value[" + i + "]: expected " + er[i] + "~" + ei[i] + " got " + gr[i] + "~" + gi[i];
        return null;
    }
    static void sortC(double[] re, double[] im) {
        Integer[] ix = new Integer[re.length]; for (int i = 0; i < ix.length; i++) ix[i] = i;
        Arrays.sort(ix, (a, b) -> { int c = Double.compare(Math.round(re[a] * 1e6), Math.round(re[b] * 1e6)); return c != 0 ? c : Double.compare(Math.round(im[a] * 1e6), Math.round(im[b] * 1e6)); });
        double[] r2 = new double[ix.length], i2 = new double[ix.length]; for (int i = 0; i < ix.length; i++) { r2[i] = re[ix[i]]; i2[i] = im[ix[i]]; }
        System.arraycopy(r2, 0, re, 0, r2.length); System.arraycopy(i2, 0, im, 0, i2.length);
    }

    public static int runAll(File f, boolean verbose) throws Exception {
        int pass = 0, fail = 0, ln = 0, skipped = 0;
        for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
            ln++; if (line.isEmpty()) continue;
            String[] p = line.split("\\|", -1); String name = p[0]; double rtol = 1e-9, atol = 1e-12;
            if (name.startsWith("tol=")) { int c = name.indexOf(':'); rtol = Double.parseDouble(name.substring(4, c)); atol = rtol; name = name.substring(c + 1); }
            if (name.startsWith("eigvec_residual")) atol = 1e-8;
            boolean sorted = name.endsWith("~sorted"); String base = sorted ? name.substring(0, name.length() - 7) : name;
            List<Tok> in = parseList(p[1]), exp = parseList(p.length > 2 ? p[2] : ""); String err;
            try {
                List<Tok> got = Kernels.run(base, in);
                if (got == null) { skipped++; continue; }
                err = got.size() < exp.size() ? "expected " + exp.size() + " outputs, got " + got.size() : null;
                for (int i = 0; err == null && i < exp.size(); i++) { String e = compare(got.get(i), exp.get(i), sorted, rtol, atol); if (e != null) err = "output " + (i + 1) + " " + e; }
            } catch (Throwable t) { err = t.toString(); }
            if (err == null) pass++; else { fail++; if (verbose) System.out.println("FAIL line " + ln + " " + p[0] + ": " + err + "\n   in: " + (p[1].length() > 200 ? p[1].substring(0, 200) + "..." : p[1])); }
        }
        System.out.println(pass + "/" + (pass + fail) + " kernel cases pass" + (skipped > 0 ? " (" + skipped + " not implemented yet)" : ""));
        return fail;
    }
    public static void main(String[] a) throws Exception {
        File f = new File(a.length > 0 ? a[0] : "engine/src/test/resources/kernels.txt");
        System.exit(runAll(f, a.length < 2 || !a[1].equals("quiet")) == 0 ? 0 : 1);
    }
}
