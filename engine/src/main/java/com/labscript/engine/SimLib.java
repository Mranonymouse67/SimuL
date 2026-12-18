package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.Value;
import com.labscript.engine.plot.Plotter;
import com.labscript.engine.plot.Plotter.PlotArg;
import com.labscript.engine.simulink.SlException;
import com.labscript.engine.simulink.SlModel;
import com.labscript.engine.simulink.SlNum;
import com.labscript.engine.simulink.SlSim;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Simulink builtins: sim, simset, and the model-building API (new_system, load_system, open_system, close_system, bdclose, add_block, delete_block,
 * add_line, delete_line, set_param, get_param). Models are kept per session; scope blocks are drawn as figures numbered from Plotter.SCOPE_BASE.
 */
final class SimLib {
    private final Interp in; private final Builtins b;
    private final Map<String, SlModel> models = new LinkedHashMap<>();
    private final Map<String, Integer> scopeIds = new HashMap<>(); private int nextScope = Plotter.SCOPE_BASE + 1;
    private static final Pattern NUMBER = Pattern.compile("[-+]?(\\d+\\.?\\d*|\\.\\d+)([eE][-+]?\\d+)?");
    SimLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    private interface Body { Value[] run(); }
    private static Value[] guard(Body body) {
        try { return body.run(); } catch (SlException e) { throw new MError(e.getMessage(), e.fn); }
    }
    private static Value[] none() { return new Value[0]; }

    // ================================================================ model registry
    private static String stem(String n) { return n.endsWith(".mdl") ? n.substring(0, n.length() - 4) : n; }
    private SlModel model(String arg, String fn) {
        String nm = stem(arg.trim()); SlModel md = models.get(nm);
        String text = in.fileText(nm + ".mdl");
        if (md != null && (md.source == null || text == null || text.equals(md.source))) return md;
        if (text == null) throw new SlException("Model '" + nm + "' not found.", fn);
        SlModel fresh = SlModel.fromMdl(text, nm);
        models.put(nm, fresh); models.put(fresh.name, fresh);
        return fresh;
    }
    private SlModel modelOfPath(String path, String fn) { List<String> s = SlModel.split(path); return model(s.get(0), fn); }
    private void drop(String name) {
        String nm = stem(name); SlModel md = models.get(nm); if (md == null) return;
        List<String> dead = new ArrayList<>(); for (Map.Entry<String, SlModel> e : models.entrySet()) if (e.getValue() == md) dead.add(e.getKey());
        for (String k : dead) models.remove(k);
    }

    // ================================================================ evaluation of block parameters in the base workspace
    private SlSim.Eval evaluator() {
        return (expr, where) -> {
            String e = expr.trim();
            if (NUMBER.matcher(e).matches()) return SlNum.of(Double.parseDouble(e));
            Value v;
            try { v = in.evalBase(e); } catch (MError err) { throw new SlException("Error evaluating " + where + "\nCaused by: " + err.msg); }
            if (!(v instanceof Mat) || ((Mat) v).isChar()) throw new SlException("Error evaluating " + where + ": the value must be numeric.");
            Mat m = (Mat) v; return new SlNum(m.r, m.c, m.re.clone(), m.im == null ? null : m.im.clone());
        };
    }

    // ================================================================ parameter text
    private static String ptext(Value v) {
        if (isChar(v)) return str(v);
        Mat m = mat(v, "set_param");
        if (m.size() == 1) return num(m.re[0]);
        StringBuilder s = new StringBuilder("[");
        for (int i = 0; i < m.r; i++) { if (i > 0) s.append("; "); for (int j = 0; j < m.c; j++) { if (j > 0) s.append(' '); s.append(num(m.re[j * m.r + i])); } }
        return s.append(']').toString();
    }
    private static String num(double d) { return d == Math.rint(d) && Math.abs(d) < 1e15 ? Long.toString((long) d) : Double.toString(d); }

    // ================================================================ sim options
    private void opt(SlSim.Options o, String key, Value val, SlSim.Eval ev) {
        String k = key.toLowerCase();
        switch (k) {
            case "solver": o.solver = str(val); return;
            case "starttime": case "stoptime": case "reltol": case "abstol": case "maxstep": case "fixedstep": case "initialstep": {
                if (val instanceof Mat && ((Mat) val).size() == 0) return;
                double d = isChar(val) ? (str(val).equals("auto") ? Double.NaN : ev.num(str(val), "sim option '" + key + "'").scalar()) : scalar(val, "sim");
                if (Double.isNaN(d)) return;
                if (k.equals("starttime")) o.start = d; else if (k.equals("stoptime")) o.stop = d; else if (k.equals("reltol")) o.rtol = d; else if (k.equals("abstol")) o.atol = d;
                else if (k.equals("maxstep")) o.maxStep = d; else if (k.equals("fixedstep")) o.fixedStep = d; else o.initialStep = d;
                return;
            }
            default: throw new SlException("Unknown sim option '" + key + "'.");
        }
    }

