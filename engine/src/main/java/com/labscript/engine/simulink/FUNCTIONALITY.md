# simulink: block-diagram models and solver

Pure Java, no interpreter types. `SimLib.java` (one level up) connects it to the interpreter. Tested by `tools/check_simulink.sh` (45 cases, `engine/src/test/resources/simulink.txt`).

| File | What it does |
|---|---|
| `MdlParser.java`, `MdlNode.java` | Generic reader for the plain-text `.mdl` format (sections, key/value pairs, quoted strings joined across lines, `[..]` values, `#` comments) |
| `SlModel.java` | Block diagram: blocks with string parameters, numbered signal lines, model configuration (read from `Simulink.*CC` sections and `Model` properties). Loader `fromMdl`; script API `addBlock`, `deleteBlock`, `addLine`, `deleteLine`, `setParam`, `getParam`. Holds the per-block-type default table, because a `.mdl` file omits parameters left at their default |
| `SlSim.java` | Compile and run: flatten subsystems, resolve Goto/From, build ports from `Sum`/`Product`/`Mux`/`Demux`/`Scope` settings, infer signal widths, order blocks by direct feedthrough (an algebraic loop is an error naming the blocks), allocate states, simulate |
| `SlExpr.java` | Expression evaluator for the Fcn block |
| `SlNum.java`, `SlException.java` | Numeric array handed in by the interpreter; kernel error (becomes `??? Error using ==> sim`) |

## Supported blocks
Step, Constant, Sine Wave (time based), Clock, Ramp, Ground, Sum, Product (`*` and `/`), Gain (element-wise and `Matrix(K*u)`), Integrator (initial condition, output limits), Transfer Fcn, Zero-Pole (complex roots allowed), State-Space, Derivative, PID Controller, Saturation, Dead Zone, Abs, Sign, Math Function (exp, log, 10^u, log10, square, sqrt, pow, reciprocal, hypot, rem, mod), Trigonometric Function (sin, cos, tan, asin, acos, atan, atan2, sinh, cosh, tanh), Fcn, Switch, Mux, Demux, Scope, To Workspace, Terminator, Display (ignored), Inport/Outport (root level and in subsystems), SubSystem (flattened), Goto/From (global tags).
Vector signals work through Mux, Demux, Gain, Sum, State-Space. Block parameters are MATLAB expressions evaluated once, in the base workspace, when `sim` starts.

## Solvers
`ode45` (the engine's `Ode45`, Refine 1, MaxStep auto = span/50, RelTol 1e-3, AbsTol auto = 1e-6) for every variable-step solver name; `ode1` to `ode5` fixed step (Euler, Heun, Bogacki-Shampine, RK4, Dormand-Prince), step `auto` = span/50. A model with no states steps at the max step. A fixed-step solver is the accurate choice when a model has discontinuities.

## Derivative and PID Controller (CS 14)
- **Derivative** follows Simulink's rule: output = (u - u_prev) / (t - t_prev), where (t_prev, u_prev) is the last *accepted* solver point (the solver reports each accepted step through `Ode45.Options.onStep`; fixed-step solvers accept after every step). There is no filter state, so `ode45`'s error is not amplified. The first output is 0. It has direct feedthrough, so it can sit in an algebraic loop (reported as one). Scalar or vector signals. Measured: derivative of `sin` with `ode4`, step 0.001, is within 4e-8 of `cos` at the middle of the step; a PD loop built from Gain, Derivative and Sum blocks matches `lsim` of the closed-loop transfer function to 2e-5 (`ode4`) and 2e-4 (`ode45`, MaxStep 0.01).
- A **step (or any jump) in the Derivative's input** gives a one-step spike whose area is right, but how the spike lands among the solver's internal stages is inexact; a reference step at t = 0 is already 1 at the first point, so no kick appears (Simulink does the same). Use a fixed-step solver for jumpy inputs and compare against the transfer function only away from the jump.
- **PID Controller** (`BlockType PID`, library name `PID Controller`): continuous-time parallel form u = P e + I/s e + D N s/(s + N) e. Parameters `Controller` (`PID`, `PI`, `PD`, `P`, `I`, `D`), `P`, `I`, `D`, `N` (default 100), `InitialConditionForIntegrator`, `InitialConditionForFilter`, `TimeDomain` (only continuous). Built as a state-space block, so it matches the closed-loop transfer function to 3e-9 at tight tolerances. [V] The parameter names, defaults and `BlockType` are from memory of the R2010a library; if the lab's PID block is stored as a masked subsystem, the mask variables (P, I, D, N) are not resolved (see below) and the run stops with an undefined-variable error.

## Not supported (error or not available)
- Discrete blocks and sample times (Unit Delay, Zero-Order Hold, discrete Transfer Fcn: no experiment in the syllabus uses them), Transport Delay, Relay, Backlash, lookup tables, PID forms other than the parallel continuous one (discrete, 2-DOF, ideal/series form, anti-windup, external reset), masked-subsystem parameters, MATLAB Function, S-functions, Stateflow, SimPowerSystems / SimMechanics blocks, libraries, model references.
- Zero-crossing detection: a step between solver points is located by error control, not exactly, so `ode45` output points differ from Simulink's [V]. This also affects Derivative blocks fed by a jump (see above).
- Integrator external reset / external initial condition; Sine Wave sample-based mode; Scope-to-workspace with several inputs as a structure; `ut` input to `sim`; root Inports are held at 0.
- Port types other than numbered signal ports (enable, trigger, action).

## Behaviour notes [V] = a guess awaiting a real R2010a
- To Workspace keeps the last `MaxDataPoints` samples (default 1000) as R2010a does; the default format is Structure [V].
- Scopes are always drawn, as figures numbered from 1001 (`Plotter.SCOPE_BASE`) with the block path as the window name; real Simulink only shows a scope that is open. Default line colours, not the black scope screen [V].
- Error wording for missing models, algebraic loops and bad parameters is approximate [V].

## Added by S4
- `.mdl` importer hardening (`MdlParser`, `SlModel.system`): a UTF-8 byte order mark is skipped; an unquoted value is one word, so `Block { BlockType Gain Name "K" Gain "2" }` on one line reads correctly; a block stored as `BlockType Reference` (or a SubSystem) with `SourceBlock "simulink/Continuous/PID Controller"` is read as that library block, with its mask values as parameters [V: how a real lab PID block is stored].
- Checked against R2010a layout features, no change needed: `#` comments, nested `System`, `Position`/`Points` lists, `Branch` lines with `Points`, multi-line quoted values, `Array { Simulink.ConfigSet {...} }`, `BlockDefaults`/`BlockParameterDefaults` (skipped; their default values are not applied [V]).
- Cases added to `simulink.txt` (now 49): byte order mark, inline-closed blocks, library-linked PID with `Array` config and defaults sections, and `examples/simulink/agc2.mdl` against the 9-state model.
- `examples/simulink/agc2.mdl`: two-area AGC with integral ACE control (29 blocks), generated by `examples/simulink/make_agc2.py`; the experiment table is in `docs/EXPERIMENTS.md`.
