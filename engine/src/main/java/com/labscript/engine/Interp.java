package com.labscript.engine;

import com.labscript.engine.Parser.Node;
import com.labscript.engine.Values.CellA;
import com.labscript.engine.Values.FH;
import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Struct;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Port of reference-python/labscript/interp.py. */
final class Interp {
    /** break, continue and return unwind with these. */
    @SuppressWarnings("serial")
    private static final class Jump extends RuntimeException {
        Jump() { super(null, null, false, false); }
    }
    private static final Jump BREAK = new Jump(), CONTINUE = new Jump(), RETURN = new Jump();

    static final class Scope {
        final Map<String, Value> v = new LinkedHashMap<>();
        final Set<String> g = new HashSet<>();
        /** Names declared persistent in this call, and the function they belong to. */
        final Set<String> p = new HashSet<>();
        String fname = "";
        int nargin, nargout;
    }
    /** A user function, or a script when fn is null. */
    private static final class Unit {
        final Node fn; final List<Node> script;
        Unit(Node fn, List<Node> script) { this.fn = fn; this.script = script; }
    }
    private static final class EndCtx {
        final Value v; final int k, n;
        EndCtx(Value v, int k, int n) { this.v = v; this.k = k; this.n = n; }
    }

    final boolean strict;
    private final File cwd;
    Session.Host host;
    final StringBuilder out = new StringBuilder();
    final Display display = new Display();
    final Ops ops;
    final Map<String, String> files = new HashMap<>();
    private final Map<String, Unit> cache = new HashMap<>();
    private final Map<String, String[]> sources = new HashMap<>();
    private final Map<String, Value> globals = new HashMap<>();
    /** Persistent variables, keyed "function/variable". */
    private final Map<String, Value> persist = new HashMap<>();
    final Scope base = new Scope();
    private final List<Scope> stack = new ArrayList<>();
    private final List<EndCtx> ends = new ArrayList<>();
    private final Builtins builtins = new Builtins(this);
    final com.labscript.engine.plot.Plotter plot = new com.labscript.engine.plot.Plotter();
    /** Variable names of the arguments of the call being made ('' for expressions); read by plotting/control builtins for legends. */
    String[] argNames = new String[0];
    String lastError = "";
    private int depth;

    Interp(boolean strict, File cwd) {
        this.strict = strict; this.cwd = cwd;
        ops = new Ops(strict, this::warn);
        stack.add(base);
    }

    void write(String s) { out.append(s); }
    void warn(String msg) { write("\nWarning: " + msg + "\n"); }
    Scope scope() { return stack.get(stack.size() - 1); }
    /** The base workspace (the one the Command Window works in). */
    Map<String, Value> baseVariables() { return stack.get(0).v; }
    Value get(Scope sc, String n) {
        if (sc.g.contains(n)) return globals.get(n);
        if (sc.p.contains(n)) return persist.get(sc.fname + "/" + n);
        return sc.v.get(n);
    }
    private void set(Scope sc, String n, Value v) {
        if (sc.g.contains(n)) globals.put(n, v);
        else if (sc.p.contains(n)) persist.put(sc.fname + "/" + n, v);
        else sc.v.put(n, v);
    }
    private void show(String name, Value v) { write(display.show(name, v)); }
    void setFile(String name, String source) {
        files.put(name, source);
        String base0 = name.endsWith(".m") ? name.substring(0, name.length() - 2) : name;
        cache.remove(base0);
        persist.keySet().removeIf(k -> k.startsWith(base0 + "/")); // redefining a function resets its persistents
    }
    void clearFunctions() { cache.clear(); persist.clear(); }

    // ---- entry points
    void execText(String src) {
        try { run(src); }
        catch (MError e) { write(e.text() + "\n\n"); } // [V] R2010a leaves a blank line after every error message
        catch (Jump ignored) { /* break/return at top level */ }
        catch (Cancel.Stop e) { write("??? Operation terminated by user\n"); }
        catch (StackOverflowError e) { write("??? Maximum recursion limit of 500 reached. Use set(0,'RecursionLimit',N)\nto change the limit.\n"); }
        catch (RuntimeException e) { write("??? Internal error: " + e.getClass().getSimpleName() + ": " + e.getMessage() + "\n"); }
        finally {
            while (stack.size() > 1) stack.remove(stack.size() - 1);
            ends.clear(); depth = 0;
        }
    }

