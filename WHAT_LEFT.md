# WHAT'S LEFT (merged project: S1 + S2 + S3 + S4 + S5 + locusfix)

Snapshot: 20 December 2026 (after S6). Master priority list: `WHAT_TO_DO.md`. Gap summary: `Gaplast.md`. Merge log: `sessions/MERGE.md`.
Scope: the software experiments in `docs/SYLLABUS_CS.md` (9 to 14) and `docs/SYLLABUS_PS.md` (1 to 10). Legend: [x] done, [ ] todo, [V] needs a real R2010a.

**One line:** the engine is finished for every lab script we can imagine and passes every offline check. What remains is (1) things only you can do: compile the app, try it on a phone, and run the capture kit on the lab PC; (2) engine fixes that wait for those captures; (3) a short list of engine and tooling work that waits for nothing.

## 1. Only you can do these (nothing else counts until 1.1 works)
- [ ] **1.1 First real build.** Push to GitHub, let `build-debug.yml` build the APK, fix whatever the Kotlin compiler reports. The Kotlin UI has **never been compiled**; Gradle/AGP versions are copied from EspM and unverified.
- [ ] **1.2 Try it on a phone.** Every menu, Workspace and History panels, console colours, figure tool modes (zoom, pan, data tips), rotation, the Stop button releasing a pending `input`/`ginput`, figure share as PNG, bundled examples, dark figure theme, the `.mdl`/`.m` Import button.
- [ ] **1.3 Phone speed and APK size.** Unmeasured (1e6-iteration loop: 0.7 s on a desktop JVM). Heaviest: Newton-Raphson load flow, `ode45` swing curves, Simulink runs. APK should be a few MB.
- [ ] **1.4 Run the capture kit on the lab PC (R2010a).** `docs/CAPTURE_KIT.md`: copy `tools/lab_capture/lab_capture.m` and `lc_run.m`, type `lab_capture`, send back `capture.txt`, then `python3 tools/ingest_capture.py capture.txt`. **406 cases** (322 display/error/function cases from S5 + 75 from the S1 to S4 requests + 9 from S6). This settles most `[V]` rows in `docs/DEVIATIONS.md` (D1 to D23).
- [ ] **1.5 Photos and files the kit cannot capture** (figures, files, script-level errors): the six photos of `docs/CAPTURE_KIT.md` (a to f); the four hand-typed error lines; S4 C-4 (`rlocus(G); sgrid` with the Gain data tip, expect gain 48 at 2.83 rad/s); S4 C-11 (run `examples/experiments/ps03_loadflow.m` and photograph the text); S4 C-15 (avr model scope and `size(tout)`); and the most valuable item, **S4 C-14: real `.mdl` files saved by the lab's Simulink** (avr, agc single and two-area, swing, PID/Ziegler-Nichols). They show how the PID block and any masked subsystem are stored; the importer has never read a file written by MATLAB.
- [ ] **1.6 Run the actual lab scripts** from the college manual on R2010a and compare (the 17 scripts in `examples/experiments/` are written by us, verified against NumPy/SciPy only).
- [ ] **1.7** Add the source-code link to About once the repository address is known (GPL).

## 2. Engine work that waits for a capture (do it when the answer is known; never change to Octave behaviour just to pass an Octave case)
| Item | Waits for | Where |
|---|---|---|
| `bandwidth` is grid-limited: 4.1100 vs exact 4.1125 for `tf(10,[1 3 10])`, 2.542372 vs 2.544039 for `tf(4,[1 2 4])`. If R2010a is exact, refine with bisection/Brent, then add the golden to `tools/export_goldens.py` (S4 and S5 both asked) | `s4_c9_bandwidth_long`, `s4_c1_bandwidth` | `ExtraLib.bandwidth` |
| `conv` shape argument and orientation; `deconv` orientation (5 Octave cases); `polyfit` `mu` shape and `S.R` sign; `residue` order; `optimset`/`odeset`/`sol` display | `s1_*` | `PortNumerics` |
| `quadl`: replace adaptive Gauss-Legendre by MATLAB's Gauss-Lobatto so the printed value and `fcnt` match; `fzero` exit flags -5/-6, MaxIter/MaxFunEvals, 4th output; `ode45` default step count | `s1_quadl_long`, `s1_fzero_*`, `s1_ode45_default_long`, `s4_c13_ode45_steps` | `OptLib`, `PortNumerics` |
| `damp` order and the damping of a pole at the origin; `minreal` wording and 3rd argument; `margin` with infinite margin (Inf/NaN); Bode phase across lightly damped poles and several origin poles (analytic phase tracking would change `Responses.unwrapDeg`, which `Plotter` also uses); `zpk(5)`/`tf(5)` static-gain display; `get` error wording | `s2_*`, `s4_c3`, `s4_c8` | `PortControl`, `ControlLib`, `Responses` |
| `num2str` of non-finite, complex and very large numbers (1e16, 2^512); `unique` index orientation (first or last occurrence); `strtrim` of blanks size; `int2str` ties; `ismember` lowest or highest index; `strcat` blank rules | `s3_*` | `PortArrays` |
| `format short e / long e / short g / long g / bank` are accepted and ignored (D2) | real layout | `Display` |
| Display guesses [V]: integer column width, scale-factor and e-format thresholds, cell/struct/function-handle display, `whos` (and byte counts for cell/struct), `ss`/`damp` display, index-error wording, warning prefix, printf exponent digits (D14), integer types and `single` (D11), multi-row char arrays (D12), sign of zero in `damp`, eigenvector signs and root order for hard cases, `det` rounding, `poly` of a matrix, default plot colours/widths/ticks, auto time/frequency grids, `rlocus` gain range and branch order, `lsim` hold method, LTI sum without cancellation | the kit | `Display`, `Ops`, `Responses`, `Plotter` |
| Not reproduced from the lab-PC photos: "Attempt to execute SCRIPT step as a function", the `impulse` usage hint, the "not a valid target for an assignment" syntax message | photos / kit | `Interp`, `Parser` |
| Simulink: apply `BlockParameterDefaults` values in `SlModel` if a real file needs it; PID block storage and masked subsystems | C-14 | `MdlParser`, `SlModel` |

