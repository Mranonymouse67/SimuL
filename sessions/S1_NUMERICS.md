# S1: Numerics: polynomials, calculus, solvers

Read `sessions/README.md` first (rules, truth order, report format). This file is your whole assignment.

## Goal
The polynomial, integration, root-finding, optimisation and ODE functions that lab scripts call give the same numbers and shapes as MATLAB R2010a, proven against Octave's own tests and the Python oracle.

## Why this is needed
- CS 9 to 14 build transfer functions with `conv`, find poles with `roots`, check with `poly`/`polyval`, and may use `residue` for partial fractions.
- PS 3 to 5 solve linear systems and iterate load flows; PS 6 and PS 7 integrate the swing and AGC equations with `ode45`; analysis scripts use `trapz`, `fzero`, `interp1` (`docs/LAB_COVERAGE.md`).
- Spec section 9: `conv`, `deconv`, `roots`, `poly`, `polyfit`, `polyval` must be exact to about 1e-10 (tier T1); `ode45`, `fzero`, `fminsearch`, `interp1` must follow MATLAB's documented algorithm so printed sample points match (tier T2).

## Files you own (edit freely)
- `engine/src/main/java/com/labscript/engine/PortNumerics.java` (new functions and overrides)
- `engine/.../num/*`, `engine/.../ode/*`, `OptLib.java`, `Poly.java`
- the bodies of the functions in your scope wherever they live (`Builtins.java`, `ExtraLib.java`, `MoreLib.java`): touch only those function bodies, one small hunk each, and list the hunks in your report
- `engine/src/test/resources/extras_S1.txt`, `octave_pass/` files for your functions, `sessions/S1_*.md`

## Files you must not edit
`Interp`, `Parser`, `Lexer`, `Ops`, `Display`, `Format`, `ControlLib`, `control/*`, `render/*`, `plot/*`, `simulink/*`, and the other sessions' `Port*.java`. Note: `ode45` and `ode23` are registered in `ControlLib.java`; leave that file alone and register your replacement in `PortNumerics`.
If you need a change there, override the function in your own `Port*.java` (it is installed last and wins), or write the request in `sessions/S1_REQUESTS.md` (what, why, the exact lines you would change).

## Scope, in priority order
1. **P1, used by every control lab (spec tier T1):** `conv`, `deconv`, `roots`, `polyfit`, `polyval`, `poly`, `polyint`, `polyder`, and `residue` (not implemented at all; needed for partial fractions).
2. **P2, used by the power labs:** `ode45` and `ode23` (add `odeset`/`odeget` with `RelTol`, `AbsTol`, `MaxStep`, `InitialStep`, `Refine`; other options raise a clear error), `trapz` and `cumtrapz` (matrix input, `dim`, `x`/`y` forms), `fzero` and `fminsearch`/`fminbnd` (with `optimset` `TolX`/`Display`), `interp1` (linear default, then `nearest`, `spline`, `cubic`), `quadl`.
3. **P3, only if cheap:** `expm`, `rank`, `null`, `trace`, `cross`, `interp2`.
4. `fsolve` is an Optimization Toolbox function, not in base R2010a: parked.

## Leads from the Octave baseline (`docs/OCTAVE_BASELINE.md`)
Counts are from 19 December 2026. A not-ok case is a question to triage, not automatically a bug.

