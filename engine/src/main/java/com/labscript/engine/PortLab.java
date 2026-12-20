package com.labscript.engine;

/** Session S4 (sessions/S4_EXPERIMENTS.md): helpers found missing while running the 16 lab experiments end to end.
 *  Installed last by Builtins, so a function registered here overrides an older one of the same name.
 *  Add regression cases for each new builtin to engine/src/test/resources/extras_S4.txt (same format as extras.txt). */
final class PortLab {
    private final Interp in; private final Builtins b;
    PortLab(Interp in, Builtins b) { this.in = in; this.b = b; }

    void install() {
        // register builtins here: b.put("name", (a, nargout) -> { ... });
    }
}
