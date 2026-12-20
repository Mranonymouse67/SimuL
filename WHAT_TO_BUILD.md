# WHAT TO BUILD (LabScript)

Goal: independent, offline Android app that runs MATLAB R2010a lab scripts and behaves like R2010a (Command Window text, error text, figure windows, data tips, right-click menus). Behaviour rules: `docs/SPEC_MATLAB2010a_COMPAT.md` (wins on conflict). [V] = guess awaiting real R2010a captures.

## 0. Scope: what the app must run (read this first)
LabScript exists to run the **software experiments** of two college labs. The full syllabus text is in:
- `docs/SYLLABUS_CS.md`: Control System Lab (PCEEL607), software experiments **9 to 14** (11, 12 and 13 are mandatory).
- `docs/SYLLABUS_PS.md`: Power System Lab (PCEEL609), software experiments **1 to 10**.

Hardware experiments are out of scope. Simulink is named by some experiments: signal-flow models are supported through a `.mdl` importer, a script API and a solver (`engine/.../simulink/FUNCTIONALITY.md`); physical-modelling libraries (SimPowerSystems) are not.

Rules for any AI or developer:
1. **Before adding a feature or function, check it against these two syllabus files.** Work that an experiment needs comes before anything else; do not add functions that no experiment uses unless the user asks.
2. **Test with experiment-style scripts**, like those in `examples/lab_probe/`, not only with single commands.
3. When support for an experiment changes, update its row in `docs/LAB_COVERAGE.md` and the matching line in `Gaplast.md`.
4. The syllabus files are copied from the college PDF. Do not edit them, except to correct a copying mistake.

## 1. Decisions
- **Engine = Java 17, pure JVM library (`:engine`)**, no Android imports, no third-party libs. Reason: this is the part we can compile and test off-device (`tools/check_engine.sh`), and it stays reusable (CLI, desktop, tests).
- **UI = Kotlin, native Views + viewBinding, custom `View`/Canvas for plots** (EspM stack; AGP 9 built-in Kotlin; no Compose, no WebView).
- **No Python on the device.** `reference-python/` is kept only as the oracle: it generated `engine/src/test/resources/goldens.txt`. Where it disagrees with real R2010a, R2010a wins and the golden is edited.
- Build: EspM's Gradle/AGP/catalog/workflows unchanged. Do not add plugins (no Chaquopy: AGP 9 compatibility unverified, +20 MB APK, slower startup).

## 2. Engine rules (Java)
- Java 17 language features OK. **Library surface = Android API 26**: never use `List.of/Map.of/Set.of`, `String.repeat/isBlank/strip/lines`, `Stream.toList`, `Files.readString`, `Optional.isEmpty` (enforced by the grep lint in `tools/check_engine.sh`). Use `ArrayList`, `StringBuilder`, loops.
- No static mutable state; one `Session` per worker thread; UI calls `Session.run` off the main thread. Blocking `Host` callbacks (`input`, `ginput`, `pause`).
- Numerics are hand-written (`Mat` real/complex row-major): LU solve/inv/det, Hessenberg+QR `eig` (JAMA-style, public domain algorithms), SVD for norm/rank, QR least squares, `expm` (scaling and squaring Pade, already specified in `reference-python/labscript/lti.py`).
- Errors: `MError(msg, fn)` -> `??? Error using ==> fn` text exactly as in the spec. Warnings via `Session` output hook.
- Same module layout as the Python reference so the port is file-by-file: Lexer, Parser, Values (Char, Cell, Struct, FH), Ops (binop/index/assign/cat), Display, Interp, Builtins (registry map name -> lambda), Lti (TF, SS, responses, bode/margin/rlocus), Plotting (figure model + JSON scene), Ode45, Json (tiny writer).
- Every ported function must keep `tools/check_engine.sh` green; new behaviour = new case in `tools/export_goldens.py` (regenerate) or a hand-written golden once R2010a captures exist.

## 3. Public API (`com.labscript.engine.Session`)
`Session(strict, cwd)`, `run(code) -> Result{out, figs[]}`, `scene(fig) -> JSON`, `tip(fig,axis,line,x,y) -> JSON`, `characteristics(fig,axis,line,item) -> JSON`, `setFile(name, src)`, `setHost(Host)`. `out` is raw Command Window text; `\f` = `clc`.

## 4. Figure scene JSON (what the canvas draws)
`{id, axes:[ax]}`; `ax = {pos[m,n,p], kind(plot|step|impulse|lsim|bode|nyquist|rlocus|pzmap), title, xlabel, ylabel, xlim[a,b], ylim[a,b], xticks[], yticks[], xscale, yscale ('linear'|'log'), grid, legend[]|null, axis, sgrid{zeta[],wn[]}|null, vlines[[x,color,style]], hlines[[y,color,style]], texts[{x,y,s}] (TeX subset such as \zeta), lines[{x[],y[],color[r,g,b 0..1], ls('-','--',':','-.','none'), lw, marker, ms, name, meta}]}`. Limits/ticks are already MATLAB-style "nice"; draw exactly what is given; `null` = NaN gap. Exact field list: `Plotter.scene` in `reference-python/labscript/plotting.py`.

## 5. UI to build (after engine stages 1-2 pass)
1. Command Window (monospace, history, selectable), 2. Figure window (custom View: draw scene, pinch/pan, tap -> data tip via `tip()`, long-press -> Characteristics menu via `characteristics()`, R2010a-style toolbar), 3. Editor + Current Folder (`.m` in app storage -> `setFile`), 4. Settings (strict/extended, format, theme), 5. Later: Simulink `.mdl`.

## 6. Keep the docs current (mandatory for any AI or developer)
Exception while the parallel sessions in `sessions/` run: the shared master docs are updated by S5 at merge time from each session's report (`sessions/README.md`, rule 8). Per-directory `FUNCTIONALITY.md` files are still updated by the session that changed the directory.
Every change to source code must update the docs **in the same change**. A task is not done until this is done.

1. Update `FUNCTIONALITY.md` in each directory whose behaviour changed (features, API, limitations, status).
2. A new source directory gets its own `FUNCTIONALITY.md`.
3. Update `WHAT_LEFT.md`: tick finished items, add new gaps, record the latest `tools/check_engine.sh` score.
4. Describe only what the code does now. Put plans in `WHAT_LEFT.md`, not in `FUNCTIONALITY.md`.
5. Remove statements that are no longer true, such as "stub" or "placeholder".
6. End your report by listing the docs you updated, or say why none needed it.

Project docs (keep current):
- `WHAT_TO_DO.md` (master list of what is left; update it first), `README.md` (status and known gaps summary), `docs/LAB_COVERAGE.md`, `Gaplast.md` and `WHAT_LEFT.md`
- `docs/SYLLABUS_CS.md` and `docs/SYLLABUS_PS.md` (reference text, not edited)

Code docs:
- `app/src/main/java/com/labscript/ui/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/num/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/control/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/plot/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/ode/FUNCTIONALITY.md`
- `engine/src/main/java/com/labscript/engine/render/FUNCTIONALITY.md`
- `engine/src/test/java/com/labscript/engine/FUNCTIONALITY.md`
- `reference-python/FUNCTIONALITY.md`
- `reference-python/labscript/FUNCTIONALITY.md`
- `tools/FUNCTIONALITY.md`
