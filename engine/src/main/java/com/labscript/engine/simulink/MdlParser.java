package com.labscript.engine.simulink;

/**
 * Reads the plain-text .mdl format (R2010a and earlier). Generic: it builds a tree of sections and key/value pairs and knows nothing about blocks.
 * Values are a quoted string (adjacent quoted strings are joined), a bracketed text {@code [..]}, or the rest of the line.
 */
public final class MdlParser {
    private final String s; private int p;
    private MdlParser(String s) { this.s = s; }

    /** Returns a pseudo root whose children are the top-level sections (normally one {@code Model}). */
    public static MdlNode parse(String text) {
        if (text.length() > 0 && text.charAt(0) == '\uFEFF') text = text.substring(1);   // byte order mark written by some editors
        MdlParser mp = new MdlParser(text.replace("\r\n", "\n").replace('\r', '\n'));
        MdlNode root = new MdlNode("");
        mp.body(root, true);
        return root;
    }

    private void ws() {
        while (p < s.length()) {
            char c = s.charAt(p);
            if (c == ' ' || c == '\t' || c == '\n') p++;
            else if (c == '#') { while (p < s.length() && s.charAt(p) != '\n') p++; }
            else break;
        }
    }
    private void blanks() { while (p < s.length() && (s.charAt(p) == ' ' || s.charAt(p) == '\t')) p++; }

    private void body(MdlNode n, boolean top) {
        while (true) {
            ws();
            if (p >= s.length()) { if (!top) throw new SlException("Unexpected end of model file: a '}' is missing.", "load_system"); return; }
            char c = s.charAt(p);
            if (c == '}') { p++; if (top) throw new SlException("Unexpected '}' in model file.", "load_system"); return; }
            int st = p;
            while (p < s.length() && !Character.isWhitespace(s.charAt(p)) && s.charAt(p) != '{' && s.charAt(p) != '}') p++;
            String key = s.substring(st, p);
            if (key.isEmpty()) throw new SlException("Unreadable model file near character " + p + ".", "load_system");
            blanks();
            if (p < s.length() && s.charAt(p) == '{') { p++; MdlNode k = new MdlNode(key); n.kids.add(k); body(k, false); continue; }
            n.props.put(key, value());
        }
    }

    private String value() {
        if (p >= s.length() || s.charAt(p) == '\n') return "";
        char c = s.charAt(p);
        if (c == '"') {
            StringBuilder b = new StringBuilder();
            while (true) {
                p++;   // opening quote
                while (p < s.length() && s.charAt(p) != '"') {
                    char d = s.charAt(p);
                    if (d == '\\' && p + 1 < s.length()) {
                        char e = s.charAt(p + 1); p += 2;
                        b.append(e == 'n' ? '\n' : e == 't' ? '\t' : e);
                    } else { b.append(d); p++; }
                }
                p++;   // closing quote
                int save = p; ws();
                if (p < s.length() && s.charAt(p) == '"') continue;   // continuation line
                p = save; break;
            }
            return b.toString();
        }
        if (c == '[') {
            int st = p, depth = 0;
            while (p < s.length()) { char d = s.charAt(p); if (d == '[') depth++; else if (d == ']') { depth--; if (depth == 0) { p++; break; } } p++; }
            return s.substring(st, p);
        }
        // unquoted value: one word (Simulink writes "Open on", "SrcPort 1", "BlockType Gain"), so a section may be closed or continued on the same line
        int st = p; while (p < s.length() && !Character.isWhitespace(s.charAt(p)) && s.charAt(p) != '}') p++;
        return s.substring(st, p).trim();
    }
}
