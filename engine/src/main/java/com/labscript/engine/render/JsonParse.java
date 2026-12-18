package com.labscript.engine.render;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Small JSON reader: objects become Map, arrays List, numbers Double, plus String, Boolean and null. */
public final class JsonParse {
    private final String s; private int p;
    private JsonParse(String s) { this.s = s; }
    public static Object parse(String text) {
        JsonParse j = new JsonParse(text); Object v = j.value(); j.ws();
        if (j.p != text.length()) throw new IllegalArgumentException("trailing characters at " + j.p);
        return v;
    }
    private void ws() { while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++; }
    private Object value() {
        ws(); if (p >= s.length()) throw new IllegalArgumentException("unexpected end");
        char c = s.charAt(p);
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>(); p++; ws();
            if (s.charAt(p) == '}') { p++; return m; }
            while (true) { ws(); String k = string(); ws(); expect(':'); m.put(k, value()); ws(); if (s.charAt(p) == ',') { p++; continue; } expect('}'); return m; }
        }
        if (c == '[') {
            List<Object> l = new ArrayList<>(); p++; ws();
            if (s.charAt(p) == ']') { p++; return l; }
            while (true) { l.add(value()); ws(); if (s.charAt(p) == ',') { p++; continue; } expect(']'); return l; }
        }
        if (c == '"') return string();
        if (s.startsWith("null", p)) { p += 4; return null; }
        if (s.startsWith("true", p)) { p += 4; return Boolean.TRUE; }
        if (s.startsWith("false", p)) { p += 5; return Boolean.FALSE; }
        int st = p; while (p < s.length() && "+-0123456789.eE".indexOf(s.charAt(p)) >= 0) p++;
        if (st == p) throw new IllegalArgumentException("bad value at " + p);
        return Double.valueOf(s.substring(st, p));
    }
    private void expect(char c) { if (p >= s.length() || s.charAt(p) != c) throw new IllegalArgumentException("expected '" + c + "' at " + p); p++; }
    private String string() {
        expect('"'); StringBuilder b = new StringBuilder();
        while (s.charAt(p) != '"') {
            char c = s.charAt(p++);
            if (c != '\\') { b.append(c); continue; }
            char n = s.charAt(p++);
            switch (n) {
                case 'n': b.append('\n'); break; case 't': b.append('\t'); break; case 'r': b.append('\r'); break; case 'b': b.append('\b'); break; case 'f': b.append('\f'); break;
                case 'u': b.append((char) Integer.parseInt(s.substring(p, p + 4), 16)); p += 4; break;
                default: b.append(n);
            }
        }
        p++; return b.toString();
    }
}
