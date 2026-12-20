package com.labscript.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Runtime value types. Arrays are 2-D and column-major. Values are treated as immutable. */
final class Values {
    private Values() { }

    abstract static class Value {
        int r, c;
        final int size() { return r * c; }
        abstract String cls();
    }

    /** double, logical or char array, optionally complex (im != null). */
    static final class Mat extends Value {
        static final int DOUBLE = 0, LOGICAL = 1, CHAR = 2;
        final double[] re; double[] im; int type;
        Mat(int r, int c) { this.r = r; this.c = c; re = new double[r * c]; }
        static Mat of(double v) { Mat m = new Mat(1, 1); m.re[0] = v; return m; }
        static Mat bool(boolean v) { Mat m = of(v ? 1 : 0); m.type = LOGICAL; return m; }
        static Mat empty() { return new Mat(0, 0); }
        static Mat str(String s) {
            Mat m = new Mat(s.isEmpty() ? 0 : 1, s.length()); m.type = CHAR;
            for (int i = 0; i < s.length(); i++) m.re[i] = s.charAt(i);
            return m;
        }
        static Mat row(double[] v) { Mat m = new Mat(1, v.length); System.arraycopy(v, 0, m.re, 0, v.length); return m; }
        boolean isChar() { return type == CHAR; }
        String string() {
            StringBuilder b = new StringBuilder();
            for (double d : re) b.append((char) Math.round(d));
            return b.toString();
        }
        /** Row i of a char matrix as text (a char matrix is stored column-major like every Mat). */
        String rowString(int i) {
            StringBuilder b = new StringBuilder();
            for (int j = 0; j < c; j++) b.append((char) Math.round(re[j * r + i]));
            return b.toString();
        }
        double im(int i) { return im == null ? 0 : im[i]; }
        /** Drop an all-zero imaginary part. */
        Mat simplify() {
            if (im != null) { for (double d : im) if (d != 0) return this; im = null; }
            return this;
        }
        Mat copy() {
            Mat m = new Mat(r, c); m.type = type;
            System.arraycopy(re, 0, m.re, 0, re.length);
            if (im != null) m.im = im.clone();
            return m;
        }
        @Override String cls() { return type == CHAR ? "char" : type == LOGICAL ? "logical" : "double"; }
    }

    static final class CellA extends Value {
        final Value[] v;
        CellA(int r, int c) {
            this.r = r; this.c = c; v = new Value[r * c];
            for (int i = 0; i < v.length; i++) v[i] = Mat.empty();
        }
        @Override String cls() { return "cell"; }
    }

    static final class Struct extends Value {
        final Map<String, Value> f;
        Struct() { this(new LinkedHashMap<String, Value>()); }
        Struct(Map<String, Value> f) { this.f = f; r = 1; c = 1; }
        @Override String cls() { return "struct"; }
    }


    /** Struct array (any size other than a scalar struct, which stays a {@link Struct}). Every element has the fields in {@code names}, in that order. */
    static final class StructA extends Value {
        final Struct[] el; final List<String> names;
        StructA(int r, int c, List<String> names) {
            this.r = r; this.c = c; this.names = names; el = new Struct[r * c];
            for (int i = 0; i < el.length; i++) el[i] = blankStruct(names);
        }
        static Struct blankStruct(List<String> names) {
            Struct s = new Struct();
            for (String n : names) s.f.put(n, Mat.empty());
            return s;
        }
        static StructA of(Struct s) {
            StructA a = new StructA(1, 1, new ArrayList<>(s.f.keySet()));
            a.el[0] = s;
            return a;
        }
        /** Copy that owns its element maps, so fields can be added without touching other variables. */
        StructA copy() {
            StructA a = new StructA(r, c, new ArrayList<>(names));
            for (int i = 0; i < el.length; i++) a.el[i] = new Struct(new LinkedHashMap<>(el[i].f));
            return a;
        }
        /** The scalar struct when the array has one element, otherwise the array. */
        Value norm() { return el.length == 1 ? el[0] : this; }
        @Override String cls() { return "struct"; }
    }

    /** Function handle: either named, or anonymous with captured variables. */
    static final class FH extends Value {
        final String name, text; final List<String> params; final Parser.Node body; final Map<String, Value> env;
        FH(String name, List<String> params, Parser.Node body, Map<String, Value> env, String text) {
            this.name = name; this.params = params; this.body = body; this.env = env; this.text = text; r = 1; c = 1;
        }
        @Override String cls() { return "function_handle"; }
    }
}