    // ================================================================ results -> workspace / figures
    private static Mat matrix(double[][] a, int cols) {
        Mat m = new Mat(a.length, cols);
        for (int i = 0; i < a.length; i++) for (int j = 0; j < cols; j++) m.re[j * a.length + i] = a[i][j];
        return m;
    }
    private static int[] keep(int n, int decimation, int maxPoints) {
        List<Integer> idx = new ArrayList<>(); for (int i = 0; i < n; i += Math.max(decimation, 1)) idx.add(i);
        int from = maxPoints > 0 && idx.size() > maxPoints ? idx.size() - maxPoints : 0; int[] o = new int[idx.size() - from];
        for (int i = 0; i < o.length; i++) o[i] = idx.get(from + i);
        return o;
    }
    private static String parm(SlSim.Rec r, String key) { String v = r.p.get(key); return v != null ? v : SlModel.def(r.type, key); }

    private void saveVar(SlSim.Rec r, SlSim.Result res, SlSim.Eval ev, Map<String, Value> vars) {
        String name, fmt; int dec = 1, max = 0; boolean scope = r.type.equals("Scope");
        if (scope) {
            if (!"on".equals(parm(r, "SaveToWorkspace"))) return;
            name = parm(r, "SaveName"); fmt = parm(r, "DataFormat");
        } else {
            name = parm(r, "VariableName"); fmt = parm(r, "SaveFormat");
            dec = (int) ev.num(parm(r, "Decimation"), "'" + r.path + "' parameter 'Decimation'").scalar();
            String mp = parm(r, "MaxDataPoints"); max = mp.equals("inf") ? 0 : (int) ev.num(mp, "'" + r.path + "' parameter 'MaxDataPoints'").scalar();
        }
        int[] ix = keep(res.t.length, dec, max); int w = 0; for (int x : r.width) w += x;
        double[] t = new double[ix.length]; double[][] y = new double[ix.length][w];
        for (int i = 0; i < ix.length; i++) { t[i] = res.t[ix[i]]; int c = 0; for (int k = 0; k < r.nin; k++) for (double v : r.v[k][ix[i]]) y[i][c++] = v; }
        String f = fmt.replace(" ", "");
        if (f.equals("Array")) {
            if (scope) { double[][] a = new double[ix.length][w + 1]; for (int i = 0; i < ix.length; i++) { a[i][0] = t[i]; System.arraycopy(y[i], 0, a[i], 1, w); } vars.put(name, matrix(a, w + 1)); }
            else vars.put(name, matrix(y, w));
        } else if (f.equals("Structure") || f.equals("StructureWithTime")) {
            if (r.nin != 1) throw new SlException("Saving the data of a block with several inputs as a structure is not supported (" + r.path + ").");
            Struct s = new Struct(); s.f.put("time", f.equals("Structure") ? Mat.empty() : col(t));
            Struct sig = new Struct(); sig.f.put("values", matrix(y, w)); sig.f.put("dimensions", Mat.of(w)); sig.f.put("label", Mat.str("")); s.f.put("signals", sig); s.f.put("blockName", Mat.str(r.path));
            vars.put(name, s);
        } else throw new SlException("Save format '" + fmt + "' of '" + r.path + "' is not supported (use Array or Structure).");
    }

    private void drawScopes(SlSim.Result res) {
        Integer prev = in.plot.cur;
        for (SlSim.Rec r : res.recs) {
            if (!r.type.equals("Scope")) continue;
            Integer id = scopeIds.get(r.path); if (id == null) { id = nextScope++; scopeIds.put(r.path, id); }
            Plotter.Fig fig = in.plot.newFig(id); fig.name = r.path; in.plot.clf();
            int n = res.t.length; double[][] tc = new double[n][1]; for (int i = 0; i < n; i++) tc[i][0] = res.t[i];
            for (int k = 0; k < r.nin; k++) {
                in.plot.subplot(r.nin, 1, k + 1);
                double[][] y = new double[n][r.width[k]]; for (int i = 0; i < n; i++) System.arraycopy(r.v[k][i], 0, y[i], 0, r.width[k]);
                in.plot.plot(new ArrayList<>(Arrays.asList(PlotArg.num(tc), PlotArg.num(y))), "linear", "linear");
                in.plot.grid("on"); if (k == 0) in.plot.title(r.path);
            }
        }
        in.plot.cur = prev;
    }

    private Value[] deliver(SlModel md, SlSim.Result res, SlSim.Eval ev, int nargout) {
        drawScopes(res);
        Map<String, Value> vars = new LinkedHashMap<>(); for (SlSim.Rec r : res.recs) saveVar(r, res, ev, vars);
        int nx = res.x.length == 0 ? 0 : res.x[0].length, ny = res.y.length == 0 ? 0 : res.y[0].length;
        Mat T = col(res.t), X = matrix(res.x, nx), Y = matrix(res.y, ny);
        Map<String, Value> named = new LinkedHashMap<>();
        if ("on".equals(md.cfgGet("SaveTime"))) named.put(md.cfgGet("TimeSaveName"), T);
        if ("on".equals(md.cfgGet("SaveState"))) named.put(md.cfgGet("StateSaveName"), X);
        if ("on".equals(md.cfgGet("SaveOutput")) && ny > 0) named.put(md.cfgGet("OutputSaveName"), Y);
        if (nargout == 1) {
            Struct s = new Struct(); s.f.putAll(named); s.f.putAll(vars); return new Value[]{s};
        }
        in.base.v.putAll(vars);
        if (nargout == 0) { in.base.v.putAll(named); return none(); }
        List<Value> o = new ArrayList<>(Arrays.asList(T, X, Y)); return o.subList(0, Math.min(nargout, 3)).toArray(new Value[0]);
    }

