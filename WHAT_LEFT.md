# WHAT'S LEFT

The prioritised master list of what is left is `WHAT_TO_DO.md`; this file is the stage checklist.

Scope: the software experiments in `docs/SYLLABUS_CS.md` (9 to 14) and `docs/SYLLABUS_PS.md` (1 to 10). Check new work against them.
See also `Gaplast.md` for the current gap summary.

Legend: [x] done, [ ] todo, [V] needs verification on a real R2010a.

## Done
- [x] Build system adopted from EspM (wrapper 9.4.1, AGP 9.2.0, catalog, workflows) + `:engine` Java module + `:app` Kotlin shell (**not built by me: no Gradle/Android toolchain here; push to GitHub Actions to confirm**)
- [x] Python reference engine, 12 test groups green (`python3 reference-python/run_tests.py`)
- [x] 236 golden cases exported from the oracle; Java harness compiles and runs them offline: `tools/check_engine.sh` (currently **236/236**); `tools/check_extras.sh` runs 64 more cases for the lab-coverage additions

## Java port stages (each stage ends with `tools/check_engine.sh` improving; report the score)
1. [x] Core: Values, Lexer, Parser, Ops, Display, Interp, core builtins (math, strings, fprintf/num2str, workspace) -> display/errors/language/files goldens
2. [x] Numerics: `Mat` kernels (LU/inv/det/solve, QR lstsq, eig, SVD), roots/poly/conv/deconv/polyfit/polyval -> poly/linalg goldens
3. [x] Control: TF/SS algebra, step/impulse/lsim (own expm), bode/nyquist/margin, rlocus/rlocfind, pzmap, conversions -> control goldens
4. [x] Plotting model + JSON scene + tips/characteristics + `ode45` -> add scene goldens (JSON compare) and ode goldens
5. [~] Kotlin UI written (R2010a desktop copy: menus, toolbars, docked panels, figure window with its own menus and tool modes, Start menu) but **never compiled**; the drawing logic is tested in Java (`tools/check_render.sh`). Next: push to GitHub Actions, fix whatever the Kotlin compiler reports, then run on a phone
6. [x] Host hooks wired in the engine (`input`, `pause`, `ginput` for `gtext`/`rlocfind`); the UI side of `Host` is part of stage 5

## Known gaps carried over from the reference (do after the port)
- `persistent` acts like `global`; cs-list assignment (struct arrays are done); nested/sub-function scoping
- N-d arrays: `bode` returns Nx1 not 1x1xN; multi-row char arrays; real integer types
- Control: c2d/d2c, dstep, residue, canon, pade, minreal, MIMO, zgrid (zpk, nichols/ngrid, place, lqr, ord2, stepinfo, initial, allmargin, bandwidth now done: `docs/LAB_COVERAGE.md`)
- Numerics: fminsearch, quad/integral, fsolve, interp2, ode15s (fzero, cumtrapz, ode23 done)
- Strings/IO: regexp, strsplit, fopen family, save/load, help/type/which/cd/dir
- Plots: hist/pie/polar/3-D/plotyy, handle graphics (gca/set/get), legend location, print/saveas (stairs, stem, bar done)
- Simulink: `.mdl` importer, script API and solver for signal-flow blocks are done (`simulink/FUNCTIONALITY.md`). Derivative and PID Controller (continuous) are done for CS 14; the app has an Import button for `.mdl`/`.m` files (uncompiled). Still missing: diagram viewer/editor in the app, discrete blocks, Transport Delay, other PID forms, lookup tables, zero-crossing detection, SimPowerSystems blocks (PS 9 line models), real R2010a `.mdl` samples to test the importer against [V]
- `lqr` and `place` are single-input only (Kautsky-Nichols for multi-input is not implemented)

## [V] guesses to verify (turn each into a hand-written golden from a lab-PC capture)
Integer column width (`max(digits,3)+3`), format long digits, scale-factor thresholds, e-format thresholds, complex layout, cell/struct/function-handle display, whos/damp/ss display, index-error wording (`Index exceeds matrix dimensions.` vs `Attempted to access ...`), syntax-error caret layout, warning blank-line prefix, exact charpoly vs eig noise in ss2tf/poly, printf exponent digits, auto time/frequency grids, rlocus gain range/branch order, lsim hold method, default plot colours/widths/ticks, LTI sum without cancellation.
**The goldens only prove parity with the Python oracle, not with MATLAB.**

- [x] Simulink engine slice: `tools/check_simulink.sh` **45/45**

## Android checks still open
- First CI run of this project (versions copied from EspM; unverified in this sandbox)
- Phone performance of the engine; APK size should be a few MB

## R2010a retarget
- [x] Strict mode: `isrow` and `iscolumn` are undefined in both the reference engine and the Java engine (they are hidden at lookup time; the Java engine had them defined in strict mode until this was fixed, because `Builtins` is built before `strict` is set). Goldens cover strict, extended and `exist`
- [V] Check other functions and defaults against a real R2010a
- [x] Settled by the lab-PC photos (`docs/R2010A_CAPTURES.md`, `tools/check_captures.sh` 11/11): complex-vector layout, `zpk` display, blank line after every error, syntax-error layout and the three syntax messages, Workspace panel columns, pole-zero data tip layout. No longer `[V]`: "complex layout" and "syntax-error caret layout" in the list above
- [ ] Not reproduced from the photos: "Attempt to execute SCRIPT step as a function" (a user script named like a function), the `impulse` usage hint, the "not a valid target for an assignment" syntax message

## Java port progress (golden score 236/236, kernel score 592/592)
- [x] Stage 1: core interpreter
- [x] Stage 2: numerics (interpreter-side `Linalg`, kernel-side `num` package)
- [x] Stage 3: control (`control` package + `ControlLib`)
- [x] Stage 4: plotting model, scene JSON, tips, characteristics, `ode45` (`plot`, `ode` packages + `PlotLib`)
- [x] Scene, tip and characteristics parity with the oracle is tested through `Session` (`tools/check_kernels.sh`)
- [~] Stage 5: Kotlin UI written, not compiled. Renderer (`render` package) tested: 74 figures at 3 sizes, transforms, zoom, pan, pick
- [~] UI redesign (R2010a desktop) written, uncompiled: wide screens (600 dp and up) dock the panels side by side, narrow screens show one at a time. Still to check on a phone: every menu, the Workspace and History panels, console colours, figure tool modes, rotation
- [~] UI gaps written, uncompiled (see `app/.../ui/FUNCTIONALITY.md`): Stop button, figure share as PNG, bundled examples, dark figure theme, measured tick-label widths. Still to check on a real phone: all of these, and that a pending `input`/`ginput` is released by Stop
- [x] All reference builtins are in Java (`MoreLib.java`)
- [x] Fixed `strfind` crash in the reference engine
- [V] Check integer conversions, `whos` layout and `regexprep` syntax on a real R2010a
- [ ] Control models are SISO and real only (inherited from the reference)
- [ ] Auto grids and axis limits can differ by one sample or tick from LAPACK-based results when a pole sits on a boundary (last-bit noise); the generators skip those systems
- [x] Reference bug fixed during the port: `tfdata` returned broken cells (numpy object arrays); `rlocfind()` with no arguments crashed the oracle; it now gives "Not enough input arguments." like the Java engine (golden added)
- [ ] Bug fixed in the Java lexer: an imaginary literal now ends a value, so `[-1+2i -1-2i]` has two elements
- [V] Sign of zero in `damp` output, eigenvector signs, root order for hard cases (our QR deflation order vs LAPACK)
- [V] Confirm `det` rounding and `poly` of a matrix on a real R2010a
