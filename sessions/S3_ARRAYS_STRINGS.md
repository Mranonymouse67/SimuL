# S3: Arrays, sets and strings: the helpers that decide what gets printed

Read `sessions/README.md` first (rules, truth order, report format). This file is your whole assignment.

## Goal
The array, set and string helpers that lab scripts use for building vectors and printing results behave as in MATLAB R2010a, including the places where R2010a differs from current Octave and current MATLAB.

## Why this is needed
- Every lab script prints: `num2str`, `int2str`, `strcat`, `strtrim`, `fprintf` titles and labels. A different `num2str` format is visible to the student at once.
- Lab scripts build vectors with `repmat`, `circshift`, `fliplr`, `logspace`, `unique`, `ismember`, `meshgrid`, `magic`.
- R2010a is older than most of what Octave tests: for example R2010a has no `'stable'` option in `unique` and no implicit expansion, so strict mode must still reject them (spec section 3).

## Files you own (edit freely)
- `engine/.../PortArrays.java` (new functions and overrides)
- `StrLib.java`
- the bodies of the functions in your scope wherever they live (`Builtins.java` strings and arrays sections, `ExtraLib.java`, `MoreLib.java`): touch only those function bodies, one small hunk each, and list the hunks in your report
- `engine/src/test/resources/extras_S3.txt`, `octave_pass/` files for your functions, `sessions/S3_*.md`

## Files you must not edit
`Interp`, `Parser`, `Lexer`, `Ops`, `Display`, `Format`, `ControlLib`, `control/*`, `render/*`, `plot/*`, `simulink/*`, `OptLib`, `num/*`, and the other sessions' `Port*.java`.
If you need a change there, override the function in your own `Port*.java` (it is installed last and wins), or write the request in `sessions/S3_REQUESTS.md` (what, why, the exact lines you would change).

## Scope, in priority order
1. **Printing helpers first (highest impact):** `num2str` (scalar, vector, matrix, integer, negative, `num2str(x,N)` and format-string forms), `int2str`, `strcat` (R2010a removes trailing white space of character inputs: check against the spec and decide), `strtrim`.
2. **Set functions:** `unique` (R2010a returns the index of the *last* occurrence by default [V]; `'first'`, `'last'`, `'rows'` exist; `'stable'` must not), `ismember` (numbers, rows, cell arrays of strings).
3. **Array helpers:** `repmat`, `circshift` (with `dim`), `fliplr`, `flipud`, `logspace`, `meshgrid` (2-D and 3-D forms), `cell2mat`, `magic`, `isequal` (many arguments, NaN is not equal).
4. Octave-only options (`omitnan`, `'stable'`, `strsplit`, `columns`/`rows`): keep undefined, record `not in R2010a`.

## Leads from the Octave baseline (`docs/OCTAVE_BASELINE.md`)
Counts are from 19 December 2026. A not-ok case is a question to triage, not automatically a bug.