## 3. Work that waits for nothing
(Octave-related items 1 to 3 below are packaged as one session: `sessions/S6_OCTAVE_FOLLOWUP.md`.)
- [x] **Multi-row char arrays** (S6): `[a;b]` of equal-width rows, `char(a,b,...)`, `char(cellstr)`, one-row-per-line display, `[2x2 char]` inside cells. Also done (S6b): `strvcat`, numeric `char(65,66)`, and `strcat` of char matrices (rows trimmed, joined, padded; the blank rules are [V]). Still not done: `cellstr` of a matrix.
- [ ] **Python oracle sync** (`reference-python/labscript/lab.py`; every addition gets a golden in `tools/export_goldens.py`): from S5 `zpk initial stepinfo allmargin nichols ngrid stairs stem inline`; from S1 `conv` (oracle always returns a row; engine follows the longer input), `residue`, `polyint(p,k)`, `polyfit`/`polyval` with `S`/`mu`/`delta`, `interp1` (all methods, extrap), `spline`, `pchip`, matrix `trapz`/`cumtrapz`, `optimset`/`odeset`; from S2 3-output `damp`, `minreal`, `inv`, `get`, `ssdata`, ss-preserving algebra. Until then `extras*.txt` (NumPy/SciPy snapshots) are the source of truth for these.
- [x] **Octave case files regenerated** with the current extractor (S6): 950 cases, `octave_pass/` re-pinned at 558 ok. Re-run only when the extractor changes.
- [x] **Multi-output `ss`** (S6b): `step`, `impulse` and `lsim` called with output arguments now return one column per output (N-by-p). Plotting a multi-output model with `step(sys)`, `impulse(sys)` or `lsim` raises "Plotting a model with more than one output is not supported in this build" instead of silently drawing the first output; `initial` still plots every output. `*`, `+`, `feedback`, `inv`, `minreal` and `damp` still refuse or use the first output.
- [ ] **`To Workspace` default `MaxDataPoints` = 1000** silently drops the start of a long run (as R2010a does). A warning in the app when the limit is hit would help students; R2010a gives none [V].
- [ ] Add `[w]=bandwidth(tf(10,[1 3 10]))` to the goldens once `bandwidth` is exact.
- [ ] Octave leftovers (561 ok, 49 FAIL, 155 MISSING, 185 ERROR): nearly all Octave-only behaviour, N-d arrays, multi-row char or functions outside the syllabus. Most blocked names: `sprand dss NA interp2 single fsolve c2d sparse mat2cell rows size_equal evalc flintmax full pade`. Do not build them without a lab script that uses them.

## 4. Known gaps and the parked list (not needed by the syllabus unless a lab script uses them; move an item out of this list in the same change that builds it)
- Language: cs-list assignment (struct arrays are done); nested/sub-function scoping; N-d arrays (`bode` returns Nx1, not 1x1xN); real integer classes.
- Control: models are real, SISO (and SIMO only through `ss`/`initial`); no time delays (`InputDelay` raises an error), `c2d`/`d2c`/`canon`/`pade`, discrete-time responses (`step` on a model with a sample time raises an error), `connect`/`append`, `dss`, `zgrid`, `dstep`; `lqr` and `place` are single-input only (Kautsky-Nichols not implemented); rlocus/Nyquist auto grids can differ by one sample or tick from LAPACK-based results.
- Numerics: `fsolve`, `interp2`, `ode15s`, sparse, `null`, `roots` with complex coefficients, `ppval`/`mkpp`/`spline` pp form. (`integral` is not in R2010a.)
- Strings/IO: `fopen` family, `save`/`load`, `help`/`which`/`cd`/`dir`. (`strsplit`, `pid`, `pidtune`, `isrow`, `iscolumn` are not in R2010a and must stay undefined in strict mode.)
- Plots: `hist`, `pie`, `polar`, 3-D (`mesh`/`surf`), `plotyy`, handle graphics (`gca`/`set`/`get`), legend location, `print`/`saveas`.
- Simulink: diagram viewer/editor in the app, discrete blocks, Transport Delay, other PID forms, lookup tables, zero-crossing detection, SimPowerSystems and PV Array blocks (PS 9 and PS 10 run as full scripts instead).

