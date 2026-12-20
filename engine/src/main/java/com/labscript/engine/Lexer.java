package com.labscript.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Port of reference-python/labscript/lexer.py. */
final class Lexer {
    static final class Tok {
        final String t, v; final int ln, col, pos, end; final boolean sp; boolean noend;
        Tok(String t, String v, int ln, int col, boolean sp, int pos, int end) {
            this.t = t; this.v = v; this.ln = ln; this.col = col; this.sp = sp; this.pos = pos; this.end = end;
        }
    }
    static final String UNBAL = "Expression or statement is incorrect--possibly unbalanced (, {, or [.";
    // [V] both checked against R2010a photos: a stray or mismatched bracket, and two operands side by side
    static final String BADBR = "Unbalanced or unexpected parenthesis or bracket.";
    static final String UNEXP = "Unexpected MATLAB expression.";
    private static final String BADCHAR = "The input character is not valid in MATLAB statements or expressions.";
    private static final String UNTERM = "A MATLAB string constant is not terminated properly.";
    private static final Set<String> KW = set("if elseif else end for while switch case otherwise break continue return function try catch global persistent");
    private static final Set<String> CMD = set("hold close clear clc format grid axis help type which who whos cd addpath rmpath more echo clf shg diary");
    private static final Set<String> OPS2 = set("== ~= <= >= && || .* ./ .\\ .^ .'");
    private static final String OPS1 = "+-*/\\^<>=&|~:()[]{},;@.";
    private static final Pattern NUM = Pattern.compile("(?:\\d+\\.?\\d*|\\.\\d+)(?:[eEdD][+-]?\\d+)?");
    private static final Pattern ID = Pattern.compile("[A-Za-z_]\\w*");
    private static final Pattern CMDARG = Pattern.compile("[ \\t]+([A-Za-z0-9_.:/\\\\-][^;,%\\n]*)");
    private static final Pattern ASSIGN = Pattern.compile("\\s*=");

    private static Set<String> set(String s) { return new HashSet<>(Arrays.asList(s.split(" "))); }

    final List<Tok> toks = new ArrayList<>();
    final String[] lines;
    final String text;
    private int ln = 1, ls = 0;
    private boolean sp = true;

    Lexer(String src, boolean strict) {
        lines = prep(src);
        text = String.join("\n", lines);
        run(strict);
    }

    private static String[] prep(String src) {
        String[] in = src.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        int blk = 0;
        for (int i = 0; i < in.length; i++) {
            String st = in[i].trim();
            if (blk > 0) { blk += st.equals("%{") ? 1 : st.equals("%}") ? -1 : 0; in[i] = ""; }
            else if (st.equals("%{")) { blk = 1; in[i] = ""; }
        }
        return in;
    }

    private MError err(String msg, int at) {
        return new MError.Syntax(msg, ln <= lines.length ? lines[ln - 1] : "", at - ls);
    }
    private Tok add(String t, String v, int st, int e) {
        Tok k = new Tok(t, v, ln, st - ls, sp, st, e); toks.add(k); return k;
    }
    private static boolean valueEnd(Tok t) {
        if (t == null || t.noend) return false;
        switch (t.t) {
            case "num": case "imag": case "str": case "id": return true;
            case "kw": return t.v.equals("end");
            case "op": return t.v.equals(")") || t.v.equals("]") || t.v.equals("}") || t.v.equals("'") || t.v.equals(".'");
            default: return false;
        }
    }

