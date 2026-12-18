package com.labscript.engine.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Typed view of the figure scene JSON produced by {@code Session.scene} (see WHAT_TO_BUILD.md section 4). */
public final class Scene {
    public static final class Line {
        public double[] x, y; public float[] color = {0, 0, 1}; public String ls = "-", marker, name = ""; public double lw = 0.5, ms = 6; public Map<String, Object> meta;
        public String metaString(String k) { Object o = meta == null ? null : meta.get(k); return o instanceof String ? (String) o : null; }
        public boolean metaTrue(String k) { return meta != null && Boolean.TRUE.equals(meta.get(k)); }
    }
    public static final class Mark { public double value; public String color = "k", style = "--"; }
    public static final class Label { public double x, y; public String s = ""; }
    public static final class Axes {
        public int[] pos = {1, 1, 1}; public String kind = "plot", title = "", xlabel = "", ylabel = "", xscale = "linear", yscale = "linear", axis = "";
        public double[] xlim = {0, 1}, ylim = {0, 1}, xticks = new double[0], yticks = new double[0]; public boolean grid;
        public List<String> legend; public double[] sgridZeta, sgridWn; public boolean hasSgrid;
        public List<Mark> vlines = new ArrayList<>(), hlines = new ArrayList<>(); public List<Label> texts = new ArrayList<>(); public List<Line> lines = new ArrayList<>();
    }
    public int id; public final List<Axes> axes = new ArrayList<>();

    @SuppressWarnings("unchecked")
    public static Scene parse(String json) {
        Map<String, Object> m = (Map<String, Object>) JsonParse.parse(json); Scene sc = new Scene(); if (m.get("id") instanceof Double) sc.id = ((Double) m.get("id")).intValue();
        Object al = m.get("axes"); if (!(al instanceof List)) return sc;
        for (Object ao : (List<Object>) al) {
            Map<String, Object> a = (Map<String, Object>) ao; Axes ax = new Axes();
            double[] pos = nums(a.get("pos")); if (pos.length == 3) ax.pos = new int[]{(int) pos[0], (int) pos[1], (int) pos[2]};
            ax.kind = str(a.get("kind"), "plot"); ax.title = str(a.get("title"), ""); ax.xlabel = str(a.get("xlabel"), ""); ax.ylabel = str(a.get("ylabel"), "");
            ax.xscale = str(a.get("xscale"), "linear"); ax.yscale = str(a.get("yscale"), "linear"); ax.axis = str(a.get("axis"), "");
            double[] xl = nums(a.get("xlim")), yl = nums(a.get("ylim")); if (xl.length == 2) ax.xlim = xl; if (yl.length == 2) ax.ylim = yl;
            ax.xticks = nums(a.get("xticks")); ax.yticks = nums(a.get("yticks")); ax.grid = Boolean.TRUE.equals(a.get("grid"));
            if (a.get("legend") instanceof List) { ax.legend = new ArrayList<>(); for (Object o : (List<Object>) a.get("legend")) ax.legend.add(String.valueOf(o)); }
            if (a.get("sgrid") instanceof Map) { Map<String, Object> g = (Map<String, Object>) a.get("sgrid"); ax.hasSgrid = true; ax.sgridZeta = nums(g.get("zeta")); ax.sgridWn = g.get("wn") instanceof List ? nums(g.get("wn")) : null; }
            ax.vlines = marks(a.get("vlines")); ax.hlines = marks(a.get("hlines"));
            if (a.get("texts") instanceof List) for (Object to : (List<Object>) a.get("texts")) {
                Map<String, Object> t = (Map<String, Object>) to; Label lb = new Label(); lb.x = num(t.get("x")); lb.y = num(t.get("y")); lb.s = str(t.get("s"), ""); ax.texts.add(lb);
            }
            if (a.get("lines") instanceof List) for (Object lo : (List<Object>) a.get("lines")) {
                Map<String, Object> l = (Map<String, Object>) lo; Line ln = new Line(); ln.x = nums(l.get("x")); ln.y = nums(l.get("y"));
                double[] c = nums(l.get("color")); if (c.length >= 3) ln.color = new float[]{(float) c[0], (float) c[1], (float) c[2]};
                ln.ls = str(l.get("ls"), "-"); ln.marker = l.get("marker") instanceof String ? (String) l.get("marker") : null; ln.name = str(l.get("name"), "");
                ln.lw = l.get("lw") instanceof Double ? (Double) l.get("lw") : 0.5; ln.ms = l.get("ms") instanceof Double ? (Double) l.get("ms") : 6;
                ln.meta = l.get("meta") instanceof Map ? (Map<String, Object>) l.get("meta") : null; ax.lines.add(ln);
            }
            sc.axes.add(ax);
        }
        return sc;
    }
    private static String str(Object o, String d) { return o instanceof String ? (String) o : d; }
    private static double num(Object o) { return o instanceof Double ? (Double) o : Double.NaN; }
    @SuppressWarnings("unchecked")
    private static double[] nums(Object o) {
        if (!(o instanceof List)) return new double[0];
        List<Object> l = (List<Object>) o; double[] d = new double[l.size()]; for (int i = 0; i < d.length; i++) d[i] = num(l.get(i)); return d;
    }
    @SuppressWarnings("unchecked")
    private static List<Mark> marks(Object o) {
        List<Mark> out = new ArrayList<>(); if (!(o instanceof List)) return out;
        for (Object e : (List<Object>) o) {
            List<Object> t = (List<Object>) e; Mark m = new Mark(); m.value = num(t.get(0)); if (t.size() > 1) m.color = str(t.get(1), "k"); if (t.size() > 2) m.style = str(t.get(2), "--"); out.add(m);
        }
        return out;
    }
}
