# Parallel work sessions

Five self-contained work packages for the engine, prepared 19 December 2026. Each can be given to its own Claude session and run **in parallel**, because each owns different functions and different files. If a session times out, start a new one on the same package: it continues from the `Next` list in that session's report.

| Session | Brief | Owns | Measured by |
|---|---|---|---|
| S1 | `S1_NUMERICS.md` | polynomials, calculus, solvers, `ode45` | `octave/*` cases for its functions |
| S2 | `S2_CONTROL.md` | control analysis (`damp`, `margin`, `minreal`, `place`, ...) | `pkgcontrol/*` cases |
| S3 | `S3_ARRAYS_STRINGS.md` | `num2str`, `strcat`, `unique`, `ismember`, `repmat`, ... | `octave/*` cases for its functions |
| S4 | `S4_EXPERIMENTS.md` | the 16 lab experiments end to end, Simulink | independent NumPy/SciPy numbers |
| S5 | `S5_R2010A_FIDELITY.md` | display rules, lab-PC capture kit, Python oracle, merging | real R2010a captures (`captures.txt`) |

All five can start now. S5 also does the final merge once the others have reported.

## The goal and the order of truth
The golden target is **MATLAB R2010a**. Where sources disagree, trust them in this order:
1. **R2010a**: real captures (`docs/R2010A_CAPTURES.md`, `captures.txt`), then the project's behaviour spec `docs/SPEC_MATLAB2010a_COMPAT.md`, then what you know of the R2010a documentation.
2. **The Python oracle** (`reference-python/`): the engine's current executable specification.
3. **GNU Octave and the Octave Control Package**: the source of *algorithms and expected values*, never of behaviour to copy. Octave differs from R2010a in error wording, number display, `tf` display, `strcat`, `unique` outputs, function set and defaults.

If R2010a behaviour is unknown: keep the engine's current behaviour, tag it `[V]`, and write a capture request. Never change the engine to Octave's behaviour just to pass an Octave case.

## Rules (all sessions)
1. **Port only what is needed.** A function is needed only if a software experiment in `docs/SYLLABUS_CS.md` or `docs/SYLLABUS_PS.md` can reach it (see `docs/LAB_COVERAGE.md`). Otherwise write `not needed` in your findings and leave it. The parked list below is the current "not needed" set.
2. **Own your files.** Edit only what your brief lists. For anything else, override in your own `Port*.java` (installed last, wins) or write `sessions/Sx_REQUESTS.md`. This is what makes parallel work merge cleanly.
3. **Keep every check green** at every step (list in each brief). `tools/check_octave.sh` must print no `REGRESSION` lines.
4. **Verify independently.** Expected values in new tests come from hand calculation or NumPy/SciPy, never copied from the engine's own output.
5. **Three-way compare** for each not-ok case: Octave's expected value, the engine, the oracle. Record the decision (fix / keep / `[V]`) in `sessions/Sx_FINDINGS.md`.
6. **Licence.** The project is GPL-3.0-or-later (`LICENSE`). Port code only from GPL-2.0-or-later, GPL-3.0-or-later or compatible (BSD, MIT) sources; never GPL-2.0-only. Rewrite Octave `.m` code in Java and put the source path and copyright line in a comment above it. Do not copy SLICOT. List every port in your report under "Ported from" (S5 adds them to `CREDITS.md`).
7. **Engine rules:** pure Java 17, no Android imports, no static mutable state, no post-Java-8 library APIs (`check_engine.sh` lints this).
8. **Docs.** Append a section `## Added by Sx` to the `FUNCTIONALITY.md` of each directory you changed (do not rewrite the file). Do not edit `README.md`, `WHAT_TO_DO.md`, `WHAT_LEFT.md`, `Gaplast.md`, `CREDITS.md` or `docs/LAB_COVERAGE.md`: list what should change in your report under "Docs to update" and S5 applies it.
9. **Work in priority order and stay green.** After each finished function, update your report. Stop when the "Done when" list in your brief is met or time runs out; never leave the tree failing.

## Files each session writes
- `sessions/Sx_REPORT.md` (copy `sessions/REPORT_TEMPLATE.md`), updated as you go
- `sessions/Sx_FINDINGS.md` (decision table), `sessions/Sx_CAPTURE.md` (R2010a lab-PC requests), `sessions/Sx_REQUESTS.md` (changes you need in files you do not own, only if any)
- `engine/src/test/resources/extras_Sx.txt` and the `octave_pass/` files of your functions (one file per function, so sessions never collide)

## Starting a session
Attach the project zip. Attach `octave-default.zip` and `pkg-control-main.zip` only if the brief says you need to read Octave's source (S1, S2, S3). Then paste:

> Read `sessions/README.md` and `sessions/S1_NUMERICS.md` in the attached project and carry out that session. Keep all checks green, update `sessions/S1_REPORT.md` after each function, and give me the updated project zip at the end.

To continue after a timeout, attach the zip from the timed-out session and paste the same text with "continue from the Next list in `sessions/S1_REPORT.md`" added.

## Merging
Because ownership is disjoint, merging is copying: attach all session zips and the base project to an S5 session and say "merge the sessions". It copies each session's owned files, applies the listed hunks in the shared files, applies the "Docs to update" sections, adds the "Ported from" lines to `CREDITS.md`, and runs every check.

## Parked: not needed by the syllabus (do not build without a lab script that uses it)
`plotyy`, `mesh`/`surf`, `print`/`saveas`, `gca`/`set`/`get`, `c2d`/`d2c`/`canon`/`pade`, time delays (`InputDelay`), discrete-time models and Simulink discrete blocks, MIMO and descriptor (`dss`) models, `connect`/`append`, multi-input `place`/`lqr`, `fsolve` (Optimization Toolbox), SimPowerSystems and PV Array blocks, a Simulink diagram viewer, `pid`/`pidtune` and `strsplit` (not in R2010a, must stay undefined in strict mode).
The syllabus text does not mention any of these. If a real lab script uses one, move it out of this list in the same change.

## After the merge
S1 to S5 are done and merged (`MERGE.md`). The single follow-up session for the Octave comparison is `S6_OCTAVE_FOLLOWUP.md`.
