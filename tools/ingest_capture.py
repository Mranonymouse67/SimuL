#!/usr/bin/env python3
"""Turns a capture.txt returned from the R2010a lab PC (written by tools/lab_capture/lab_capture.m) into regression cases.

Usage:  python3 tools/ingest_capture.py capture.txt [--no-engine] [--out DIR]
        --out DIR writes all four files below into DIR instead of the project (used by tools/check_capture_kit.sh, so a test run never touches real data)

Writes
  engine/src/test/resources/captures_lab.txt        cases the engine already reproduces exactly (run by tools/check_captures.sh)
  engine/src/test/resources/captures_lab_todo.txt   cases where the engine differs from the real R2010a text (NOT run by the check; each one is a fix or a [V] to settle)
  docs/R2010A_AVAILABILITY.md                       exist() table from the lab PC, compared with the engine in strict mode
  docs/CAPTURE_DIFF.md                              one row per differing case: code, real R2010a text, engine text
Case format = the existing captures.txt format (@@CASE strict / script / @@OUT / expected / @@END).
Without --no-engine the tool compiles and runs the engine (needs the Java runtime the checks already use) to split pass/fail.
Real R2010a text is the reference: a differing case is never "fixed" by editing its expected text."""
import os, re, subprocess, sys, tempfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "engine", "src", "test", "resources")

def parse(text):
    text = text.replace("\r\n", "\n").replace("\r", "\n")
    head = text.split("@@AVAIL_BEGIN")[0]
    info = {"version": "", "computer": "", "vers": [], "date": ""}
    lines = [l for l in head.split("\n") if l and not l.startswith("@@")]
    if lines: info["version"] = lines[0].strip()
    if len(lines) > 1: info["computer"] = lines[1].strip()
    info["vers"] = re.findall(r"^@@VER (.*)$", head, re.M)
    m = re.search(r"^@@DATE (.*)$", head, re.M); info["date"] = m.group(1) if m else ""
    avail = re.findall(r"^@@AVAIL (\S+) (-?\d+)$", text, re.M)
    cases = re.findall(r"^@@CASE (\S+)\n@@CODE\n(.*?)\n@@OUT\n(.*?)^@@END$", text, re.M | re.S)
    done = "@@DONE" in text
    return info, avail, cases, done

def engine(cmd_args):
    r = subprocess.run(["java", "tools/CompileRun.java"] + cmd_args, cwd=ROOT, capture_output=True, text=True)
    return r.stdout

def main():
    global RES
    argv = sys.argv[1:]; docs = os.path.join(ROOT, "docs")
    if "--out" in argv:
        i = argv.index("--out"); RES = docs = os.path.abspath(argv[i + 1]); del argv[i:i + 2]; os.makedirs(RES, exist_ok=True)
    args = [a for a in argv if not a.startswith("--")]
    if not args:
        print(__doc__); sys.exit(2)
    info, avail, cases, done = parse(open(args[0], encoding="utf-8", errors="replace").read())
    if not cases: sys.exit("no cases found: is this a capture.txt written by lab_capture.m?")
    if not done: print("WARNING: capture.txt has no @@DONE marker: the run stopped early (%d cases found)" % len(cases))
    print("R2010a identity: %s | %s | %d toolboxes | %s" % (info["version"], info["computer"], len(info["vers"]), info["date"]))
    if "R2010a" not in info["version"]: print("WARNING: this does not look like R2010a: %r" % info["version"])
    ok, bad = list(cases), []
    # the file format ends expected text at "\n@@END": the case text needs the real output WITHOUT the final newline we add below
    tmp = os.path.join(tempfile.mkdtemp(), "all.txt")
    def dump(path, cs):
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            for n, c, o in cs: f.write("@@CASE strict\n%s\n@@OUT\n%s\n@@END\n" % (c, o))
    if "--no-engine" not in sys.argv:
        dump(tmp, cases)
        rel = os.path.relpath(tmp, ROOT) if tmp.startswith(ROOT) else tmp
        out = engine(["com.labscript.engine.GoldenRunner", tmp])
        failed = {int(m) for m in re.findall(r"^FAIL #(\d+) ", out, re.M)}
        ok = [c for i, c in enumerate(cases, 1) if i not in failed]
        bad = [c for i, c in enumerate(cases, 1) if i in failed]
        print(out.strip().split("\n")[-1])
    os.makedirs(RES, exist_ok=True)
    dump(os.path.join(RES, "captures_lab.txt"), ok)
    dump(os.path.join(RES, "captures_lab_todo.txt"), bad)
    # availability table
    eng = {}
    if "--no-engine" not in sys.argv and avail:
        snippet = "".join("fprintf('%%s %%d\\n','%s',exist('%s'));" % (n, n) for n, _ in avail)
        for l in engine(["com.labscript.engine.RunScript", ".", snippet, "strict"]).split("\n"):
            p = l.split()
            if len(p) == 2: eng[p[0]] = int(p[1])
    with open(os.path.join(docs, "R2010A_AVAILABILITY.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# R2010a function availability (from the lab PC)\n\nSource: `capture.txt` of %s, %s, %s.\n\n" % (info["version"], info["computer"], info["date"]))
        f.write("Toolboxes: " + "; ".join(info["vers"]) + "\n\n`exist` codes: 0 absent, 2 file (M-file), 3 MEX, 5 built-in, 6 P-file, 8 class.\n\n| function | R2010a | engine (strict) | verdict |\n|---|---|---|---|\n")
        for n, v in avail:
            v = int(v); e = eng.get(n)
            verdict = "" if e is None else ("same" if (v == 0) == (e == 0) else ("engine defines it, R2010a does not: make it undefined in strict mode" if v == 0 else "R2010a has it, engine does not"))
            f.write("| %s | %d | %s | %s |\n" % (n, v, "-" if e is None else e, verdict))
    with open(os.path.join(docs, "CAPTURE_DIFF.md"), "w", encoding="utf-8", newline="\n") as f:
        f.write("# Engine versus real R2010a, per captured case\n\n%d cases captured, %d identical, %d differ. Real text is the reference.\n\n" % (len(cases), len(ok), len(bad)))
        for n, c, o in bad:
            f.write("## %s\n`%s`\n\nR2010a:\n```\n%s```\n\n" % (n, c, o))
    print("captures_lab.txt: %d cases, captures_lab_todo.txt: %d cases; see docs/R2010A_AVAILABILITY.md and docs/CAPTURE_DIFF.md" % (len(ok), len(bad)))

if __name__ == "__main__":
    main()
