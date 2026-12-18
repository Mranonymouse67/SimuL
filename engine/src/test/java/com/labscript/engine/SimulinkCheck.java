package com.labscript.engine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Runs the Simulink cases in engine/src/test/resources/simulink.txt. A case is a section that starts with a line '%%% name'.
 * '%@mdl NAME' ... '%@end' registers a model file NAME.mdl from the lines between; '%@mdlfile PATH' registers a model file from disk.
 * The rest of the section is a script; the case passes when its output contains PASS and no '???' line (unless the line '%expect-error TEXT' is given:
 * then the output must contain '???' and TEXT).
 * Usage: java tools/CompileRun.java com.labscript.engine.SimulinkCheck engine/src/test/resources/simulink.txt [quiet]
 */
public class SimulinkCheck {
    public static void main(String[] a) throws Exception {
        List<String> lines = Files.readAllLines(Paths.get(a[0]), StandardCharsets.UTF_8);
        boolean quiet = a.length > 1 && a[1].equals("quiet");
        List<String[]> secs = new ArrayList<>(); String name = null; StringBuilder sb = new StringBuilder();
        for (String l : lines) {
            if (l.startsWith("%%% ")) { if (name != null) secs.add(new String[]{name, sb.toString()}); name = l.substring(4).trim(); sb.setLength(0); }
            else if (name != null) sb.append(l).append('\n');
        }
        if (name != null) secs.add(new String[]{name, sb.toString()});
        int pass = 0;
        for (String[] s : secs) {
            Session ses = new Session(false, new java.io.File("."));
            StringBuilder script = new StringBuilder(); String expectErr = null, expectScope = null; boolean inMdl = false; String mdlName = null; StringBuilder mdl = new StringBuilder();
            for (String l : s[1].split("\n", -1)) {
                if (inMdl) { if (l.startsWith("%@end")) { ses.setFile(mdlName + ".mdl", mdl.toString()); inMdl = false; } else mdl.append(l).append('\n'); }
                else if (l.startsWith("%@mdl ")) { inMdl = true; mdlName = l.substring(6).trim(); mdl.setLength(0); }
                else if (l.startsWith("%@mdlfile ")) {
                    String path = l.substring(10).trim(); String base = Paths.get(path).getFileName().toString();
                    ses.setFile(base, new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8));
                }
                else if (l.startsWith("%expect-error ")) expectErr = l.substring(14).trim();
                else if (l.startsWith("%expect-scope ")) expectScope = l.substring(14).trim();
                else script.append(l).append('\n');
            }
            String out; boolean scopeOk = expectScope == null;
            try {
                Session.Result r = ses.run(script.toString()); out = r.out;
                if (expectScope != null) for (int id : r.figs) if (id >= 1000 && ses.scene(id).contains(expectScope)) scopeOk = true;
            }
            catch (Throwable t) { out = "JAVA EXCEPTION: " + t; }
            boolean ok;
            if (expectErr != null) ok = out.contains("???") && out.contains(expectErr) && !out.startsWith("JAVA");
            else ok = out.contains("PASS") && !out.contains("???") && !out.startsWith("JAVA") && scopeOk;
            if (ok) pass++;
            if (!ok || !quiet) System.out.println((ok ? "ok   " : "FAIL ") + s[0] + (ok ? "" : "\n" + out));
        }
        System.out.println(pass + "/" + secs.size() + " simulink cases pass");
        if (pass != secs.size()) System.exit(1);
    }
}
