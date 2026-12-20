# MATLAB2010a_COMPAT.md: 1:1 compatibility target for LabScript

Addendum to `MAKE.md`, `FEATURE_MAP.md`, `TEXTBOOK_FINDINGS.md`.
**Where this file conflicts with those, this file wins.**

## 0. Read this first: confidence tags and what I can't verify

I cannot run MATLAB R2010a here, and the exact wording of its messages, menus and defaults comes from memory. Every claim carries a tag:

| Tag | Meaning |
|---|---|
| **[H]** | High confidence. I'm sure of this for 2010a-era MATLAB |
| **[M]** | Medium confidence. Probably right, check once |
| **[V]** | Verify on a real lab PC before building. Scripts for this are in §12 |

**Rule for the AI building this:** never invent MATLAB behaviour. If a behaviour is tagged [M] or [V], implement the most likely version, mark it in `docs/DEVIATIONS.md`, and replace it when real captures arrive.

---

## 1. Define the target precisely

The target is **MATLAB R2010a**.

| Release | MATLAB | Control System Toolbox | Simulink |
|---|---|---|---|
| R2010a | 7.10 | 8.5 [M] | 7.5 [M] |

**First action:** on the lab PC type `ver` to confirm the release and the installed toolboxes. If the lab has no Simulink or no Control System Toolbox, many "mandatory" features disappear.

Design rule: the core language and display behave like this release, **not like current MATLAB**. A student who learns on the port should hit the same errors, and get the same output text, as on the lab PC.

---

## 2. Two modes

| Mode | Behaviour | Default |
|---|---|---|
| **Strict R2010a** | Anything that didn't exist or work in R2010a fails exactly like R2010a would (`Undefined function or method ...`) | **ON** |
| **Extended** | Allows modern conveniences (see §3) so scripts from the internet run | Off, per-session toggle |

Reason: the port exists to prepare students for the lab MATLAB. Silent extras teach habits that fail on the lab PC.

---

## 3. Language semantics: 2010a versus modern MATLAB

| Feature | R2010a behaviour (strict mode) | Modern behaviour | Tag |
|---|---|---|---|
| Implicit expansion (`[1 2;3 4] + [10 20]`) | **Error**: dimensions must agree. Use `bsxfun` or `repmat` | Works since R2016b | [H] |
| Double-quoted strings `"abc"` | **Syntax error**. Only `'abc'` | String type since R2016b | [H] |
| Functions inside a script file | **Not allowed.** A function must be in its own `name.m` file, and the file name is the function name | Local functions in scripts since R2016b | [H] |
| Function files: `end` closing a function | Optional, but must be consistent | Same | [H] |
| `[~,i] = max(x)` | Works | Same | [M] |
| `printf`, `#` comments, `!=`, `++`, `+=`, `endif`/`endfor` | **Undefined/syntax error** (those are Octave-isms) | Same | [H] |
| `strsplit`, `strjoin` | **Not available** (added R2013a) | Available | [M] |
| `contains`, `strlength`, `newline`, `isstring`, `string` | **Not available** | Available | [H] |
| `yyaxis`, `yline`, `xline`, `table`, `datetime`, `histogram`, `tiledlayout`, `exportgraphics`, `movmean`, `rescale`, `normalize` | **Not available** | Available | [H] |
| `inline('x^2+1')` objects | **Available** (older lab manuals still use them) | Discouraged | [H] |
| `eval`, `feval`, `global`, `nargin`, `varargin`, `evalc` (if present) | Available | Same | [H]/[V] for `evalc` |
| Chained indexing `f(x)(2)` | Not allowed | Partly allowed now | [M] |
| `isrow`, `iscolumn` | **Not available** (added R2010b) | Available | [H] |

Also required exactly as in R2010a:
- `&` and `|` are **not** short-circuit. `&&` and `||` are. [H]
- `end` inside indexing, `A(end+1,:) = ...`, deletion `A(k,:) = []`. [H]
- 1-based indexing, column-major order, 2-D minimum (scalar is 1×1). [H]

**Function-file model (this changes MAKE.md §5.2):**
- The app has a **Current Folder**. Calling `foo(...)` looks up `foo.m` in the current folder, then on the **path** (`addpath`, `rmpath`, `path`), then built-ins.
- `help foo` prints the **first comment block** of `foo.m`. `type foo` prints the file. `which foo`, `exist('foo')`, `what`, `dir`/`ls`, `pwd`, `cd` all work. [H]
- A script file may call functions defined in other `.m` files in the folder.
- The **Extended** mode additionally allows local functions inside scripts.

---

## 4. Errors and warnings: use the 2010a style

