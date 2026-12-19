package com.labscript.engine.plot;

import com.labscript.engine.control.ControlException;
import com.labscript.engine.num.CFmt;
import com.labscript.engine.num.Cplx;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Figure model: figures, axes, lines, MATLAB-style limits and ticks, scene JSON, data tips and response characteristics.
 * Port of reference-python/labscript/plotting.py. Not thread-safe; owned by one Session.
 */
public final class Plotter {
    public static final double[][] COLORS = {{0, 0, 1}, {0, .5, 0}, {1, 0, 0}, {0, .75, .75}, {.75, 0, .75}, {.75, .75, 0}, {.25, .25, .25}};
    private static final String SPEC_COLOR_CHARS = "bgrcmykw";
    private static final double[][] SPEC_COLORS = {{0, 0, 1}, {0, 1, 0}, {1, 0, 0}, {0, 1, 1}, {1, 0, 1}, {1, 1, 0}, {0, 0, 0}, {1, 1, 1}};
    private static final String MARKERS = ".ox+*sdv^<>ph";
    private static final Map<String, String[]> LABELS = new HashMap<>();
    static {
        LABELS.put("step", new String[]{"Step Response", "Time (sec)", "Amplitude"}); LABELS.put("impulse", new String[]{"Impulse Response", "Time (sec)", "Amplitude"});
        LABELS.put("lsim", new String[]{"Linear Simulation Results", "Time (sec)", "Amplitude"}); LABELS.put("nyquist", new String[]{"Nyquist Diagram", "Real Axis", "Imaginary Axis"});
        LABELS.put("initial", new String[]{"Response to Initial Conditions", "Time (sec)", "Amplitude"});
        LABELS.put("nichols", new String[]{"Nichols Chart", "Open-Loop Phase (deg)", "Open-Loop Gain (dB)"});
        LABELS.put("rlocus", new String[]{"Root Locus", "Real Axis", "Imaginary Axis"}); LABELS.put("pzmap", new String[]{"Pole-Zero Map", "Real Axis", "Imaginary Axis"});
    }
    public static double[] specColor(char c) { int i = SPEC_COLOR_CHARS.indexOf(c); return i < 0 ? null : SPEC_COLORS[i]; }
    /** Same as specColor but as float[3], for renderers. */
    public static float[] specColorF(char c) { double[] d = specColor(c); return d == null ? null : new float[]{(float) d[0], (float) d[1], (float) d[2]}; }

