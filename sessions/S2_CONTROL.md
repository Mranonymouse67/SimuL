# S2: Control analysis: algorithm parity with the Octave Control Package

Read `sessions/README.md` first (rules, truth order, report format). This file is your whole assignment.

## Goal
The control-analysis functions the CS 9 to 14 experiments use return the values and shapes MATLAB R2010a's Control System Toolbox returns, checked against the Control Package's own tests and independent NumPy/SciPy calculations.

## Why this is needed
- CS 9 to 14 are entirely control analysis: second-order step and frequency response, root locus, Bode, Nyquist, Nichols, compensators, state-space pole placement, PID tuning (`docs/LAB_COVERAGE.md`).
- Everything is single-input single-output and continuous time (the syllabus is CO3); the engine's models are SISO and real by design.
- Spec section 9: results that students read off (poles, margins, `dcgain`, `damp`, `stepinfo` numbers, `place` gains) are tier T1; automatic time and frequency grids are tier T3.

## Files you own (edit freely)
- `engine/.../PortControl.java` (new functions and overrides)
- `ControlLib.java`, `control/*` (`Tf`, `Ss`, `Lti`, `Responses`, `Model`, ...), `Glue.java`
- `engine/src/test/resources/extras_S2.txt`, `octave_pass/pkgcontrol_*` files, `sessions/S2_*.md`

## Files you must not edit
`Interp`, `Parser`, `Lexer`, `Ops`, `Display`, `Format`, `Builtins`, `ExtraLib`, `MoreLib`, `OptLib`, `render/*`, `plot/*`, `simulink/*`, and the other sessions' `Port*.java`. `ode45`/`ode23` are registered in `ControlLib.java` but belong to S1: do not change them.
If you need a change there, override the function in your own `Port*.java` (it is installed last and wins), or write the request in `sessions/S2_REQUESTS.md` (what, why, the exact lines you would change).

## Scope, in priority order
1. **Wrong or crashing on cases the labs hit:** `damp` (3 errors), `initial` (2), `lsim` (1), `margin` (2 missing), `feedback` (5 missing), `pole` and `zero` (`zero` crashes with `IllegalArgumentException: inner dimensions` in 5 of its cases; find which inputs), `zpk` forms, `ssdata`/`zpkdata`.
2. **Value differences:** `bode` (phase differs by 360 degrees in one case: decide how R2010a continues the phase), `impulse`.
3. **Real R2010a functions missing:** `minreal` for transfer functions (pole-zero cancellation; state-space only if cheap), `inv` and `get` on models if a case reaches them.
4. **Verify, no Octave tests exist:** `stepinfo` against the MathWorks definitions (10% to 90% rise time, 2% settling band, overshoot, peak) and independent numerics; `place` and `lqr` for one input; `margin`/`allmargin`/`bandwidth` on well-known systems.
5. `connect`, `append`, `c2d`, `d2c`, `pade`, MIMO and descriptor (`dss`) cases: parked, record them as `not needed`.

## Leads from the Octave baseline (`docs/OCTAVE_BASELINE.md`)
Counts are from 19 December 2026. A not-ok case is a question to triage, not automatically a bug.

