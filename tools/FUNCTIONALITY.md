# Developer tools

- **export_goldens.py**: runs a list of scripts through the Python engine and writes `engine/src/test/resources/goldens.txt` (236 cases). Add cases to `CASES` and keep outputs deterministic. Regenerating overwrites the file, including any hand edits.
- **export_kernels.py**: runs the Python reference (numpy, `lti`, `ode`, `Session`) and writes `engine/src/test/resources/kernels.txt` (592 cases: numerics, control, ode45, scene JSON, data tips, characteristics). Format is described in the file header. Regenerating overwrites the file.
- **check_kernels.sh** `[quiet]`: same API lint as `check_engine.sh`, then compiles the engine and runs the kernel cases with `KernelCheck`.
- **check_render.sh**: compiles the engine and runs the figure-renderer checks (`RenderCheck`).
- **check_engine.sh** `[quiet]`: fails (exit 3) if engine sources use APIs missing on Android API 26, then compiles and runs the golden cases. Needs only a Java 17+ runtime with `jdk.compiler`.
- **CompileRun.java**: compiles `engine/src/main/java` and `engine/src/test/java` (skipping `*Test.java`, which need JUnit) into a temporary folder and runs the named main class. Run it from the repository root.
- **check_simulink.sh** `[quiet]`: same API lint, then compiles the engine and runs the Simulink cases with `SimulinkCheck` (45 cases).
