# Developer tools

- **export_goldens.py**: runs a list of scripts through the Python engine and writes `engine/src/test/resources/goldens.txt` (236 cases). Add cases to `CASES` and keep outputs deterministic. Regenerating overwrites the file, including any hand edits.
- **export_kernels.py**: runs the Python reference (numpy, `lti`, `ode`, `Session`) and writes `engine/src/test/resources/kernels.txt` (592 cases: numerics, control, ode45, scene JSON, data tips, characteristics). Format is described in the file header. Regenerating overwrites the file.
- **check_kernels.sh** `[quiet]`: same API lint as `check_engine.sh`, then compiles the engine and runs the kernel cases with `KernelCheck`.
- **check_render.sh**: compiles the engine and runs the figure-renderer checks (`RenderCheck`).
- **check_engine.sh** `[quiet]`: fails (exit 3) if engine sources use APIs missing on Android API 26, then compiles and runs the golden cases. Needs only a Java 17+ runtime with `jdk.compiler`.
- **CompileRun.java**: compiles `engine/src/main/java` and `engine/src/test/java` (skipping `*Test.java`, which need JUnit) into a temporary folder and runs the named main class. Run it from the repository root.
- **check_simulink.sh** `[quiet]`: same API lint, then compiles the engine and runs the Simulink cases with `SimulinkCheck` (49 cases).
- **check_extras.sh** `[quiet]`: runs `engine/src/test/resources/extras.txt` (64 cases for the lab-coverage additions; the expected text was written by hand or snapshotted from the engine, not taken from MATLAB).
- **check_captures.sh** `[quiet]`: runs `captures.txt` (11 cases copied from the real R2010a photos: `pole`, `zpk`, `disp` of complex numbers, errors and syntax errors). See `docs/R2010A_CAPTURES.md`.
- **check_workspace.sh**: checks the rows of the Workspace panel (`Session.workspace()`): the photographed workspace, other kinds of value, and after `clear`. 3 checks.
- **check_cancel.sh**: checks that `Session.cancel()` stops a long `ode45` and that the session is usable afterwards.

## Octave comparison (added 19 December 2026)
- `octave_extract.py`: converts the `%!assert`/`%!test` blocks of GNU Octave and the Octave Control Package into engine test cases (`--octave DIR --control DIR`; function list in `octave_functions.txt`). Needs the two source trees; the output is committed, so the trees are only needed to add functions. Skips `%!error`/`%!warning`/`%!demo`/`%!testif`; rewrites `#`, `!=`, `!`, `end*` keywords, `printf`, plain `"..."` strings; keeps Octave's rule that a test assigning a shared variable keeps the value for later tests.
- `octave_oracle_compare.py [--out FILE]`: runs every Octave-derived case through the engine (`check_octave.sh v`) and the Python oracle and prints a three-way table (`docs/OCTAVE_THREEWAY.md`).
- `check_octave.sh [fn=NAME] [v] [write-baseline=DIR]`: runs the cases through `OctaveRunner` (ok / FAIL / MISSING / ERROR / CRASH / TIMEOUT per case, per-function table, list of missing function names). Exits 1 if a case recorded in `engine/src/test/resources/octave_pass/` no longer passes.
- `check_extras.sh` now runs `extras.txt` and every `extras_*.txt`.

## Added by S1
- `octave_extract.py`: multi-line assignments to shared variables are carried whole into later cases; `%!function` blocks become `%@file` sections of the case file; cases with `unwind_protect` are skipped; `<*bug-id>` tags are removed from `assert` and `test` heads; `--only a,b,c` regenerates just those functions.
## Added by S4
- **check_experiments.sh** `[--table]`: runs the 17 scripts in `examples/experiments/` through `LabProbe` and compares every `KEY` line with `examples/experiments/verify_numpy.py` (independent NumPy/SciPy). Needs python3 with numpy and scipy. Prints `N scripts run, 0 script failures, K keys compared, 0 mismatches`; exit code 1 on any failure.
## Added by S5
- `lab_capture/` (`cases.txt`, `build_kit.py`, `lab_capture.m`, `lc_run.m`): the R2010a lab-PC capture kit; `ingest_capture.py` turns the returned `capture.txt` into `captures_lab.txt` / `captures_lab_todo.txt` and two reports; `check_capture_kit.sh` self-tests both. `check_captures.sh` also runs `captures_lab.txt` when present. `RunScript` (test class) runs one command in a folder.