The old style has a `???` prefix and "Error using ==> name". [M] (the change to the modern style came around R2014a). Capture real examples with §12's `errors_capture.m` and copy those strings exactly.

Expected shapes (to be replaced by captured text):

```text
??? Undefined function or variable 'x'.

??? Error using ==> mtimes
Inner matrix dimensions must agree.

??? Error using ==> plus
Matrix dimensions must agree.

??? Error using ==> inv
Matrix must be square.

??? Index exceeds matrix dimensions.

Warning: Matrix is singular to working precision.
```

Rules:
- Errors in a script print `Error in ==> scriptname at LINE` followed by the source line. [M]
- Missing toolbox function: `Undefined function or method 'tf' for input arguments of type 'double'.` [M]
- Warnings go to the Command Window in the same stream, preceded by a blank line and `Warning:`. [H]

---

## 5. Command Window display (`format short`, the default)

This is the layer where **Octave and MATLAB differ most**. Octave cannot be used as an oracle for display text. [H]

Rules to implement [H unless tagged]:
- `x = 5` prints a blank line, `x =`, blank line, the value indented by 4 spaces (`     5`) for integers, blank line.
- Non-integer scalars: 4 decimals (`0.5000`). Large or small ranges: common scale factor (`1.0e+03 *`). [H]
- Matrices: column width from the widest entry. Wrap at 80 columns with `Columns 1 through 8` and `Columns 9 through 10`. [H]
- Complex: `1.0000 + 2.0000i`. [H]
- Empty: `x =` then `     []`. [H]
- `format long` is 15 significant digits for doubles (`3.141592653589793`). `format compact` removes the blank lines. `format short g`, `format long g`: low priority. [H]
- Bare expression prints `ans = ...`. A trailing `;` suppresses. [H]
- `disp(x)` prints with no name and no blank lines. `disp([1 2;3 4])` uses the same matrix layout. [H]
- `fprintf`, `sprintf`: C-style, format recycled over a vector argument, `%g`, `%e`, `%f`, `%d` (prints as `%e`-like when given a non-integer), `%s`, `\n`, `\t`. [H]
- `who` and `whos` output layout (Name, Size, Bytes, Class, Attributes). [M]

**LTI model display (CST 9.x era), [V] before copying:**
```text
Transfer function:
     10
-------------
s^2 + 3 s + 2
```
- Header is `Transfer function:` (not "Continuous-time transfer function.", which is a later style). [M]
- `zpk` shows `Zero/pole/gain:`. [M]
- State-space shows `a =`, `b =`, `c =`, `d =` with `x1 x2 ...` / `u1` / `y1` labels and ends with `Continuous-time model.` [M]
- Capture real output with §12.

---

## 6. Function availability: R2010a Control System Toolbox and core

### 6.1 Safe: existed long before 2010a (implement; they are all in the FEATURE_MAP)
`tf zpk ss series parallel feedback step impulse lsim initial bode nyquist nichols margin rlocus rlocfind sgrid zgrid ngrid pole zero ctrb obsv place acker canon ss2tf tf2ss tf2zp zp2tf zp2ss ss2zp tfdata zpkdata ssdata dcgain damp evalfr freqresp pzmap residue poly roots conv deconv polyval polyfit minreal pade c2d d2c ltiview printsys ord2 cloop append connect` [M, all] plus the core numeric list from FEATURE_MAP Part C. All legacy `(num,den)` and `(A,B,C,D)` call forms from `TEXTBOOK_FINDINGS.md` F1 are valid in R2010a. [H]

### 6.2 Uncertain for R2010a: decide with the `check_2010a.m` output
`stepinfo lsiminfo allmargin bandwidth isstable getPeakGain getGainCrossover mag2db db2mag pid pidstd pidtune pidTuner bodeplot nyquistplot nicholsplot rlocusplot sigmaplot`
Strict mode must make each of these **defined or undefined exactly as the lab PC reports**. [V]

### 6.3 Not in R2010a: undefined in strict mode
Everything in §3's "Not available" rows, plus: `string` operations, `rlocus` with name-value options, anything with the `arguments` block, live-script features. [H]

---

## 7. Figures: look and feel of R2010a

Match the pre-R2014b graphics defaults (classic look). [H unless tagged]

