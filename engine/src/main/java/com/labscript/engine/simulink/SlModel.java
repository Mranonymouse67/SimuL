package com.labscript.engine.simulink;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A block diagram: blocks (with string parameters, exactly as Simulink stores them), signal lines, and model configuration.
 * Built either from a .mdl file ({@link #fromMdl}) or by the script API ({@link #addBlock}, {@link #addLine}, ...).
 */
public final class SlModel {
    public static final class Block {
        public final String name; public String type; public final Map<String, String> p = new LinkedHashMap<>(); public Sys sub;
        Block(String name, String type) { this.name = name; this.type = type; }
    }
    public static final class Link {
        public final String src, dst; public final int sp, dp;
        Link(String src, int sp, String dst, int dp) { this.src = src; this.sp = sp; this.dst = dst; this.dp = dp; }
    }
    public static final class Sys {
        public final LinkedHashMap<String, Block> blocks = new LinkedHashMap<>(); public final List<Link> links = new ArrayList<>();
    }

    public final String name; public final Map<String, String> cfg = new LinkedHashMap<>(); public final Sys root = new Sys();
    /** The file text this model was loaded from (null for models built by script); used to notice edits. */
    public String source;

    public SlModel(String name) { this.name = name; }

    // ------------------------------------------------------------ library names -> BlockType
    private static final Map<String, String> LIB = new HashMap<>();
    private static final Map<String, String> LIB_INPUTS = new HashMap<>();
    static {
        String[][] t = {{"Step", "Step"}, {"Constant", "Constant"}, {"Sine Wave", "Sin"}, {"Clock", "Clock"}, {"Ramp", "Ramp"}, {"Sum", "Sum"}, {"Add", "Sum"}, {"Subtract", "Sum"},
            {"Gain", "Gain"}, {"Product", "Product"}, {"Integrator", "Integrator"}, {"Transfer Fcn", "TransferFcn"}, {"Zero-Pole", "ZeroPole"},
            {"State-Space", "StateSpace"}, {"Saturation", "Saturation"}, {"Dead Zone", "DeadZone"}, {"Abs", "Abs"}, {"Sign", "Sign"}, {"Math Function", "Math"},
            {"Trigonometric Function", "Trigonometry"}, {"Fcn", "Fcn"}, {"Switch", "Switch"}, {"Mux", "Mux"}, {"Demux", "Demux"}, {"Scope", "Scope"}, {"To Workspace", "ToWorkspace"},
            {"In1", "Inport"}, {"Out1", "Outport"}, {"Subsystem", "SubSystem"}, {"Goto", "Goto"}, {"From", "From"}, {"Terminator", "Terminator"}, {"Ground", "Ground"}, {"Display", "Display"}, {"Derivative", "Derivative"}, {"PID Controller", "PID"}};
        for (String[] e : t) LIB.put(e[0], e[1]);
        LIB_INPUTS.put("Add", "++"); LIB_INPUTS.put("Subtract", "+-");
    }
    public static boolean supported(String type) { return LIB.containsValue(type); }
    /** Library display name ('Transfer Fcn') or BlockType ('TransferFcn') to BlockType; null if unknown. */
    public static String typeOf(String lib) { String t = LIB.get(lib); return t != null ? t : (LIB.containsValue(lib) ? lib : null); }

    // ------------------------------------------------------------ defaults (a .mdl file omits parameters left at their default)
    private static final Map<String, String> DEF = new HashMap<>();
    private static void d(String type, String... kv) { for (int i = 0; i < kv.length; i += 2) DEF.put(type + "." + kv[i], kv[i + 1]); }
    static {
        d("Step", "Time", "1", "Before", "0", "After", "1");
        d("Constant", "Value", "1");
        d("Sin", "Amplitude", "1", "Bias", "0", "Frequency", "1", "Phase", "0", "SineType", "Time based");
        d("Ramp", "Slope", "1", "Start", "0", "X0", "0");
        d("Sum", "Inputs", "|++");
        d("Product", "Inputs", "2");
        d("Gain", "Gain", "1", "Multiplication", "Element-wise(K.*u)");
        d("Integrator", "InitialCondition", "0", "LimitOutput", "off", "UpperSaturationLimit", "inf", "LowerSaturationLimit", "-inf", "ExternalReset", "none", "InitialConditionSource", "internal");
        d("TransferFcn", "Numerator", "[1]", "Denominator", "[1 1]");
        d("ZeroPole", "Zeros", "[1]", "Poles", "[0 -1]", "Gain", "[1]");
        d("StateSpace", "A", "1", "B", "1", "C", "1", "D", "1", "X0", "0");
        d("Saturation", "UpperLimit", "0.5", "LowerLimit", "-0.5");
        d("DeadZone", "LowerValue", "-0.5", "UpperValue", "0.5");
        d("Math", "Operator", "exp");
        d("Trigonometry", "Operator", "sin");
        d("Fcn", "Expr", "sin(u(1))");
        d("Switch", "Criteria", "u2 >= Threshold", "Threshold", "0");
        d("Mux", "Inputs", "4");
        d("Demux", "Outputs", "4");
        d("Scope", "NumInputPorts", "1", "SaveToWorkspace", "off", "SaveName", "ScopeData", "DataFormat", "StructureWithTime");
        d("ToWorkspace", "VariableName", "simout", "MaxDataPoints", "1000", "Decimation", "1", "SaveFormat", "Structure");
        d("Goto", "GotoTag", "A"); d("From", "GotoTag", "A");
        d("PID", "Controller", "PID", "P", "1", "I", "1", "D", "0", "N", "100", "InitialConditionForIntegrator", "0", "InitialConditionForFilter", "0", "TimeDomain", "Continuous-time");
    }
    public static String def(String type, String key) { return DEF.get(type + "." + key); }
    private static final Map<String, String> CFGDEF = new HashMap<>();
    static {
        String[] kv = {"StartTime", "0.0", "StopTime", "10.0", "Solver", "ode45", "RelTol", "1e-3", "AbsTol", "auto", "MaxStep", "auto", "MinStep", "auto", "InitialStep", "auto", "FixedStep", "auto",
            "SaveTime", "on", "TimeSaveName", "tout", "SaveState", "off", "StateSaveName", "xout", "SaveOutput", "on", "OutputSaveName", "yout"};
        for (int i = 0; i < kv.length; i += 2) CFGDEF.put(kv[i], kv[i + 1]);
    }
    public String cfgGet(String k) { String v = cfg.get(k); return v != null ? v : CFGDEF.get(k); }

    // ------------------------------------------------------------ .mdl import
    public static SlModel fromMdl(String text, String fallbackName) {
        MdlNode root = MdlParser.parse(text);
        MdlNode m = root.first("Model"); if (m == null) m = root.first("Library");
        if (m == null) throw new SlException("The file is not a Simulink model (no 'Model' section).", "load_system");
        SlModel md = new SlModel(m.get("Name", fallbackName));
        md.source = text;
        md.cfg.putAll(m.props);
        configs(m, md.cfg);
        MdlNode sys = m.first("System");
        if (sys == null) throw new SlException("The model file has no 'System' section.", "load_system");
        system(sys, md.root);
        return md;
    }

    private static void configs(MdlNode n, Map<String, String> out) {
        for (MdlNode k : n.kids) {
            if (k.name.equals("System")) continue;
            if (k.name.startsWith("Simulink.") && k.name.endsWith("CC")) out.putAll(k.props);
            configs(k, out);
        }
    }
    private static void system(MdlNode sys, Sys out) {
        for (MdlNode b : sys.all("Block")) {
            String type = b.get("BlockType", ""), nm = b.get("Name", "");
            if (nm.isEmpty()) throw new SlException("A block in the model file has no name.", "load_system");
            // A block linked from the Simulink library is stored as BlockType Reference (or a SubSystem) with a SourceBlock such as
            // "simulink/Continuous/PID Controller"; its mask values are stored as ordinary parameters. Treat it as the library block.
            String srcLib = b.get("SourceBlock", ""); boolean linked = false;
            if (!srcLib.isEmpty() && (type.equals("Reference") || type.equals("SubSystem"))) {
                List<String> sl = split(srcLib); String lt = typeOf(sl.get(sl.size() - 1));
                if (lt != null && !lt.equals("SubSystem")) { type = lt; linked = true; }
            }
            Block blk = new Block(nm, type);
            for (Map.Entry<String, String> e : b.props.entrySet()) if (!e.getKey().equals("BlockType") && !e.getKey().equals("Name")) blk.p.put(e.getKey(), e.getValue());
            MdlNode inner = b.first("System");
            if (type.equals("SubSystem") && inner != null && !linked) { blk.sub = new Sys(); system(inner, blk.sub); }
            out.blocks.put(nm, blk);
        }
        for (MdlNode l : sys.all("Line")) branch(l, l.get("SrcBlock"), l.get("SrcPort"), out);
    }
    private static void branch(MdlNode n, String src, String sp, Sys out) {
        if (n.get("DstBlock") != null) out.links.add(new Link(src, port(sp), n.get("DstBlock"), port(n.get("DstPort"))));
        for (MdlNode b : n.all("Branch")) branch(b, src, sp, out);
    }
    private static int port(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (RuntimeException e) { throw new SlException("Unsupported port '" + s + "' (only numbered signal ports are supported).", "load_system"); }
    }

    // ------------------------------------------------------------ script API
    /** Splits 'model/Sub/Block'; '//' stands for a literal slash inside a name. */
    public static List<String> split(String path) {
        List<String> o = new ArrayList<>(); StringBuilder b = new StringBuilder();
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '/') { if (i + 1 < path.length() && path.charAt(i + 1) == '/') { b.append('/'); i++; } else { o.add(b.toString()); b.setLength(0); } }
            else b.append(c);
        }
        o.add(b.toString()); return o;
    }
    private Sys sysAt(List<String> segs, int n, String fn) {
        if (segs.isEmpty() || !segs.get(0).equals(name)) throw new SlException("System '" + String.join("/", segs) + "' not found.", fn);
        Sys s = root;
        for (int i = 1; i < n; i++) {
            Block b = s.blocks.get(segs.get(i));
            if (b == null || b.sub == null) throw new SlException("System '" + String.join("/", segs.subList(0, i + 1)) + "' not found.", fn);
            s = b.sub;
        }
        return s;
    }
    private Block blockAt(String path, String fn) {
        List<String> segs = split(path); Sys s = sysAt(segs, segs.size() - 1, fn); Block b = s.blocks.get(segs.get(segs.size() - 1));
        if (b == null) throw new SlException("Block '" + path + "' not found.", fn);
        return b;
    }
    public boolean hasBlock(String path) { try { blockAt(path, "get_param"); return true; } catch (SlException e) { return false; } }

    public void addBlock(String lib, String dest, Map<String, String> params) {
        List<String> segs = split(dest); if (segs.size() < 2) throw new SlException("Invalid block path '" + dest + "'.", "add_block");
        Sys s = sysAt(segs, segs.size() - 1, "add_block"); String nm = segs.get(segs.size() - 1);
        if (s.blocks.containsKey(nm)) throw new SlException("Block '" + dest + "' already exists.", "add_block");
        List<String> ls = split(lib); String last = ls.get(ls.size() - 1), type = typeOf(last);
        if (type == null) throw new SlException("Block '" + lib + "' is not supported by this build.", "add_block");
        Block b = new Block(nm, type);
        if (LIB_INPUTS.containsKey(last)) b.p.put("Inputs", LIB_INPUTS.get(last));
        if (type.equals("SubSystem")) {
            b.sub = new Sys();
            if (ls.size() > 1 && ls.get(0).equals("simulink")) {   // the library Subsystem comes with In1 -> Out1
                b.sub.blocks.put("In1", new Block("In1", "Inport")); b.sub.blocks.put("Out1", new Block("Out1", "Outport")); b.sub.links.add(new Link("In1", 1, "Out1", 1));
            }
        }
        for (Map.Entry<String, String> e : params.entrySet()) b.p.put(e.getKey(), e.getValue());
        s.blocks.put(nm, b);
    }
    public void deleteBlock(String path) {
        List<String> segs = split(path); Sys s = sysAt(segs, segs.size() - 1, "delete_block"); String nm = segs.get(segs.size() - 1);
        if (s.blocks.remove(nm) == null) throw new SlException("Block '" + path + "' not found.", "delete_block");
        for (int i = s.links.size() - 1; i >= 0; i--) if (s.links.get(i).src.equals(nm) || s.links.get(i).dst.equals(nm)) s.links.remove(i);
    }
    private static String[] endpoint(String e, String fn) {
        int k = e.lastIndexOf('/'); String blk = k < 0 ? e : e.substring(0, k), pt = k < 0 ? "1" : e.substring(k + 1);
        try { Integer.parseInt(pt.trim()); } catch (RuntimeException x) { blk = e; pt = "1"; }
        return new String[]{blk, pt.trim()};
    }
    public void addLine(String sysPath, String from, String to) {
        List<String> segs = split(sysPath); Sys s = sysAt(segs, segs.size(), "add_line");
        String[] a = endpoint(from, "add_line"), b = endpoint(to, "add_line");
        if (!s.blocks.containsKey(a[0])) throw new SlException("Block '" + a[0] + "' not found in '" + sysPath + "'.", "add_line");
        if (!s.blocks.containsKey(b[0])) throw new SlException("Block '" + b[0] + "' not found in '" + sysPath + "'.", "add_line");
        int dp = Integer.parseInt(b[1]);
        for (Link l : s.links) if (l.dst.equals(b[0]) && l.dp == dp) throw new SlException("Destination port " + dp + " of '" + b[0] + "' is already connected.", "add_line");
        s.links.add(new Link(a[0], Integer.parseInt(a[1]), b[0], dp));
    }
    public void deleteLine(String sysPath, String from, String to) {
        List<String> segs = split(sysPath); Sys s = sysAt(segs, segs.size(), "delete_line");
        String[] a = endpoint(from, "delete_line"), b = endpoint(to, "delete_line");
        for (int i = 0; i < s.links.size(); i++) {
            Link l = s.links.get(i);
            if (l.src.equals(a[0]) && l.sp == Integer.parseInt(a[1]) && l.dst.equals(b[0]) && l.dp == Integer.parseInt(b[1])) { s.links.remove(i); return; }
        }
        throw new SlException("No such line in '" + sysPath + "'.", "delete_line");
    }
    public void setParam(String path, String key, String val) {
        if (path.equals(name)) { cfg.put(key, val); return; }
        blockAt(path, "set_param").p.put(key, val);
    }
    public String getParam(String path, String key) {
        if (path.equals(name)) { String v = cfgGet(key); if (key.equals("Name")) return name; if (v == null) throw new SlException("Invalid Simulink object parameter '" + key + "'.", "get_param"); return v; }
        Block b = blockAt(path, "get_param");
        if (key.equals("BlockType")) return b.type; if (key.equals("Name")) return b.name;
        String v = b.p.get(key); if (v == null) v = def(b.type, key);
        if (v == null) throw new SlException("Invalid Simulink object parameter '" + key + "'.", "get_param");
        return v;
    }
}
