# control: LTI models and analysis

SISO, real models. Errors are `ControlException(message, functionName)`; the interpreter side turns them into `??? Error using ==> fn`.

| File | Functionality |
|---|---|
| `Model.java`, `Tf.java`, `Ss.java` | model types with R2010a display text (`Transfer function:`, `a = ... Continuous-time model.`); `Tf.polystr` formats polynomials with `%.4g` |
| `Lti.java` | `tf2ss`, `ss2tf`, `+ - * / ^` and negation on transfer functions, feedback, `pole`, `zero`, `dcgain`, `evalfr`, `ctrb`, `obsv`, `acker`, `damp` (values and text) |
| `Responses.java` | simulation with first-order hold discretised through `expm`, automatic time grid and frequency grid, step/impulse/lsim curves, frequency response, `margins` and margin title, root locus with branch tracking, `rlocfind` |
| `Named.java` | model plus legend name and line spec |

Time and frequency grids are chosen as in the reference, not as MATLAB (see the [V] list in `WHAT_LEFT.md`). Tested by `tools/check_kernels.sh`.
