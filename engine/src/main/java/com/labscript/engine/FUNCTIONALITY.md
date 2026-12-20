# Java engine (`:engine`)

**Status: stages 1-4 done.** Interpreter, numerics, control, plotting model and ODE are ported and wired into `Session`. Golden score: **236/236**; kernel score: **592/592** (`tools/check_kernels.sh`). The Kotlin UI is not built yet.

## Files
| File | Functionality |
|---|---|
| `Session.java` | public API used by the app |
| `Lexer.java`, `Parser.java` | MATLAB source to syntax tree, including command syntax and R2010a syntax errors |
| `Interp.java` | variables, globals, assignment, control flow, anonymous and user functions, scripts, `.m` files, error traces |
| `CLinalg.java` | Complex LU solve, determinant and 1-norm (used by `inv`, `\`, `det`) |
| `ExtraLib.java` | Lab-driven additions: `sind`..`atand`, `squeeze`, `expm`, `svd`, `cond`, `place` (single input), `lqr` (single input), `ord2`, `zpk`/`zpkdata`, `initial`, `stepinfo` (a model, or `stepinfo(y,t[,yfinal])` on data), `bandwidth` (-3 dB, as MATLAB), `allmargin`, `nichols`/`ngrid`, `fzero`, `unique`, `ismember`, `cumtrapz`, `inline`, `stairs`, `stem` |
| `Values.java` | 2-D double (real or complex), logical and char arrays, cells, structs, function handles |
| `Ops.java` | operators, linear and least squares solve with warnings, ranges, indexing, deletion, concatenation (char matrices: rows of equal width stack with `[a;b]`; `Display` prints one row per line and `[RxC char]` inside a cell; `char(a,b,...)` and `char(cellstr)` pad with blanks; `rank(A,tol)` uses the tolerance; `struct([])` is a 0x0 struct array; `strvcat` drops empty strings; `strcat` of char matrices works row by row [V]). `control/Responses.java`: `step`/`impulse`/`lsim` with output arguments return every output of a multi-output `ss` (N-by-p); the plotting forms refuse such models |
| `Linalg.java` | eigenvalues and eigenvectors, singular values, rank, least squares, polynomial roots |
| `Builtins.java` | constants, elementary maths, reductions, `sort find max min`, linear algebra and polynomials, strings and printing, cells, structs, workspace commands |
| `WorkspaceView.java` | rows for the Workspace panel `{name, value, min, max, class}` sorted capitals first; `Session.workspace()` returns them (value rules in `docs/R2010A_CAPTURES.md`) |
| `Display.java`, `Format.java` | `format short/long/compact/loose` output and C-style number formatting; shows `tf`/`ss` models |
| `MError.java` | runtime and syntax error text |
| `LtiValue.java` | interpreter value (class `tf` or `ss`) wrapping a control `Model` |
| `Glue.java` | conversions between interpreter `Mat` (column-major) and the kernels' row arrays, argument checks, kernel-error mapping |
| `ControlLib.java` | builtins `tf ss tf2ss ss2tf tf2zp zp2tf series parallel feedback cloop pole zero dcgain evalfr tfdata ctrb obsv acker damp step impulse lsim bode nyquist margin pzmap rlocus rlocfind ode45 odeset polyder polyint`, and the operators `+ - * / ^` on models |
| `PlotLib.java` | builtins `plot semilogx semilogy loglog figure gcf close clf hold subplot title xlabel ylabel legend grid axis xlim ylim text gtext sgrid` |
| `OptLib.java` | `quad quadl` (adaptive Simpson / adaptive 10-point Gauss-Legendre, tolerance 1e-6, integrand must be vectorised), `fminsearch` (MATLAB's Nelder-Mead steps, TolX = TolFun = 1e-4, options argument ignored), `fminbnd` (golden section + parabolic, TolX 1e-4) |
| `StrLib.java` | `regexp regexpi` (Java regex syntax; `match tokens names start end tokenExtents split once` and the usual flags; `names` holds the first match only; cell-array input is rejected), `type` (prints a user file) |
| `MoreLib.java` | array shaping (`reshape repmat meshgrid`...), `trapz interp1 diff std var`, `rand randn`, integer conversions, `mat2str str2num str2double strfind regexprep`, struct and cell helpers, `isequal`, `who whos` |
| `HostLib.java` | `input`, `pause` (through `Host`), `tic`, `toc` (timer per interpreter) |

## Pure kernels (no dependency on the interpreter; tested by `tools/check_kernels.sh`)
| Package | Functionality |
|---|---|
| `num` | `Linalg` (LU, inverse, determinant, rcond, Jacobi SVD, least squares, Hessenberg + shifted-QR eigenvalues, eigenvectors, `expm`, `charpoly`), `Poly` (roots, poly, conv, deconv, polyval, polyfit, polyder, polyint), `Cplx`, `CFmt` (C `%g`, `%e`, `%f`) |
| `control` | `Tf`, `Ss` (with R2010a display text), `Lti` (conversions, algebra, pole/zero/dcgain/evalfr/ctrb/obsv/acker/damp), `Responses` (simulation with exact discretisation, automatic time and frequency grids, margins, root locus, rlocfind) |
| `plot` | `Plotter` (figures, axes, lines, MATLAB-style limits and ticks, scene JSON, data tips, characteristics), `Curve`, `BodeCurve`, `Json` |
| `render` | figure scene to drawing operations, hit testing, zoom and pan, data-tip overlay (see `render/FUNCTIONALITY.md`) |
| `ode` | `Ode45` (Dormand-Prince with MATLAB step control and refine) |

`com.labscript.engine.Linalg` (interpreter side, `Mat`-based) and `com.labscript.engine.num.Linalg` (kernel side, `double[][]`) are separate implementations; the kernels are used by control, roots-of-companion and polyfit code.

## Session
- `run(code)` returns Command Window text (`\f` = `clc`) and the ids of figures changed by the run.
- `setFile(name, source)` registers an in-memory `.m` file; files in `cwd` are also found.
- `scene(fig)` returns the figure as JSON (`{}` if the figure does not exist); `tip(fig, axis, line, x, y)` and `characteristics(fig, axis, line, item)` return JSON.
- `setHost` hooks: `input`, `pause`, and `ginput` (used by `gtext` and `rlocfind` without a point). With no host, `gtext` places the text at the axes centre, `rlocfind` and `input` raise an error, and `pause` does nothing.
- Model constructors `tf`, `ss`, `zpk` take an optional sample time and property/value pairs (`Glue.modelOptions`): non-zero `InputDelay`/`OutputDelay`/`ioDelay` raise "Time delays are not supported in this build"; `Name`, `Notes`, `UserData`, `InputName`, `OutputName` are ignored; other properties raise an error.
- `rlocfind(G, s0)` returns the real gain K >= 0 whose closed-loop poles come closest to `s0` (exact when `s0` is on the locus) [V against R2010a].

## Strict and extended mode
## Struct arrays, model properties and other additions (engine-gaps pass)
- **Struct arrays** (`Values.StructA`; a 1x1 struct stays a `Struct`). Built with `s(k).f = v` (any `k`, fields added to every element as in MATLAB), `s(end+1) = struct(...)`, `struct('f', {a, b, c})` (cell arguments of equal size give a struct array, size-1 cells and plain values are repeated, `struct('f', {})` is 0x0), `[s1 s2]`. Read with `s(k)`, `s(k).f`, `s(k).f(i)`, `s(k).a.b`, cs-lists `[s.f]` and `{s.f}`, deletion `s(k) = []`. `size numel length isempty isstruct isfield fieldnames rmfield isequal arrayfun` accept them. `s.f` on a larger array returns the first element's field (R2010a behaviour) [V].
  Errors: `Subscripted assignment between dissimilar structures.` (different field sets), `Reference to non-existent field 'x'.`, `Concatenation operator is not allowed for structures with different field names.` [V wording]. Display is `1x3 struct array with fields:` followed by the field names [V layout].
- **Model properties** (read only): `G.num{1}` (padded to the denominator length), `G.den{1}`, `Z.z{1}`, `Z.p{1}`, `Z.k`, `S.a S.b S.c S.d S.e S.StateName`, and for all models `Ts Variable Name Notes UserData InputDelay OutputDelay ioDelay InputName OutputName`. Names are case-insensitive. Only the properties of the model's own type exist (`G.a` on a `tf` is an error, as in MATLAB). Assigning to a property (`G.Ts = 1`) and `get`/`set` on models are not built.
- `ode23` (Bogacki-Shampine, MATLAB step control, same options as `ode45`, default Refine 1, cubic Hermite output at requested times) in `ode/Ode23.java`.
- `bar(y)`, `bar(x, y)`, `bar(x, Y, width)`: one filled series per column of `Y`, grouped bars, default width 0.8, axis one spacing past the outer bars and down to zero. `'stacked'`, `'hist'`, `'histc'` raise an error. Bars are scene lines with `meta.bar` and are drawn as filled rectangles by `FigureRenderer`.
- `magic(n)` (all n; `magic(2)` is `[4 3; 1 2]` [V]), `cell2mat` (numeric, logical and char blocks), `bsxfun(f, A, B)` (singleton expansion, then one call of `f`, so `f` must be element-wise).
- `step`, `impulse` and `lsim` on a discrete model (`Ts ~= 0`) now raise `Discrete-time models are not supported...`. Before this they treated `z` as `s` and returned wrong numbers without an error. `strsplit` was deliberately not added: it does not exist in R2010a.

Strict (default) rejects `"..."`, `!=`, implicit expansion, functions in scripts, and `isrow`/`iscolumn` (registered always, hidden at lookup time in strict mode; extended mode has them).

## Simulink (`SimLib.java`, package `simulink`, see its own FUNCTIONALITY.md)
`sim` (`sim(model)`, `sim(model, tspan)`, `sim(model, tspan, simset(...))`, `sim(model,'StopTime','20')`; outputs: none writes `tout`/`yout` and To Workspace variables to the base workspace, one output returns a struct, `[t,x,y]` returns time, states, root outports), `simset`, `new_system`, `load_system`, `open_system` (loads only; no diagram window), `close_system`, `bdclose`, `add_block`, `delete_block`, `add_line`, `delete_line`, `set_param`, `get_param`. A model file `name.mdl` is found through `setFile` or the current folder and reloaded when its text changes. Scope blocks are drawn as figures with a window `name` in the scene JSON.

## Behaviour notes
- Control models are SISO and real: no MIMO, no complex coefficients; indexed assignment into a model is not supported. `zpk` models are transfer functions with a display flag (`Zero/pole/gain:` layout, factor order and `^` grouping are [V]); `zpk*tf` and `feedback` keep the flag.
- Auto-generated time grids and axis limits depend on the last bits of computed pole locations. When a pole lies on a limit boundary (for example `tf(4,[1 0.4 4])`) the sample count or a tick can differ by one from LAPACK-based results.
- `damp` prints `-0.00e+00` or `0.00e+00` for a zero real part depending on rounding noise [V].
- `clear all` does not close figures.
- `eig` eigenvector signs may differ from MATLAB.
- `poly` of a matrix uses its eigenvalues, so integer results can print as `1.0000`.
- Complex `inv`, `\`, `det`, `sum`/`prod`/`mean`/`cumsum`/`cumprod`, `norm` (vectors, 1, inf, fro), `sin`/`cos`/`tan`/`sinh`/`cosh`/`tanh`, `log` and `complex()` work. Still real-only: complex least squares (non-square `\`), complex matrix 2-norm, `eig`/`svd`/`expm` of complex matrices, `asin`/`acos`/`atan` of complex.
- `int8` to `uint64` round and saturate, but the class stays `double`.
- `rand`/`randn` use a per-`Session` generator; the numbers do not match MATLAB.
- `asin`/`acos` outside [-1, 1] raise an error (no complex result).
- `regexprep` and `regexp` use Java regular expression syntax.
- `persistent` variables are kept per function (`function/variable`) for the life of the `Session`; they reset on `clear functions`/`clear all` and when the function's file is replaced with `setFile`. Declaring one at the command line raises an error.

## Rules
Pure Java 17, no Android imports or third-party libraries, API 26 library calls only, no static mutable state, one `Session` per thread.

## Added by S1
- `PortNumerics.java` (installed last, overrides older registrations): `conv` (orientation of the longer input, tie follows the second; complex; `'same'`/`'valid'`), `polyint(p,k)`, `polyfit` with `[p,S,mu]` (S has R, df, normr), `polyval` with `[y,delta]`, `S`, `mu`, `residue` (forward `[r,p,k,e]` and inverse `[b,a]`, port of Octave's residue/mpoles), `trapz`/`cumtrapz` (matrix, `dim`, `trapz(Y,dim)`), `interp1` (nearest, linear, spline, pchip, cubic, `interp1(Y,xi)`, matrix Y, `'extrap'`, extrapolation value), `spline(x,y,xi)`, `pchip(x,y,xi)`, `optimset`/`optimget`, `odeset`/`odeget`, and a wrapper that makes `sol = ode45(...)`/`ode23(...)` return a structure (solver, x, y).
- `PortNumerics.opt(options, name, default)` is the shared reader for `TolX`, `TolFun`, `MaxIter`, `MaxFunEvals`; used by `fzero` (ExtraLib), `fminsearch` and `fminbnd` (OptLib).
- `Builtins.get(name)` returns the registered function so a later library can wrap an earlier one.
## Added by S2
- `ControlLib.java`: `ss*ss`, `ss+tf`, `2*ss`, `ss/ss`, `-ss`, `ss^k`, `series`, `parallel` and `feedback` return a state-space model when an operand is one (tf/zpk operands keep the transfer-function path; zpk beats tf). `ss(k)` is a static gain; `ss(A,B,C,D)` checks the sizes and refuses MIMO with a clear error (no more `ArrayIndexOutOfBoundsException` further on). `pole(ss)` is `eig(A)`. `[Wn,Z,P] = damp(sys)` has the third output, works for state-space and discrete models. `[z,gain] = zero(sys)` has the gain output.
- `PortControl.java` (installed last): `inv` of tf/zpk/ss models (a numeric argument still goes to the matrix inverse), `get(sys,'Prop')`, `ssdata` for tf and ss (`[A,B,C,D,Ts]`), `zpk(k)` static gain and a clear error for cell-array (MIMO) arguments, `minreal(sys,tol,verbose)` for SISO tf/zpk/ss (pole-zero cancellation; prints `N pole-zero cancellation(s)` or `N state(s) removed.` unless the third argument is 0 [V]).
- Tests: `src/test/resources/extras_S2.txt` (10 cases checked against NumPy/SciPy or by hand) and the `octave_pass/pkgcontrol_*` baselines.
## Added by S3
`PortArrays.java` (installed after the older libraries, so it wins): `num2str` (R2010a width/precision rules, complex, format string, matrices), `int2str`, `strtrim` (cells, char matrices), `strcat` (cell inputs), `unique` (`'rows'`, `'first'`, `'last'`, cellstr, NaN; `'stable'`/`'legacy'` only outside strict mode), `ismember` (numbers, `'rows'`, strings and cellstr), `circshift` (shift vector, `dim`), `logspace` (floored N, `pi` upper end), `cell2mat` (cells of cells). Tests: `extras_S3.txt`.
## Added by S5
- `PortCompat.java`: `version`, `ver`, `computer` (R2010a identity, [V]); `diary` (file or `on`/`off`, also command form; writes the output text only); `delete`; `eval(try, catch)` whose `lasterr` keeps the `Error using ==> fn` line (`MError.lastText`).
- `Display.java`: `format long` prints 16 significant digits (15 decimals below 10, fewer above), e-format below 0.001, whole integers up to 1e15 ([V], `docs/DEVIATIONS.md` D1).
- `Ops.cellParenSet`: `c(idx) = {a,b,..}` assigns the cell elements one by one.

## Merge fix (after S1 to S5 and locusfix)
`ControlLib.ss`: S2's input validation rejected any `C` with more than one row, which broke single-input multi-output models such as `ss(A,B,eye(2),zeros(2,1))` used by `initial` in `examples/experiments/cs13_state_space.m`. Now only multi-input models (B or D with more than one column) are rejected; `C` and `D` must have the same number of rows.