    void run(String src) {
        Parser p = new Parser(src, strict);
        if (!p.funcs.isEmpty() && strict)
            throw new MError("Function definitions are not permitted in scripts. Put each function in its own .m file.");
        for (Map.Entry<String, Node> f : p.funcs.entrySet()) cache.put(f.getKey(), new Unit(f.getValue(), null));
        block(p.stmts, scope());
    }

    private void block(List<Node> stmts, Scope sc) {
        for (Node st : stmts) {
            Cancel.check();
            try { exec(st, sc); }
            catch (MError e) { if (e.line == 0) e.line = st.ln; throw e; }
        }
    }

    /** Run a loop body once; false means break. */
    private boolean iterate(List<Node> body, Scope sc) {
        try { block(body, sc); }
        catch (Jump j) {
            if (j == BREAK) return false;
            if (j != CONTINUE) throw j;
        }
        return true;
    }

    private void exec(Node st, Scope sc) {
        switch (st.k) {
            case "expr": {
                Node e = st.a.get(0);
                if (e.k.equals("id") && get(sc, e.s) != null) {
                    if (st.print) show(e.s, get(sc, e.s));
                    return;
                }
                Value[] vals = evm(e, sc, 0);
                if (vals.length > 0) {
                    set(sc, "ans", vals[0]);
                    if (st.print) show("ans", vals[0]);
                }
                break;
            }
            case "asg": {
                Node rhs = st.els.get(0);
                int n = st.a.size();
                Value[] vals;
                if (n == 1) vals = st.a.get(0).k.equals("tilde") ? evm(rhs, sc, 1) : new Value[]{ev(rhs, sc)};
                else {
                    vals = evm(rhs, sc, n);
                    long wanted = 0;
                    for (Node t : st.a) if (!t.k.equals("tilde")) wanted++;
                    if (vals.length < wanted && vals.length < n)
                        throw new MError(vals.length == 0 ? "One or more output arguments not assigned during call." : "Too many output arguments.");
                }
                for (int i = 0; i < Math.min(n, vals.length); i++) {
                    Node t = st.a.get(i);
                    if (t.k.equals("tilde")) continue;
                    String name = assignTo(t, vals[i], sc);
                    if (st.print) show(name, get(sc, name));
                }
                break;
            }
            case "if":
                for (int i = 0; i < st.a.size(); i++)
                    if (truth(ev(st.a.get(i), sc))) { block(st.blocks.get(i), sc); return; }
                if (st.els != null) block(st.els, sc);
                break;
            case "for": {
                Value r = ev(st.a.get(0), sc);
                int cols = r.size() == 0 ? 0 : r.c;
                for (int j = 0; j < cols; j++) {
                    set(sc, st.s, Ops.index(r, Arrays.asList((Value) null, Mat.of(j + 1))));
                    if (!iterate(st.body, sc)) break;
                }
                break;
            }
            case "while":
                while (truth(ev(st.a.get(0), sc))) { Cancel.check(); if (!iterate(st.body, sc)) break; }
                break;
            case "switch": {
                Value v = ev(st.a.get(0), sc);
                for (int i = 1; i < st.a.size(); i++) {
                    Value cv = ev(st.a.get(i), sc);
                    Value[] opts = cv instanceof CellA ? ((CellA) cv).v : new Value[]{cv};
                    for (Value o : opts) if (caseEq(v, o)) { block(st.blocks.get(i - 1), sc); return; }
                }
                if (st.els != null) block(st.els, sc);
                break;
            }
            case "break": throw BREAK;
            case "continue": throw CONTINUE;
            case "return": throw RETURN;
            case "try":
                try { block(st.body, sc); }
                catch (MError e) {
                    lastError = e.lastText();
                    if (st.s != null) {
                        Struct s = new Struct();
                        s.f.put("message", Mat.str(e.msg)); s.f.put("identifier", Mat.str(e.id)); s.f.put("stack", new Struct());
                        set(sc, st.s, s);
                    }
                    block(st.els, sc);
                }
                break;
            case "global":
                for (String n : st.names) { sc.g.add(n); globals.putIfAbsent(n, Mat.empty()); }
                break;
            case "persistent":
                if (sc == base) throw new MError("Persistent variables can only be declared inside a function.", "persistent");
                for (String n : st.names) { sc.p.add(n); sc.v.remove(n); persist.putIfAbsent(sc.fname + "/" + n, Mat.empty()); }
                break;
            default:
                break;
        }
    }

