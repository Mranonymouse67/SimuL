# S1 findings: decisions per not-ok Octave case

Columns: case group | Octave | engine before | oracle | R2010a known? | decision. "[M]" = recalled from MATLAB's own source or docs, not seen on a real R2010a; "[V]" = unverified, see `S1_CAPTURE.md`. Case ids are `octave/<function>#<line in the Octave source>`.

## P1: polynomials

| Cases | Octave | Engine before | Oracle | R2010a | Decision |
|---|---|---|---|---|---|
| conv #84 #108 #124-#128 (orientation) | output follows the longer input, a tie follows the second (source comment: "adapt the shape to the longest input") | always a row | always a row | [M] MATLAB's conv.m builds the result from the longer vector | **fix**: same rule, [V] capture C1 |
| conv with `'same'`/`'valid'` | supported (follows the first input) | third argument silently ignored (returned the full result) | not supported | [V] shape argument may not exist in R2010a | **fix** (implemented, superset): a script written for R2010a never uses it, so no harm; [V] C1 |
| conv with complex input | supported | real only | real only | yes, MATLAB supports it | **fix** |
| conv with a matrix argument | error | flattened it | flattened it | [M] "A and B must be vectors." | **fix** (error) |
| deconv #107 #112 #117 #145 | q and r oriented like y | always rows | always rows | unknown | **keep** [V] C2 |
| deconv #131 | relative error 2.2e-15 vs tolerance 2.2e-15 | long division | - | rounding order | **keep** (last-bit noise, tier T1 is 1e-10) |
| roots #137 (1e-200 / 1e200 coefficients) | single root | two roots | - | extreme scaling | **keep**, not needed |
| roots #138 (complex coefficients) | supported | error "not supported" | - | MATLAB supports | **keep**, not needed: no lab polynomial is complex |
| polyint #70 (`polyint(p,k)`) | constant of integration k | second argument ignored | ignored | yes, documented | **fix**; result stays a row [V] C3 |
| polyfit #233 #235 (logical `n`), #261 #293 (`S.yf`), #276 (complex) | Octave-only extras | - | - | not in R2010a | **keep**: not R2010a |
| polyfit `[p,S]`, `[p,S,mu]` (#238 #250 and others) | S fields R, df, normr (plus Octave extras) | "Too many output arguments" | none | yes, R2010a documents R, df, normr and mu | **fix**: S has R (LAPACK sign convention), df, normr; mu = [mean std] as a row [V] C4 |
| polyval `[y,delta]`, `polyval(p,x,S,mu)` | supported | not supported | none | yes | **fix**, delta checked against NumPy |
| polyval `single` cases (6) | needs class `single` | - | - | R2010a has single | **keep**, not needed: no lab uses single |
| residue (8 cases) | `[r,p,k,e]` and inverse form | **not implemented** | not implemented | yes | **fix** (port of Octave residue/mpoles/rresidue); pole order |p| descending [V] C6 |
| residue #322 (`prepad`), #354 (`mpoles`) | Octave-only helper functions | - | - | `prepad`, `mpoles` are not R2010a | **keep** |

## P2: calculus and solvers

| Cases | Octave | Engine before | R2010a | Decision |
|---|---|---|---|---|
| trapz/cumtrapz matrix input, `dim`, `trapz(Y,dim)` | supported | vectors only; `trapz(Y,dim)` unsupported | yes | **fix** |
| trapz #135 #136 `cumtrapz(1,y)` (scalar x = spacing) | supported | error | [V] probably newer than R2010a | **keep** [V] C7 |
| trapz/cumtrapz N-d (`dim` = 3) | supported | - | yes but the engine is 2-D | **keep**, not needed |
| fzero/fminsearch/fminbnd options (10+7+6 cases) | `optimset`, TolX/TolFun/MaxIter/MaxFunEvals | options ignored, `optimset` missing | yes | **fix**: `optimset`, `optimget`, the three solvers read the options |
| fzero #553 #587 #592 (exit codes 0, -5, -6) and 4th output | returns exit flags | errors / 3 outputs | [V] | **keep** [V] C10 |
| fminsearch #548 (iteration-limited result), #554 (problem struct) | Octave's own Nelder-Mead variant | follows MATLAB's algorithm | `fminsearch(problem)` is newer | **keep** |
| fminbnd #347 (step function) | edge case | - | - | **keep** |
| quadl (3 not ok) | Gauss-Lobatto | adaptive Gauss-Legendre | MATLAB uses Gauss-Lobatto | **keep**; results agree to the default 1e-6 tolerance, the node sequence (and `fcnt`) differs: low priority, noted for a later session |
| ode45/ode23 `sol = ode45(...)` (13 cases) | returns a struct | returned `t` only (wrong) | yes, documented | **fix**: struct with solver, x, y (no Refine) [V] C9 |
| odeset (name abbreviations, struct input) | supported | pairs only, any name | yes | **fix**: full R2010a option fields, case-insensitive, unique abbreviation, `odeset(old,new)`; `odeget` added [V] C9 |
| ode45 #445 #449 (backward integration) | tolerance 1e-2 | error 0.0119 | - | **keep**: step selection differs at tolerance level |
| ode45 Events, NonNegative, complex state, sparse, evalc | supported | - | Events exist, rest rare | **keep**, not needed by any experiment |
| interp1 | all methods, matrix Y, extrap, previous/next/pp | linear only, 3 arguments | nearest, linear, spline, pchip, cubic, matrix Y, 'extrap', extrapval are R2010a | **fix** (full R2010a forms, checked against SciPy CubicSpline/PCHIP) |
| interp1 `previous`, `next`, `left`, `right`, `pp` (about 60 cases) | supported | passed only because the method was ignored | not in R2010a (added in R2014 or later) | **keep**: now an error. 24 previously "passing" ids were removed from the baseline for this reason |
| interp1 `NA` (13), complex (14) | Octave NA, complex data | - | - | **keep** |
| spline(x,y,xi), pchip(x,y,xi) | supported | **missing** | yes | **fix** (value forms); the pp form and clamped end slopes give a clear error |

## P3

| Function | Decision |
|---|---|
| trace #55-#59 | **keep**: R2010a's trace rejects non-square matrices ("Matrix must be square.") [M] |
| null (4), interp2 (30) | **not needed**: no experiment uses them (`null` would also need singular vectors the engine does not expose) |
| expm, cross, rank | **keep**: remaining cases need N-d arrays, `sparse`, `full`, or are exact-equality last-bit cases |

## Harness changes (tools, not engine)
The extractor lost the continuation lines of multi-line shared-variable assignments (all later polyfit cases had a syntax error), did not register `%!function` helpers (about 50 blocked ODE cases), and kept `<*bug-id>` tags. Fixed; `--only` added so a session can regenerate just its own functions. The runner now registers helper functions per case file and checks the baseline only for the functions it ran.