| Property | R2010a default |
|---|---|
| Line colour order | blue `[0 0 1]`, green `[0 .5 0]`, red `[1 0 0]`, cyan `[0 .75 .75]`, magenta `[.75 0 .75]`, yellow `[.75 .75 0]`, dark grey `[.25 .25 .25]` |
| Figure window background | light grey `[0.8 0.8 0.8]` outside the axes, white inside |
| Axes | box on, ticks pointing in, black axis lines, Helvetica 10 pt |
| Title | **bold**, 11 pt |
| Grid | dotted light-grey lines (`grid on`) |
| Default line width | 0.5 pt |
| Figure size | about 560×420 px [M] |
| Legend | boxed, black border, `'Location','best'` supported |

Annotations:
- TeX interpreter by default: `\zeta`, `\omega_n`, `\alpha`, `^{2}`, `_{n}`. [H]
- `text`, `gtext` (tap to place), `annotation` (low priority). [H]

**LTI plot titles and axis labels (R2010a style), [V]:**

| Plot | Title | X label | Y label |
|---|---|---|---|
| `step` | Step Response | Time (sec) | Amplitude |
| `impulse` | Impulse Response | Time (sec) | Amplitude |
| `bode` | Bode Diagram | Frequency (rad/sec) | Magnitude (dB) and Phase (deg) |
| `nyquist` | Nyquist Diagram | Real Axis | Imaginary Axis |
| `nichols` | Nichols Chart | Open-Loop Phase (deg) | Open-Loop Gain (dB) |
| `rlocus` | Root Locus | Real Axis | Imaginary Axis |
| `pzmap` | Pole-Zero Map | Real Axis | Imaginary Axis |

- Nyquist draws the mirror image (negative frequencies) as a dashed line and marks the critical point `-1+0j` with a red `+`. [M]
- `margin(sys)` with no outputs draws a Bode plot with dashed vertical lines at the crossovers and a title line of the form "Gm = x dB (at y rad/sec), Pm = z deg (at w rad/sec)". [M]
- Root-locus poles `x`, zeros `o`. [H]

---

## 8. LTI plot interactions (a 1:1 must-have)

On R2010a the LTI plots are **interactive**. Students read most lab numbers from these menus. Port them as long-press (right-click) menus and tap data tips. [H that these exist; wording [V]]

| Plot | Right-click → Characteristics | Data tip on tap |
|---|---|---|
| `step` | Peak Response, Settling Time, Rise Time, Steady State | System, Time (sec), Amplitude |
| `impulse` | Peak Response, Settling Time | same |
| `bode` | Peak Response, Stability Margins (gain/phase margin markers with values) | Frequency, Magnitude/Phase |
| `nyquist` | Peak Response, Stability Margins | Real, Imaginary, Frequency |
| `nichols` | Peak Response, Stability Margins | Phase, Gain |
| **`rlocus`** | (grid, properties) | **System, Gain, Pole, Damping, Overshoot (%), Frequency (rad/sec)**, shown as you drag along a branch |

Other menu items to provide (lower priority): **Grid** (for `rlocus` this is the `sgrid` ζ-ωn grid), Full View, Properties (axis limits, labels), Systems (show or hide each curve when several are plotted).

Why this matters: it replaces `rlocfind` and `stepinfo` for the typical student. "Gain at ζ = 0.5" or "critical gain" is read from the root-locus data tip.

Figure window toolbar (R2010a): zoom in, zoom out, pan, data cursor, rotate (3-D only), insert legend, insert colorbar, show plot tools. Provide zoom in/out, pan, data cursor, legend toggle. [H]

---

## 9. Numerical fidelity tiers

"1:1" is achievable at three levels. Decide per function.

