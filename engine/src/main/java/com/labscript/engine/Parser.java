package com.labscript.engine;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Port of reference-python/labscript/parser.py. */
final class Parser {
    /** AST node. k = kind, s = name or operator, a = operands, body/els = statement blocks. */
    static final class Node {
        final String k; String s; double num; boolean print; int ln;
        List<Node> a = new ArrayList<>(), body, els;
        List<List<Node>> rows, blocks;
        List<String> names, outs;
        Node(String k) { this.k = k; }
        Node(String k, String s, Node... kids) { this.k = k; this.s = s; for (Node n : kids) a.add(n); }
    }

    private static final String[][] LEVELS = {{"||"}, {"&&"}, {"|"}, {"&"}, {"<", "<=", ">", ">=", "==", "~="}, null, {"+", "-"}, {"*", "/", "\\", ".*", "./", ".\\"}};

    private final Lexer lx;
    private int i, depth;
    final Map<String, Node> funcs = new LinkedHashMap<>();
    final List<Node> stmts = new ArrayList<>();
    final String[] lines;

    Parser(String src, boolean strict) {
        lx = new Lexer(src, strict);
        lines = lx.lines;
        while (true) {
            seps();
            if (pk().t.equals("eof")) break;
            if (iskw("function")) funcdef(); else stmts.add(stmt());
        }
    }

    private Lexer.Tok pk() { return pk(0); }
    private Lexer.Tok pk(int k) { return lx.toks.get(Math.min(i + k, lx.toks.size() - 1)); }
    private Lexer.Tok nx() { Lexer.Tok t = pk(); if (i < lx.toks.size() - 1) i++; return t; }
    private static boolean is(Lexer.Tok t, String type, String... v) {
        if (!t.t.equals(type)) return false;
        for (String s : v) if (s.equals(t.v)) return true;
        return false;
    }
    private boolean isop(String... v) { return is(pk(), "op", v); }
    private boolean iskw(String... v) { return is(pk(), "kw", v); }
    private MError err(Lexer.Tok t) {
        String msg = Lexer.UNBAL;
        if (t.t.equals("op") && (t.v.equals("(") || t.v.equals("[") || t.v.equals("{"))) msg = Lexer.BADBR;
        else if (t.t.equals("num") || t.t.equals("imag") || t.t.equals("str") || t.t.equals("id")) msg = Lexer.UNEXP;
        return new MError.Syntax(msg, t.ln <= lines.length ? lines[t.ln - 1] : "", t.col);
    }
    private void eat(String v) { if (!isop(v)) throw err(pk()); nx(); }
    private void eatkw(String v) { if (!iskw(v)) throw err(pk()); nx(); }
    private void seps() { while (pk().t.equals("nl") || isop(";", ",")) nx(); }
    private boolean endstmt() {
        Lexer.Tok t = pk();
        if (is(t, "op", ";")) { nx(); return false; }
        if (is(t, "op", ",") || t.t.equals("nl")) { nx(); return true; }
        if (t.t.equals("eof") || t.t.equals("kw")) return true;
        throw err(t);
    }
    private List<Node> block(String... stops) {
        List<Node> out = new ArrayList<>();
        while (true) {
            seps();
            if (pk().t.equals("eof") || iskw(stops)) return out;
            out.add(stmt());
        }
    }

    private Node stmt() {
        Lexer.Tok t = pk();
        Node n;
        if (t.t.equals("kw")) n = keyword(t);
        else {
            Node e = expr();
            if (isop("=")) {
                nx();
                n = new Node("asg");
                Node rhs = expr();
                if (e.k.equals("mat") && e.rows.size() == 1) n.a.addAll(e.rows.get(0)); else n.a.add(e);
                for (Node x : n.a) {
                    Node b = x;
                    while (b.k.equals("idx") || b.k.equals("cidx") || b.k.equals("fld")) b = b.a.get(0);
                    if (!b.k.equals("id") && !b.k.equals("tilde")) throw err(t);
                }
                n.els = new ArrayList<>(); n.els.add(rhs);
            } else { n = new Node("expr"); n.a.add(e); }
            n.print = endstmt();
        }
        n.ln = t.ln;
        return n;
    }

    private Node keyword(Lexer.Tok t) {
        Node n = new Node(t.v);
        switch (t.v) {
            case "if":
                nx(); n.blocks = new ArrayList<>();
                while (true) {
                    n.a.add(expr()); n.blocks.add(block("elseif", "else", "end"));
                    if (!iskw("elseif")) break;
                    nx();
                }
                if (iskw("else")) { nx(); n.els = block("end"); }
                eatkw("end"); return n;
            case "for": {
                nx();
                boolean par = isop("(");
                if (par) nx();
                Lexer.Tok var = nx();
                if (!var.t.equals("id")) throw err(var);
                n.s = var.v; eat("="); n.a.add(expr());
                if (par) eat(")");
                n.body = block("end"); eatkw("end"); return n;
            }
            case "while":
                nx(); n.a.add(expr()); n.body = block("end"); eatkw("end"); return n;
            case "switch":
                nx(); n.a.add(expr()); seps(); n.blocks = new ArrayList<>();
                while (iskw("case")) { nx(); n.a.add(expr()); n.blocks.add(block("case", "otherwise", "end")); }
                if (iskw("otherwise")) { nx(); n.els = block("end"); }
                eatkw("end"); return n;
            case "break": case "continue": case "return":
                nx(); endstmt(); return n;
            case "global": case "persistent": {
                nx(); Node g = new Node("global"); g.names = new ArrayList<>();
                while (pk().t.equals("id")) g.names.add(nx().v);
                endstmt(); return g;
            }
            case "try":
                nx(); n.body = block("catch", "end"); n.els = new ArrayList<>();
                if (iskw("catch")) {
                    Lexer.Tok c = nx();
                    if (pk().t.equals("id") && pk().ln == c.ln && (pk(1).t.equals("nl") || is(pk(1), "op", ";", ","))) n.s = nx().v;
                    n.els = block("end");
                }
                eatkw("end"); return n;
            case "function":
                funcdef(); return new Node("nop");
            default:
                throw err(t);
        }
    }

