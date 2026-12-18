package com.labscript.engine;

import com.labscript.engine.render.*;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;

/** Development tool: runs a script, renders its figure with FigureRenderer and paints the operations with Java2D into a PNG.
 *  Usage: RenderPng out.png "script" [width height density]. AWT is test-only; the engine itself never uses it. */
public final class RenderPng {
    static void paint(Graphics2D g, List<Op> ops, float d) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Shape clip0 = g.getClip();
        for (Op o : ops) {
            switch (o.t) {
                case RECT: if (o.fill != 0) { g.setColor(new Color(o.fill, true)); g.fill(new java.awt.geom.Rectangle2D.Float(o.x, o.y, o.w, o.h)); }
                    if (o.width > 0) { g.setColor(new Color(o.color, true)); g.setStroke(new BasicStroke(o.width)); g.draw(new java.awt.geom.Rectangle2D.Float(o.x, o.y, o.w, o.h)); } break;
                case CLIP: g.setClip(new java.awt.geom.Rectangle2D.Float(o.x, o.y, o.w, o.h)); break;
                case UNCLIP: g.setClip(clip0); break;
                case LINE: {
                    Path2D.Float p = new Path2D.Float(); p.moveTo(o.pts[0], o.pts[1]); for (int i = 2; i + 1 < o.pts.length; i += 2) p.lineTo(o.pts[i], o.pts[i + 1]);
                    g.setColor(new Color(o.color, true)); g.setStroke(o.dash == null ? new BasicStroke(o.width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND) : new BasicStroke(o.width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10f, o.dash, 0f)); g.draw(p); break;
                }
                case MARKER: marker(g, o); break;
                case TEXT: text(g, o); break;
            }
        }
    }
    static void marker(Graphics2D g, Op o) {
        g.setColor(new Color(o.color, true)); g.setStroke(new BasicStroke(o.width)); float r = o.size / 2, x = o.x, y = o.y;
        switch (o.marker) {
            case '.': g.fill(new java.awt.geom.Ellipse2D.Float(x - r / 3, y - r / 3, 2 * r / 3, 2 * r / 3)); break;
            case 'o': g.draw(new java.awt.geom.Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r)); break;
            case 'x': g.draw(new java.awt.geom.Line2D.Float(x - r, y - r, x + r, y + r)); g.draw(new java.awt.geom.Line2D.Float(x - r, y + r, x + r, y - r)); break;
            case '+': g.draw(new java.awt.geom.Line2D.Float(x - r, y, x + r, y)); g.draw(new java.awt.geom.Line2D.Float(x, y - r, x, y + r)); break;
            case '*': g.draw(new java.awt.geom.Line2D.Float(x - r, y, x + r, y)); g.draw(new java.awt.geom.Line2D.Float(x, y - r, x, y + r)); g.draw(new java.awt.geom.Line2D.Float(x - r * .7f, y - r * .7f, x + r * .7f, y + r * .7f)); g.draw(new java.awt.geom.Line2D.Float(x - r * .7f, y + r * .7f, x + r * .7f, y - r * .7f)); break;
            case 's': g.draw(new java.awt.geom.Rectangle2D.Float(x - r, y - r, 2 * r, 2 * r)); break;
            case 'd': { Path2D.Float p = new Path2D.Float(); p.moveTo(x, y - r); p.lineTo(x + r, y); p.lineTo(x, y + r); p.lineTo(x - r, y); p.closePath(); g.draw(p); break; }
            case 'v': case '^': { float s = o.marker == '^' ? -1 : 1; Path2D.Float p = new Path2D.Float(); p.moveTo(x - r, y + s * -r); p.lineTo(x + r, y + s * -r); p.lineTo(x, y + s * r); p.closePath(); g.draw(p); break; }
            default: g.draw(new java.awt.geom.Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r));
        }
    }
    static void text(Graphics2D g, Op o) {
        Font base = new Font(Font.SANS_SERIF, o.bold ? Font.BOLD : Font.PLAIN, Math.round(o.size)); List<RichText.Run> runs = RichText.parse(o.text);
        float total = 0; for (RichText.Run r : runs) { g.setFont(r.level == 0 ? base : base.deriveFont(o.size * 0.7f)); total += g.getFontMetrics().stringWidth(r.text); }
        AffineTransform old = g.getTransform(); g.translate(o.x, o.y); if (o.rot != 0) g.rotate(Math.toRadians(o.rot));
        float x = o.align == 1 ? -total / 2 : o.align == 2 ? -total : 0; g.setColor(new Color(o.color, true));
        for (RichText.Run r : runs) { g.setFont(r.level == 0 ? base : base.deriveFont(o.size * 0.7f)); float dy = r.level > 0 ? -o.size * 0.4f : r.level < 0 ? o.size * 0.25f : 0; g.drawString(r.text, x, dy); x += g.getFontMetrics().stringWidth(r.text); }
        g.setTransform(old);
    }
    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        int w = a.length > 2 ? Integer.parseInt(a[2]) : 720, h = a.length > 3 ? Integer.parseInt(a[3]) : 480; float d = a.length > 4 ? Float.parseFloat(a[4]) : 2f;
        Session s = new Session(true, new File(".")); Session.Result r = s.run(a[1]); if (r.out.contains("???")) System.out.println(r.out);
        if (r.figs.length == 0) { System.out.println("no figure"); return; }
        Scene sc = Scene.parse(s.scene(r.figs[r.figs.length - 1])); Frame f = FigureRenderer.render(sc, w, h, d, null);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); Graphics2D g = img.createGraphics(); paint(g, f.ops, d);
        if (a.length > 5) { // optional data tip at the pick nearest to the given fraction of the figure
            float fx = Float.parseFloat(a[5]), fy = Float.parseFloat(a[6]); Frame.Pick p = f.pick(fx * w, fy * h, 60 * d);
            if (p != null) { String tip = s.tip(sc.id, p.axis, p.line, p.x, p.y); @SuppressWarnings("unchecked") java.util.Map<String, Object> m = (java.util.Map<String, Object>) JsonParse.parse(tip);
                java.util.List<String> ls = new java.util.ArrayList<>(); for (Object o : (java.util.List<?>) m.get("lines")) ls.add((String) o); paint(g, FigureRenderer.tipOps(f, p.axis, p.x, p.y, ls, d), d); } }
        g.dispose(); ImageIO.write(img, "png", new File(a[0])); System.out.println("wrote " + a[0] + " ops=" + f.ops.size());
    }
}