| Function (case file) | ok | not ok | What the not-ok cases say |
|---|---|---|---|
| `octave/conv` | 10 | 7 | FAIL x5 "ASSERT: size mismatch" (source line 84); FAIL x2 "ASSERT: value mismatch (exact)" (source line 108) |
| `octave/deconv` | 5 | 5 | FAIL x4 "ASSERT: size mismatch" (source line 107); FAIL x1 "ASSERT: value mismatch (max error N.Ne-N)" (source line 131) |
| `octave/roots` | 5 | 2 | FAIL x1 "ASSERT: size mismatch" (source line 137); ERROR x1 "roots: Complex input to 'roots' is not supported in this build." (source line 138) |
| `octave/polyfit` | 2 | 14 | FAIL x2 "ASSERT: size mismatch" (source line 233); ERROR x2 "Too many output arguments." (source line 238); ERROR x10 "/     /" (source line 261) |
| `octave/polyval` | 6 | 8 | ERROR x2 "Too many output arguments." (source line 114); MISSING x6 "Undefined function or method 'single' for input arguments of typ" (source line 167) |
| `octave/poly` | 5 | 0 | all ok |
| `octave/polyint` | 1 | 1 | FAIL x1 "ASSERT: value mismatch (exact)" (source line 70) |
| `octave/polyder` | 2 | 0 | all ok |
| `octave/residue` | 0 | 8 | MISSING x8 "Undefined function or method 'residue' for input arguments of ty" (source line 322) |
| `octave/trapz` | 6 | 13 | ERROR x5 "trapz: LENGTH(X) must equal the length of the first non-singleto" (source line 135); ERROR x6 "trapz: Matrix input to 'trapz' is not supported in this build." (source line 145); ERROR x2 "assert <*N> (trapz (ones (N,N), N), zeros (N,N)) /             /" (source line 152) |
| `octave/cumtrapz` | 5 | 15 | ERROR x10 "cumtrapz: Vectors must be the same lengths." (source line 128); FAIL x5 "ASSERT: value mismatch (exact)" (source line 143) |
| `octave/expm` | 2 | 5 | MISSING x2 "Undefined function or variable 'e'." (source line 151); FAIL x1 "ASSERT: value mismatch (exact)" (source line 155); MISSING x2 "Undefined function or method 'full' for input arguments of type " (source line 156) |
| `octave/cross` | 2 | 4 | ERROR x1 "cross: A and B must be N-element vectors." (source line 155); ERROR x2 "cat: N-dimensional arrays are not supported in this build." (source line 162); FAIL x1 "ASSERT: size mismatch" (source line 174) |
| `octave/null` | 0 | 4 | MISSING x3 "Undefined function or method 'rows' for input arguments of type " (source line 82); MISSING x1 "Undefined function or method 'null' for input arguments of type " (source line 122) |
| `octave/rank` | 8 | 1 | FAIL x1 "ASSERT: value mismatch (exact)" (source line 157) |
| `octave/trace` | 2 | 4 | ERROR x4 "trace: Matrix must be square." (source line 55) |
| `octave/fzero` | 0 | 10 | MISSING x8 "Undefined function or method 'optimset' for input arguments of t" (source line 539); ERROR x1 "assert <*N> (fzero (@ (x) x, N), N) /             /" (source line 542); ERROR x1 "assert <*N> (fzero (@ (x) x + N, N), -N) /             /" (source line 543) |
| `octave/fminsearch` | 1 | 6 | MISSING x4 "Undefined function or method 'optimset' for input arguments of t" (source line 543); MISSING x2 "Undefined function or method 'fail' for input arguments of type " (source line 596) |
| `octave/fminbnd` | 0 | 6 | MISSING x6 "Undefined function or method 'optimset' for input arguments of t" (source line 343) |
| `octave/quadl` | 2 | 3 | MISSING x1 "Undefined function or variable 'a'." (source line 187); FAIL x1 "ASSERT: condition failed" (source line 191); MISSING x1 "Undefined function or method 'single' for input arguments of typ" (source line 198) |
| `octave/interp1` | 117 | 89 | MISSING x17 "Undefined function or variable 'NA'." (source line 505); ERROR x28 "interp1: X and Y must be vectors of the same length (at least N)" (source line 512); ERROR x14 "assert <*N> ... /             /" (source line 514) |
| `octave/interp2` | 0 | 30 | MISSING x1 "Undefined function or variable 'NA'." (source line 576); ERROR x12 "expected = ... /               /" (source line 643); MISSING x17 "Undefined function or method 'interp2' for input arguments of ty" (source line 742) |
| `octave/ode23` | 1 | 30 | MISSING x22 "Undefined function or method 'fpol' for input arguments of type " (source line 398); MISSING x2 "Undefined function or variable 'fref'." (source line 409); ERROR x3 "Attempt to reference field of non-structure array." (source line 440) |
| `octave/ode45` | 1 | 33 | MISSING x25 "Undefined function or method 'fpol' for input arguments of type " (source line 397); MISSING x3 "Undefined function or variable 'fref'." (source line 411); ERROR x3 "Attempt to reference field of non-structure array." (source line 455) |

## How to work
1. For one function at a time: `sh tools/check_octave.sh fn=NAME v` shows its cases; the case file is `engine/src/test/resources/octave/NAME.txt` (or `pkgcontrol/`). The `%%% name#N` number is the line in the Octave source file.
2. Read the algorithm in the Octave source only if you need it (attach `octave-default.zip` / `pkg-control-main.zip` to the session; they are not in the project).
3. Run the same input through the oracle: `cd reference-python && python3 -c "from labscript.bridge import Session; print(Session(False).run('x=conv([1 2],[1 3])')['out'])"` (many lab-coverage functions are missing there; then check with NumPy/SciPy by hand).
4. Decide per case: **fix** (R2010a behaviour is known or the Octave answer is plainly mathematical), **keep** (Octave-only convention, or R2010a differs: say why), or **[V]** (R2010a behaviour unknown: keep the current behaviour and write a capture request). One row per decision in `sessions/S1_FINDINGS.md`: `case | Octave | engine | oracle | R2010a known? | decision`.
5. Fix in Java. Keep each function small. Add regression cases to `engine/src/test/resources/extras_S1.txt` (same format as `extras.txt`: `@@CASE mode`, script, `@@OUT`, expected text, `@@END`; copy a case from `extras.txt`). Expected text must be checked independently (hand calculation, NumPy/SciPy), not copied from the engine.
6. Record the new passes for your functions: `sh tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`.
7. Run all checks (below). Update `sessions/S1_REPORT.md` (create it at the start, update after every function) so a timed-out session can be continued from the "Next" list.

Known R2010a points to check (all from memory, tag [V] if unsure): output orientation of `conv` and `deconv`; `roots` of an all-zero or empty input; `polyfit` returning `[p,S,mu]`; `trapz` on matrices works down the first non-singleton dimension; `ode45` default `RelTol` 1e-3 and `AbsTol` 1e-6 with `Refine` 4 (spec section 9).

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
- Every P1 function has no `FAIL` or `ERROR` case left unexplained: each is fixed or has a `keep`/`[V]` row in the findings file.
- `residue` exists and matches NumPy/SciPy `residue` on the Octave cases.
- `ode45`/`ode23` accept `odeset` options and agree with the oracle's sample points on the existing goldens.
- No regression in any check; `sessions/S1_REPORT.md` finished.

## Capture requests (R2010a facts only the lab PC can settle)
List every behaviour you had to guess (orientation of `conv`/`deconv`/`roots` results, `residue` pole ordering, `ode45` output step count for a given tolerance, `interp1` extrapolation value `NaN`) as a command to type on the R2010a lab PC plus what to photograph. Write them in `sessions/S1_CAPTURE.md`.
