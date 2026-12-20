# Gap list: how far LabScript is from real use

Target: the software experiments in `docs/SYLLABUS_CS.md` and `docs/SYLLABUS_PS.md`. The prioritised master list is `WHAT_TO_DO.md`; keep this file in step with it.

Snapshot of 20 December 2026 (merged S1 to S5 + locusfix). Update it when a gap closes (see `WHAT_TO_BUILD.md` section 6).

**Summary:** the engine is well along, but the app is not usable in a lab yet.

## Status
| Part | Where it stands |
|---|---|
| Engine | Ported. Matches the Python reference on 253/253 golden and 592/592 kernel cases; the lab-coverage additions and the five sessions have 129 regression cases (`tools/check_extras.sh`), checked against NumPy/SciPy; 17 experiment scripts match NumPy/SciPy on 154 keys; 539 Octave-derived cases pass |
| Match with real MATLAB R2010a | **Unknown.** Nothing has been compared with it yet |
| Android app | Four-tab UI written (console, figures with tips and zoom, editor, settings). The drawing logic is tested in Java; the Kotlin code has **never been compiled or run** |
| APK | Not yet seen to build or run on a phone |

## Wrong result without any error (fix first)
- [x] `tf`/`ss`/`zpk` with `'InputDelay'`/`'OutputDelay'` used to ignore the delay; a non-zero delay now raises "Time delays are not supported in this build" (real delays are still a gap, see `WHAT_TO_DO.md` section 4).
- [x] `rlocfind(G,point)` used to return a complex gain; it now returns the real gain whose poles come closest to the point (best understanding of MATLAB, [V]).

## Commands tried that fail as undefined
- [ ] Control: `c2d`, `canon`, `pid`, `pidtune` (the last two did not exist in R2010a), MIMO models
- [ ] Plots: `plotyy`, `mesh`/`surf`, `gca`/`set`/`get`, `print`/`saveas` (`bar` done)
- [x] Added in the engine-gaps pass: `ode23`, `bsxfun`, `magic`, `cell2mat`, `bar`, struct arrays (`bus(1).V`), `sys.a` / `G.num` field access on models. `strsplit` is not in R2010a and stays undefined.
- [x] Added later: `persistent` (real per-function semantics), `quad`, `quadl`, `fminsearch`, `fminbnd`, `regexp`, `regexpi`, `type`
- [x] Added in the lab-coverage pass (see `docs/LAB_COVERAGE.md`): complex linear algebra and trig, `squeeze`, `sind`/`cosd`/`tand`/`asind`/`acosd`/`atand`, `expm`, `svd`, `cond`, `place`, `lqr`, `ord2`, `zpk`, `zpkdata`, `initial`, `stepinfo`, `bandwidth`, `allmargin`, `nichols`, `ngrid`, `fzero`, `unique`, `ismember`, `cumtrapz`, `inline`, `stairs`, `stem`

This is a sample, not a complete list. More are listed in `WHAT_LEFT.md` and `docs/SPEC_MATLAB2010a_COMPAT.md`.

- [x] Simulink signal-flow models (`sim`, `new_system`, `add_block`, `add_line`, `set_param`, `.mdl` import) run in the engine; Derivative and continuous PID Controller blocks work (CS 14). The app has an Import button for `.mdl` files (uncompiled) but no diagram view. SimPowerSystems blocks and discrete blocks are unsupported (clear errors).

## Ran without errors (results not checked against MATLAB)
`examples/cs9_step_family.m`, `rlocus`, `bode`, `nyquist`, `margin`

## Order of work
1. [ ] Make it build: push to GitHub, check that the APK installs and runs a command.
2. [~] Draw figures in the app: written (`FigureView`, `render` package); only counts once step 1 shows it builds.
3. [ ] Run the lab scripts on a real R2010a and compare the output.
4. [ ] Add missing functions, chosen by what the actual experiments use.

## Also missing
- `input`, `ginput` and `pause` are connected in the app code (dialog, tap on figure, sleep) but untested on a device.
- `MAKE.md`, `FEATURE_MAP.md` and `TEXTBOOK_FINDINGS.md`, which the spec refers to, are not in the project, so the list of lab experiments is unknown.
- Speed on a phone is unmeasured (a 1e6-iteration loop takes about 0.7 s on a desktop JVM). Load flow, `ode45` and Simulink runs are the heaviest cases.
- The Python reference lacks the lab-coverage functions (`place`, `lqr`, `zpk`, `initial` and others); they are covered only by `engine/src/test/resources/extras.txt`.
- Simulink: a real R2010a `.mdl` has never been read by the importer; two-area AGC (`agc2.mdl`) and PS 9/PS 10 full scripts are done.
- Not yet in the engine: time delays (`InputDelay` raises an error), `c2d`, `canon`, discrete-time responses (`step` on a model with a sample time raises an error).
