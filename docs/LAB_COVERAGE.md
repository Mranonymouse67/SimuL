# Lab coverage: S6 EEE software experiments

Source: the S6 syllabus (Control Systems Lab experiments 9-14, Power System Lab experiments 1-10); the full text is in `SYLLABUS_CS.md` and `SYLLABUS_PS.md`.
Method: lab-style MATLAB scripts (`examples/lab_probe/*.m` for the first pass; one full script per experiment in `examples/experiments/`, see `EXPERIMENTS.md`: 154 key numbers checked, 0 mismatches) run through the engine, with results compared against
independent NumPy/SciPy calculations. Run a probe file with
`java tools/CompileRun.java com.labscript.engine.LabProbe examples/lab_probe/control_lab.m [v]`
(each `%%% name` section runs in a fresh session and prints `ok` or `FAIL` plus the first error line; add `v` to see the output).
Regression snapshots of the verified results are in `engine/src/test/resources/extras.txt` (`tools/check_extras.sh`).

The probe scripts were written for this review, not taken from the college lab manual. Re-run them against the real scripts when you have them.

## Status per experiment (engine only; the app UI is a separate gap)
| Expt | Status | Notes |
|---|---|---|
| CS 9 second-order step and frequency response | works | `stepinfo`, `bandwidth`, `squeeze`, `ord2` now present; `bode` still returns Nx1 (not 1x1xN) |
| CS 10 root locus, Bode, Nyquist, Nichols | works | `nichols`, `ngrid`, `allmargin` added; interactive `rlocfind` needs the app's `ginput`; `rlocfind(G,pt)` gives the real gain nearest the point [V] |
| CS 11 compensator by root locus | works | `zpk`, `stepinfo`, `sind`/`atand` added |
| CS 12 compensator by frequency response | works | `sind`/`asind`, `squeeze`, `allmargin` added |
| CS 13 state space and pole placement | works (single input) | `place`, `lqr`, `initial`, `expm` added |
| CS 14 PID / Ziegler-Nichols | works | `examples/cs14_pid_zn.m` + `examples/simulink/pid_zn.mdl`: `margin` gives Kcr, PID Controller block closed loop matches the transfer function to 5e-9; Derivative block works (Simulink's previous-step rule); `pid`/`pidtune` did not exist in R2010a. [V] block parameter names for a real lab PID block |
| PS 1 Ybus | works | |
| PS 2 ABCD constants | works | long line needs complex `cosh`/`sinh`: added |
| PS 3-4 load flow GS / NR / FDLF | works (full scripts `ps03`, `ps04`, with Q-limit switching) | all three agree with an independent solve (V2 = 0.99134 at -4.662 deg, V3 at -2.813 deg) |
| PS 5 short circuit | works | `inv(Ybus)` on complex matrices now supported; sequence-network maths already worked |
| PS 6 transient stability | works | swing-equation model (`examples/simulink/swing.mdl`) matches a tight `ode45` run to 1e-6; script route also works |
| PS 7 AGC | works | `agc1.mdl` matches the closed-loop transfer function; the two-area model (`agc2.mdl`, 9 states, integral ACE) matches the state-space and `ode45` routes to 1e-6 |
| PS 8 AVR | works | `stepinfo` added; Simulink model `examples/simulink/avr.mdl` matches `step` of the closed loop |
| PS 9 Ferranti effect | script route only; full script `ps09_ferranti.m` verified | complex `cosh`/`sinh` added; a SimPowerSystems line model is not possible, use the script route |
| PS 10 PV characteristic | script route, full script `ps10_pv_module.m` verified (Isc, Voc, MPP) | no PV Array block, no `plotyy` (two subplots instead) |

## Verification status
Everything above is checked against the Python oracle, NumPy/SciPy and GNU Octave, not against a real R2010a, except the 11 photographed cases. Run the capture kit (`docs/CAPTURE_KIT.md`) to turn the display and error-text guesses into real expectations. Known numeric issue: `bandwidth` is grid-limited (4.1100 where the exact value is 4.1125); see `sessions/S5_REQUESTS.md`.

## Still missing (found by the probes)
Simulink: diagram viewer, discrete blocks, SimPowerSystems; MIMO models, assigning to model properties, `plotyy`, `mesh`/`surf`,
`gca`/`set`/`get`, `print`/`saveas`, `c2d`, multi-input `place`/`lqr`. Done since: struct arrays, `sys.a` / `G.num` reads, `bar`, `magic`, `cell2mat`, `bsxfun`, `ode23`.

## Not verified
Everything here is checked against numerical references, not against a real MATLAB R2010a. Display layouts added in this pass
(`zpk` `Zero/pole/gain:` factor order, struct field display of `stepinfo`/`allmargin`, Nichols axis limits and `ngrid` contour set,
default `stepinfo` settling-min/max window) are [V] guesses.

## Simulink (S4 update: the importer now also reads library-linked `Reference` blocks and a byte order mark; details in `engine/.../simulink/FUNCTIONALITY.md`)
Solver and importer checks are in `tools/check_simulink.sh`. The `.mdl` files in `examples/simulink/` were written for this project to the R2010a text layout from memory, not saved by a real Simulink: send a real lab `.mdl` and it will show which blocks and parameters are missing.

## Added by the parallel sessions (S1 to S3, merged)
- S1 numerics: `residue` (forward and inverse), `spline`, `pchip`, `optimset`/`optimget`, `odeset`/`odeget`, `sol = ode45/ode23(...)`, full `interp1` (nearest, linear, spline, pchip, cubic, `'extrap'`, matrix Y), `conv` with the R2010a orientation rule and `'same'`/`'valid'`, `polyint(p,k)`, `polyfit` with `[p,S,mu]`, `polyval` with `[y,delta]`, `trapz`/`cumtrapz` matrix and `dim` forms; `fzero`/`fminsearch`/`fminbnd` read `optimset` options. `interp1` `previous`/`next` stay undefined (not in R2010a).
- S2 control: `inv`, `get`, `ssdata`, `minreal` (SISO tf/zpk/ss), `zpk(k)`, `[z,gain] = zero`, `pole(ss)`, 3-output `damp` (also ss and discrete), state-space algebra that keeps the result state-space (`* + - / ^`, `series`, `parallel`, `feedback`). Multi-input models give a clear "not supported" error; single-input multi-output `ss` (for example `C = eye(n)` for `initial`) is accepted.
- S3 arrays and strings: `num2str` (precision, complex, matrices), `strcat` (cells, blank rules), `strtrim`, `int2str`, `unique` (3 outputs, rows/columns, cellstr), `ismember`, `circshift`, `logspace`, `cell2mat`.
- locusfix: `rlocus` chooses its gain range from the actual pole movement and refines adaptively; an improper system (more zeros than poles) gets all its branches.