| Tier | Meaning | Examples |
|---|---|---|
| **T1 exact** | Same numbers to about 1e-10 | `inv`, `det`, `roots`, `poly`, `conv`, `eig` (values), `polyfit`, `\`, `fprintf` text |
| **T2 same algorithm** | Reimplement MATLAB's documented algorithm so sample points match | `ode45` (Dormand–Prince 5(4), defaults RelTol 1e-3, AbsTol 1e-6, MATLAB step-size control, Refine 4, same initial-step rule), `fzero`, `fminsearch`, `interp1` (linear default) |
| **T3 visually equivalent** | Same curve and same readings to display precision, sample points may differ | auto time vector in `step/impulse`, auto frequency grid in `bode/nyquist/nichols`, `rlocus` gain vector, `lsim` internal discretisation |

Notes:
- With scipy's `solve_ivp(RK45)` the number of output points differs from MATLAB's `ode45`. A student comparing a printed table of `t` values would see a mismatch. For T2, write your own `ode45` (about 150 lines), following MATLAB's published method.
- Eigenvalue and eigenvector **ordering and sign** can differ between LAPACK builds. Document, and do not promise column-for-column equality.
- `step` of a `tf`: choose end time and sample spacing from the pole locations the way the toolbox does (settling-time-based); exact equality is T3. [V against screenshots]

---

**S1 addition (conv orientation) [V].** `conv(a,b)` returns the orientation of the longer input; on a tie it follows the second input; `'same'` and `'valid'` are accepted. R2010a may reject the shape argument. Capture cases `s1_conv_orient`, `s1_conv_same`.

## 10. Simulink R2010a (`.mdl`)

- R2010a Simulink saves models as **`.mdl`**, a plain-text format. (`.slx` started in R2012a.) [M]
- Therefore a faithful route exists for PS-6/7/8: **write a `.mdl` importer plus a solver for the block subset the labs use**, instead of a block-diagram editor first.
- Subset to support first: Step, Constant, Sine Wave, Clock, Sum, Gain, Product, Integrator, Derivative, Transfer Fcn, Zero-Pole, State-Space, Saturation, Transport Delay, Mux, Demux, Scope, To Workspace, Subsystem (flatten). Variable-step `ode45` default, stop time and tolerances from the model's configuration.
- API: `sim('model')`, `sim('model',tspan)`, `set_param`/`get_param` for block parameters (basic), `open_system` shows a **read-only diagram viewer** with editable block parameters. Scopes render as a figure.
- Ask your faculty whether they provide `.mdl` files for the labs. If they do, send me one and I will check which blocks it uses.

---

## 11. Desktop component mapping (R2010a window → port)

| R2010a desktop piece | Port equivalent | Notes |
|---|---|---|
| Command Window (`>>` prompt) | Command pane | history with up/down, `clc`, auto-display per §5 |
| Editor/Debugger | Editor pane | syntax colours as R2010a (keywords blue, strings purple, comments green) [H], breakpoints optional |
| Workspace browser | Workspace pane | Name, Value, Min, Max like the 2010a browser [M]; double-click opens Variable Editor |
| Variable Editor | Matrix grid (editable) | needed for Ybus and Jacobians |
| Current Folder | Files pane | the function-lookup root (§3) |
| Command History | History pane | tap to re-run |
| Figure window | Figure tabs | toolbar per §8, `File → Save As` PNG/PDF/FIG(not supported, say so) |
| `help`, `doc` | `help` prints first-comment block. `doc` opens built-in original help pages | **Write original help text. Do not copy MathWorks documentation.** |
| Path | `addpath`, `rmpath`, `path` | simple list |
| Start button / Toolboxes | None | |
| Simulink library browser | Block list dialog | only if §10 is built |

---

## 12. Ground-truth capture kit (run these on the lab MATLAB)

Everything tagged [V] gets settled by these three scripts. Run them on a lab PC (or a classmate's machine with the same release) and send me the text and the PNGs.

### 12.1 `check_2010a.m`: versions and function availability
```matlab
% check_2010a.m
disp(version); 
v = ver;
for k = 1:numel(v)
    fprintf('%s | %s | %s\n', v(k).Name, v(k).Version, v(k).Release);
end
names = {'tf','zpk','ss','series','parallel','feedback','step','impulse','lsim','initial', ...
 'bode','nyquist','nichols','margin','allmargin','rlocus','rlocfind','sgrid','zgrid','ngrid', ...
 'pole','zero','pzmap','dcgain','damp','evalfr','freqresp','ctrb','obsv','place','acker','canon', ...
 'ss2tf','tf2ss','tf2zp','zp2tf','tfdata','ssdata','residue','minreal','pade','ord2','printsys', ...
 'cloop','append','connect','stepinfo','lsiminfo','bandwidth','isstable','getPeakGain', ...
 'mag2db','db2mag','pid','pidstd','pidtune','pidTuner','sisotool','ltiview', ...
 'ode45','odeset','fzero','fminsearch','interp1','trapz','polyfit','inline','bsxfun', ...
 'strsplit','strjoin','contains','strlength','yyaxis','yline','table','legend','gtext','mesh', ...
 'sortrows','evalc','isrow','sim','open_system','set_param','get_param'};
for k = 1:numel(names)
    fprintf('%-14s exist=%d\n', names{k}, exist(names{k}));
end
```
(`exist` returns 0 if absent, 2 for a file, 5 for a built-in, 6 for a p-file.)

### 12.2 `errors_capture.m`: exact error and warning text
```matlab
% errors_capture.m
tests = {'x = undefined_variable_q', 'undefined_fn_xyz(1)', '[1 2 3]+[1 2]', ...
 '[1 2;3 4]*[1 2 3]', 'inv([1 2 3])', 'x=[1 2 3]; x(5)', 'x=[1 2 3]; x(0)', ...
 'x=[1 2 3]; x(1.5)', 'ones(2,3)*ones(2,3)', 'zeros(2)\ones(3,1)', 'str2func(1)', ...
 'tf(1,[1 2],3,4,5)', 'step(''abc'')', 'chol([1 2;3 -4])', 'a.b = 1; a.c', ...
 'feval(''nofunc'')', 'cell2mat(5)'};
