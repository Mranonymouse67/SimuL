# LabScript reference engine

A MATLAB R2010a-style subset for control and power system lab scripts.

## Pipeline
source → `lexer` → `parser` (tuple AST) → `interp` → `builtins` / `ops` → `display` text and `plotting` figure model.

## Modules
| File | Functionality |
|---|---|
| `bridge.py` | `Session` API (`run`, `scene`, `tip`, `characteristics`, `set_file`, `set_mode`) and JSON wrappers |
| `lexer.py` | tokens, comments and `%{ %}` blocks, `...` continuation, transpose vs string quote, implicit commas in `[ ]` and `{ }`, command syntax (`hold on`) |
| `parser.py` | operator precedence, control flow, functions, anonymous functions, matrix and cell literals |
| `interp.py` | scopes and globals, assignment and indexing (including `end`), user functions and scripts, `varargin`/`varargout`, `try/catch`, error traces |
| `values.py` | value types: double, logical, char, cell, struct, function handle |
| `ops.py` | arithmetic, linear solve with singularity warnings, ranges, indexing, growth, deletion, concatenation |
| `display.py` | `format short/long`, `compact/loose`, scale factors, column wrapping at 80 |
| `errors.py` | R2010a `??? ...` runtime and syntax error text |
| `builtins.py` | core functions |
| `lti.py` | `tf` and `ss` models and control functions |
| `ode.py` | `ode45` (Dormand-Prince), `odeset` |
| `plotting.py` | figures, subplots, styles, axis limits and ticks, scene JSON, data tips |

## Language
`if`, `for`, `while`, `switch`, `break`, `continue`, `return`, `try/catch`, `global`, `function`, `@` handles.

**Strict mode** (default) rejects double-quoted strings, `!=`, implicit expansion and functions defined inside scripts. **Extended mode** allows them.

A name resolves in this order: variable, `.m` or local function (memory first, then `cwd`), builtin.

## Function groups
- **Math and arrays:** constants, constructors, elementwise maths, reductions, `max/min/sort/find`, `linspace`, `reshape`, `meshgrid`, `trapz`, `interp1` (linear only).
- **Linear algebra and polynomials:** `inv det rank eig norm kron`, `roots poly conv deconv polyval polyfit`.
- **Strings and output:** `sprintf fprintf disp num2str mat2str str2num strcat strrep strcmp regexprep`.
- **Workspace:** `who whos clear format error warning eval exist tic toc input pause`.
- **Control, models:** `tf ss tf2ss ss2tf tf2zp zp2tf series parallel feedback cloop pole zero dcgain evalfr tfdata ctrb obsv acker damp`.
- **Strict mode:** `STRICT_UNDEFINED` in `builtins.py` lists functions newer than R2010a (`isrow`, `iscolumn`); they are hidden from calls and `exist` when strict.
- **Control, responses:** `step impulse lsim bode nyquist margin rlocus rlocfind pzmap`.
- **Plots:** `plot semilogx semilogy loglog figure subplot hold title xlabel ylabel legend grid axis xlim ylim text gtext sgrid close clf gcf`.
- **ODE:** `ode45 odeset`.

## Figures
`scene(id)` returns axes with limits, ticks, labels, legend, grid and line data (`NaN`/`Inf` as `null`). `tip` returns the nearest point's data tip. `characteristics` supports `peak`, `steady`, `settling` (2%) and `rise` (10 to 90%).

## Limitations and differences to watch when porting
- No MIMO, struct arrays, multi-row char arrays or true integer types: `int8(300)` displays `300`, with no saturation.
- `persistent` behaves like `global`.
- `strcmpi` does not compare element by element with cell arrays (`strcmpi({'A','b'},'a')` gives `0`), unlike `strcmp`.
- `clear all` also closes figures; in MATLAB it does not.
- `rand`/`randn` use one generator seeded with 0, and the `tic` timer is module-wide. Both are shared state the Java port must not copy.

The fuller gap list is in `WHAT_LEFT.md`.
