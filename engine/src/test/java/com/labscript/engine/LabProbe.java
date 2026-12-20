package com.labscript.engine;

import java.nio.file.*;
import java.util.*;
/** Runs a sectioned .m probe file (sections start with a line '%%% name'; '%@file NAME' .. '%@end' registers a function file) and prints ok/FAIL per section.
 *  '%@mdlfile PATH' registers a .mdl file from disk. Usage: java tools/CompileRun.java com.labscript.engine.LabProbe examples/lab_probe/control_lab.m [v] [strict] */
public class LabProbe {
  public static void main(String[] a) throws Exception {
    List<String> lines = Files.readAllLines(Paths.get(a[0]));
    String name = null; StringBuilder sb = new StringBuilder();
    List<String[]> secs = new ArrayList<>();
    for (String l : lines) {
      if (l.startsWith("%%% ")) { if (name != null) secs.add(new String[]{name, sb.toString()}); name = l.substring(4); sb.setLength(0); }
      else sb.append(l).append('\n');
    }
    if (name != null) secs.add(new String[]{name, sb.toString()});
    boolean verbose = a.length > 1 && a[1].equals("v");
    for (String[] s : secs) {
      Session ses = new Session(a.length > 2 && a[2].equals("strict"), new java.io.File("."));
      String body = s[1]; java.util.regex.Matcher fm = java.util.regex.Pattern.compile("(?s)%@file (\\w+)\\n(.*?)%@end\\n").matcher(body);
      StringBuffer rest = new StringBuffer();
      while (fm.find()) { ses.setFile(fm.group(1) + ".m", fm.group(2)); fm.appendReplacement(rest, ""); }
      fm.appendTail(rest); s[1] = rest.toString();
      // '%@mdlfile PATH' registers a Simulink model file from disk (by its base name) so the section can call sim('name')
      StringBuilder keep = new StringBuilder();
      for (String l : s[1].split("\n", -1)) {
        if (l.startsWith("%@mdlfile ")) { String path = l.substring(10).trim(); ses.setFile(Paths.get(path).getFileName().toString(), new String(Files.readAllBytes(Paths.get(path)), java.nio.charset.StandardCharsets.UTF_8)); }
        else keep.append(l).append('\n');
      }
      s[1] = keep.toString();
      ses.setHost(new Session.Host(){ public String input(String p){return "1";} public double[][] ginput(int f,int n){return new double[][]{{0,0}};} public void pause(double x){} });
      String out; int figs = 0;
      try { Session.Result r = ses.run(s[1]); out = r.out; figs = r.figs.length; }
      catch (Throwable t) { out = "JAVA EXCEPTION: " + t; }
      boolean fail = out.contains("???") || out.startsWith("JAVA EXCEPTION");
      String first = "";
      if (fail) { for (String l : out.split("\n")) if (l.contains("???") || l.startsWith("JAVA")) { first = l; } 
                  int i = out.indexOf("???"); if (i >= 0) { String[] ls = out.substring(i).split("\n"); first = ls[0] + (ls.length>1 ? " | " + ls[1] : ""); } }
      System.out.println((fail ? "FAIL " : "ok   ") + "[" + s[0] + "] figs=" + figs + (fail ? "  " + first : ""));
      if (verbose) System.out.println(out);
    }
  }
}
