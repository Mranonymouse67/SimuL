package com.labscript.engine;

import java.io.File;

/** Runs one command or script name in the given folder and prints the Command Window text (used by tools/lab_capture checks).
 *  Usage: java tools/CompileRun.java com.labscript.engine.RunScript <folder> <command> [strict]
 *  (CompileRun runs from the repo root, so give the folder relative to it.) Host hooks answer input() with 1 and ginput with (0,0). */
public final class RunScript {
    public static void main(String[] a) {
        Session s = new Session(a.length > 2 && a[2].equals("strict"), new File(a[0]));
        s.setHost(new Session.Host() {
            public String input(String p) { return "1"; }
            public double[][] ginput(int f, int n) { return new double[][]{{0, 0}}; }
            public void pause(double x) { }
        });
        System.out.print(s.run(a[1]).out);
    }
}
