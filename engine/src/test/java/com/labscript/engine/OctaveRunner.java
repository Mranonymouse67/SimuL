package com.labscript.engine;

import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Runs the Octave-derived cases (tools/octave_extract.py) through the engine and classifies each result.
 *  Usage: java tools/CompileRun.java com.labscript.engine.OctaveRunner DIR [DIR..] [fn=NAME] [v] [baseline=DIR|FILE] [write-baseline=DIR]
 *  ok       the case ran and every assert held
 *  FAIL     an assert failed: the engine gives a different answer (compare against the oracle and R2010a)
 *  MISSING  an Octave function or syntax the engine does not have (listed by name at the end)
 *  ERROR    the engine raised another error;  CRASH = Java exception;  TIMEOUT = ran longer than 10 s
 *  With baseline=DIR the run exits 1 if a case listed there no longer passes. */
public class OctaveRunner {
  static final Pattern UNDEF = Pattern.compile("Undefined function or (?:variable|method) '(\\w+)'");
  static String assertSrc;
  public static void main(String[] a) throws Exception {
    List<String> dirs = new ArrayList<>(); String only = null, baseline = null, writeBase = null; boolean verbose = false;
    for (String s : a) {
      if (s.startsWith("fn=")) only = s.substring(3);
      else if (s.startsWith("baseline=")) baseline = s.substring(9);
      else if (s.startsWith("write-baseline=")) writeBase = s.substring(15);
      else if (s.equals("v")) verbose = true;
      else dirs.add(s);
    }
    assertSrc = new String(Files.readAllBytes(Paths.get("engine/src/test/resources/octave_assert.m")));
    Map<String, int[]> per = new TreeMap<>(); Map<String, Integer> missing = new TreeMap<>(); List<String> okIds = new ArrayList<>();
    String[] kinds = {"ok", "FAIL", "MISSING", "ERROR", "CRASH", "TIMEOUT"};
    for (String d : dirs) {
      File[] fs = new File(d).listFiles((x, n) -> n.endsWith(".txt")); Arrays.sort(fs);
      for (File f : fs) {
        String fn = f.getName().replace(".txt", ""); if (only != null && !only.equals(fn)) continue;
        String tag = new File(d).getName() + "/" + fn;
        List<String[]> cases = new ArrayList<>(); String name = null; StringBuilder sb = new StringBuilder();
        Map<String, String> files = new LinkedHashMap<>(); String fileName = null;
        for (String l : Files.readAllLines(f.toPath())) {
          if (l.startsWith("%@file ")) { fileName = l.substring(7).trim(); sb.setLength(0); continue; }
          if (l.equals("%@end") && fileName != null) { files.put(fileName, sb.toString()); fileName = null; sb.setLength(0); continue; }
          if (fileName != null) { sb.append(l).append('\n'); continue; }
          if (l.startsWith("%%% ")) { if (name != null) cases.add(new String[]{name, sb.toString()}); name = l.substring(4).trim(); sb.setLength(0); }
          else if (name != null) sb.append(l).append('\n');
        }
        if (name != null) cases.add(new String[]{name, sb.toString()});
        int[] c = per.computeIfAbsent(tag, k -> new int[kinds.length]);
        for (String[] cs : cases) {
          String id = new File(d).getName() + "/" + cs[0], detail = ""; int k;
          String out = runCase(cs[1], files);
          if (out.startsWith("CRASH ")) { k = 4; detail = out.substring(6); }
          else if (out.equals("TIMEOUT")) k = 5;
          else if (!out.contains("???")) k = 0;
          else {
            int i = out.indexOf("???"); String[] ls = out.substring(i).split("\n");
            detail = (ls[0] + (ls.length > 1 ? " | " + ls[1] : "")).trim();
            Matcher m = UNDEF.matcher(out);
            if (out.contains("ASSERT:")) k = 1; else if (m.find()) { k = 2; missing.merge(m.group(1), 1, Integer::sum); } else k = 3;
          }
          c[k]++; if (k == 0) okIds.add(id);
          if (k != 0 || verbose) System.out.println(kinds[k] + (k == 0 ? "   " : " ") + id + (detail.isEmpty() ? "" : "  " + detail));
        }
      }
    }
    int[] tot = new int[kinds.length];
    System.out.println("\n%-22s %5s %5s %5s %5s %5s %5s".replace("%-22s", "function              ").replace("%5s", " ").trim());
    System.out.printf("%-26s %5s %5s %7s %5s %5s %7s%n", "function", "ok", "FAIL", "MISSING", "ERROR", "CRASH", "TIMEOUT");
    for (Map.Entry<String, int[]> e : per.entrySet()) {
      int[] c = e.getValue(); int n = 0; for (int i = 0; i < c.length; i++) { tot[i] += c[i]; n += c[i]; }
      if (n > 0) System.out.printf("%-26s %5d %5d %7d %5d %5d %7d%n", e.getKey(), c[0], c[1], c[2], c[3], c[4], c[5]);
    }
    System.out.printf("%-26s %5d %5d %7d %5d %5d %7d%n", "TOTAL", tot[0], tot[1], tot[2], tot[3], tot[4], tot[5]);
    if (!missing.isEmpty()) {
      List<Map.Entry<String, Integer>> ms = new ArrayList<>(missing.entrySet()); ms.sort((x, y) -> y.getValue() - x.getValue());
      StringBuilder sb = new StringBuilder("\nmissing names (cases blocked): ");
      for (Map.Entry<String, Integer> e : ms) sb.append(e.getKey()).append('(').append(e.getValue()).append(") ");
      System.out.println(sb.toString().trim());
    }
    if (writeBase != null) {   // DIR: one file per function (octave_conv.txt, pkgcontrol_damp.txt), only for the functions run now
      Files.createDirectories(Paths.get(writeBase)); Collections.sort(okIds); Map<String, List<String>> by = new TreeMap<>();
      for (String tag : per.keySet()) by.put(tag.replace('/', '_'), new ArrayList<>());
      for (String id : okIds) by.get(id.substring(0, id.indexOf('#')).replace('/', '_')).add(id);
      for (Map.Entry<String, List<String>> e : by.entrySet()) Files.write(Paths.get(writeBase, e.getKey() + ".txt"), e.getValue());
      System.out.println("wrote " + okIds.size() + " passing ids to " + writeBase + "/ (" + by.size() + " files)");
    }
    if (baseline != null) {   // DIR with one file per function (or a single file)
      Set<String> now = new HashSet<>(okIds); int bad = 0; List<String> want = new ArrayList<>(); Path bp = Paths.get(baseline);
      if (Files.isDirectory(bp)) { try (java.util.stream.Stream<Path> st = Files.list(bp)) { for (Path f : (Iterable<Path>) st.sorted()::iterator) want.addAll(Files.readAllLines(f)); } }
      else want.addAll(Files.readAllLines(bp));
      for (String id : want) if (!id.isEmpty() && per.containsKey(id.substring(0, id.indexOf('#'))) && !now.contains(id)) {    System.out.println("REGRESSION " + id); bad++; }
      System.out.println(bad == 0 ? "no regressions against " + baseline : bad + " regression(s)");
      if (bad > 0) System.exit(1);
    }
  }

  static String runCase(String code, Map<String, String> files) {
    final String[] res = {null};
    Thread t = new Thread(() -> {
      try {
        Session s = new Session(false, new File("."));
        s.setFile("assert.m", assertSrc);
        for (Map.Entry<String, String> e : files.entrySet()) s.setFile(e.getKey(), e.getValue());
        s.setHost(new Session.Host() { public String input(String p) { return "1"; } public double[][] ginput(int f, int n) { return new double[][]{{0, 0}}; } public void pause(double x) {} });
        res[0] = s.run(code).out;
      } catch (Throwable e) { res[0] = "CRASH " + e; }
    });
    t.start();
    try { t.join(10000); if (t.isAlive()) { Session.cancel(); t.join(3000); if (res[0] == null || t.isAlive()) return "TIMEOUT"; } } catch (InterruptedException e) { return "TIMEOUT"; }
    return res[0] == null ? "TIMEOUT" : res[0];
  }
}