    private static boolean caseEq(Value v, Value o) {
        if (!(v instanceof Mat) || !(o instanceof Mat)) return false;
        Mat a = (Mat) v, b = (Mat) o;
        if (a.isChar() || b.isChar()) return a.isChar() && b.isChar() && a.string().equals(b.string());
        return a.size() > 0 && b.size() > 0 && a.re[0] == b.re[0];
    }

    static boolean truth(Value v) {
        if (!(v instanceof Mat)) throw new MError("Undefined function or method 'if' for input arguments of type '" + v.cls() + "'.");
        Mat m = (Mat) v;
        if (m.size() == 0) return false;
        for (double d : m.re) if (d == 0) return false;
        return true;
    }

    // ---- assignment
    private String assignTo(Node target, Value val, Scope sc) {
        List<Node> chain = new ArrayList<>();
        Node e = target;
        while (!e.k.equals("id")) { chain.add(0, e); e = e.a.get(0); }
        set(sc, e.s, chain.isEmpty() ? val : chain(get(sc, e.s), chain, 0, val, sc));
        return e.s;
    }

    private Value chain(Value cur, List<Node> ch, int at, Value rhs, Scope sc) {
        Node op = ch.get(at);
        boolean last = at == ch.size() - 1;
        if (op.k.equals("fld")) {
            boolean fresh = cur == null || (cur instanceof Mat && cur.size() == 0 && !((Mat) cur).isChar());
            if (!fresh && !(cur instanceof Struct)) throw new MError("Attempt to reference field of non-structure array.");
            Struct s = new Struct(fresh ? new LinkedHashMap<String, Value>() : new LinkedHashMap<>(((Struct) cur).f));
            s.f.put(op.s, last ? rhs : chain(s.f.get(op.s), ch, at + 1, rhs, sc));
            return s;
        }
        List<Value> args = evalArgs(op.body, sc, cur == null ? Mat.empty() : cur);
        if (op.k.equals("idx")) {
            if (!last && ch.get(at + 1).k.equals("fld")) {
                // s(k).field... = rhs: update (or create) element k of a struct array
                Value sub = null;
                if (cur instanceof Struct || cur instanceof StructA) {
                    try { sub = Ops.index(cur, args); }
                    catch (MError | ArrayIndexOutOfBoundsException missing) { sub = null; }
                    if (sub instanceof StructA) throw new MError("Incorrect number of right hand side elements in dot name assignment.");
                } else if (cur != null && !(cur instanceof Mat && cur.size() == 0))
                    throw new MError("Attempt to reference field of non-structure array.");
                Value nv = chain(sub, ch, at + 1, rhs, sc);
                return Ops.structElemSet(cur, args, (Struct) nv);
            }
            if (!last) throw new MError("Struct/cell array element chains are not supported in this build.");
            if (rhs instanceof Mat && rhs.r == 0 && rhs.c == 0 && cur != null && ((Mat) rhs).type != Mat.LOGICAL) return Ops.delete(cur, args);
            if (cur instanceof CellA && rhs instanceof CellA && rhs.size() != 1) return Ops.cellParenSet(cur, args, (CellA) rhs);
            if (cur instanceof CellA)
                return Ops.cellSet(cur, args, rhs instanceof CellA && rhs.size() == 1 ? ((CellA) rhs).v[0] : rhs);
            if (rhs instanceof Struct || rhs instanceof StructA || cur instanceof Struct || cur instanceof StructA)
                return Ops.structSet(cur, args, rhs);
            return Ops.assign(cur, args, rhs);
        }
        if (cur != null && !(cur instanceof CellA))
            throw new MError("Matrix cannot be converted to cell with {} assignment. Clear the variable first.");
        if (last) return Ops.cellSet(cur, args, rhs);
        Value sub = null;
        if (cur != null) {
            try { sub = ((CellA) Ops.index(cur, args)).v[0]; }
            catch (MError | ArrayIndexOutOfBoundsException missing) { sub = null; }
        }
        return Ops.cellSet(cur, args, chain(sub, ch, at + 1, rhs, sc));
    }