| Function (case file) | ok | not ok | What the not-ok cases say |
|---|---|---|---|
| `octave/ismember` | 12 | 22 | MISSING x15 "Undefined function or method 'ismember' for input arguments of t" (source line 222); FAIL x5 "ASSERT: size mismatch" (source line 295); ERROR x1 "vertcat: Multi-row char arrays are not supported in this build." (source line 320) |
| `octave/unique` | 12 | 28 | FAIL x11 "ASSERT: size mismatch" (source line 297); MISSING x6 "Undefined function or method 'unique' for input arguments of typ" (source line 304); MISSING x1 "Undefined function or method 'ctranspose' for input arguments of" (source line 306) |
| `octave/circshift` | 0 | 10 | MISSING x10 "Undefined function or method 'circshift' for input arguments of " (source line 137) |
| `octave/repmat` | 24 | 20 | ERROR x4 "repmat: Input must not be empty." (source line 150); FAIL x4 "ASSERT: size mismatch" (source line 157); ERROR x12 "N-dimensional arrays are not supported in this build." (source line 194) |
| `octave/cell2mat` | 1 | 11 | ERROR x1 "cell2mat: Input argument must be a cell array." (source line 101); FAIL x1 "ASSERT: size mismatch" (source line 102); ERROR x1 "N-dimensional arrays are not supported in this build." (source line 103) |
| `octave/meshgrid` | 0 | 4 | ERROR x1 "Too many output arguments." (source line 104); MISSING x3 "Undefined function or method 'size_equal' for input arguments of" (source line 115) |
| `octave/fliplr` | 4 | 3 | ERROR x3 "N-dimensional arrays are not supported in this build." (source line 61) |
| `octave/flipud` | 4 | 3 | ERROR x3 "N-dimensional arrays are not supported in this build." (source line 60) |
| `octave/isequal` | 67 | 46 | FAIL x1 "ASSERT: value mismatch (exact)" (source line 353); ERROR x5 "vertcat: Multi-row char arrays are not supported in this build." (source line 367); MISSING x2 "Undefined function or method 'single' for input arguments of typ" (source line 377) |
| `octave/logspace` | 0 | 6 | FAIL x1 "ASSERT: condition failed" (source line 100); FAIL x5 "ASSERT: NaN mismatch" (source line 119) |
| `octave/magic` | 5 | 0 | all ok |
| `octave/num2str` | 10 | 24 | ERROR x1 "vertcat: Multi-row char arrays are not supported in this build." (source line 219); FAIL x10 "ASSERT: string mismatch" (source line 220); MISSING x3 "Undefined function or variable 'NA'." (source line 239) |
| `octave/int2str` | 5 | 1 | ERROR x1 "vertcat: Multi-row char arrays are not supported in this build." (source line 109) |
| `octave/strcat` | 7 | 12 | FAIL x5 "ASSERT: cell or struct mismatch" (source line 134); ERROR x3 "vertcat: Multi-row char arrays are not supported in this build." (source line 140); FAIL x2 "ASSERT: condition failed" (source line 153) |
| `octave/strtrim` | 3 | 3 | ERROR x1 "vertcat: Multi-row char arrays are not supported in this build." (source line 88); FAIL x2 "ASSERT: cell or struct mismatch" (source line 89) |

## How to work
1. For one function at a time: `sh tools/check_octave.sh fn=NAME v` shows its cases; the case file is `engine/src/test/resources/octave/NAME.txt` (or `pkgcontrol/`). The `%%% name#N` number is the line in the Octave source file.
2. Read the algorithm in the Octave source only if you need it (attach `octave-default.zip` / `pkg-control-main.zip` to the session; they are not in the project).
3. Run the same input through the oracle: `cd reference-python && python3 -c "from labscript.bridge import Session; print(Session(False).run('x=conv([1 2],[1 3])')['out'])"` (many lab-coverage functions are missing there; then check with NumPy/SciPy by hand).
4. Decide per case: **fix** (R2010a behaviour is known or the Octave answer is plainly mathematical), **keep** (Octave-only convention, or R2010a differs: say why), or **[V]** (R2010a behaviour unknown: keep the current behaviour and write a capture request). One row per decision in `sessions/S3_FINDINGS.md`: `case | Octave | engine | oracle | R2010a known? | decision`.
5. Fix in Java. Keep each function small. Add regression cases to `engine/src/test/resources/extras_S3.txt` (same format as `extras.txt`: `@@CASE mode`, script, `@@OUT`, expected text, `@@END`; copy a case from `extras.txt`). Expected text must be checked independently (hand calculation, NumPy/SciPy), not copied from the engine.
6. Record the new passes for your functions: `sh tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`.
7. Run all checks (below). Update `sessions/S3_REPORT.md` (create it at the start, update after every function) so a timed-out session can be continued from the "Next" list.

Before changing a printing helper, read `docs/SPEC_MATLAB2010a_COMPAT.md` section 5 and `docs/R2010A_CAPTURES.md`: they hold the display facts already settled by real photos. Do not change what those fix.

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
- Every priority 1 function has no unexplained `FAIL`/`ERROR`: fixed, or `keep`/`[V]` with a reason.
- `unique` and `ismember` handle the R2010a forms and reject post-R2010a options in strict mode.
- No regression in any check; `sessions/S3_REPORT.md` finished.

## Capture requests (R2010a facts only the lab PC can settle)
`num2str` of non-integers, negatives, matrices and `num2str(x,N)`; `strcat` with trailing blanks; `unique` index outputs on repeated values; `int2str` of x.5 (rounding direction). Each as a command to type on the lab PC and what to photograph, in `sessions/S3_CAPTURE.md`.