    /** One argument of plot(): a real or complex numeric matrix, or a string. */
    public static final class PlotArg {
        public final double[][] re, im; public final String str;
        private PlotArg(double[][] re, double[][] im, String s) { this.re = re; this.im = im; this.str = s; }
        public static PlotArg num(double[][] re) { return new PlotArg(re, null, null); }
        public static PlotArg num(double[][] re, double[][] im) { return new PlotArg(re, im, null); }
        public static PlotArg vec(double[] v) { double[][] m = new double[1][]; m[0] = v; return new PlotArg(m, null, null); }
        public static PlotArg str(String s) { return new PlotArg(null, null, s); }
        boolean isStr() { return str != null; }
    }
    /** Parsed line spec: colour, line style, marker (each may be null), or null if the text is not a valid spec. */
    public static final class Spec { public double[] color; public String ls, marker; }
    public static Spec parseSpec(String s) {
        Spec r = new Spec(); int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (s.startsWith("--", i) || s.startsWith("-.", i)) { r.ls = s.substring(i, i + 2); i += 2; }
            else if (c == '-' || c == ':') { r.ls = String.valueOf(c); i++; }
            else if (SPEC_COLOR_CHARS.indexOf(c) >= 0 && r.color == null) { r.color = specColor(c); i++; }
            else if (MARKERS.indexOf(c) >= 0 && r.marker == null) { r.marker = String.valueOf(c); i++; }
            else return null;
        }
        return r;
    }

    public static final class Line {
        public double[] x, y, color; public String ls, marker, name; public double lw, ms; public Map<String, Object> meta = new LinkedHashMap<>();
    }
    public static final class Ax {
        public final int[] pos; public boolean hold, grid; public List<Line> lines; public List<double[]> hlines, vlines; // {value} with style in hstyle/vstyle
        public List<String[]> vlineStyle, hlineStyle; public List<Object[]> texts; public String title, xlabel, ylabel, xscale, yscale, kind, axis;
        public double[] xlim, ylim; public List<String> legend; public Map<String, Object> meta; public int ci; public Map<String, Object> sgrid; public double[] rl;
        Ax(int[] pos) { this.pos = pos; reset(); }
        void reset() {
            lines = new ArrayList<>(); texts = new ArrayList<>(); vlines = new ArrayList<>(); hlines = new ArrayList<>(); vlineStyle = new ArrayList<>(); hlineStyle = new ArrayList<>();
            title = xlabel = ylabel = ""; xlim = ylim = null; grid = false; xscale = yscale = "linear"; legend = null; kind = "plot"; meta = new LinkedHashMap<>(); ci = 0; axis = ""; sgrid = null;
        }
        double[] color() { double[] c = COLORS[ci % 7]; ci++; return c; }
    }
    public static final class Fig { public final int id; public final LinkedHashMap<String, Ax> axes = new LinkedHashMap<>(); public String cur; /** Window title for figures the app opens itself (Simulink scopes); null for ordinary figures. */ public String name; Fig(int id) { this.id = id; } }
    /** Figure numbers from here up are reserved for Simulink Scope windows; ordinary figures never get a number this high. */
    public static final int SCOPE_BASE = 1000;

    public final TreeMap<Integer, Fig> figs = new TreeMap<>(); public Integer cur; public final Set<Integer> dirty = new TreeSet<>();
    private final List<Integer> order = new ArrayList<>(); // creation order, as Python dict

    public void clearState() { figs.clear(); order.clear(); cur = null; dirty.clear(); }
    private static String key(int[] p) { return p[0] + "," + p[1] + "," + p[2]; }

    // ================================================================ figure / axes management
    public Fig fig() { if (cur == null || !figs.containsKey(cur)) newFig(null); return figs.get(cur); }
    public Fig newFig(Integer n) {
        if (n == null) { Integer top = lastUser(); n = top == null ? 1 : top + 1; }
        if (!figs.containsKey(n)) { figs.put(n, new Fig(n)); order.add(n); }
        cur = n; dirty.add(n); return figs.get(n);
    }
    public Ax ax(int[] pos) {
        Fig f = fig(); int[] p = pos != null ? pos : f.cur != null ? parse(f.cur) : new int[]{1, 1, 1};
        String k = key(p); if (!f.axes.containsKey(k)) f.axes.put(k, new Ax(p));
        f.cur = k; dirty.add(f.id); return f.axes.get(k);
    }
    private static int[] parse(String k) { String[] s = k.split(","); return new int[]{Integer.parseInt(s[0]), Integer.parseInt(s[1]), Integer.parseInt(s[2])}; }
    public Ax fresh(int[] pos) { Ax a = ax(pos); if (!a.hold) a.reset(); return a; }

    private Integer lastUser() { Integer best = null; for (Integer k : figs.keySet()) if (k < SCOPE_BASE) best = k; return best; }
    public void close(String which) { // "all", or null for the current figure
        if ("all".equals(which)) { figs.clear(); cur = null; return; }
        if (cur != null && figs.containsKey(cur)) { figs.remove(cur); cur = lastUser(); }
    }
    public void close(int id) { figs.remove(id); cur = lastUser(); }
    public void clf() { Fig f = fig(); f.axes.clear(); f.cur = null; dirty.add(f.id); }
    public void hold(String what) { Ax a = ax(null); String w = what == null ? "toggle" : what.toLowerCase(); a.hold = w.equals("toggle") ? !a.hold : w.equals("on"); }
    public void subplot(int r, int c, int p) { ax(new int[]{r, c, p}); }
    public void title(String s) { ax(null).title = s; dirty.add(cur); }
    public void xlabel(String s) { ax(null).xlabel = s; dirty.add(cur); }
    public void ylabel(String s) { ax(null).ylabel = s; dirty.add(cur); }
    /** legend('a','b'); names may include a 'location' pair which is skipped; "off"/"hide" removes it. */
    public void legend(List<String> names0) {
        Ax a = ax(null);
        if (!names0.isEmpty() && (names0.get(0).equalsIgnoreCase("off") || names0.get(0).equalsIgnoreCase("hide"))) { a.legend = null; return; }
        List<String> names = new ArrayList<>();
        for (int i = 0; i < names0.size(); i++) { if (i > 0 && names0.get(i - 1).equalsIgnoreCase("location")) continue; if (names0.get(i).equalsIgnoreCase("location")) continue; names.add(names0.get(i)); }
        a.legend = names; int k = 0;
        for (Line l : a.lines) { if ("x".equals(l.marker) && "none".equals(l.ls)) continue; if (k >= names.size()) break; l.name = names.get(k++); }
        dirty.add(cur);
    }
    public void grid(String what) { Ax a = ax(null); String w = what == null ? "toggle" : what.toLowerCase(); a.grid = w.equals("toggle") ? !a.grid : (w.equals("on") || w.equals("minor")); }
    public void axis(double[] v4) { Ax a = ax(null); a.xlim = new double[]{v4[0], v4[1]}; a.ylim = new double[]{v4[2], v4[3]}; dirty.add(cur); }
    public void axis(String w0) { Ax a = ax(null); String w = w0.toLowerCase(); if (w.equals("auto")) { a.xlim = a.ylim = null; a.axis = ""; } else a.axis = w; dirty.add(cur); }
    public void xlim(double lo, double hi) { ax(null).xlim = new double[]{lo, hi}; }
    public void ylim(double lo, double hi) { ax(null).ylim = new double[]{lo, hi}; }
    public void text(double x, double y, String s) { ax(null).texts.add(new Object[]{x, y, s}); dirty.add(cur); }
    /** gtext: place at (x, y) if the user clicked, otherwise at the axes centre and mark the axes as awaiting a click. */
    public void gtext(String s, double[] clicked) {
        Ax a = ax(null);
        if (clicked != null) a.texts.add(new Object[]{clicked[0], clicked[1], s});
        else { double[][] l = lims(a); a.texts.add(new Object[]{(l[0][0] + l[0][1]) / 2, (l[1][0] + l[1][1]) / 2, s}); a.meta.put("pending_gtext", Boolean.TRUE); }
        dirty.add(cur);
    }
    public void sgrid(double[] zeta, double[] wn) {
        Ax a = ax(null); Map<String, Object> g = new LinkedHashMap<>();
        if (zeta == null) { zeta = new double[11]; for (int i = 0; i <= 10; i++) zeta[i] = i / 10.0; }
        g.put("zeta", zeta); g.put("wn", wn); a.sgrid = g; dirty.add(cur);
    }

    /** ngrid: constant closed-loop magnitude (M, dB) and phase (N, deg) contours on a Nichols chart; the axes become [-360 0] by a gain range covering the data. */
    public void ngrid() {
        Ax a = ax(null); a.kind = "nichols";
        double lo = -40, hi = 40;
        for (Line l : a.lines) for (double v : l.y) if (!Double.isNaN(v) && !Double.isInfinite(v)) { lo = Math.min(lo, Math.floor(v / 20) * 20); hi = Math.max(hi, Math.ceil(v / 20) * 20); }
        double[] grey = {0.5, 0.5, 0.5}; int n = 360;
        double[] mdb = {-20, -12, -6, -3, -1, 0, 0.25, 0.5, 1, 3, 6, 12};
        for (double db : mdb) {
            double m = Math.pow(10, db / 20), aa = 1 - m * m, c = -m * m; double[][] xs = new double[2][n], ys = new double[2][n];
            for (int i = 0; i < n; i++) {
                double th = -360 + (i + 0.5) * 360.0 / n, b = -2 * m * m * Math.cos(Math.toRadians(th)); xs[0][i] = xs[1][i] = th; ys[0][i] = ys[1][i] = Double.NaN;
                if (Math.abs(aa) < 1e-12) { if (b != 0 && -c / b > 0) ys[0][i] = 20 * Math.log10(-c / b); }
                else { double disc = b * b - 4 * aa * c; if (disc >= 0) { double sq = Math.sqrt(disc), r1 = (-b + sq) / (2 * aa), r2 = (-b - sq) / (2 * aa); if (r1 > 0) ys[0][i] = 20 * Math.log10(r1); if (r2 > 0) ys[1][i] = 20 * Math.log10(r2); } }
            }
            for (int q = 0; q < 2; q++) { Line l = line(xs[q], ys[q], grey, ":", null, 6, ""); l.meta.put("kind", "ngrid"); l.meta.put("M_dB", db); a.lines.add(l); }
        }
        double[] nd = {-1, -3, -6, -12, -20, -30, -60, -90, -120, -150, -180, -210, -240, -270, -300, -330};
        for (double al : nd) {
            double[] x = new double[n], y = new double[n];
            for (int i = 0; i < n; i++) {
                double th = -360 + (i + 0.5) * 360.0 / n; x[i] = th; double g = Math.sin(Math.toRadians(th - al)) / Math.sin(Math.toRadians(al)); y[i] = g > 0 ? 20 * Math.log10(g) : Double.NaN;
            }
            Line l = line(x, y, grey, ":", null, 6, ""); l.meta.put("kind", "ngrid"); l.meta.put("N_deg", al); a.lines.add(l);
        }
        a.xlim = new double[]{-360, 0}; a.ylim = new double[]{lo, hi}; dirty.add(cur);
    }

    // ================================================================ plot command
    private static double[][] colv(double[][] m) { // row vector -> column
        if (m.length == 1 && m[0].length > 1) { double[][] t = new double[m[0].length][1]; for (int i = 0; i < t.length; i++) t[i][0] = m[0][i]; return t; }
        return m;
    }
    private static int cols(double[][] m) { return m.length == 0 ? 0 : m[0].length; }
    private static double[] col(double[][] m, int j) { double[] o = new double[m.length]; for (int i = 0; i < o.length; i++) o[i] = m[i][j]; return o; }
    private static double scalarOf(PlotArg a) { return a.re[0][0]; }

    /** plot(x1, y1, 'spec', ..., 'Prop', value); xs/ys are "linear" or "log" for semilogx, semilogy, loglog. */
    public void plot(List<PlotArg> args, String xs, String ys) {
        class Group { double[][] x, y; double[][] yim; Spec spec; }
        List<Group> groups = new ArrayList<>(); Map<String, PlotArg> props = new LinkedHashMap<>(); int i = 0;
        while (i < args.size()) {
            PlotArg a = args.get(i);
            if (a.isStr()) {
                Spec sp = !groups.isEmpty() && groups.get(groups.size() - 1).spec == null && props.isEmpty() ? parseSpec(a.str) : null;
                if (sp != null) { groups.get(groups.size() - 1).spec = sp; i++; continue; }
                if (i + 1 >= args.size()) throw new ControlException("Invalid line specification.", "plot");
                props.put(a.str.toLowerCase(), args.get(i + 1)); i += 2; continue;
            }
            Group g = new Group();
            if (i + 1 < args.size() && !args.get(i + 1).isStr()) { g.x = a.re; g.y = args.get(i + 1).re; g.yim = args.get(i + 1).im; i += 2; }
            else { g.y = a.re; g.yim = a.im; i++; }
            groups.add(g);
        }
        if (groups.isEmpty()) throw new ControlException("Not enough input arguments.", "plot");
        Ax ax = fresh(null); ax.xscale = xs; ax.yscale = ys;
        for (Group g : groups) {
            double[][] y = g.y, x = g.x;
            if (x == null && g.yim != null) { x = y; y = g.yim; }
            y = colv(y); if (x != null) x = colv(x);
            if (x == null) { x = new double[y.length][1]; for (int r = 0; r < y.length; r++) x[r][0] = r + 1; }
            if (cols(x) == 1 && cols(y) > 1) { double[][] t = new double[x.length][cols(y)]; for (int r = 0; r < x.length; r++) Arrays.fill(t[r], x[r][0]); x = t; }
            if (cols(y) == 1 && cols(x) > 1) { double[][] t = new double[y.length][cols(x)]; for (int r = 0; r < y.length; r++) Arrays.fill(t[r], y[r][0]); y = t; }
            if (x.length != y.length) throw new ControlException("Vectors must be the same lengths.", "plot");
            Spec sp = g.spec != null ? g.spec : new Spec(); PlotArg pc = props.get("color");
            for (int j = 0; j < cols(y); j++) {
                double[] c;
                if (pc != null && pc.isStr()) c = specColor(pc.str.isEmpty() ? '?' : pc.str.charAt(0));
                else { c = sp.color; if (c == null && pc != null) c = new double[]{pc.re[0][0], pc.re[0].length > 1 ? pc.re[0][1] : 0, pc.re[0].length > 2 ? pc.re[0][2] : 0}; }
                if (sp.color == null && pc == null) c = ax.color(); else if (c == null) c = sp.color != null ? sp.color : ax.color();
                Line l = new Line(); l.x = col(x, j); l.y = col(y, j); l.color = c;
                l.ls = sp.ls != null ? sp.ls : props.containsKey("linestyle") ? props.get("linestyle").str : (sp.marker != null ? "none" : "-");
                l.marker = sp.marker != null ? sp.marker : props.containsKey("marker") ? props.get("marker").str : null;
                l.lw = props.containsKey("linewidth") ? scalarOf(props.get("linewidth")) : 0.5; l.ms = props.containsKey("markersize") ? scalarOf(props.get("markersize")) : 6; l.name = "";
                ax.lines.add(l);
            }
        }
    }


    /** bar(x, Y, width): one filled-bar series per column of Y, grouped side by side; x are the group centres. */
    public void bar(double[] x, double[][] y, double width) {
        int n = y.length, k = cols(y);
        double dx = Double.POSITIVE_INFINITY; double[] sx = x.clone(); Arrays.sort(sx);
        for (int i = 1; i < sx.length; i++) if (sx[i] - sx[i - 1] > 0) dx = Math.min(dx, sx[i] - sx[i - 1]);
        if (Double.isInfinite(dx)) dx = 1;
        double group = width * dx, bw = group / k;
        Ax ax = fresh(null); ax.xscale = "linear"; ax.yscale = "linear";
        for (int j = 0; j < k; j++) {
            Line l = new Line(); l.x = new double[n]; l.y = col(y, j); l.color = ax.color(); l.ls = "none"; l.marker = null; l.lw = 0.5; l.ms = 6; l.name = "";
            for (int i = 0; i < n; i++) l.x[i] = x[i] - group / 2 + bw * (j + 0.5);
            l.meta.put("bar", Boolean.TRUE); l.meta.put("bw", bw); l.meta.put("cx0", sx[0]); l.meta.put("cx1", sx[sx.length - 1]); l.meta.put("dx", dx);
            ax.lines.add(l);
        }
    }

    // ================================================================ response plots
    private static Line line(double[] x, double[] y, double[] color, String ls, String marker, double ms, String name) {
        Line l = new Line(); l.x = x; l.y = y; l.color = color; l.ls = ls; l.lw = 0.5; l.marker = marker; l.ms = ms; l.name = name; return l;
    }
    private static double[] neg(double[] v) { double[] o = new double[v.length]; for (int i = 0; i < o.length; i++) o[i] = -v[i]; return o; }
    /** kind: step, impulse, lsim, nyquist, rlocus, pzmap. poles/zeros only for rlocus and pzmap; tf = {num, den} only for rlocus. */
    public void ltiPlot(String kind, List<Curve> curves, Cplx[] poles, Cplx[] zeros, double[][] tf) {
        Ax ax = fresh(null); ax.kind = kind; String[] lab = LABELS.get(kind); ax.title = lab[0]; ax.xlabel = lab[1]; ax.ylabel = lab[2];
        for (Curve c : curves) {
            Spec sp = c.style != null && !c.style.isEmpty() ? parseSpec(c.style) : null; double[] col = sp != null && sp.color != null ? sp.color : null;
            if (col == null) {
                if (kind.equals("rlocus")) { if (ax.rl == null) ax.rl = ax.color(); col = ax.rl; }
                else if (Boolean.TRUE.equals(c.meta.get("input"))) col = specColor('g');
                else col = ax.color();
            }
            String ls = sp != null && sp.ls != null ? sp.ls : "-"; String mk = sp != null ? sp.marker : null;
            Line l = line(c.x, c.y, col, ls, mk, 6, c.name); l.meta.putAll(c.meta); l.meta.put("kind", kind); ax.lines.add(l);
            if (kind.equals("nyquist")) { Line m = line(c.x, neg(c.y), col, "--", null, 6, c.name); m.meta.put("kind", "nyquist"); m.meta.put("mirror", Boolean.TRUE); ax.lines.add(m); }
        }
        if (kind.equals("nyquist")) { Line k = line(new double[]{-1}, new double[]{0}, specColor('r'), "none", "+", 8, ""); k.meta.put("kind", "critical"); ax.lines.add(k); }
        if (kind.equals("nichols")) { Line k = line(new double[]{-180}, new double[]{0}, specColor('r'), "none", "+", 8, ""); k.meta.put("kind", "critical"); ax.lines.add(k); }
        if (kind.equals("rlocus") || kind.equals("pzmap")) {
            if (ax.rl == null) ax.rl = ax.color(); double[] col = ax.rl;
            for (int q = 0; q < 2; q++) {
                Cplx[] pts = q == 0 ? poles : zeros; if (pts == null || pts.length == 0) continue;
                double[] re = new double[pts.length], im = new double[pts.length]; for (int i = 0; i < pts.length; i++) { re[i] = pts[i].re; im[i] = pts[i].im; }
                Line l = line(re, im, col, "none", q == 0 ? "x" : "o", 8, ""); l.meta.put("kind", "pz"); ax.lines.add(l);
            }
            if (kind.equals("rlocus") && tf != null) { List<Object> t = new ArrayList<>(); t.add(tf[0]); t.add(tf[1]); ax.meta.put("tf", t); }
        }
        dirty.add(cur);
    }
    /** margin: {wcg, wcp, ...} frequencies plus title text, or null. */
    public void bodePlot(List<BodeCurve> curves, double[] marginW, String marginTitle) {
        Fig f = fig(); Ax a1 = fresh(new int[]{2, 1, 1}), a2 = fresh(new int[]{2, 1, 2}); f.cur = "2,1,2";
        a1.kind = a2.kind = "bode"; a1.xscale = a2.xscale = "log"; a1.ylabel = "Magnitude (dB)"; a2.ylabel = "Phase (deg)"; a1.title = "Bode Diagram"; a2.xlabel = "Frequency (rad/sec)";
        for (BodeCurve c : curves) {
            Spec sp = c.style != null && !c.style.isEmpty() ? parseSpec(c.style) : null; double[] col = sp != null && sp.color != null ? sp.color : a1.color(); a2.ci = a1.ci;
            double[] mag = new double[c.h.length], ph = com.labscript.engine.control.Responses.unwrapDeg(c.h);
            for (int i = 0; i < mag.length; i++) mag[i] = 20 * Math.log10(c.h[i].abs());
            Line m = line(c.w, mag, col, "-", null, 6, c.name); m.meta.put("kind", "bode"); m.meta.put("q", "mag"); a1.lines.add(m);
            Line p = line(c.w, ph, col, "-", null, 6, c.name); p.meta.put("kind", "bode"); p.meta.put("q", "phase"); a2.lines.add(p);
        }
        if (marginTitle != null) {
            a1.title = marginTitle;
            for (double x : marginW) if (!Double.isNaN(x) && !Double.isInfinite(x)) { a1.vlines.add(new double[]{x}); a1.vlineStyle.add(new String[]{"k", "--"}); a2.vlines.add(new double[]{x}); a2.vlineStyle.add(new String[]{"k", "--"}); }
            a1.hlines.add(new double[]{0.0}); a1.hlineStyle.add(new String[]{"k", "--"}); a2.hlines.add(new double[]{-180.0}); a2.hlineStyle.add(new String[]{"k", "--"});
        }
        dirty.add(f.id);
    }

    // ================================================================ limits and ticks
    public static double round12(double v) { return new BigDecimal(v).setScale(12, RoundingMode.HALF_EVEN).doubleValue(); }
    /** {lo, hi} followed by tick positions. */
    public static double[] niceTicks(double lo, double hi, boolean log) {
        if (log) {
            int a = (int) Math.floor(Math.log10(lo)), b = (int) Math.ceil(Math.log10(hi)); double[] o = new double[2 + b - a + 1]; o[0] = Math.pow(10, a); o[1] = Math.pow(10, b);
            for (int k = a; k <= b; k++) o[2 + k - a] = Math.pow(10, k); return o;
        }
        if (hi == lo) { double d = Math.abs(lo) * 0.1; if (d == 0) d = 1.0; lo -= d; hi += d; }
        double span = hi - lo, base = Math.pow(10, Math.floor(Math.log10(span))), step = 10 * base;
        for (double s : new double[]{0.1, 0.2, 0.5, 1, 2, 5, 10}) if (span / (s * base) <= 10) { step = s * base; break; }
        double l = Math.floor(lo / step + 1e-9) * step, h = Math.ceil(hi / step - 1e-9) * step, stop = h + step / 2;
        int n = (int) Math.ceil((stop - l) / step); double[] o = new double[2 + Math.max(n, 0)]; o[0] = l; o[1] = h;
        for (int i = 0; i < n; i++) o[2 + i] = round12(l + i * step);
        return o;
    }
    private static double[] ticksOf(double[] t) { return Arrays.copyOfRange(t, 2, t.length); }
    private static double[] range(List<double[]> v, boolean log) {
        double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY; boolean any = false;
        for (double[] a : v) for (double x : a) { if (Double.isNaN(x) || Double.isInfinite(x) || (log && !(x > 0))) continue; any = true; lo = Math.min(lo, x); hi = Math.max(hi, x); }
        return any ? new double[]{lo, hi} : null;
    }
    /** {{xlo, xhi, ticks...}...} as two arrays: result[0] = {lo, hi, t0, t1, ...} for x, result[1] for y. */
    public double[][] lims(Ax ax) {
        List<double[]> xs = new ArrayList<>(), ys = new ArrayList<>();
        for (Line l : ax.lines) {
            if (Boolean.TRUE.equals(l.meta.get("bar")) && l.x.length > 0) {   // the axis reaches one bar spacing past the outer bars, and down to zero
                double dx = ((Number) l.meta.get("dx")).doubleValue();
                xs.add(new double[]{((Number) l.meta.get("cx0")).doubleValue() - dx, ((Number) l.meta.get("cx1")).doubleValue() + dx}); ys.add(l.y); ys.add(new double[]{0});
            } else { xs.add(l.x); ys.add(l.y); }
        }
        double[][] out = new double[2][];
        for (int idx = 0; idx < 2; idx++) {
            List<double[]> v = idx == 0 ? xs : ys; String sc = idx == 0 ? ax.xscale : ax.yscale; double[] man = idx == 0 ? ax.xlim : ax.ylim; double lo, hi; double[] ticks;
            if (man != null) {
                lo = man[0]; hi = man[1];
                ticks = !sc.equals("log") || lo > 0 ? ticksOf(niceTicks(lo, hi, sc.equals("log"))) : new double[0];
            } else {
                double[] r = range(v, sc.equals("log"));
                if (r == null) { lo = 0; hi = 1; if (sc.equals("linear")) { ticks = new double[11]; for (int k = 0; k <= 10; k++) ticks[k] = k / 10.0; } else ticks = new double[]{1, 10}; }
                else if (sc.equals("log")) { double[] n = niceTicks(r[0], r[1], true); lo = n[0]; hi = n[1]; ticks = ticksOf(n); }
                else if (ax.axis.equals("tight") || (idx == 0 && (ax.kind.equals("step") || ax.kind.equals("impulse") || ax.kind.equals("lsim") || ax.kind.equals("initial") || ax.kind.equals("bode")))) {
                    lo = r[0]; hi = r[1]; double[] n = niceTicks(lo, hi > lo ? hi : lo + 1, false); List<Double> t = new ArrayList<>();
                    for (double q : ticksOf(n)) if (q >= lo - 1e-12 && q <= hi + 1e-12) t.add(q); ticks = new double[t.size()]; for (int k = 0; k < ticks.length; k++) ticks[k] = t.get(k);
                } else {
                    lo = r[0]; hi = r[1];
                    if (idx == 1 && (ax.kind.equals("step") || ax.kind.equals("impulse") || ax.kind.equals("lsim") || ax.kind.equals("initial"))) {
                        double span = hi - lo; if (span == 0) span = Math.abs(hi); if (span == 0) span = 1; lo = Math.min(lo, 0); hi = hi + 0.05 * span;
                    }
                    double[] n = niceTicks(lo, hi, false); lo = n[0]; hi = n[1]; ticks = ticksOf(n);
                }
            }
            double[] o = new double[2 + ticks.length]; o[0] = lo; o[1] = hi; System.arraycopy(ticks, 0, o, 2, ticks.length); out[idx] = o;
        }
        return out;
    }

    // ================================================================ scene JSON
    public Map<String, Object> sceneMap(int fid) {
        Fig f = figs.get(fid); List<Object> axes = new ArrayList<>();
        for (Ax ax : f.axes.values()) {
            double[][] L = lims(ax); Map<String, Object> m = new LinkedHashMap<>();
            m.put("pos", ax.pos); m.put("kind", ax.kind); m.put("title", ax.title); m.put("xlabel", ax.xlabel); m.put("ylabel", ax.ylabel);
            m.put("xlim", new double[]{L[0][0], L[0][1]}); m.put("ylim", new double[]{L[1][0], L[1][1]});
            m.put("xticks", Arrays.copyOfRange(L[0], 2, L[0].length)); m.put("yticks", Arrays.copyOfRange(L[1], 2, L[1].length));
            m.put("xscale", ax.xscale); m.put("yscale", ax.yscale); m.put("grid", ax.grid); m.put("legend", ax.legend); m.put("axis", ax.axis); m.put("sgrid", ax.sgrid); m.put("meta", ax.meta);
            List<Object> vl = new ArrayList<>(), hl = new ArrayList<>();
            for (int i = 0; i < ax.vlines.size(); i++) { List<Object> e = new ArrayList<>(); e.add(ax.vlines.get(i)[0]); e.add(ax.vlineStyle.get(i)[0]); e.add(ax.vlineStyle.get(i)[1]); vl.add(e); }
            for (int i = 0; i < ax.hlines.size(); i++) { List<Object> e = new ArrayList<>(); e.add(ax.hlines.get(i)[0]); e.add(ax.hlineStyle.get(i)[0]); e.add(ax.hlineStyle.get(i)[1]); hl.add(e); }
            m.put("vlines", vl); m.put("hlines", hl);
            List<Object> lines = new ArrayList<>();
            for (Line l : ax.lines) {
                Map<String, Object> o = new LinkedHashMap<>(); o.put("x", l.x); o.put("y", l.y); o.put("color", l.color); o.put("ls", l.ls); o.put("lw", l.lw); o.put("marker", l.marker); o.put("ms", l.ms); o.put("name", l.name);
                Map<String, Object> mm = new LinkedHashMap<>(); for (Map.Entry<String, Object> e : l.meta.entrySet()) mm.put(e.getKey(), e.getValue()); o.put("meta", mm); lines.add(o);
            }
            m.put("lines", lines);
            List<Object> texts = new ArrayList<>(); for (Object[] t : ax.texts) { Map<String, Object> o = new LinkedHashMap<>(); o.put("x", t[0]); o.put("y", t[1]); o.put("s", t[2]); texts.add(o); }
            m.put("texts", texts); axes.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>(); r.put("id", fid); if (f.name != null) r.put("name", f.name); r.put("axes", axes); return r;
    }
    public String scene(int fid) { return Json.write(sceneMap(fid)); }

    // ================================================================ interaction (data tips, characteristics)
    private Ax axisAt(int fid, int axi) { return new ArrayList<>(figs.get(fid).axes.values()).get(axi); }
    public String tip(int fid, int axi, int li, double x, double y) {
        Ax ax = axisAt(fid, axi); Line l = ax.lines.get(li); double[] lx = l.x, ly = l.y; double[][] L = lims(ax); double xl = L[0][0], xh = L[0][1], yl = L[1][0], yh = L[1][1];
        int k = -1; double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < lx.length; i++) {
            double dx = ax.xscale.equals("log") ? (Math.log10(Math.max(lx[i], 1e-300)) - Math.log10(Math.max(x, 1e-300))) / Math.max(Math.log10(xh / xl), 1e-12) : (lx[i] - x) / ((xh - xl) == 0 ? 1 : xh - xl);
            double dy = (ly[i] - y) / ((yh - yl) == 0 ? 1 : yh - yl), d = dx * dx + dy * dy;
            if (!Double.isNaN(d) && d < best) { best = d; k = i; }
        }
        if (k < 0) k = 0;
        Object kk = l.meta.get("kind"); String kind = kk == null ? ax.kind : kk.toString(); String name = l.name == null || l.name.isEmpty() ? "sys" : l.name;
        double px = lx[k], py = ly[k]; List<Object> lines = new ArrayList<>(); lines.add("System: " + name);
        if (kind.equals("step") || kind.equals("impulse") || kind.equals("lsim") || kind.equals("initial")) { lines.add("Time (sec): " + CFmt.g(px, 3)); lines.add("Amplitude: " + CFmt.g(py, 3)); }
        else if (kind.equals("nichols")) {
            lines.add("Open-Loop Phase (deg): " + CFmt.g(px, 3)); lines.add("Open-Loop Gain (dB): " + CFmt.g(py, 3));
            Object w = l.meta.get("w"); if (w instanceof double[]) lines.add("Frequency (rad/sec): " + CFmt.g(((double[]) w)[k], 3));
        }
        else if (kind.equals("bode")) { lines.add("Frequency (rad/sec): " + CFmt.g(px, 3)); lines.add("mag".equals(l.meta.get("q")) ? "Magnitude (dB): " + CFmt.g(py, 3) : "Phase (deg): " + CFmt.g(py, 3)); }
        else if (kind.equals("nyquist")) {
            lines.add("Real: " + CFmt.g(px, 3)); lines.add("Imaginary: " + CFmt.g(py, 3));
            Object w = l.meta.get("w"); if (w instanceof double[] && !Boolean.TRUE.equals(l.meta.get("mirror"))) lines.add("Frequency (rad/sec): " + CFmt.g(((double[]) w)[k], 3));
        } else if (kind.equals("rlocus") && l.meta.get("K") instanceof double[]) {
            double wn = Math.hypot(px, py), z = wn != 0 ? -px / wn : 1.0, os = (z >= 0 && z < 1) ? 100 * Math.exp(-Math.PI * z / Math.sqrt(1 - z * z)) : (z >= 1 ? 0.0 : Double.POSITIVE_INFINITY);
            lines.add("Gain: " + CFmt.g(((double[]) l.meta.get("K"))[k], 3)); lines.add("Pole: " + CFmt.g(px, 3) + " " + (py >= 0 ? "+" : "-") + " " + CFmt.g(Math.abs(py), 3) + "i");
            lines.add("Damping: " + CFmt.g(z, 3)); lines.add("Overshoot (%): " + CFmt.g(os, 3)); lines.add("Frequency (rad/sec): " + CFmt.g(wn, 3));
        } else { lines = new ArrayList<>(); lines.add("X: " + CFmt.g(px, 4)); lines.add("Y: " + CFmt.g(py, 4)); }
        Map<String, Object> r = new LinkedHashMap<>(); r.put("index", k); r.put("x", px); r.put("y", py); r.put("lines", lines); return Json.write(r);
    }
    public String characteristics(int fid, int axi, int li, String item) {
        Ax ax = axisAt(fid, axi); Line l = ax.lines.get(li); double[] t = l.x, y = l.y; Object ys = l.meta.get("yss"); double yss = ys instanceof Number ? ((Number) ys).doubleValue() : y[y.length - 1];
        Map<String, Object> r = new LinkedHashMap<>(); List<Object> ln = new ArrayList<>();
        switch (item) {
            case "peak": {
                int k = 0; for (int i = 1; i < y.length; i++) if (Math.abs(y[i]) > Math.abs(y[k])) k = i;
                double os = yss != 0 ? (y[k] - yss) / Math.abs(yss) * 100 : 0.0; ln.add("Peak amplitude: " + CFmt.g(y[k], 3));
                if (ax.kind.equals("step") && ys instanceof Number) ln.add("Overshoot (%): " + CFmt.g(Math.max(os, 0), 3));
                ln.add("At time (sec): " + CFmt.g(t[k], 3)); r.put("x", t[k]); r.put("y", y[k]); break;
            }
            case "steady": ln.add("Final value: " + CFmt.g(yss, 3)); r.put("x", t[t.length - 1]); r.put("y", yss); break;
            case "settling": {
                int last = -1; double tol = 0.02 * Math.abs(yss != 0 ? yss : 1); for (int i = 0; i < y.length; i++) if (Math.abs(y[i] - yss) > tol) last = i;
                int k = last >= 0 ? Math.min(last + 1, t.length - 1) : 0; ln.add("Settling time (sec): " + CFmt.g(t[k], 3)); r.put("x", t[k]); r.put("y", y[k]); break;
            }
            case "rise": {
                double t1 = cross(t, y, 0.1 * yss), t2 = cross(t, y, 0.9 * yss); ln.add("Rise time (sec): " + CFmt.g(t2 - t1, 3)); r.put("x", t2); r.put("y", 0.9 * yss); break;
            }
            default: throw new ControlException("Unknown characteristic.", "characteristics");
        }
        r.put("lines", ln); return Json.write(r);
    }
    private static double cross(double[] t, double[] y, double lv) {
        int j = -1; for (int i = 0; i < y.length; i++) if (y[i] >= lv) { j = i; break; }
        if (j < 0) return Double.NaN; if (j == 0) return t[0];
        return t[j - 1] + (lv - y[j - 1]) * (t[j] - t[j - 1]) / (y[j] - y[j - 1]);
    }
    /** Ids of figures changed since the last call (sorted, existing figures only), clearing the dirty set. */
    public int[] takeDirty() {
        List<Integer> l = new ArrayList<>(); for (int id : dirty) if (figs.containsKey(id)) l.add(id); dirty.clear();
        int[] o = new int[l.size()]; for (int i = 0; i < o.length; i++) o[i] = l.get(i); return o;
    }
}
