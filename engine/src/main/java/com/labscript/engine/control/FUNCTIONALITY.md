# control: LTI models and analysis

SISO, real models. Errors are `ControlException(message, functionName)`; the interpreter side turns them into `??? Error using ==> fn`.

| File | Functionality |
|---|---|
| `Model.java`, `Tf.java`, `Ss.java` | model types with R2010a display text (`Transfer function:`, `a = ... Continuous-time model.`); `Tf.polystr` formats polynomials with `%.4g` |
| `Lti.java` | `tf2ss`, `ss2tf`, `+ - * / ^` and negation on transfer functions, feedback, `pole`, `zero`, `dcgain`, `evalfr`, `ctrb`, `obsv`, `acker`, `damp` (values and text) |
| `Responses.java` | simulation with first-order hold discretised through `expm`, automatic time grid and frequency grid, step/impulse/lsim curves, frequency response, `margins` and margin title, root locus with branch tracking, `rlocfind`. Root locus: the original fixed grid (500 log-spaced gains) is used when it covers the movement from the poles to the escape or zero end; otherwise (e.g. very large coefficients, or more zeros than poles) the gain range is searched and refined adaptively so no branch steps more than 2% of the plot scale. A system with more zeros than poles gets numerator-degree branches; the extra ones start at infinity (NaN at K = 0, first drawn about three scales out) |
| `Named.java` | model plus legend name and line spec |

Time and frequency grids are chosen as in the reference, not as MATLAB (see the [V] list in `WHAT_LEFT.md`). Tested by `tools/check_kernels.sh`.

## Added by S2
| File | What |
|---|---|
| `SsAlg.java` | single-input single-output state-space interconnection that stays state-space: `series` (g1*g2, states `[x1; x2]`), `parallel`, `feedback` (any sign), `inv` (needs D != 0), `neg`, `power`, static `gain`. Textbook block-diagram formulas for scalar D, no Octave/SLICOT code |
| `Lti.java` | `poles(Model)` (eig(A) for ss, roots of the denominator for tf), `damp(Model)` and `dampPoles`/`dampText(Model)` for ss and for discrete models (`s = log(z)/Ts`; a pole at the origin has damping -1) |
