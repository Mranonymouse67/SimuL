# S4 report

Session: S4 (the 16 lab experiments end to end, Simulink). Started from project snapshot: `LabScript-sessions.zip` (19 Dec 2026) with `docs/`, `tools/`, `examples/`, `reference-python/` taken from the earlier snapshot `LabScript-updated (6).zip` (the sessions zip as first uploaded did not contain them). Status: **done** (all "Done when" items met).

## Done
- Broken probes fixed: `power_lab.m` P3b (full 4-block Jacobian NR, V2 = 0.99134027 at -4.6623033 deg), P7b and P7c (9-state two-area AGC, by `step` and `ode45`). Both checked against SciPy.
- 16 lab-manual-style scripts in `examples/experiments/` (CS 9 to 14, PS 1 to 10), each with figures, `fprintf` output and `KEY` lines. All run in strict (R2010a) mode.
- `examples/experiments/verify_numpy.py`: independent NumPy/SciPy values for every key; `compare_engine_numpy.py` / `tools/check_experiments.sh` run all scripts and compare. Result: 17 scripts, 154 keys, 0 mismatches.
- `docs/EXPERIMENTS.md`: per-experiment table (script, key numbers, how verified, bugs) and the full 154-key table.
- Simulink: new `agc2.mdl` (two-area, 29 blocks, generator `make_agc2.py`); `sl_models.m` runs avr, agc1, agc2, swing, pid_zn, statefb through `sim` and matches SciPy (worst 4e-5). Importer hardening: byte order mark, library-linked (`Reference`) blocks such as the PID Controller, inline-closed blocks.
- Regression cases: `extras_S4.txt` (8, expected values from NumPy), `simulink.txt` 45 -> 49.
- `LabProbe`: `%@mdlfile PATH` directive.
- Engine bugs: one found (`bandwidth` 7e-4 low), written up in `S4_REQUESTS.md`; the engine's other functions used by the 16 experiments all matched.

## Next (a new session continues from here, top first)
1. Process the lab-PC captures in `sessions/S4_CAPTURE.md` (C-14, a real `.mdl`, is the most valuable: it settles how the PID block and any masked subsystems are stored).
2. If `bandwidth` in R2010a is exact (C-9), fix `ExtraLib.bandwidth` (not an S4 file).
3. Apply `BlockParameterDefaults` values in `SlModel` when a real file shows it is needed.
4. Optional (parked): discrete blocks, Transport Delay, a Simulink diagram viewer in the app.

## Decisions
See `sessions/S4_FINDINGS.md`.

## Files changed
- owned files: `examples/experiments/*` (new), `examples/simulink/agc2.mdl`, `make_agc2.py`, `agc2_lab.m` (new), `examples/lab_probe/power_lab.m` (P3b, P7b, P7c), `docs/EXPERIMENTS.md` (new), `docs/LAB_COVERAGE.md`, `engine/.../simulink/MdlParser.java`, `SlModel.java`, `engine/src/test/resources/extras_S4.txt` (new), `simulink.txt` (cases appended), `sessions/S4_*.md`, `tools/check_experiments.sh` (new), `FUNCTIONALITY.md` sections in `simulink/`, `engine/src/test/java/.../`, `tools/` (45 -> 49 cases).
- hunks in files you do not own: `engine/src/test/java/com/labscript/engine/LabProbe.java`, `main`: reads `%@mdlfile PATH` lines and registers the file (test harness only; needed so probes and experiments can call `sim`). Nothing in `Interp`, `Parser`, `ControlLib`, `ExtraLib` or any other restricted file.

## Ported from (for CREDITS.md)
Nothing ported from Octave in this session.

## Docs to update (applied by S5)
- WHAT_LEFT.md: add `tools/check_experiments.sh` (17 scripts, 154 keys); Simulink gap list: "real R2010a `.mdl` samples" still open, importer now also reads `Reference` blocks and a BOM; `check_simulink.sh` is now 49 cases.
- README.md / WHAT_TO_DO.md: mention `docs/EXPERIMENTS.md` and `examples/experiments/`.
- Gaplast.md: two-area AGC model done; PS 9 and PS 10 run as full scripts.

## Check results at the end
```
check_engine.sh:    236/236 golden cases pass
check_extras.sh:    extras.txt 71/71, extras_S4.txt 8/8
check_kernels.sh:   592/592 kernel cases pass
check_simulink.sh:  49/49 simulink cases pass
check_captures.sh:  11/11 golden cases pass
check_workspace.sh: 3/3; check_cancel.sh: pass; check_render.sh: 316807/316807
check_octave.sh:    TOTAL 358 ok / 96 FAIL / 314 MISSING / 187 ERROR; no regressions against octave_pass
reference-python/run_tests.py: 12/12 passed
check_experiments.sh: 17 scripts run, 0 script failures, 154 keys compared, 0 mismatches
```

## Capture requests
See `sessions/S4_CAPTURE.md` (16 items, C-14 is the real `.mdl`).