    private void funcdef() {
        nx();
        Node f = new Node("func"); f.outs = new ArrayList<>(); f.names = new ArrayList<>();
        if (isop("[")) {
            nx();
            while (pk().t.equals("id") || isop(",")) { Lexer.Tok t = nx(); if (t.t.equals("id")) f.outs.add(t.v); }
            eat("]"); eat("=");
        } else if (pk().t.equals("id") && is(pk(1), "op", "=")) { f.outs.add(nx().v); nx(); }
        Lexer.Tok name = nx();
        if (!name.t.equals("id")) throw err(name);
        f.s = name.v;
        if (isop("(")) { nx(); params(f.names); }
        f.body = block("end", "function");
        if (iskw("end")) nx();
        funcs.put(f.s, f);
    }
    private void params(List<String> out) {
        while (!isop(")")) {
            Lexer.Tok t = nx();
            if (t.t.equals("id")) out.add(t.v);
            else if (is(t, "op", "~")) out.add("~");
            else if (!is(t, "op", ",")) throw err(t);
        }
        nx();
    }

    private Node expr() { return bin(0); }
    private Node bin(int lv) {
        if (lv == LEVELS.length) return unary();
        if (LEVELS[lv] == null) return range();
        Node e = bin(lv + 1);
        while (isop(LEVELS[lv])) { String op = nx().v; e = new Node("bin", op, e, bin(lv + 1)); }
        return e;
    }
    private boolean rangeColon() { return isop(":") && !is(pk(1), "op", ")", ",", "]", ";"); }
    private Node range() {
        Node a = bin(6);
        if (!rangeColon()) return a;
        nx(); Node b = bin(6);
        if (rangeColon()) { nx(); return new Node("rng", null, a, b, bin(6)); }
        return new Node("rng", null, a, b);
    }
    private Node unary() {
        if (isop("+", "-", "~")) {
            String op = nx().v;
            if (op.equals("~") && isop(",", "]")) return new Node("tilde");
            return new Node("un", op, unary());
        }
        Node e = postfix();
        while (isop("^", ".^")) { String op = nx().v; e = new Node("bin", op, e, pexp()); }
        return e;
    }
    private Node pexp() {
        if (isop("-", "+", "~")) { String op = nx().v; return new Node("un", op, pexp()); }
        return postfix();
    }
    private Node postfix() {
        Node e = primary();
        while (pk().t.equals("op")) {
            String v = pk().v;
            if (v.equals("(") || v.equals("{")) {
                nx(); Node x = new Node(v.equals("(") ? "idx" : "cidx"); x.a.add(e); x.body = args(v.equals("(") ? ")" : "}"); e = x;
            } else if (v.equals(".") && pk(1).t.equals("id")) { nx(); e = new Node("fld", nx().v, e); }
            else if (v.equals("'") || v.equals(".'")) { nx(); e = new Node("post", v, e); }
            else break;
        }
        return e;
    }
    private List<Node> args(String close) {
        depth++;
        List<Node> a = new ArrayList<>();
        if (isop(close)) { nx(); depth--; return a; }
        while (true) {
            if (isop(":") && is(pk(1), "op", ",", close)) { nx(); a.add(new Node("colon")); }
            else a.add(expr());
            if (!isop(",")) break;
            nx();
        }
        eat(close); depth--;
        return a;
    }
    private Node primary() {
        Lexer.Tok t = pk();
        switch (t.t) {
            case "num": case "imag": { nx(); Node n = new Node(t.t); n.num = Double.parseDouble(t.v); return n; }
            case "str": nx(); return new Node("str", t.v);
            case "id": nx(); return new Node("id", t.v);
            case "kw":
                if (t.v.equals("end") && depth > 0) { nx(); return new Node("end"); }
                throw err(t);
            case "op": break;
            default: throw err(t);
        }
        if (t.v.equals("(")) { nx(); Node e = expr(); eat(")"); return new Node("paren", null, e); }
        if (t.v.equals("[") || t.v.equals("{")) {
            String close = t.v.equals("[") ? "]" : "}";
            nx();
            Node n = new Node(close.equals("]") ? "mat" : "cell"); n.rows = new ArrayList<>();
            List<Node> row = new ArrayList<>();
            while (true) {
                if (isop(close)) { nx(); break; }
                if (pk().t.equals("eof")) throw err(pk());
                if (pk().t.equals("nl") || isop(";")) { nx(); if (!row.isEmpty()) { n.rows.add(row); row = new ArrayList<>(); } continue; }
                if (isop(",")) { nx(); continue; }
                row.add(expr());
            }
            if (!row.isEmpty()) n.rows.add(row);
            return n;
        }
        if (t.v.equals("@")) {
            nx();
            if (isop("(")) {
                nx(); Node n = new Node("anon"); n.names = new ArrayList<>(); params(n.names);
                int i0 = i; n.a.add(expr());
                String src = lx.text.substring(lx.toks.get(i0).pos, lx.toks.get(i - 1).end).trim();
                n.s = "@(" + String.join(",", n.names) + ") " + src;
                return n;
            }
            Lexer.Tok k = nx();
            if (!k.t.equals("id")) throw err(k);
            return new Node("fh", k.v);
        }
        throw err(t);
    }
}
