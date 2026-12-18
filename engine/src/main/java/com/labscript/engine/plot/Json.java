package com.labscript.engine.plot;

import java.util.List;
import java.util.Map;

/** Minimal JSON writer for the figure scene (no dependencies). Supports Map, List, double[], Number, Boolean, String, null; NaN and Inf become null. */
public final class Json {
    private Json() {}
    public static String write(Object v) { StringBuilder sb = new StringBuilder(); put(sb, v); return sb.toString(); }
    public static void num(StringBuilder sb, double d) {
        if (Double.isNaN(d) || Double.isInfinite(d)) { sb.append("null"); return; }
        if (d == Math.rint(d) && Math.abs(d) < 1e15) { if (d == 0 && 1 / d < 0) sb.append("-0.0"); else sb.append((long) d).append(".0"); return; }
        sb.append(Double.toString(d));
    }
    @SuppressWarnings("unchecked")
    private static void put(StringBuilder sb, Object v) {
        if (v == null) sb.append("null");
        else if (v instanceof String) str(sb, (String) v);
        else if (v instanceof Boolean) sb.append(((Boolean) v) ? "true" : "false");
        else if (v instanceof Integer || v instanceof Long) sb.append(v);
        else if (v instanceof Number) num(sb, ((Number) v).doubleValue());
        else if (v instanceof double[]) { double[] a = (double[]) v; sb.append('['); for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(','); num(sb, a[i]); } sb.append(']'); }
        else if (v instanceof int[]) { int[] a = (int[]) v; sb.append('['); for (int i = 0; i < a.length; i++) { if (i > 0) sb.append(','); sb.append(a[i]); } sb.append(']'); }
        else if (v instanceof List) { sb.append('['); boolean f = true; for (Object o : (List<Object>) v) { if (!f) sb.append(','); f = false; put(sb, o); } sb.append(']'); }
        else if (v instanceof Map) {
            sb.append('{'); boolean f = true;
            for (Map.Entry<String, Object> e : ((Map<String, Object>) v).entrySet()) { if (!f) sb.append(','); f = false; str(sb, e.getKey()); sb.append(':'); put(sb, e.getValue()); }
            sb.append('}');
        } else throw new IllegalArgumentException("cannot serialise " + v.getClass());
    }
    private static void str(StringBuilder sb, String s) {
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break; case '\\': sb.append("\\\\"); break; case '\n': sb.append("\\n"); break; case '\r': sb.append("\\r"); break; case '\t': sb.append("\\t"); break;
                default: if (c < 0x20) sb.append(String.format("\\u%04x", (int) c)); else sb.append(c);
            }
        }
        sb.append('"');
    }
}