for k = 1:numel(tests)
    lasterr('');
    try
        eval(tests{k});
    catch
        fprintf('%s\n  -> %s\n', tests{k}, lasterr);
    end
end
inv([1 2;2 4])            % prints the singular-matrix warning
inv([1 1;1 1.0000001])    % prints the near-singular warning
```

### 12.3 Experiment capture (per experiment)
For each of the 16 experiments, with the **teacher's sample script** or your own solution:
```matlab
diary('cs09_out.txt'); clc; cs09_script; diary off
saveas(gcf,'cs09_fig1.png');        % or: print('-dpng','-r100','cs09_fig1.png')
```
Also take **one screenshot** of: (a) a `step` plot with the right-click Characteristics menu open, (b) a root-locus plot with a data tip showing, (c) `margin(G)` with no outputs, (d) `sys = tf(...)` typed in the Command Window, (e) `sys = ss(...)`, (f) the Workspace browser with a matrix selected.

Send the `.txt` files and images. I will turn them into the golden test corpus and the exact message and layout tables.

---

## 13. Amendments to earlier files

| Earlier file | Change |
|---|---|
| `MAKE.md` §5.2 | Remove "script-local `function` definitions" from default mode. Add the function-file model of §3 |
| `MAKE.md` §5.2 | Remove double-quoted strings from default mode |
| `MAKE.md` §5.3 | Replace modern error wording with the 2010a style of §4. Replace invented messages with captured ones |
| `MAKE.md` §5 | Add strict-vs-extended mode (§2) |
| `MAKE.md` §9 | **Octave is not an oracle for display text.** It is an oracle only for T1/T2 numerics. Display and error goldens come from real MATLAB captures (§12) or documented 2010a rules |
| `MAKE.md` §9 and `FEATURE_MAP.md` | The "Octave route" cannot give strict 1:1 behaviour: Octave accepts extra syntax, prints differently and draws differently. Treat Termux Octave as a personal calculation tool only |
| `FEATURE_MAP.md` L14 | LTI display uses the R2010a "Transfer function:" style, [V] |
| `FEATURE_MAP.md` Part D, `MAKE.md` §4 | Add §8 interactions (Characteristics menu and root-locus data tip) as **P1** UI features |
| `FEATURE_MAP.md` C5 | `stepinfo`, `allmargin`, `bandwidth`, `isstable`, `pidtune`, `mag2db`: defined or undefined per §6.2 result |
| `MAKE.md` §7.3 | Simulink replacement: `.mdl` importer first (§10), editor later |
| `MAKE.md` plotting | Apply the §7 default style sheet as the "R2010a classic" theme. Modern look is optional |
| `TEXTBOOK_FINDINGS.md` | Fully consistent: legacy call forms are valid R2010a |

---

## 14. Updated priority list (P1 = needed for 1:1 on the 16 experiments)

**P1:** strict-2010a language (§3), function-file model and Current Folder, 2010a error text (§4), 2010a display rules (§5), LTI plot interactions (§8), R2010a classic plot theme (§7), legacy call forms, `ode45` own implementation (§9 T2), `input`/`pause`.
**P2:** `.mdl` importer and solver (§10), `inline`/`global`/`eval`, `who`/`whos`, `save`/`load` (MAT-file v5/v7 via scipy), `help`/`type`/`which`, Variable Editor, History pane.
**P3:** `ltiview`, `sisotool`, 3-D `mesh`, `annotation`, Extended mode niceties.

## 14. Changes made by session S5 (19-20 December 2026)
- Section 12 is implemented as `tools/lab_capture/` (322 cases), `tools/ingest_capture.py` and `docs/CAPTURE_KIT.md`; the case list is `tools/lab_capture/cases.txt` and new requests are added there.
- `lasterr` returns `Error using ==> fn` + newline + message when the error names a function ([V], D8 in `docs/DEVIATIONS.md`).
- `format long`: 16 significant digits, i.e. 15 decimals below 10 and one fewer per extra integer digit; e-format below 0.001; integers print whole up to 1e15 ([V], D1).
- `diary`, `version`, `ver`, `computer`, `delete` exist; `version` is `7.10.0.499 (R2010a)` ([V], D9).
- Known differences from R2010a are tracked in `docs/DEVIATIONS.md`, not in this file.
