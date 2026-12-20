# S4: The 16 lab experiments end to end, including Simulink

Read `sessions/README.md` first (rules, truth order, report format). This file is your whole assignment.

## Goal
Each software experiment (CS 9 to 14, PS 1 to 10) exists as a lab-manual-style script (and, where the syllabus says Simulink, a model) that runs in the engine, and its printed numbers are checked against an independent calculation. Engine bugs found on the way are fixed or reported.

## Why this is needed
- The engine is verified function by function, but nobody has run the experiments the way a student would. `docs/LAB_COVERAGE.md` lists status per experiment with notes like "two-area model not yet tried".
- Two probe scripts in `examples/lab_probe/power_lab.m` fail because the *scripts* are wrong, not the engine: `P3b` (a hand-built Newton-Raphson Jacobian that diverges to NaN) and `P7c` (indexes `x(7)` on a 4-state vector). They hide whether the engine can run the real experiments.
- PS 6, 7, 8 and 10 are marked `S (Simulink not supported)` in the syllabus; the engine has a signal-flow Simulink slice (`sim`, `.mdl` import) that was written from memory of the R2010a file layout and never saw a real file.

## Files you own (edit freely)
- `examples/experiments/` (new: one script per experiment, e.g. `cs09_second_order.m`, `ps03_load_flow_nr.m`) and `examples/simulink/`
- `docs/EXPERIMENTS.md` (new), `docs/LAB_COVERAGE.md`
- `simulink/*`, `SimLib.java`, `engine/.../PortLab.java`
- `engine/src/test/resources/extras_S4.txt`, `simulink.txt` (add cases at the end only), `sessions/S4_*.md`

## Files you must not edit
`Interp`, `Parser`, `Lexer`, `Ops`, `Display`, `Format`, `ControlLib`, `control/*`, `render/*`, `plot/*`, `OptLib`, `num/*`, `StrLib`, and the other sessions' `Port*.java`. If an experiment exposes a bug in those, write it to `sessions/S4_REQUESTS.md` with the smallest script that shows it and move on.
If you need a change there, override the function in your own `Port*.java` (it is installed last and wins), or write the request in `sessions/S4_REQUESTS.md` (what, why, the exact lines you would change).

## Scope, in priority order
1. **Fix the two broken probes** into correct scripts: a Newton-Raphson load flow with the full 4-block Jacobian and a two-area AGC with a correct state vector. Verify the converged voltages and frequency deviation against NumPy/SciPy.
2. **Write one script per experiment**, in the style of a college lab manual (comments, `fprintf` of results, `figure`/`plot`/`subplot`/`grid`/`xlabel`/`title`): CS 9, 10, 11, 12, 13, 14 and PS 1 to 10. Use the syllabus text in `docs/SYLLABUS_CS.md` and `docs/SYLLABUS_PS.md`.
3. **Check every printed key number** (poles, margins, overshoot, load-flow voltages, short-circuit currents, Ferranti rise, MPP) with an independent NumPy/SciPy calculation; write the table in `docs/EXPERIMENTS.md` (script, key numbers, how verified, engine bugs found).
4. **Simulink:** make `avr.mdl`, `agc1.mdl` (and a two-area model), `swing.mdl`, `pid_zn.mdl` run through `sim` and match the script route. Harden the `.mdl` importer against layout variations you know of from R2010a (comments, nested `System {}` sections, `Position`/`Points` lists, quoted and unquoted values).
5. **Parked unless an experiment needs it:** discrete blocks, Transport Delay, SimPowerSystems, PV Array blocks, a diagram viewer.

## Leads from the Octave baseline (`docs/OCTAVE_BASELINE.md`)
Counts are from 19 December 2026. A not-ok case is a question to triage, not automatically a bug.

No Octave baseline applies to this session: its source of truth is independent numerics. The related probe failures today are:

- `power_lab.m` `P3b` Newton-Raphson load flow: NaN from the probe's own Jacobian.
- `power_lab.m` `P7c` two-area AGC: probe indexes a state that does not exist.
- `control_lab.m` `C14e` and `power_lab.m` `P6d`: `sim` fails because the model file is not in that probe session (`Model 'pidmodel' not found`); these are probe wiring, not engine bugs.
- `PS 9` Ferranti line and `PS 10` PV curve: script route only, never run as full experiments.

## How to work
1. For one function at a time: `sh tools/check_octave.sh fn=NAME v` shows its cases; the case file is `engine/src/test/resources/octave/NAME.txt` (or `pkgcontrol/`). The `%%% name#N` number is the line in the Octave source file.
2. Read the algorithm in the Octave source only if you need it (attach `octave-default.zip` / `pkg-control-main.zip` to the session; they are not in the project).
3. Run the same input through the oracle: `cd reference-python && python3 -c "from labscript.bridge import Session; print(Session(False).run('x=conv([1 2],[1 3])')['out'])"` (many lab-coverage functions are missing there; then check with NumPy/SciPy by hand).
4. Decide per case: **fix** (R2010a behaviour is known or the Octave answer is plainly mathematical), **keep** (Octave-only convention, or R2010a differs: say why), or **[V]** (R2010a behaviour unknown: keep the current behaviour and write a capture request). One row per decision in `sessions/S4_FINDINGS.md`: `case | Octave | engine | oracle | R2010a known? | decision`.
5. Fix in Java. Keep each function small. Add regression cases to `engine/src/test/resources/extras_S4.txt` (same format as `extras.txt`: `@@CASE mode`, script, `@@OUT`, expected text, `@@END`; copy a case from `extras.txt`). Expected text must be checked independently (hand calculation, NumPy/SciPy), not copied from the engine.
6. Record the new passes for your functions: `sh tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`.
7. Run all checks (below). Update `sessions/S4_REPORT.md` (create it at the start, update after every function) so a timed-out session can be continued from the "Next" list.

Run a probe or experiment file with `java tools/CompileRun.java com.labscript.engine.LabProbe FILE [v]` (sections start with `%%% name`; `%@file NAME` ... `%@end` registers a function file). Reuse that format for the new scripts so they can be re-run as a suite.

All checks must stay green:
```
sh tools/check_engine.sh       # 236 goldens + Android API lint
sh tools/check_extras.sh       # extras.txt and every extras_*.txt
sh tools/check_kernels.sh      # 592
sh tools/check_simulink.sh     # 45
sh tools/check_captures.sh     # 11 (real R2010a photos)
sh tools/check_workspace.sh; sh tools/check_cancel.sh; sh tools/check_render.sh
sh tools/check_octave.sh       # no REGRESSION lines
python3 reference-python/run_tests.py   # 12
```

## Done when
- All 16 experiments have a script that runs without error and a verified key-number table in `docs/EXPERIMENTS.md`.
- The two broken probes are replaced by correct ones.
- Every engine bug you found is either fixed in your files or written up in `sessions/S4_REQUESTS.md` with a minimal script.
- No regression in any check; `sessions/S4_REPORT.md` finished.

## Capture requests (R2010a facts only the lab PC can settle)
For each experiment, the one or two output lines a student would read off (for example `stepinfo` overshoot, the load-flow voltage table, `margin` output). Write the exact script lines to run on the lab PC, and what to photograph, in `sessions/S4_CAPTURE.md`. Also: a real `.mdl` saved by the lab's Simulink (ask the user to copy `avr`, `agc`, `swing` models from the lab PC).