## 5. Housekeeping
- [ ] `MAKE.md`, `FEATURE_MAP.md`, `TEXTBOOK_FINDINGS.md` (referred to by the spec) are not in the project and are no longer treated as inputs.
- [ ] After the first real capture: triage `docs/CAPTURE_DIFF.md` row by row (fix the engine, or document in `docs/DEVIATIONS.md`; real text is never edited to match the engine) and move passing rows into `captures_lab.txt`.
- [ ] Keep every check green before each change (all offline, Java 17+; `check_octave.sh` takes no `quiet` argument):

| Check | Now |
|---|---|
| `tools/check_engine.sh` (goldens + Android-API lint) | 253/253 |
| `tools/check_extras.sh` (`extras.txt` 72, S1 12, S2 10, S3 12, S4 8, S5 11, S6 7, `extras_merge.txt` 4) | 136/136 |
| `tools/check_kernels.sh` | 592/592 |
| `tools/check_simulink.sh` | 49/49 |
| `tools/check_experiments.sh` (17 scripts, 154 keys vs NumPy/SciPy) | 0 mismatches |
| `tools/check_captures.sh` (11 photographed cases) | 11/11 |
| `tools/check_capture_kit.sh` (kit self-test) | 406/406 |
| `tools/check_render.sh`, `check_workspace.sh`, `check_cancel.sh` | 316807/316807, 3/3, pass |
| `tools/check_octave.sh` (no regressions against `octave_pass/`) | 561 ok / 49 FAIL / 155 MISSING / 185 ERROR |
| `python3 reference-python/run_tests.py` | 12/12 |

## 6. Done (for the record)
- [x] Build system (EspM), `:engine` Java module, `:app` Kotlin shell (uncompiled); Python reference engine; Java port stages 1 to 4 and 6 (core, numerics, control, plotting/ode, host hooks); Simulink signal-flow slice with Derivative and continuous PID blocks.
- [x] **S1 numerics**: `conv` (R2010a orientation), `polyint(p,k)`, `polyfit [p,S,mu]`, `polyval [y,delta]`, `residue`, `trapz`/`cumtrapz` matrix and `dim`, `optimset`/`optimget`, `odeset`/`odeget`, `sol = ode45/ode23`, full `interp1`, `spline`, `pchip`, option-aware `fzero`/`fminsearch`/`fminbnd`; Octave harness fixes.
- [x] **S2 control**: `ss` algebra that stays state-space, `inv`, `get`, `ssdata`, `zpk(k)`, `[z,gain]=zero`, 3-output `damp`, `minreal`, clear MIMO errors; `stepinfo`, `place`, `lqr`, `margin` verified.
- [x] **S3 arrays/strings**: `num2str`, `strcat`, `strtrim`, `int2str`, `unique`, `ismember`, `circshift`, `logspace`, `cell2mat`.
- [x] **S4 experiments**: 16 lab-style scripts (CS 9 to 14, PS 1 to 10) verified against NumPy/SciPy (154 keys); two-area AGC model `agc2.mdl`; importer reads library-linked blocks and a BOM; `power_lab.m` probes fixed.
- [x] **S5 fidelity**: capture kit and ingest tool, `format long` digits, `c(i,:) = {..}`, `lasterr`, `diary`/`version`/`ver`/`computer`/`delete`, `eval(try,catch)`, strict-mode `isrow`/`iscolumn`, `docs/DEVIATIONS.md`, oracle additions (`cumtrapz unique ismember fzero ord2 place acker lqr bandwidth`), 17 new goldens.
- [x] **locusfix**: `rlocus` picks its gain range from the actual pole movement, refines adaptively, and keeps all branches of an improper system.
- [x] **Merge**: five session zips + locusfix three-way merged onto the common base; docs-to-update applied (credits, coverage, baseline, spec, deviations D16 to D23); capture kit extended by the S1 to S4 requests; one cross-session regression fixed (S2's `ss` check rejected multi-output models used by S4's `cs13_state_space`) and the SISO-only algebra now refuses them clearly.
- [x] Licence: GPL-3.0-or-later (`LICENSE`), credits in `CREDITS.md` and the About text.
