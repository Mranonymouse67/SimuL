package com.labscript.engine;

import java.io.File;

/**
 * Public API of the engine (mirrors reference-python/labscript/bridge.py).
 * PARTIAL: the core interpreter runs; numerics, control and plotting are not ported (see WHAT_LEFT.md).
 * Rules: pure Java 17, no Android imports, no static mutable state, thread-confined (one Session per thread).
 */
public final class Session {
    public static final class Result {
        public final String out;     // Command Window text; '\f' means clc
        public final int[] figs;     // ids of figures changed by this run
        public Result(String out, int[] figs) { this.out = out; this.figs = figs; }
    }

    /** Blocking callbacks into the UI; the engine runs on a worker thread, so these may block. */
    public interface Host {
        String input(String prompt);
        double[][] ginput(int fig, int n);   // [[x,y],...] in data coordinates, or null if cancelled
        void pause(double seconds);
    }

    private final Interp interp;

    public Session(boolean strict, File cwd) { interp = new Interp(strict, cwd); }
    public void setHost(Host h) { interp.host = h; }

    /** Asks the running command to stop at the next statement or solver step. Safe to call from any thread. */
    public static void cancel() { Cancel.request(); }

    public Result run(String code) {
        Cancel.reset();
        interp.execText(code);
        String out = interp.out.toString();
        interp.out.setLength(0);
        return new Result(out, interp.plot.takeDirty());
    }
    public String scene(int fig) { return interp.plot.figs.containsKey(fig) ? interp.plot.scene(fig) : "{}"; }                                   // JSON, see WHAT_TO_BUILD.md section 4
    public String tip(int fig, int axis, int line, double x, double y) { return interp.plot.tip(fig, axis, line, x, y); }
    public String characteristics(int fig, int axis, int line, String item) { return interp.plot.characteristics(fig, axis, line, item); }
    public void setFile(String name, String source) { interp.setFile(name, source); }

    /** Rows for the Workspace panel: {name, value summary, min, max, class}, sorted by name. Call only while no run is in progress. */
    public String[][] workspace() { return WorkspaceView.rows(interp.baseVariables()); }
}
