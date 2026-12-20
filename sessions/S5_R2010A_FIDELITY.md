# S5: R2010a fidelity: the capture kit, display rules and the oracle

Read `sessions/README.md` first (rules, truth order, report format). This file is your whole assignment.

## Goal
Close the gap between the engine and real MATLAB R2010a. Build the kit that settles every `[V]` guess on the lab PC, implement the display and error rules that are already known, keep the Python oracle usable as a cross-check, and merge the other sessions' findings.

## Why this is needed
- MATLAB R2010a is the golden target, and nothing has been compared with it except 16 photos (`docs/R2010A_CAPTURES.md`). Everything else is `[V]`.
- Octave differs from R2010a in exactly the places a student sees (error text, `format` layout, `tf` display; see the notes in `docs/OCTAVE_BASELINE.md`), so the final fidelity work cannot be done from Octave.
- The Python oracle has drifted: it lacks `place`, `lqr`, `zpk`, `initial`, `stepinfo`, `allmargin`, `bandwidth`, so it can no longer cross-check them.

## Files you own (edit freely)
- `Display.java`, `Format.java`, `Lexer.java`, `Parser.java`, `Interp.java`, `Ops.java`, `Values.java`, `WorkspaceView.java`, `MError.java`, `engine/.../PortCompat.java`
- `reference-python/` (the oracle), `tools/export_goldens.py`, `tools/export_kernels.py`
- `engine/src/test/resources/captures.txt`, `extras_S5.txt`
- new: `tools/lab_capture/`, `docs/CAPTURE_KIT.md`, `docs/DEVIATIONS.md`
- shared docs at merge time: `README.md`, `WHAT_TO_DO.md`, `WHAT_LEFT.md`, `Gaplast.md`, `CREDITS.md`, `docs/LAB_COVERAGE.md`, per-directory `FUNCTIONALITY.md` (apply the other sessions' reports here)
- `sessions/S5_*.md`

## Files you must not edit
`ControlLib`, `control/*`, `num/*`, `ode/*`, `OptLib`, `StrLib`, `ExtraLib`, `MoreLib`, `simulink/*`, `render/*`, `plot/*` and the other sessions' `Port*.java` (except to merge, below). Their owners fix function behaviour; you fix display, language and error layers.
If you need a change there, override the function in your own `Port*.java` (it is installed last and wins), or write the request in `sessions/S5_REQUESTS.md` (what, why, the exact lines you would change).

## Scope, in priority order
1. **Capture kit.** One runnable script `tools/lab_capture/lab_capture.m` for the real R2010a PC, built from spec section 12 (`check_2010a.m`, `errors_capture.m`, the per-experiment capture) plus every request in `sessions/S1_CAPTURE.md` to `S4_CAPTURE.md` (if present). It must run with `diary('capture.txt')` so the user copies one text file back, with no photos needed for text output. `docs/CAPTURE_KIT.md` tells a student exactly what to type, what to photograph (figures), and how many minutes it takes. `tools/ingest_capture.py` turns a returned `capture.txt` into `captures.txt` cases in the format `check_captures.sh` already runs, so real R2010a text becomes a regression test.
2. **Known display rules not yet implemented.** From spec section 5 and the captures: `format long`, scale factors (`1.0e+03 *`), integer column width for wider numbers, struct and cell display, `whos`, the index-error wording (`Index exceeds matrix dimensions.`), warning layout. Implement the most likely R2010a version, tag `[V]` in `docs/DEVIATIONS.md` (the spec refers to this file but it is not in the project), and replace as captures arrive.
3. **Oracle sync.** Port the lab-coverage functions the engine already has into `reference-python/labscript` (`place`, `lqr`, `zpk`, `initial`, `stepinfo`, `allmargin`, `bandwidth`, `ord2`, `nichols`, `ngrid`, `fzero`, `unique`, `ismember`, `cumtrapz`, `inline`, `stairs`, `stem`) with NumPy/SciPy, then extend `tools/export_goldens.py` so the oracle covers them. Goal: the oracle can cross-check the engine on every function the labs use.
4. **Merge duty.** When the other sessions' zips are attached, merge their reports: copy each session's owned files, apply the listed hunks, resolve conflicts by ownership, update the shared docs from the "Docs to update" section of each report, add "Ported from" lines to `CREDITS.md`, run all checks.
5. Housekeeping: `WHAT_TO_DO.md` and `Gaplast.md` still say `check_extras` has 64 cases (it has 71 plus the per-session files); `MAKE.md`, `FEATURE_MAP.md`, `TEXTBOOK_FINDINGS.md` are referenced but missing: note them in `docs/DEVIATIONS.md` and stop treating them as inputs.

## Leads from the Octave baseline (`docs/OCTAVE_BASELINE.md`)
Counts are from 19 December 2026. A not-ok case is a question to triage, not automatically a bug.

No Octave baseline applies. Your inputs are: `docs/SPEC_MATLAB2010a_COMPAT.md` (sections 3 to 5 and 12), `docs/R2010A_CAPTURES.md`, `engine/src/test/resources/captures.txt`, the `[V]` list in `WHAT_LEFT.md`, and the other sessions' `S*_CAPTURE.md` files.

## How to work
1. For one function at a time: `sh tools/check_octave.sh fn=NAME v` shows its cases; the case file is `engine/src/test/resources/octave/NAME.txt` (or `pkgcontrol/`). The `%%% name#N` number is the line in the Octave source file.
2. Read the algorithm in the Octave source only if you need it (attach `octave-default.zip` / `pkg-control-main.zip` to the session; they are not in the project).
3. Run the same input through the oracle: `cd reference-python && python3 -c "from labscript.bridge import Session; print(Session(False).run('x=conv([1 2],[1 3])')['out'])"` (many lab-coverage functions are missing there; then check with NumPy/SciPy by hand).
4. Decide per case: **fix** (R2010a behaviour is known or the Octave answer is plainly mathematical), **keep** (Octave-only convention, or R2010a differs: say why), or **[V]** (R2010a behaviour unknown: keep the current behaviour and write a capture request). One row per decision in `sessions/S5_FINDINGS.md`: `case | Octave | engine | oracle | R2010a known? | decision`.
5. Fix in Java. Keep each function small. Add regression cases to `engine/src/test/resources/extras_S5.txt` (same format as `extras.txt`: `@@CASE mode`, script, `@@OUT`, expected text, `@@END`; copy a case from `extras.txt`). Expected text must be checked independently (hand calculation, NumPy/SciPy), not copied from the engine.
6. Record the new passes for your functions: `sh tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`.
7. Run all checks (below). Update `sessions/S5_REPORT.md` (create it at the start, update after every function) so a timed-out session can be continued from the "Next" list.

The existing capture format and runner are `engine/src/test/resources/captures.txt` and `tools/check_captures.sh`. Read both before designing `ingest_capture.py`.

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
- `tools/lab_capture/lab_capture.m` runs in the engine without error (as far as the engine supports `diary`; if not, implement `diary` and `ver`/`version`/`exist` minimal forms) and `docs/CAPTURE_KIT.md` is complete.
- `tools/ingest_capture.py` round-trips a sample capture into `captures.txt` cases that pass.
- The listed display rules are implemented with `[V]` tags and tests, and `docs/DEVIATIONS.md` exists.
- The oracle passes `python3 reference-python/run_tests.py` with the ported functions, and the extended goldens pass in the engine.
- No regression in any check; `sessions/S5_REPORT.md` finished.

## Capture requests (R2010a facts only the lab PC can settle)
This session produces the capture kit; it has no capture requests of its own. When the user returns real R2010a output, the next S5 run ingests it and flips `[V]` rows to verified or to fixes.
