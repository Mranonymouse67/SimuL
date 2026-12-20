package com.labscript.engine;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.StructA;
import com.labscript.engine.Values.Value;

/** Session S5 (sessions/S5_R2010A_FIDELITY.md): R2010a display, error-wording and language-compatibility helpers.
 *  Installed last by Builtins, so a function registered here overrides an older one of the same name.
 *  Add regression cases for each new builtin to engine/src/test/resources/extras_S5.txt (same format as extras.txt). */
final class PortCompat {
    // diary state: file being written (null = off) and the position in in.out from which text is still unsaved
    private java.io.File diaryFile; private int diaryMark; private boolean diaryOn; private boolean diaryTruncate;
    private final Interp in; private final Builtins b;
    PortCompat(Interp in, Builtins b) { this.in = in; this.b = b; }

    void install() {
        // [V] R2010a identity strings (MATLAB 7.10.0.499); replaced when a capture of `version`/`ver` arrives
        b.put("version", (a, n) -> new Value[]{Mat.str("7.10.0.499 (R2010a)")});
        b.put("computer", (a, n) -> new Value[]{Mat.str("PCWIN")});
        b.put("ver", (a, n) -> {
            String[][] rows = {{"MATLAB", "7.10", "(R2010a)", "05-Feb-2010"}, {"Control System Toolbox", "8.5", "(R2010a)", "05-Feb-2010"}, {"Simulink", "7.5", "(R2010a)", "05-Feb-2010"}};
            if (n == 0) {
                in.out.append("-----------------------------------------------------------------------------------------------------\nMATLAB Version 7.10.0.499 (R2010a)\n-----------------------------------------------------------------------------------------------------\n");
                for (String[] r : rows) in.out.append(String.format("%-40s Version %-8s %s%n", r[0], r[1], r[2]).replace("\r", ""));
                return new Value[0];
            }
            java.util.List<String> names = java.util.Arrays.asList("Name", "Version", "Release", "Date");
            StructA sa = new StructA(rows.length, 1, names);
            for (int i = 0; i < rows.length; i++) for (int k = 0; k < 4; k++) sa.el[i].f.put(names.get(k), Mat.str(rows[i][k]));
            return new Value[]{sa};
        });
        b.put("diary", (a, n) -> {
            String arg = a.length > 0 && a[0] instanceof Mat ? ((Mat) a[0]).string() : null;
            flushDiary();
            if (arg == null) { diaryOn = diaryFile != null && !diaryOn; }
            else if (arg.equalsIgnoreCase("off")) diaryOn = false;
            else if (arg.equalsIgnoreCase("on")) { if (diaryFile == null) diaryFile = new java.io.File(in.cwdDir(), "diary"); diaryOn = true; }
            else { diaryFile = new java.io.File(arg).isAbsolute() ? new java.io.File(arg) : new java.io.File(in.cwdDir(), arg); diaryOn = true; }
            diaryMark = in.out.length();
            return new Value[0];
        });
        // eval(try, catch): same as the older version, but lasterr keeps the "Error using ==> fn" line (see MError.lastText)
        b.put("eval", (a, n) -> {
            String tryText = a[0] instanceof Mat ? ((Mat) a[0]).string() : "";
            try { in.run(tryText); }
            catch (MError e) {
                if (a.length < 2) throw e;
                in.lastError = e.lastText();
                in.run(a[1] instanceof Mat ? ((Mat) a[1]).string() : "");
            }
            return new Value[0];
        });
        b.put("delete", (a, n) -> {
            for (Value v : a) {
                if (!(v instanceof Mat)) continue;
                String nm = ((Mat) v).string(); java.io.File f = new java.io.File(nm).isAbsolute() ? new java.io.File(nm) : new java.io.File(in.cwdDir(), nm);
                if (!f.delete() && f.exists()) throw new MError("Could not delete file " + nm + ".", "delete");
            }
            return new Value[0];
        });
    }

    /** Appends the Command Window text produced since the last mark to the diary file (text only: the engine has no typed-command echo). */
    private void flushDiary() {
        if (diaryMark > in.out.length()) diaryMark = 0;
        if (diaryOn && diaryFile != null && in.out.length() > diaryMark) {
            try (java.io.Writer w = new java.io.OutputStreamWriter(new java.io.FileOutputStream(diaryFile, true), java.nio.charset.StandardCharsets.UTF_8)) {
                w.write(in.out.substring(diaryMark));
            } catch (java.io.IOException e) { throw new MError("Unable to write diary file.", "diary"); }
        }
        diaryMark = in.out.length();
    }
}
