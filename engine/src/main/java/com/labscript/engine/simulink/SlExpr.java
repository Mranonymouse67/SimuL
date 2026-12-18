package com.labscript.engine.simulink;

import java.util.function.Function;

/**
 * Expression evaluator for the Fcn block: numbers, {@code u}, {@code u(k)}, + - * / ^, comparisons, parentheses, the usual elementary
 * functions, and workspace constants (resolved once, when the expression is compiled).
 */
public final class SlExpr {
    private interface Node { double ev(double[] u); }
    private final Node root;
    private SlExpr(Node n) { root = n; }
    public double eval(double[] u) { return root.ev(u); }

    /** @param vars looks up a workspace variable by name; returns null when undefined */
    public static SlExpr compile(String text, Function<String, Double> vars) {
        P p = new P(text, vars); Node n = p.cmp(); p.ws();
        if (p.i < text.length()) throw new SlException("Fcn expression: unexpected '" + text.charAt(p.i) + "' in '" + text + "'.", "sim");
        return new SlExpr(n);
    }

    private static final class P {
        final String s; int i; final Function<String, Double> vars;
        P(String s, Function<String, Double> vars) { this.s = s; this.vars = vars; }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        boolean eat(String t) { ws(); if (s.startsWith(t, i)) { i += t.length(); return true; } return false; }
        SlException err(String m) { return new SlException("Fcn expression '" + s + "': " + m, "sim"); }

