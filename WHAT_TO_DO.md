# What to do next

Snapshot of 20 December 2026 (merged S1 to S5 + locusfix; the ordered remainder is `WHAT_LEFT.md`). Scope = the software experiments in `docs/SYLLABUS_CS.md` and `docs/SYLLABUS_PS.md`.
Companion files: `Gaplast.md` (gap list), `WHAT_LEFT.md` (stage checklist), `docs/LAB_COVERAGE.md` (per-experiment status).
Update this file when an item closes (see `WHAT_TO_BUILD.md` section 6).

**State in one line:** the engine (including Simulink signal-flow models) is solid for the lab scripts we could imagine, and the Android UI is written, but **the app has never been compiled or run**, and nothing has been compared with real MATLAB R2010a.

## 1. Blockers (the app is not usable in a lab until these are done)
- [ ] **First real build.** Push to GitHub, let `build-debug.yml` produce the APK, fix whatever the Kotlin compiler finds (the UI code has never been compiled), install it, run one command on a phone. Nothing else counts until this works.
- [ ] **Try the UI on a phone.** Four tabs are written (console, figures with data tips and zoom, editor, settings) with the `input`, `pause` and `ginput` hooks. The drawing logic is tested in Java (`tools/check_render.sh`); the Kotlin side is untested.
- [ ] **Speed on a phone.** A 1e6-iteration loop takes about 0.7 s on a desktop JVM (including JVM start). Phone speed is unmeasured; Newton-Raphson load flow, `ode45` swing curves and Simulink runs are the heaviest cases.

## 2. Wrong results without an error
- [x] `tf/ss/zpk(...,'InputDelay',x)` used to drop the delay silently. Now a non-zero `InputDelay`/`OutputDelay`/`ioDelay` raises "Time delays are not supported in this build"; zero delays, `Name`, `Notes`, `UserData`, `InputName`, `OutputName` and `Ts` are accepted; any other property raises "Property '...' is not supported in this build."
- [x] `rlocfind(G, point)` used to return a complex gain when the point was off the locus. It now returns the real gain K >= 0 whose closed-loop poles come closest to the point (exactly `-den/num` when the point is on the locus) and the poles at that K. This is our best understanding of MATLAB's behaviour: **unverified [V]**.
- [ ] Still true: nothing proves the other `[V]` guesses match R2010a (see section 5).

## 3. Simulink
The engine now runs signal-flow models: `.mdl` import, `new_system`/`add_block`/`add_line`/`set_param`, `sim`, scopes drawn as figures (`engine/.../simulink/FUNCTIONALITY.md`, `tools/check_simulink.sh`, 45 cases). The example models in `examples/simulink/` were written for this project from memory of the R2010a text layout, **not saved by a real Simulink**.
- [x] **Derivative block** and **PID Controller block** (CS 14): done and tested against theory (`examples/simulink/pid_zn.mdl`, `examples/cs14_pid_zn.m`). [V] The PID block's `.mdl` layout is from memory: if the lab's PID is a masked subsystem, send the model.
- [ ] **Discrete blocks** (Unit Delay, Zero-Order Hold, discrete Transfer Fcn): deliberately not built; no syllabus experiment uses them (`WHAT_TO_BUILD.md` rule 1). Build if a lab model needs them.
- [ ] **SimPowerSystems / PV Array blocks** (PS 9, PS 10 name them): not possible; use the script route.
- [ ] **In the app:** an Import button (Editor tab) copies a `.m` or `.mdl` file from the phone into the scripts folder; written but **never compiled or run**. There is still no diagram viewer. Scopes already come out as figures.
- [ ] Try a real `.mdl` from the lab PC. The importer was never run on a file saved by MATLAB.

## 4. Engine gaps that matter for the syllabus
Chosen by what the experiments use, not by completeness:
- [ ] `c2d` and `canon`. The syllabus is continuous-time only (CO3), so no experiment needs them; discrete models now make `step`/`impulse`/`lsim` fail with a clear error instead of returning wrong numbers.
- [x] Struct arrays (`bus(1).V`) and read-only field access on models (`sys.a`, `G.num`). Not built: assigning to a model property, `get`/`set` on models.
- [x] `bar` (grouped; not stacked/hist).
- [ ] Plot commands: `plotyy`, `gca`/`set`/`get`, `print`/`saveas`, `mesh`/`surf`.
- [x] `ode23`, `bsxfun`, `cell2mat`, `magic`. `strsplit` is left out on purpose: it is not in R2010a.
- [ ] Time delays (`pade`, `InputDelay`) if a Control experiment needs them; today they raise an error (section 2).
- [ ] MIMO models and complex-coefficient transfer functions (models are real SISO only).
Do not add anything no experiment uses unless asked (`WHAT_TO_BUILD.md` section 0).

