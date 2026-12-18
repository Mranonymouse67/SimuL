package com.labscript.engine.render;

import java.util.ArrayList;
import java.util.List;

/** Splits label text into runs for the TeX subset used by MATLAB labels: ^{..} ^x _{..} _x and \greek names. */
public final class RichText {
    private RichText() {}
    public static final class Run { public final String text; public final int level; Run(String t, int l) { text = t; level = l; } }

    private static final String[][] GREEK = {{"alpha", "\u03b1"}, {"beta", "\u03b2"}, {"gamma", "\u03b3"}, {"delta", "\u03b4"}, {"epsilon", "\u03b5"}, {"zeta", "\u03b6"}, {"eta", "\u03b7"}, {"theta", "\u03b8"},
        {"lambda", "\u03bb"}, {"mu", "\u03bc"}, {"pi", "\u03c0"}, {"rho", "\u03c1"}, {"sigma", "\u03c3"}, {"tau", "\u03c4"}, {"phi", "\u03c6"}, {"omega", "\u03c9"}, {"Omega", "\u03a9"},
        {"Delta", "\u0394"}, {"Sigma", "\u03a3"}, {"Phi", "\u03a6"}, {"infty", "\u221e"}, {"pm", "\u00b1"}, {"times", "\u00d7"}, {"circ", "\u00b0"}, {"leq", "\u2264"}, {"geq", "\u2265"}};

    public static List<Run> parse(String s) {
        List<Run> out = new ArrayList<>(); StringBuilder cur = new StringBuilder(); int i = 0, n = s.length();
        while (i < n) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < n) {
                int j = i + 1; while (j < n && Character.isLetter(s.charAt(j))) j++;
                String name = s.substring(i + 1, j), rep = null; for (String[] g : GREEK) if (g[0].equals(name)) rep = g[1];
                if (rep != null) { cur.append(rep); i = j; continue; }
                if (j == i + 1) { cur.append(s.charAt(i + 1)); i += 2; continue; }
                cur.append(s, i, j); i = j; continue;
            }
            if ((c == '^' || c == '_') && i + 1 < n) {
                if (cur.length() > 0) { out.add(new Run(cur.toString(), 0)); cur.setLength(0); }
                int level = c == '^' ? 1 : -1, j = i + 1; String body;
                if (s.charAt(j) == '{') { int e = s.indexOf('}', j); if (e < 0) e = n; body = s.substring(j + 1, e); i = Math.min(n, e + 1); }
                else { body = s.substring(j, j + 1); i = j + 1; }
                for (Run r : parse(body)) out.add(new Run(r.text, level)); continue;
            }
            cur.append(c); i++;
        }
        if (cur.length() > 0) out.add(new Run(cur.toString(), 0));
        return out;
    }
    /** Text with the markup removed (for width estimates and accessibility). */
    public static String plain(String s) { StringBuilder b = new StringBuilder(); for (Run r : parse(s)) b.append(r.text); return b.toString(); }
}