        Node cmp() {
            Node a = add();
            while (true) {
                final Node l = a;
                if (eat("<=")) { final Node r = add(); a = u -> l.ev(u) <= r.ev(u) ? 1 : 0; }
                else if (eat(">=")) { final Node r = add(); a = u -> l.ev(u) >= r.ev(u) ? 1 : 0; }
                else if (eat("==")) { final Node r = add(); a = u -> l.ev(u) == r.ev(u) ? 1 : 0; }
                else if (eat("~=")) { final Node r = add(); a = u -> l.ev(u) != r.ev(u) ? 1 : 0; }
                else if (eat("<")) { final Node r = add(); a = u -> l.ev(u) < r.ev(u) ? 1 : 0; }
                else if (eat(">")) { final Node r = add(); a = u -> l.ev(u) > r.ev(u) ? 1 : 0; }
                else return a;
            }
        }
        Node add() {
            Node a = mul();
            while (true) {
                final Node l = a;
                if (eat("+")) { final Node r = mul(); a = u -> l.ev(u) + r.ev(u); }
                else if (eat("-")) { final Node r = mul(); a = u -> l.ev(u) - r.ev(u); }
                else return a;
            }
        }
        Node mul() {
            Node a = unary();
            while (true) {
                final Node l = a;
                if (eat("*")) { final Node r = unary(); a = u -> l.ev(u) * r.ev(u); }
                else if (eat("/")) { final Node r = unary(); a = u -> l.ev(u) / r.ev(u); }
                else return a;
            }
        }
        Node unary() {
            if (eat("-")) { final Node a = unary(); return u -> -a.ev(u); }
            if (eat("+")) return unary();
            if (eat("~")) { final Node a = unary(); return u -> a.ev(u) == 0 ? 1 : 0; }
            return pow();
        }
        Node pow() {
            Node a = atom();
            while (eat("^")) {
                final Node l = a; final Node r = eat("-") ? negate(atom()) : atom();
                a = u -> Math.pow(l.ev(u), r.ev(u));
            }
            return a;
        }
        Node negate(final Node n) { return u -> -n.ev(u); }
        Node atom() {
            ws();
            if (i >= s.length()) throw err("unexpected end.");
            char c = s.charAt(i);
            if (c == '(') { i++; Node n = cmp(); if (!eat(")")) throw err("missing ')'."); return n; }
            if (Character.isDigit(c) || c == '.') {
                int st = i; while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) i++;
                if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                    int k = i + 1; if (k < s.length() && (s.charAt(k) == '+' || s.charAt(k) == '-')) k++;
                    if (k < s.length() && Character.isDigit(s.charAt(k))) { i = k; while (i < s.length() && Character.isDigit(s.charAt(i))) i++; }
                }
                final double v = Double.parseDouble(s.substring(st, i)); return u -> v;
            }
            if (Character.isLetter(c) || c == '_') {
                int st = i; while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_')) i++;
                String id = s.substring(st, i);
                if (id.equals("u")) {
                    ws();
                    if (i < s.length() && s.charAt(i) == '(') {
                        i++; ws(); int a = i; while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
                        if (a == i) throw err("u(...) needs a constant index.");
                        final int k = Integer.parseInt(s.substring(a, i)) - 1; if (!eat(")")) throw err("missing ')'.");
                        return u -> k < u.length ? u[k] : 0;
                    }
                    return u -> u.length > 0 ? u[0] : 0;
                }
                ws();
                if (i < s.length() && s.charAt(i) == '(') {
                    i++; java.util.List<Node> args = new java.util.ArrayList<>();
                    if (!eat(")")) { do args.add(cmp()); while (eat(",")); if (!eat(")")) throw err("missing ')'."); }
                    return call(id, args);
                }
                switch (id) {
                    case "pi": return u -> Math.PI;
                    case "eps": return u -> Math.ulp(1.0);
                    case "inf": case "Inf": return u -> Double.POSITIVE_INFINITY;
                    case "NaN": case "nan": return u -> Double.NaN;
                    default:
                        Double v = vars.apply(id);
                        if (v == null) throw err("undefined function or variable '" + id + "'.");
                        final double d = v; return u -> d;
                }
            }
            throw err("unexpected '" + c + "'.");
        }
        Node call(String f, java.util.List<Node> a) {
            int n = a.size();
            switch (f) {
                case "atan2": case "min": case "max": case "mod": case "rem": case "hypot": case "power":
                    if (n != 2) throw err(f + " needs two arguments.");
                    final Node x = a.get(0), y = a.get(1);
                    switch (f) {
                        case "atan2": return u -> Math.atan2(x.ev(u), y.ev(u));
                        case "min": return u -> Math.min(x.ev(u), y.ev(u));
                        case "max": return u -> Math.max(x.ev(u), y.ev(u));
                        case "hypot": return u -> Math.hypot(x.ev(u), y.ev(u));
                        case "power": return u -> Math.pow(x.ev(u), y.ev(u));
                        case "rem": return u -> { double p = x.ev(u), q = y.ev(u); return q == 0 ? p : p % q; };
                        default: return u -> { double p = x.ev(u), q = y.ev(u); if (q == 0) return p; double r = p - Math.floor(p / q) * q; return r; };
                    }
                default: break;
            }
            if (n != 1) throw err("function '" + f + "' needs one argument.");
            final Node x = a.get(0);
            switch (f) {
                case "sin": return u -> Math.sin(x.ev(u));
                case "cos": return u -> Math.cos(x.ev(u));
                case "tan": return u -> Math.tan(x.ev(u));
                case "asin": return u -> Math.asin(x.ev(u));
                case "acos": return u -> Math.acos(x.ev(u));
                case "atan": return u -> Math.atan(x.ev(u));
                case "sinh": return u -> Math.sinh(x.ev(u));
                case "cosh": return u -> Math.cosh(x.ev(u));
                case "tanh": return u -> Math.tanh(x.ev(u));
                case "exp": return u -> Math.exp(x.ev(u));
                case "log": return u -> Math.log(x.ev(u));
                case "log10": return u -> Math.log10(x.ev(u));
                case "sqrt": return u -> Math.sqrt(x.ev(u));
                case "abs": return u -> Math.abs(x.ev(u));
                case "sign": return u -> Math.signum(x.ev(u));
                case "floor": return u -> Math.floor(x.ev(u));
                case "ceil": return u -> Math.ceil(x.ev(u));
                case "round": return u -> { double v = x.ev(u); return v < 0 ? -Math.floor(-v + 0.5) : Math.floor(v + 0.5); };
                case "fix": return u -> { double v = x.ev(u); return v < 0 ? Math.ceil(v) : Math.floor(v); };
                default: throw err("unsupported function '" + f + "'.");
            }
        }
    }
}
