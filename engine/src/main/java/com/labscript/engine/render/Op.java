package com.labscript.engine.render;

/** One drawing operation in device pixels. The UI replays a list of these; it holds no plotting logic. */
public final class Op {
    public enum T { RECT, LINE, MARKER, TEXT, CLIP, UNCLIP }
    public final T t;
    /** LINE: x0,y0,x1,y1,... (a LINE is one connected run; gaps are separate ops). */
    public float[] pts; public int color, fill; public float width; public float[] dash;
    /** TEXT: baseline anchor (x, y); align 0 left, 1 centre, 2 right; rot in degrees (anticlockwise, -90 for y labels); the text may contain ^{} and _{} (see RichText). */
    public String text; public float size; public int align; public float rot; public boolean bold;
    /** MARKER: centre (x, y), size = full width in px, kind one of . o x + * s d v ^ < > p h. RECT and CLIP: x, y, w, h. */
    public char marker; public float x, y, w, h;
    private Op(T t) { this.t = t; }

    public static Op rect(float x, float y, float w, float h, int fill, int stroke, float strokeWidth) { Op o = new Op(T.RECT); o.x = x; o.y = y; o.w = w; o.h = h; o.fill = fill; o.color = stroke; o.width = strokeWidth; return o; }
    public static Op line(float[] pts, int color, float width, float[] dash) { Op o = new Op(T.LINE); o.pts = pts; o.color = color; o.width = width; o.dash = dash; return o; }
    public static Op marker(float x, float y, char kind, float size, int color, float width) { Op o = new Op(T.MARKER); o.x = x; o.y = y; o.marker = kind; o.size = size; o.color = color; o.width = width; return o; }
    public static Op text(String s, float x, float y, float size, int color, int align, float rot, boolean bold) {
        Op o = new Op(T.TEXT); o.text = s; o.x = x; o.y = y; o.size = size; o.color = color; o.align = align; o.rot = rot; o.bold = bold; return o;
    }
    public static Op clip(float x, float y, float w, float h) { Op o = new Op(T.CLIP); o.x = x; o.y = y; o.w = w; o.h = h; return o; }
    public static Op unclip() { return new Op(T.UNCLIP); }
}
