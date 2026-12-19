package com.labscript.engine;

import com.labscript.engine.render.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Checks the pure-Java figure renderer: every scene script of the kernel suite renders with sane geometry, plus transform, zoom, pick and text tests. */
public final class RenderCheck {
    static int fails, checks;
    static void check(boolean ok, String what) { checks++; if (!ok) { fails++; System.out.println("FAIL: " + what); } }
    static boolean finite(float v) { return !Float.isNaN(v) && !Float.isInfinite(v); }

    static void geometry(String script, Frame f, String tag) {
        for (Op o : f.ops) {
            switch (o.t) {
                case LINE: for (float v : o.pts) check(finite(v), tag + ": non-finite line point"); check(o.pts.length >= 4 && o.pts.length % 2 == 0, tag + ": bad line length"); break;
                case MARKER: check(finite(o.x) && finite(o.y) && o.size > 0, tag + ": bad marker"); break;
                case TEXT: check(finite(o.x) && finite(o.y) && o.text != null, tag + ": bad text"); break;
                case RECT: case CLIP: check(finite(o.x) && finite(o.y) && o.w >= 0 && o.h >= 0, tag + ": bad rect"); break;
                default: break;
            }
        }
        // every data line op must stay inside its axes box (clipped) unless it is drawn outside a clip (ticks, legend)
        boolean clipped = false; Frame.Box cur = null; int bi = -1;
        for (Op o : f.ops) {
            if (o.t == Op.T.CLIP) { clipped = true; bi++; cur = f.boxes.get(bi); }
            else if (o.t == Op.T.UNCLIP) clipped = false;
            else if (clipped && o.t == Op.T.LINE) for (int i = 0; i < o.pts.length; i += 2) check(o.pts[i] >= cur.x - 0.5f && o.pts[i] <= cur.x + cur.w + 0.5f && o.pts[i + 1] >= cur.y - 0.5f && o.pts[i + 1] <= cur.y + cur.h + 0.5f, tag + ": line leaves axes box");
        }
    }
    static List<String> sceneScripts(File f) throws Exception {
        List<String> out = new ArrayList<>();
        for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
            String[] p = line.split("\\|", -1); if (p.length < 3 || !(p[0].equals("scene") || p[0].endsWith(":scene"))) continue;
            String t = p[1].split(";", -1)[0]; if (t.startsWith("s:")) out.add(KernelCheck.unesc(t.substring(2)));
        }
        return out;
    }
    public static int runAll(File kernels) throws Exception {
        int n = 0;
        for (String script : sceneScripts(kernels)) {
            Session s = new Session(true, new File(".")); Session.Result r = s.run(script); if (r.figs.length == 0) continue; n++;
            Scene sc = Scene.parse(s.scene(r.figs[r.figs.length - 1]));
            for (int[] sz : new int[][]{{360, 640}, {720, 480}, {1080, 1920}}) {
                Frame f = FigureRenderer.render(sc, sz[0], sz[1], sz[0] >= 1080 ? 3f : 2f, null);
                check(f.boxes.size() == sc.axes.size(), "box count"); geometry(script, f, "render " + sz[0] + "x" + sz[1] + " " + script.replace('\n', ' '));
            }
        }
        check(n > 50, "enough scene scripts rendered (" + n + ")");
        transforms(); bars(); zoomPanPick(); richText(); jsonRoundTrip();
        System.out.println((checks - fails) + "/" + checks + " render checks pass (" + n + " figures rendered at 3 sizes)"); return fails;
    }
    static void transforms() {
        Session s = new Session(true, new File(".")); Session.Result r = s.run("x=logspace(-1,2,30); loglog(x,x.^2)");
        Frame f = FigureRenderer.render(Scene.parse(s.scene(r.figs[0])), 720, 480, 2f, null); Frame.Box b = f.boxes.get(0);
        check(b.xlog && b.ylog, "log axes detected");
        for (double v : new double[]{0.3, 1, 7, 50}) check(Math.abs(b.dataX(b.px(v)) / v - 1) < 1e-6, "x round trip " + v);
        for (double v : new double[]{0.02, 1, 70, 2000}) check(Math.abs(b.dataY(b.py(v)) / v - 1) < 1e-6, "y round trip " + v);
        check(Math.abs(b.px(b.xlo) - b.x) < 1e-3 && Math.abs(b.px(b.xhi) - (b.x + b.w)) < 1e-3, "x limits map to box edges");
    }
    static void zoomPanPick() {
        Session s = new Session(true, new File(".")); Session.Result r = s.run("x=0:10; plot(x,2*x)");
        Scene sc = Scene.parse(s.scene(r.figs[0])); Viewport vp = new Viewport(); Frame f = FigureRenderer.render(sc, 720, 480, 2f, vp); Frame.Box b = f.boxes.get(0);
        float qx = b.x + b.w * 0.3f, qy = b.y + b.h * 0.6f; double dx0 = b.dataX(qx), dy0 = b.dataY(qy);
        vp.zoomAt(b, qx, qy, 2.0); Frame g = FigureRenderer.render(sc, 720, 480, 2f, vp); Frame.Box b2 = g.boxes.get(0);
        check(Math.abs(b2.dataX(qx) - dx0) < 1e-9 && Math.abs(b2.dataY(qy) - dy0) < 1e-9, "zoom keeps the point under the finger fixed");
        check(Math.abs((b2.xhi - b2.xlo) * 2 - (b.xhi - b.xlo)) < 1e-9, "zoom halves the x range");
        double before = b2.dataX(b2.x + 50); vp.pan(b2, 50, 0); Frame h = FigureRenderer.render(sc, 720, 480, 2f, vp);
        check(Math.abs(h.boxes.get(0).dataX(h.boxes.get(0).x + 100) - before) < 1e-9, "pan moves content with the finger");
        vp.reset(); Frame k = FigureRenderer.render(sc, 720, 480, 2f, vp); Frame.Box b3 = k.boxes.get(0);
        Frame.Pick p = k.pick(b3.px(4) + 5, b3.py(8) - 4, 60); check(p != null && Math.abs(p.x - 4) < 1e-9 && Math.abs(p.y - 8) < 1e-9, "pick selects the nearest vertex");
        check(k.pick(b3.x + 2, b3.y + 2, 20) == null, "pick returns null when nothing is near");
        check(k.boxAt(1, 1) == null && k.boxAt(b3.x + 5, b3.y + 5) != null, "boxAt hit test");
    }
    static void bars() {
        Session s = new Session(true, new File(".")); Session.Result r = s.run("bar(1:4,[3 -1 2 5; 1 2 3 4]'); legend('a','b')");
        Frame f = FigureRenderer.render(Scene.parse(s.scene(r.figs[0])), 720, 480, 2f, null); Frame.Box b = f.boxes.get(0);
        int filled = 0, inside = 0; float zero = b.py(0);
        for (Op o : f.ops) if (o.t == Op.T.RECT && o.fill != 0 && o.w < b.w * 0.5f && o.w > 0 && filled < 8) {   // the 8 bars come before the legend box and swatches
            filled++; if (o.x >= b.x - 0.5f && o.x + o.w <= b.x + b.w + 0.5f) inside++;
            check(Math.abs(o.y - zero) < 0.5f || Math.abs(o.y + o.h - zero) < 0.5f, "every bar starts at the zero line");
        }
        check(filled == 8, "8 bars are drawn as filled rectangles, got " + filled); check(inside == filled, "bars stay inside the axes");
        check(b.xlo == 0 && b.xhi >= 5, "bar axis reaches one spacing past the outer bars"); check(b.ylo <= -1 && b.yhi >= 5, "bar axis holds negative and tallest bars");
    }
    static void richText() {
        List<RichText.Run> r = RichText.parse("10^{-1}"); check(r.size() == 2 && r.get(0).text.equals("10") && r.get(1).level == 1 && r.get(1).text.equals("-1"), "superscript run");
        check(RichText.plain("\\zeta = 0.5").equals("\u03b6 = 0.5"), "greek letter"); check(RichText.plain("x_{n}^2").equals("xn2"), "sub and superscript");
        check(RichText.plain("a\\_b").equals("a_b") || RichText.plain("a\\_b").length() >= 2, "escaped underscore does not crash");
    }
    static void jsonRoundTrip() {
        Object o = JsonParse.parse("{\"a\":[1,2.5,null,\"x\\ny\"],\"b\":{\"c\":true}}");
        check(com.labscript.engine.plot.Json.write(o).equals("{\"a\":[1.0,2.5,null,\"x\\ny\"],\"b\":{\"c\":true}}"), "JSON parse and write agree");
    }
    public static void main(String[] a) throws Exception { System.exit(runAll(new File(a.length > 0 ? a[0] : "engine/src/test/resources/kernels.txt")) == 0 ? 0 : 1); }
}