    // ---- expressions
    private List<Value> evalArgs(List<Node> nodes, Scope sc, Value owner) {
        List<Value> list = new ArrayList<>();
        for (int k = 0; k < nodes.size(); k++) {
            Node a = nodes.get(k);
            if (a.k.equals("colon")) { list.add(null); continue; }
            if (owner != null) ends.add(new EndCtx(owner, k, nodes.size()));
            try { evalList(a, sc, list); }
            finally { if (owner != null) ends.remove(ends.size() - 1); }
        }
        return list;
    }

    /** Evaluate into a list; c{...} can yield several values. */
    private void evalList(Node e, Scope sc, List<Value> into) {
        if (e.k.equals("cidx")) {
            Value v = ev(e.a.get(0), sc);
            if (!(v instanceof CellA)) throw new MError("Cell contents reference from a non-cell array object.");
            into.addAll(Arrays.asList(((CellA) Ops.index(v, evalArgs(e.body, sc, v))).v));
        } else if (e.k.equals("fld")) {
            Value v = ev(e.a.get(0), sc);
            if (v instanceof StructA) {
                for (Struct el : ((StructA) v).el) into.add(fieldOf(el, e.s));
            } else into.add(fieldOf(v, e.s));
        } else into.add(ev(e, sc));
    }

    /** s.name for a struct, a one-element struct array, or a control model (properties such as num, den, a, b, Ts). */
    private static Value fieldOf(Value v, String name) {
        if (v instanceof LtiValue) return ControlLib.property((LtiValue) v, name);
        if (v instanceof StructA) {
            StructA a = (StructA) v;
            if (a.size() == 0) throw new MError("Attempt to reference field of non-structure array.");
            return fieldOf(a.el[0], name);
        }
        if (!(v instanceof Struct)) throw new MError("Attempt to reference field of non-structure array.");
        Value f = ((Struct) v).f.get(name);
        if (f == null) throw new MError("Reference to non-existent field '" + name + "'.");
        return f;
    }

    private Value[] evm(Node e, Scope sc, int nargout) {
        if (e.k.equals("id") && get(sc, e.s) == null) return call(e.s, new Value[0], nargout);
        if (e.k.equals("idx")) return evalIndex(e, sc, nargout);
        if (e.k.equals("cidx")) {
            List<Value> l = new ArrayList<>(); evalList(e, sc, l); return l.toArray(new Value[0]);
        }
        return new Value[]{ev(e, sc)};
    }

    private static Value one(Value[] v, String name) {
        if (v.length == 0) throw new MError("Too many output arguments.", name);
        return v[0];
    }

    private Value[] evalIndex(Node e, Scope sc, int nargout) {
        Node b = e.a.get(0);
        Value v;
        if (b.k.equals("id")) {
            v = get(sc, b.s);
            if (v == null) {
                Value[] av = evalArgs(e.body, sc, null).toArray(new Value[0]);
                argNames = new String[e.body.size()];
                for (int i = 0; i < argNames.length; i++) argNames[i] = e.body.get(i).k.equals("id") ? e.body.get(i).s : "";
                return call(b.s, av, nargout);
            }
        } else v = ev(b, sc);
        if (v instanceof FH) return callHandle((FH) v, evalArgs(e.body, sc, null).toArray(new Value[0]), nargout);
        List<Value> args = evalArgs(e.body, sc, v);
        if (args.contains(null) && args.size() == 0) return new Value[]{v};
        return new Value[]{Ops.index(v, args)};
    }

