package com.labscript.engine;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

/** Runs tools/export_goldens.py output (engine/src/test/resources/goldens.txt) against Session. */
public final class GoldenRunner {
    public static int runAll(File goldens, boolean verbose) throws Exception {
        String all = new String(Files.readAllBytes(goldens.toPath()), StandardCharsets.UTF_8);
        int pass = 0, fail = 0, i = 0;
        Map<String, String> files = new LinkedHashMap<>();
        for (String block : all.split("(?m)^@@CASE ")) {
            if (block.isBlank()) continue;
            files.clear();
            int nl = block.indexOf('\n'); String mode = block.substring(0, nl).trim(); String rest = block.substring(nl + 1);
            while (rest.startsWith("@@FILE ")) {
                int e = rest.indexOf('\n'); String name = rest.substring(7, e); int end = rest.indexOf("\n@@ENDFILE\n");
                files.put(name, rest.substring(e + 1, end)); rest = rest.substring(end + 11);
            }
            int o = rest.indexOf("\n@@OUT\n"), en = rest.lastIndexOf("\n@@END");
            String script = rest.substring(0, o), expect = rest.substring(o + 7, en);
            Session s = new Session(mode.equals("strict"), new File("."));
            for (Map.Entry<String, String> f : files.entrySet()) s.setFile(f.getKey(), f.getValue());
            String got = s.run(script).out; i++;
            if (got.equals(expect)) pass++;
            else { fail++; if (verbose) System.out.println("FAIL #" + i + " [" + mode + "]\n  script: " + script.replace("\n", "\\n") + "\n  expect: " + expect.replace("\n", "\\n") + "\n  got   : " + got.replace("\n", "\\n")); }
        }
        System.out.println(pass + "/" + (pass + fail) + " golden cases pass");
        return fail;
    }
    public static void main(String[] a) throws Exception {
        File f = new File(a.length > 0 ? a[0] : "engine/src/test/resources/goldens.txt");
        System.exit(runAll(f, a.length < 2 || !a[1].equals("quiet")) == 0 ? 0 : 1);
    }
}
