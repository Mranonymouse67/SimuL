package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import com.labscript.engine.num.CFmt;

/** Builtins that talk to the UI host or the clock: input, pause, tic, toc. The timer is per interpreter, not shared. */
final class HostLib {
    private final Interp in; private final Builtins b; private long t0 = System.nanoTime();
    HostLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    void install() {
        b.put("tic", (a, n) -> { t0 = System.nanoTime(); return new Value[0]; });
        b.put("toc", (a, n) -> {
            double d = (System.nanoTime() - t0) / 1e9;
            if (n == 0) { in.write("Elapsed time is " + CFmt.f(d, 6) + " seconds.\n"); return new Value[0]; }
            return new Value[]{Mat.of(d)};
        });
        b.put("pause", (a, n) -> { if (in.host != null) in.host.pause(a.length > 0 ? scalar(a[0], "pause") : 0); return new Value[0]; });
        b.put("input", (a, n) -> {
            if (in.host == null) throw new MError("Interactive input is not available.", "input");
            String s = in.host.input(a.length > 0 ? str(a[0]) : "");
            if (s == null) throw new MError("Interactive input is not available.", "input");
            if (a.length > 1) return new Value[]{Mat.str(s)};
            in.execText("in__tmp = [" + s + "];");
            Value v = in.base.v.remove("in__tmp"); return new Value[]{v != null ? v : Mat.empty()};
        });
    }
}