    Value ev(Node e, Scope sc) {
        switch (e.k) {
            case "num": return Mat.of(e.num);
            case "imag": { Mat m = Mat.of(0); m.im = new double[]{e.num}; return m; }
            case "str": return Mat.str(e.s);
            case "id": {
                Value v = get(sc, e.s);
                return v != null ? v : one(call(e.s, new Value[0], 1), e.s);
            }
            case "paren": return ev(e.a.get(0), sc);
            case "bin": {
                if (e.s.equals("&&")) return Mat.bool(truth(ev(e.a.get(0), sc)) && truth(ev(e.a.get(1), sc)));
                if (e.s.equals("||")) return Mat.bool(truth(ev(e.a.get(0), sc)) || truth(ev(e.a.get(1), sc)));
                Value l = ev(e.a.get(0), sc), r = ev(e.a.get(1), sc);
                if (l instanceof LtiValue || r instanceof LtiValue) return ControlLib.binop(e.s, l, r);
                return ops.binop(e.s, l, r);
            }
            case "un": {
                Value x = ev(e.a.get(0), sc);
                return x instanceof LtiValue ? ControlLib.unop(e.s, x) : ops.unop(e.s, x);
            }
            case "post": return Ops.transpose(ev(e.a.get(0), sc), e.s.equals("'"));
            case "rng": {
                Value a = ev(e.a.get(0), sc), b = ev(e.a.get(e.a.size() - 1), sc);
                return Ops.range(a, e.a.size() == 3 ? ev(e.a.get(1), sc) : Mat.of(1), b);
            }
            case "mat": {
                List<Value> rows = new ArrayList<>();
                for (List<Node> r : e.rows) {
                    List<Value> items = new ArrayList<>();
                    for (Node el : r) evalList(el, sc, items);
                    rows.add(Ops.cat(items, true));
                }
                if (rows.isEmpty()) return Mat.empty();
                return rows.size() == 1 ? rows.get(0) : Ops.cat(rows, false);
            }
            case "cell": {
                List<List<Value>> rows = new ArrayList<>();
                for (List<Node> r : e.rows) {
                    List<Value> items = new ArrayList<>();
                    for (Node el : r) evalList(el, sc, items);
                    rows.add(items);
                }
                if (rows.isEmpty()) return new CellA(0, 0);
                CellA c = new CellA(rows.size(), rows.get(0).size());
                for (int i = 0; i < c.r; i++) {
                    if (rows.get(i).size() != c.c) throw new MError("CAT arguments dimensions are not consistent.", "vertcat");
                    for (int j = 0; j < c.c; j++) c.v[j * c.r + i] = rows.get(i).get(j);
                }
                return c;
            }
            case "idx": {
                Node b = e.a.get(0);
                return one(evalIndex(e, sc, 1), b.k.equals("id") ? b.s : null);
            }
            case "cidx": {
                List<Value> l = new ArrayList<>(); evalList(e, sc, l);
                if (l.isEmpty()) throw new MError("Index exceeds matrix dimensions.");
                return l.get(0);
            }
            case "fld": return fieldOf(ev(e.a.get(0), sc), e.s);
            case "anon": {
                Map<String, Value> env = new HashMap<>();
                capture(e.a.get(0), e.names, sc, env);
                return new FH(null, e.names, e.a.get(0), env, e.s);
            }
            case "fh": return new FH(e.s, null, null, null, "@" + e.s);
            case "end": {
                if (ends.isEmpty()) throw new MError("'end': Illegal use of reserved keyword \"end\".");
                EndCtx c = ends.get(ends.size() - 1);
                return Mat.of(c.n == 1 ? c.v.size() : c.k == 0 ? c.v.r : c.k == 1 ? c.v.c : 1);
            }
            default: throw new MError("Unsupported expression " + e.k + ".");
        }
    }

    private void capture(Node n, List<String> params, Scope sc, Map<String, Value> env) {
        if (n == null) return;
        if (n.k.equals("id") && !params.contains(n.s) && get(sc, n.s) != null) env.put(n.s, get(sc, n.s));
        for (Node x : n.a) capture(x, params, sc, env);
        if (n.body != null) for (Node x : n.body) capture(x, params, sc, env);
        if (n.rows != null) for (List<Node> r : n.rows) for (Node x : r) capture(x, params, sc, env);
    }

    // ---- calls
    Value[] callHandle(FH f, Value[] args, int nargout) {
        if (f.name != null) return call(f.name, args, nargout);
        if (args.length > f.params.size() && !(f.params.size() > 0 && f.params.get(f.params.size() - 1).equals("varargin")))
            throw new MError("Too many input arguments.");
        Scope sc = new Scope();
        sc.v.putAll(f.env);
        for (int i = 0; i < Math.min(args.length, f.params.size()); i++) sc.v.put(f.params.get(i), args[i]);
        enter(sc);
        try { return evm(f.body, sc, nargout); }
        finally { leave(); }
    }
    private void enter(Scope sc) {
        if (++depth > 500) throw new StackOverflowError();
        stack.add(sc);
    }
    private void leave() { depth--; stack.remove(stack.size() - 1); }

    Value[] call(String name, Value[] args, int nargout) {
        Unit u = lookup(name);
        if (u != null) {
            if (u.fn != null) return callUser(name, u.fn, args, nargout);
            try { block(u.script, scope()); }
            catch (MError e) { addTrace(e, name); throw e; }
            catch (Jump j) { if (j != RETURN) throw j; }
            return new Value[0];
        }
        Value[] r = builtins.call(name, args, nargout);
        if (r != null) return r;
        if (args.length > 0)
            throw new MError("Undefined function or method '" + name + "' for input arguments of type '" + args[0].cls() + "'.");
        throw new MError("Undefined function or variable '" + name + "'.");
    }

