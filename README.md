# LabScript
Offline Android app that runs MATLAB R2010a-style lab scripts (control + power systems) with its own engine.

- `engine/`   pure-Java 17 library (the MATLAB-subset interpreter). **Stages 1-4 done: 253/253 golden cases and 592/592 kernel cases pass.** The figure renderer and Kotlin UI are written, but the app has never been built.
- `app/`      Kotlin + native Views + viewBinding (same stack as EspM). UI copies the R2010a desktop (menus, toolbars, Current Folder, Command Window, Workspace, Command History, figure window), **never compiled**.
- `reference-python/`  the finished, tested Python engine = executable specification for the port (`python3 reference-python/run_tests.py`).
- `tools/`    `export_goldens.py` (Python oracle -> 253 golden cases), `export_kernels.py` (-> 592 kernel cases), `check_engine.sh`, `check_kernels.sh`, `check_render.sh` and `check_simulink.sh` (compile + run them with only a JRE). Real-R2010a tooling: `lab_capture/` (the capture kit for the lab PC), `ingest_capture.py` (turns its output into regression cases) and `check_capture_kit.sh` (self-test).
- Build system = EspM's: Gradle 9.4.1 wrapper, AGP 9.2.0, `libs.versions.toml`, GitHub Actions (`build-debug.yml`, `build-signed.yml` unsigned release). CI also runs `:engine:test` and the shell checks for extras, Simulink and cancel (`build-debug.yml`).

- `docs/`     `SPEC_MATLAB2010a_COMPAT.md` (behaviour spec), `SYLLABUS_CS.md` and `SYLLABUS_PS.md` (the two lab syllabuses, in text), `LAB_COVERAGE.md` (how each software experiment runs), `CAPTURE_KIT.md` (how to get real R2010a text back from the lab PC), `DEVIATIONS.md` (every known difference from R2010a, tagged [V] where the engine only guesses).

- `examples/simulink/` example `.mdl` models (AVR, single-area AGC, swing equation, state feedback, Ziegler-Nichols PID) with `avr_lab.m` and `cs14_pid_zn.m`; run the checks with `tools/check_simulink.sh` (45/45).

Scope = the software experiments in `docs/SYLLABUS_CS.md` and `docs/SYLLABUS_PS.md`. Read `WHAT_TO_BUILD.md` (scope, architecture and rules) then `WHAT_LEFT.md` (stages and checklist). `WHAT_TO_DO.md` is the prioritised list of what to do next; `Gaplast.md` is the gap list.

## Status and known gaps
The engine is done and tested against the Python reference. **The app has never been built or run**, and only 11 cases (`docs/R2010A_CAPTURES.md`, from photographs) have been compared with a real MATLAB R2010a. A text capture kit that settles the rest is ready (`docs/CAPTURE_KIT.md`) but has not been run on the lab PC yet. The master list of what is left is `WHAT_TO_DO.md` (in priority order). Summary:
1. First real build of the Android app, then a run on a phone (including speed).
2. Run the capture kit on the lab PC (`docs/CAPTURE_KIT.md`) and ingest the result; get a real `.mdl` file from the lab PC.
3. Simulink: discrete blocks, PV Array and other power-system blocks, and in the app a diagram view (a `.mdl` import button exists but is uncompiled).
4. Engine: `c2d`, `canon`, time delays, `ode23`, `bsxfun`, `strsplit`, `cell2mat`, `magic`, struct arrays (`bus(1).V`), `sys.a` on models, MIMO models, plots (`bar`, `plotyy`, `gca`/`set`/`get`, `print`, `mesh`).
5. Housekeeping: the Python reference still lacks `zpk`, `initial`, `stepinfo`, `allmargin`, `nichols`, `ngrid`, `stairs`, `stem` and `inline` (the other lab-coverage functions are in `reference-python/labscript/lab.py`). `MAKE.md`, `FEATURE_MAP.md` and `TEXTBOOK_FINDINGS.md` are not in the project and are no longer needed (`docs/DEVIATIONS.md`).


## Octave comparison and parallel sessions
`tools/check_octave.sh` runs test cases derived from GNU Octave and the Octave Control Package against the engine (`docs/OCTAVE_BASELINE.md`). The remaining work is split into five independent packages in `sessions/` (start with `sessions/README.md`). MATLAB R2010a stays the golden target; Octave is used for algorithms and expected values only.

## Licence and credits
LabScript is free software under the GNU GPL, version 3 or later (`LICENSE`). It uses GNU Octave and the Octave Control Package as references; see `CREDITS.md` for the credits, the licence details and the rules for porting code.