    // ================================================================ install
    void install() {
        b.put("simset", (a, n) -> guard(() -> {
            Struct s = new Struct(); int k = 0;
            if (a.length > 0 && a[0] instanceof Struct) { s.f.putAll(((Struct) a[0]).f); k = 1; }
            for (; k + 1 < a.length; k += 2) s.f.put(str(a[k]), a[k + 1]);
            return new Value[]{s};
        }));
        b.put("sim", (a, n) -> guard(() -> {
            need(a, 1, "sim"); SlModel md = model(str(a[0]), "sim"); SlSim.Options o = new SlSim.Options(); SlSim.Eval ev = evaluator();
            if (a.length > 1 && isChar(a[1])) { for (int k = 1; k + 1 < a.length; k += 2) opt(o, str(a[k]), a[k + 1], ev); }
            else {
                if (a.length > 1 && a[1].size() > 0) {
                    double[] ts = vec(a[1], "sim");
                    if (ts.length == 1) o.stop = ts[0]; else { o.start = ts[0]; o.stop = ts[ts.length - 1]; }
                }
                if (a.length > 2 && a[2] instanceof Struct) for (Map.Entry<String, Value> e : ((Struct) a[2]).f.entrySet()) opt(o, e.getKey(), e.getValue(), ev);
                if (a.length > 3 && a[3].size() > 0) throw new SlException("External input (the 'ut' argument) is not supported in this build.");
            }
            SlSim.Result res = SlSim.run(md, o, ev);
            return deliver(md, res, ev, n);
        }));
        b.put("new_system", (a, n) -> guard(() -> {
            need(a, 1, "new_system"); String nm = str(a[0]);
            if (!nm.matches("[A-Za-z]\\w*")) throw new SlException("Invalid model name '" + nm + "'.", "new_system");
            if (models.containsKey(nm)) throw new SlException("A model named '" + nm + "' already exists.", "new_system");
            models.put(nm, new SlModel(nm)); return n > 0 ? new Value[]{Mat.str(nm)} : none();
        }));
        b.put("load_system", (a, n) -> guard(() -> { need(a, 1, "load_system"); model(str(a[0]), "load_system"); return none(); }));
        b.put("open_system", (a, n) -> guard(() -> { need(a, 1, "open_system"); modelOfPath(str(a[0]), "open_system"); return none(); }));   // no diagram window yet: loads the model
        Fn closer = (a, n) -> guard(() -> {
            if (a.length == 0) return none();
            String s = str(a[0]);
            if (s.equals("all")) models.clear(); else drop(SlModel.split(s).get(0));
            return none();
        });
        b.put("close_system", closer::call); b.put("bdclose", closer::call);
        b.put("add_block", (a, n) -> guard(() -> {
            need(a, 2, "add_block"); String dest = str(a[1]); SlModel md = modelOfPath(dest, "add_block"); Map<String, String> p = new LinkedHashMap<>();
            for (int k = 2; k + 1 < a.length; k += 2) p.put(str(a[k]), ptext(a[k + 1]));
            md.addBlock(str(a[0]), dest, p); return n > 0 ? new Value[]{Mat.of(1)} : none();
        }));
        b.put("delete_block", (a, n) -> guard(() -> { need(a, 1, "delete_block"); String p = str(a[0]); modelOfPath(p, "delete_block").deleteBlock(p); return none(); }));
        b.put("add_line", (a, n) -> guard(() -> {
            need(a, 3, "add_line"); String sys = str(a[0]); modelOfPath(sys, "add_line").addLine(sys, str(a[1]), str(a[2])); return n > 0 ? new Value[]{Mat.of(1)} : none();
        }));
        b.put("delete_line", (a, n) -> guard(() -> {
            need(a, 3, "delete_line"); String sys = str(a[0]); modelOfPath(sys, "delete_line").deleteLine(sys, str(a[1]), str(a[2])); return none();
        }));
        b.put("set_param", (a, n) -> guard(() -> {
            need(a, 3, "set_param"); String p = str(a[0]); SlModel md = modelOfPath(p, "set_param");
            for (int k = 1; k + 1 < a.length; k += 2) md.setParam(p, str(a[k]), ptext(a[k + 1]));
            return none();
        }));
        b.put("get_param", (a, n) -> guard(() -> {
            need(a, 2, "get_param"); String p = str(a[0]); return new Value[]{Mat.str(modelOfPath(p, "get_param").getParam(p, str(a[1])))};
        }));
    }
    private interface Fn extends Builtins.Fn { }
}
