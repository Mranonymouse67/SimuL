package com.labscript.engine;

/**
 * Cooperative cancel for a running command. The UI thread calls {@link #request()}; the engine thread calls {@link #check()}
 * between statements and inside the long solver loops (ode45, Simulink fixed step), which then throw {@link Stop}.
 * {@code try/catch} in a script never sees it (it is not an MError), so a script cannot swallow a cancel.
 */
public final class Cancel {
    private Cancel() {}

    /** Thrown on the engine thread when a cancel was requested. */
    public static final class Stop extends RuntimeException {
        private static final long serialVersionUID = 1L;
        Stop() { super("Operation terminated by user", null, false, false); }
    }

    private static volatile boolean requested;

    public static void request() { requested = true; }
    public static void reset() { requested = false; }

    /** Throws {@link Stop} (once) if a cancel was requested. Cheap: one volatile read. */
    public static void check() {
        if (requested) { requested = false; throw new Stop(); }
    }
}