| Function (case file) | ok | not ok | What the not-ok cases say |
|---|---|---|---|
| `pkgcontrol/bode` | 2 | 3 | FAIL x1 "ASSERT: value mismatch (max error N.N)" (source line 252); FAIL x1 "ASSERT: value mismatch (max error N)" (source line 263); MISSING x1 "Undefined function or method 'c2d' for input arguments of type '" (source line 292) |
| `pkgcontrol/impulse` | 1 | 2 | FAIL x1 "ASSERT: value mismatch (max error N.Ne-N)" (source line 99); MISSING x1 "Undefined function or method 'c2d' for input arguments of type '" (source line 110) |
| `pkgcontrol/damp` | 0 | 3 | ERROR x1 "ss: Not enough input arguments." (source line 160); ERROR x2 "Too many output arguments." (source line 184) |
| `pkgcontrol/dcgain` | 5 | 0 | all ok |
| `pkgcontrol/feedback` | 0 | 5 | MISSING x1 "Undefined function or method 'ssdata' for input arguments of typ" (source line 264); MISSING x4 "Undefined function or method 'inv' for input arguments of type '" (source line 275) |
| `pkgcontrol/initial` | 0 | 2 | ERROR x2 "Internal error: ArrayIndexOutOfBoundsException: Index N out of b" (source line 205) |
| `pkgcontrol/lsim` | 0 | 1 | ERROR x1 "Internal error: ArrayIndexOutOfBoundsException: Index N out of b" (source line 392) |
| `pkgcontrol/margin` | 0 | 2 | MISSING x2 "Undefined function or method 'c2d' for input arguments of type '" (source line 472) |
| `pkgcontrol/minreal` | 0 | 15 | MISSING x8 "Undefined function or method 'minreal' for input arguments of ty" (source line 52); MISSING x1 "Undefined function or method '__sl_tb0Npd__' for input arguments" (source line 89); MISSING x6 "Undefined function or method 'dss' for input arguments of type '" (source line 141) |
| `pkgcontrol/place` | 2 | 2 | ERROR x1 "ss: Not enough input arguments." (source line 156); ERROR x1 "Index exceeds matrix dimensions." (source line 188) |
| `pkgcontrol/lqr` | 1 | 0 | all ok |
| `pkgcontrol/pole` | 0 | 5 | ERROR x1 "MIMO/matrix operands are not supported in this build." (source line 75); MISSING x4 "Undefined function or method 'dss' for input arguments of type '" (source line 126) |
| `pkgcontrol/zero` | 0 | 27 | ERROR x6 "ss: Property 'scaled' is not supported in this build." (source line 282); MISSING x10 "Undefined function or method 'dss' for input arguments of type '" (source line 377); MISSING x6 "Undefined function or method 'inv' for input arguments of type '" (source line 404) |
| `pkgcontrol/zpk` | 5 | 8 | MISSING x2 "Undefined function or method 'get' for input arguments of type '" (source line 172); MISSING x3 "Undefined function or method 'zpk' for input arguments of type '" (source line 182); ERROR x1 "zpk: Not enough input arguments." (source line 190) |
| `pkgcontrol/zpkdata` | 0 | 1 | MISSING x1 "Undefined function or method 'zpk' for input arguments of type '" (source line 85) |
| `pkgcontrol/ssdata` | 0 | 1 | ERROR x1 "tf: Numerator and denominator must be numeric row vectors (MIMO " (source line 85) |
| `pkgcontrol/ss` | 0 | 1 | ERROR x1 "tf: Numerator and denominator must be numeric row vectors (MIMO " (source line 268) |
| `pkgcontrol/ctrb` | 1 | 0 | all ok |
| `pkgcontrol/obsv` | 1 | 0 | all ok |
| `pkgcontrol/nyquist` | 1 | 0 | all ok |
| `pkgcontrol/pzmap` | 2 | 0 | all ok |
| `pkgcontrol/rlocus` | 0 | 1 | ERROR x1 "Too many output arguments." (source line 388) |
| `pkgcontrol/c2d` | 0 | 10 | MISSING x1 "Undefined function or method '__sl_ab0Nmd__' for input arguments" (source line 125); MISSING x6 "Undefined function or method 'c2d' for input arguments of type '" (source line 160); ERROR x1 "tf: Numerator and denominator must be numeric row vectors (MIMO " (source line 209) |
| `pkgcontrol/d2c` | 0 | 3 | MISSING x3 "Undefined function or method 'c2d' for input arguments of type '" (source line 102) |
| `pkgcontrol/pade` | 0 | 2 | MISSING x2 "Undefined function or method 'pade' for input arguments of type " (source line 307) |
| `pkgcontrol/connect` | 0 | 4 | MISSING x4 "Undefined function or variable 'Boeing7N'." (source line 276) |

## How to work
1. For one function at a time: `sh tools/check_octave.sh fn=NAME v` shows its cases; the case file is `engine/src/test/resources/octave/NAME.txt` (or `pkgcontrol/`). The `%%% name#N` number is the line in the Octave source file.
2. Read the algorithm in the Octave source only if you need it (attach `octave-default.zip` / `pkg-control-main.zip` to the session; they are not in the project).
3. Run the same input through the oracle: `cd reference-python && python3 -c "from labscript.bridge import Session; print(Session(False).run('x=conv([1 2],[1 3])')['out'])"` (many lab-coverage functions are missing there; then check with NumPy/SciPy by hand).
4. Decide per case: **fix** (R2010a behaviour is known or the Octave answer is plainly mathematical), **keep** (Octave-only convention, or R2010a differs: say why), or **[V]** (R2010a behaviour unknown: keep the current behaviour and write a capture request). One row per decision in `sessions/S2_FINDINGS.md`: `case | Octave | engine | oracle | R2010a known? | decision`.
5. Fix in Java. Keep each function small. Add regression cases to `engine/src/test/resources/extras_S2.txt` (same format as `extras.txt`: `@@CASE mode`, script, `@@OUT`, expected text, `@@END`; copy a case from `extras.txt`). Expected text must be checked independently (hand calculation, NumPy/SciPy), not copied from the engine.
6. Record the new passes for your functions: `sh tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`.
7. Run all checks (below). Update `sessions/S2_REPORT.md` (create it at the start, update after every function) so a timed-out session can be continued from the "Next" list.

Control Package code is built on SLICOT (Fortran). Do not copy SLICOT; port the maths (Ackermann or a plain eigenvalue method for single-input `place`, the Riccati solve for `lqr`) in Java and test it against the Package's numbers.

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
- Every priority 1 and 2 case is `ok` or has a `keep`/`[V]` row; no `Internal error: IllegalArgumentException` left in any control function.
- `minreal` works for SISO transfer functions and matches the Package's cases.
- `stepinfo`, `place`, `lqr`, `margin` have verified `extras_S2.txt` cases.
- No regression in any check; `sessions/S2_REPORT.md` finished.

## Capture requests (R2010a facts only the lab PC can settle)
Bode phase continuity for systems with many poles at the origin; `damp` output ordering and the sign of zero; `stepinfo` struct display layout; `pole`/`zero` ordering for repeated roots; `margin` return values when the margin is infinite (Inf versus NaN frequency). Give each as a command to type on the lab PC and what to photograph, in `sessions/S2_CAPTURE.md`.