- [x] `persistent` (was treated as `global`), `quad`, `quadl`, `fminsearch`, `fminbnd`, `regexp`, `regexpi`, `type`. [V] `fminsearch`/`fminbnd` follow MATLAB's algorithms but the last digits are unchecked against R2010a.

## 5. Verification against the real thing
- [ ] Run the actual lab scripts from the college manual and compare with output from a real R2010a. The probe scripts in `examples/lab_probe/` were written for this review.
- [ ] Goldens only prove parity with the Python oracle, not with MATLAB. Many display formats (for example `RiseTime: [0.81879]` in struct display, `stepinfo` field layout, `bandwidth`, `allmargin`) are marked [V] and should be checked first.
- [ ] Automatic axis limits and time/frequency grids for `step`, `bode`, `nyquist`, `rlocus` differ in detail from MATLAB; compare plots by eye.

## 5b. Octave comparison and parallel sessions (new, 19 December 2026)
- [x] Harness: `tools/octave_extract.py` + `tools/check_octave.sh` run 950 cases derived from GNU Octave and the Octave Control Package through the engine. Baseline in `docs/OCTAVE_BASELINE.md`: 358 ok at the start, **539 ok** after the five sessions, **561 ok** after S6. Cases that pass are pinned in `engine/src/test/resources/octave_pass/`.
- [x] The five parallel work packages (S1 numerics, S2 control, S3 arrays and strings, S4 the 16 experiments, S5 R2010a fidelity) are done and merged (`sessions/MERGE.md`); each report's `Next` list is folded into `WHAT_LEFT.md`.
- [x] S6 (20 December): case files regenerated, multi-row char arrays, `rank(A,tol)`, `char(a,b)`, `struct([])`; **558 ok**; plus `strvcat`, `strcat` of char matrices and multi-output `step`/`impulse`/`lsim`; three-way table in `docs/OCTAVE_THREEWAY.md`, decisions in `sessions/S6_FINDINGS.md`.
- [ ] Port only what the syllabus reaches; the "parked" list in `sessions/README.md` (`plotyy`, `mesh`, `print`, `c2d`, MIMO, delays, discrete) stays unbuilt unless a lab script needs it. This supersedes the wish-list in section 4 for those items.

## 6. Housekeeping
- [ ] The Python oracle (`reference-python/`) has drifted: it still lacks `zpk initial stepinfo allmargin nichols ngrid stairs stem inline` and the S1/S2 additions (full list in `WHAT_LEFT.md` section 3). Those are covered only by `engine/src/test/resources/extras.txt` (snapshots checked against NumPy/SciPy). Port them to the oracle or keep treating `extras.txt` as the source of truth.
- [x] `rlocfind()` with no arguments crashed the oracle; fixed, with a golden. `isrow`/`iscolumn` are now undefined in strict mode in both engines (the Java engine had them defined by mistake).
- [x] Licence: GPL-3.0-or-later (`LICENSE`), credits to GNU Octave and the Octave Control Package in `CREDITS.md`, README section, and the app's About text. Still to do: add the source-code link to About once the repository address is known.
- [ ] `MAKE.md`, `FEATURE_MAP.md`, `TEXTBOOK_FINDINGS.md` (referred to by the spec) are not in the project.
- [ ] Keep the checks green before each change: `tools/check_engine.sh` (253 goldens + Android-API lint), `tools/check_kernels.sh` (592), `tools/check_extras.sh` (72 in `extras.txt` plus 57 in `extras_*.txt`), `tools/check_simulink.sh` (49), `tools/check_experiments.sh` (17 scripts, 154 keys), `tools/check_octave.sh` (no regressions; 539 ok), `tools/check_render.sh` (figure drawing), `tools/check_capture_kit.sh` (capture kit self-test), and `python3 reference-python/run_tests.py` (12).

- [ ] **Run the capture kit on the lab PC** (`docs/CAPTURE_KIT.md`, now 406 cases including the S1 to S4 requests), then `python3 tools/ingest_capture.py capture.txt`. This replaces most `[V]` rows in `docs/DEVIATIONS.md` with real R2010a text.