    private void run(boolean strict) {
        int n = text.length(), i = 0;
        List<Character> br = new ArrayList<>();
        List<Boolean> atParen = new ArrayList<>();
        while (i < n) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t') { i++; sp = true; continue; }
            if (text.startsWith("...", i)) {
                int j = text.indexOf('\n', i); i = j < 0 ? n : j + 1; ln++; ls = i; sp = true; continue;
            }
            if (c == '%') { int j = text.indexOf('\n', i); i = j < 0 ? n : j; continue; }
            if (c == '\n') {
                if (!br.isEmpty() && br.get(br.size() - 1) != '(') add("op", ";", i, i + 1);
                else if (br.isEmpty()) add("nl", "\n", i, i + 1);
                i++; ln++; ls = i; sp = true; continue;
            }
            boolean inbr = !br.isEmpty() && br.get(br.size() - 1) != '(';
            Tok prev = toks.isEmpty() ? null : toks.get(toks.size() - 1);
            boolean pe = valueEnd(prev);
            int st = i, e;
            String kind, v;
            boolean starts, flag = false;
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(text.charAt(i + 1)))) {
                Matcher mt = NUM.matcher(text); mt.region(i, n); mt.lookingAt();
                String s = mt.group();
                if (s.endsWith(".") && i + s.length() < n && "*/\\^'".indexOf(text.charAt(i + s.length())) >= 0) s = s.substring(0, s.length() - 1);
                int j = i + s.length();
                v = s.toLowerCase(java.util.Locale.ROOT).replace('d', 'e');
                kind = "num";
                if (j < n && (text.charAt(j) == 'i' || text.charAt(j) == 'j')
                        && !(j + 1 < n && (Character.isLetterOrDigit(text.charAt(j + 1)) || text.charAt(j + 1) == '_'))) { kind = "imag"; j++; }
                e = j; starts = true;
            } else if (Character.isLetter(c) || c == '_') {
                Matcher mt = ID.matcher(text); mt.region(i, n);
                if (!mt.lookingAt()) throw err(BADCHAR, i);
                v = mt.group(); e = i + v.length();
                kind = KW.contains(v) ? "kw" : "id";
                starts = kind.equals("id") || v.equals("end");
                if (kind.equals("id") && CMD.contains(v) && br.isEmpty()
                        && (prev == null || prev.t.equals("nl") || (prev.t.equals("op") && (prev.v.equals(";") || prev.v.equals(","))))) {
                    Matcher a = CMDARG.matcher(text); a.region(e, n);
                    if (a.lookingAt() && !ASSIGN.matcher(text).region(a.end(1), n).lookingAt()) {
                        add("id", v, st, e); sp = false;
                        add("op", "(", e, e);
                        String[] words = a.group(1).trim().split("\\s+");
                        for (int k = 0; k < words.length; k++) { if (k > 0) add("op", ",", e, e); add("str", words[k], e, e); }
                        add("op", ")", e, e); add("op", ";", e, e);
                        i = a.end(); continue;
                    }
                }
            } else if (c == '\'' && pe && !(inbr && sp)) {
                kind = "op"; v = "'"; e = i + 1; starts = false;
            } else if (c == '\'') {
                int j = i + 1;
                StringBuilder b = new StringBuilder();
                while (true) {
                    if (j >= n || text.charAt(j) == '\n') throw err(UNTERM, i);
                    if (text.charAt(j) == '\'') {
                        if (j + 1 < n && text.charAt(j + 1) == '\'') { b.append('\''); j += 2; continue; }
                        break;
                    }
                    b.append(text.charAt(j++));
                }
                kind = "str"; v = b.toString(); e = j + 1; starts = true;
            } else if (c == '"') {
                if (strict) throw err(BADCHAR, i);
                int j = text.indexOf('"', i + 1);
                if (j < 0) throw err(UNTERM, i);
                kind = "str"; v = text.substring(i + 1, j); e = j + 1; starts = true;
            } else {
                String two = text.substring(i, Math.min(i + 2, n));
                kind = "op";
                if (OPS2.contains(two)) { v = two; e = i + 2; }
                else if (!strict && two.equals("!=")) { v = "~="; e = i + 2; }
                else if (OPS1.indexOf(c) >= 0) { v = String.valueOf(c); e = i + 1; }
                else throw err(BADCHAR, i);
                char nx = e < n ? text.charAt(e) : ' ';
                starts = v.equals("(") || v.equals("[") || v.equals("{") || v.equals("@")
                        || ((v.equals("+") || v.equals("-")) && " \t=".indexOf(nx) < 0) || (v.equals("~") && nx != '=');
            }
            if (inbr && sp && pe && starts) add("op", ",", st, st);
            if (kind.equals("op") && (v.equals("(") || v.equals("[") || v.equals("{"))) {
                br.add(v.charAt(0)); atParen.add(prev != null && prev.t.equals("op") && prev.v.equals("@"));
            } else if (kind.equals("op") && (v.equals(")") || v.equals("]") || v.equals("}"))) {
                if (br.isEmpty() || "([{".indexOf(br.get(br.size() - 1)) != ")]}".indexOf(v)) throw err(BADBR, st);
                br.remove(br.size() - 1); flag = atParen.remove(atParen.size() - 1);
            }
            Tok tk = add(kind, v, st, e);
            if (flag && v.equals(")")) tk.noend = true;
            i = e; sp = false;
        }
        if (!br.isEmpty()) throw err(UNBAL, n);
        add("eof", "", n, n);
    }
}
