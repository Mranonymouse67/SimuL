# Developer tools

- **export_goldens.py**: runs a list of scripts through the Python engine and writes `engine/src/test/resources/goldens.txt` (236 cases). Add cases to `CASES` and keep outputs deterministic. Regenerating overwrites the file, including any hand edits.
- **export_kernels.py**: runs the Python reference (numpy, `lti`, `ode`, `Session`) and writes `engine/src/test/resources/kernels.txt` (592 cases: numerics, control, ode45, scene JSON, data tips, characteristics). Format is described in the file header. Regenerating overwrites the file.
- **check_kernels.sh** `[quiet]`: same API lint as `check_engine.sh`, then compiles the engine and runs the kernel cases with `KernelCheck`.
- **check_render.sh**: compiles the engine and runs the figure-renderer checks (`RenderCheck`).
- **check_engine.sh** `[quiet]`: fails (exit 3) if engine sources use APIs missing on Android API 26, then compiles and runs the golden cases. Needs only a Java 17+ runtime with `jdk.compiler`.
- **CompileRun.java**: compiles `engine/src/main/java` and `engine/src/test/java` (skipping `*Test.java`, which need JUnit) into a temporary folder and runs the named main class. Run it from the repository root.
- **check_simulink.sh** `[quiet]`: same API lint, then compiles the engine and runs the Simulink cases with `SimulinkCheck` (45 cases).
- **check_extras.sh** `[quiet]`: runs `engine/src/test/resources/extras.txt` (64 cases for the lab-coverage additions; the expected text was written by hand or snapshotted from the engine, not taken from MATLAB).
- **check_captures.sh** `[quiet]`: runs `captures.txt` (11 cases copied from the real R2010a photos: `pole`, `zpk`, `disp` of complex numbers, errors and syntax errors). See `docs/R2010A_CAPTURES.md`.
- **check_workspace.sh**: checks the rows of the Workspace panel (`Session.workspace()`): the photographed workspace, other kinds of value, and after `clear`. 3 checks.
- **check_cancel.sh**: checks that `Session.cancel()` stops a long `ode45` and that the session is usable afterwards.
