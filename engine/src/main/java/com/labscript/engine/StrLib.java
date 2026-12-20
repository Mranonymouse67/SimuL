package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.Value;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** String additions: regexp, regexpi, type. Registered into Builtins by install(). */
final class StrLib {
    private final Interp in; private final Builtins b;
    StrLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    private static final String[] ORDER = {"start", "end", "tokenExtents", "match", "tokens", "names", "split"};

    void install() {
        b.put("regexp", (a, n) -> regexp(a, n, "regexp", 0));
        b.put("regexpi", (a, n) -> regexp(a, n, "regexpi", Pattern.CASE_INSENSITIVE));
        b.put("type", (a, n) -> {
            need(a, 1, "type"); String name = str(a[0]); String src = in.files.get(name.endsWith(".m") ? name : name + ".m");
            if (src == null) throw new MError("File '" + name + "' not found.", "type");
            in.write(src.endsWith("\n") ? src : src + "\n"); return new Value[0];
        });
    }

    private static Value strOrEmpty(String s) { return s == null ? Mat.str("") : Mat.str(s); }

    private Value[] regexp(Value[] a, int nargout, String fn, int flags) {
        need(a, 2, fn);
        if (a[0] instanceof CellA) throw new MError("Cell array input is not supported in this build.", fn);
        String s = str(a[0]), expr = str(a[1]); boolean once = false; List<String> sel = new ArrayList<>();
        for (int i = 2; i < a.length; i++) {
            String o = str(a[i]);
            switch (o) {
                case "once": once = true; break;
                case "ignorecase": flags |= Pattern.CASE_INSENSITIVE; break;
                case "matchcase": flags &= ~Pattern.CASE_INSENSITIVE; break;
                case "dotexceptnewline": flags &= ~Pattern.DOTALL; break;
                case "dotall": flags |= Pattern.DOTALL; break;
                case "lineanchors": flags |= Pattern.MULTILINE; break;
                case "stringanchors": flags &= ~Pattern.MULTILINE; break;
                case "start": case "end": case "tokenExtents": case "match": case "tokens": case "names": case "split": sel.add(o); break;
                default: throw new MError("Unknown option: " + o + ".", fn);
            }
        }
        Pattern p;
        try { p = Pattern.compile(expr, flags | Pattern.DOTALL); }
        catch (IllegalArgumentException e) { throw new MError("Invalid regular expression: " + expr, fn); }
        List<String> names = new ArrayList<>();
        Matcher nm = Pattern.compile("\\(\\?<([A-Za-z][A-Za-z0-9]*)>").matcher(expr);
        while (nm.find()) names.add(nm.group(1));

        List<int[]> spans = new ArrayList<>(); List<String[]> toks = new ArrayList<>(); List<int[][]> exts = new ArrayList<>(); Struct nameSt = new Struct();
        Matcher m = p.matcher(s); int gc = m.groupCount();
        for (String nmv : names) nameSt.f.put(nmv, Mat.str(""));
        boolean firstDone = false;
        while (m.find()) {
            spans.add(new int[]{m.start(), m.end()});
            int k = Math.max(gc, 1); String[] t = new String[k]; int[][] e = new int[k][2];
            if (gc == 0) { t[0] = m.group(); e[0] = new int[]{m.start() + 1, m.end()}; }
            else for (int g = 1; g <= gc; g++) {
                t[g - 1] = m.group(g) == null ? "" : m.group(g);
                e[g - 1] = m.group(g) == null ? new int[]{0, -1} : new int[]{m.start(g) + 1, m.end(g)};
            }
            toks.add(t); exts.add(e);
            if (!firstDone) { for (String nmv : names) { String gv = m.group(nmv); nameSt.f.put(nmv, Mat.str(gv == null ? "" : gv)); } firstDone = true; }
            if (once) break;
            if (m.end() == m.start()) { if (m.end() >= s.length()) break; m.region(m.end() + 1, s.length()); }
        }
        int cnt = spans.size();
        // start / end
        Value start, end, te, match, tokens, split;
        if (once) {
            start = cnt == 0 ? Mat.empty() : num(spans.get(0)[0] + 1); end = cnt == 0 ? Mat.empty() : num(spans.get(0)[1]);
            match = cnt == 0 ? Mat.empty() : Mat.str(s.substring(spans.get(0)[0], spans.get(0)[1]));
            if (cnt == 0) { tokens = Mat.empty(); te = Mat.empty(); }
            else {
                String[] t = toks.get(0); CellA c = new CellA(1, t.length); for (int i = 0; i < t.length; i++) c.v[i] = Mat.str(t[i]); tokens = c;
                int[][] e = exts.get(0); Mat tm = new Mat(e.length, 2); for (int i = 0; i < e.length; i++) { tm.re[i] = e[i][0]; tm.re[e.length + i] = e[i][1]; } te = tm;
            }
        } else {
            Mat st = new Mat(1, cnt), en = new Mat(1, cnt); CellA mc = new CellA(1, cnt), tc = new CellA(1, cnt), ec = new CellA(1, cnt);
            for (int i = 0; i < cnt; i++) {
                st.re[i] = spans.get(i)[0] + 1; en.re[i] = spans.get(i)[1]; mc.v[i] = Mat.str(s.substring(spans.get(i)[0], spans.get(i)[1]));
                String[] t = toks.get(i); CellA c = new CellA(1, t.length); for (int j = 0; j < t.length; j++) c.v[j] = Mat.str(t[j]); tc.v[i] = c;
                int[][] e = exts.get(i); Mat tm = new Mat(e.length, 2); for (int j = 0; j < e.length; j++) { tm.re[j] = e[j][0]; tm.re[e.length + j] = e[j][1]; } ec.v[i] = tm;
            }
            start = st; end = en; match = mc; tokens = tc; te = ec;
        }
        CellA sp = new CellA(1, cnt + 1); int prev = 0;
        for (int i = 0; i < cnt; i++) { sp.v[i] = Mat.str(s.substring(prev, spans.get(i)[0])); prev = spans.get(i)[1]; }
        sp.v[cnt] = Mat.str(s.substring(prev)); split = sp;
        Value[] all = {start, end, te, match, tokens, nameSt, split};
        List<Value> out = new ArrayList<>();
        for (String o : sel) for (int i = 0; i < ORDER.length; i++) if (ORDER[i].equals(o)) out.add(all[i]);
        for (int i = 0; i < ORDER.length; i++) if (!sel.contains(ORDER[i])) out.add(all[i]);
        return out.toArray(new Value[0]);
    }
}