    boolean isBuiltin(String name) { return builtins.has(name); }

    /** Evaluates one expression in the base workspace (Simulink block parameters are evaluated there). Throws MError on failure. */
    Value evalBase(String expr) {
        Parser p = new Parser("slp__ = " + expr + ";", strict);
        base.v.remove("slp__");
        block(p.stmts, base);
        return base.v.remove("slp__");
    }

    /** Text of a file registered with setFile or found in the current folder; null if there is none. */
    String fileText(String name) {
        String src = files.get(name);
        if (src == null && name.matches("[A-Za-z][\\w.]*")) {
            File f = new File(cwd, name);
            if (f.isFile()) {
                try { src = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
                catch (IOException e) { throw new MError("Unable to read file '" + name + "'."); }
            }
        }
        return src;
    }

    /** Current folder (used by diary and delete). */
    File cwdDir() { return cwd; }

    boolean hasFile(String name) { return lookup(name) != null; }

    private Unit lookup(String name) {
        Unit u = cache.get(name);
        if (u != null) return u;
        String src = files.get(name + ".m");
        if (src == null && name.matches("[A-Za-z]\\w*")) {
            File f = new File(cwd, name + ".m");
            if (f.isFile()) {
                try { src = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8); }
                catch (IOException e) { throw new MError("Unable to read file '" + name + ".m'."); }
            }
        }
        if (src == null) return null;
        Parser p = new Parser(src, strict);
        sources.put(name, p.lines);
        if (p.funcs.isEmpty()) u = new Unit(null, p.stmts);
        else {
            for (Map.Entry<String, Node> f : p.funcs.entrySet()) cache.putIfAbsent(f.getKey(), new Unit(f.getValue(), null));
            u = new Unit(p.funcs.values().iterator().next(), null);
        }
        cache.put(name, u);
        return u;
    }

    private void addTrace(MError e, String name) {
        if (e.line == 0) return;
        String[] src = sources.get(name);
        String text = src != null && e.line <= src.length ? src[e.line - 1].trim() : "";
        e.trace.add("Error in ==> " + name + " at " + e.line + "\n" + text);
        e.line = 0;
    }

    private Value[] callUser(String name, Node f, Value[] args, int nargout) {
        List<String> params = f.names, outs = f.outs;
        boolean varIn = !params.isEmpty() && params.get(params.size() - 1).equals("varargin");
        boolean varOut = !outs.isEmpty() && outs.get(outs.size() - 1).equals("varargout");
        if (args.length > params.size() && !varIn) throw new MError("Too many input arguments.", name);
        if (nargout > Math.max(outs.size(), 1) && !varOut) throw new MError("Too many output arguments.", name);
        Scope sc = new Scope();
        sc.fname = name;
        sc.nargin = args.length; sc.nargout = nargout;
        int fixed = varIn ? params.size() - 1 : params.size();
        for (int i = 0; i < Math.min(fixed, args.length); i++) sc.v.put(params.get(i), args[i]);
        if (varIn) {
            CellA rest = new CellA(1, Math.max(0, args.length - fixed));
            for (int i = 0; i < rest.c; i++) rest.v[i] = args[fixed + i];
            sc.v.put("varargin", rest);
        }
        enter(sc);
        try { block(f.body, sc); }
        catch (Jump j) { if (j != RETURN) throw j; }
        catch (MError e) { addTrace(e, name); throw e; }
        finally { leave(); }
        List<Value> res = new ArrayList<>();
        int want = Math.max(nargout, 1);
        for (int i = 0; i < Math.min(outs.size(), want); i++) {
            String o = outs.get(i);
            if (o.equals("varargout")) {
                Value vo = sc.v.get("varargout");
                if (vo instanceof CellA)
                    for (Value x : ((CellA) vo).v) if (res.size() < want) res.add(x);
                continue;
            }
            Value v = get(sc, o);
            if (v == null) {
                if (i == 0 && nargout == 0) break;
                throw new MError("Output argument \"" + o + "\" (and maybe others) not assigned during call to \"" + name + "\".", name);
            }
            res.add(v);
        }
        return res.toArray(new Value[0]);
    }
}
