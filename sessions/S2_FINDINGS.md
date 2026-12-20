# S2 findings (decision per not-ok case)

Columns: case | Octave | engine now | oracle | R2010a known? | decision. "oracle" = reference-python (no control functions beyond tf/ss basics unless stated).

| Case | Octave | Engine now | Oracle | R2010a known? | Decision |
|---|---|---|---|---|---|
| damp#160 | `ss(A,B)` with 2 args works | error "Not enough input arguments" | n/a | yes: `ss` needs A,B,C,D | keep |
| damp#184 | 3 outputs | ok (3rd output added) | 2 outputs | yes (`[Wn,Z,P]`) | fixed |
| damp#203 | discrete; poles sorted by frequency | Wn/zeta right (s=log(z)/Ts), roots order | roots order | no | [V] order kept (oracle golden); capture 1 |
| initial#205/206, lsim#392, zero#282,320-324,444-448, feedback#264, ss#268, ssdata#85, zpk#182,253,260, zpkdata#85, pole MIMO | MIMO | clear "MIMO not supported" error (was ArrayIndexOutOfBounds / inner dimensions) | n/a | syllabus is SISO | keep, not needed; crash fixed |
| feedback#275-278 | ss feedback/inv | ok (ss algebra, `inv`) | n/a | yes | fixed |
| zero#404-409 | `[z,k]=zero(P)`, `inv(ss)` | ok (gain output, `inv`) | n/a | yes | fixed |
| minreal#52-55 + 4 more | tf/ss cancel | ok, 8/15 | n/a | yes; message wording unknown | fixed, [V] message (capture 3) |
| minreal#89,141-146; zero/pole `dss` cases; `__sl_*__` | descriptor / SLICOT internals | undefined | n/a | no | not needed (parked) |
| zpk#172,177 | `get(sys,'tsam')` | "Invalid property name" | n/a | `tsam` is not R2010a (`Ts` is) | keep |
| zpk#190 | `isstaticgain` | `zpk(5)` works; `isstaticgain` undefined | n/a | not in R2010a | keep |
| zpk#267,277 | minreal/inv of zpk | now covered by minreal/inv | n/a | yes | fixed (check file for remaining) |
| bode#252 | cutoff within eps of 0.5 | 0.0053 off | grid by oracle | automatic grid is tier T3 | keep |
| bode#263 | phase end -180 | +180 (sample unwrap, ties at 180) | same unwrap | unknown | [V]; capture 5 |
| bode#292, impulse#110, margin#472/473, c2d/d2c/pade/connect/append | discrete / c2d | undefined | n/a | not needed by syllabus | not needed |
| impulse#99 | tol 6 eps | max error 5.6e-16 | n/a | grid/eps level | keep |
| place#156 | `place(ss(A,B,C),P)` | error | n/a | R2010a `place` takes matrices | keep |
| place#188 | multi-input | error | n/a | MIMO | not needed |
| pole#75 | `pole(matrix)` | error | n/a | R2010a needs a model | keep |
| rlocus#388 | 4 outputs | error | n/a | R2010a: `[r,k]` | keep |

Verified against NumPy/SciPy (extras_S2.txt): stepinfo (rise 0.8188, Mp 16.30%, tp 1.8138), lqr (2- and 3-state), place (2- and 3-state), margin (3 systems), damp, ss feedback/series/inv by hand.
