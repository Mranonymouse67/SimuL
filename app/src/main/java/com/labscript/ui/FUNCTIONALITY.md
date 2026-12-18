# Android UI (`com.labscript.ui`)

**Status: written, not yet built.** There is no Kotlin or Android toolchain in the sandbox where this was written, so none of these files has been compiled or run. The first CI run (`build-debug.yml`) will show compile errors, if any. Everything that can be tested without Android (layout, drawing operations, hit testing, zoom, pan) lives in the engine's `render` package and is covered by `tools/check_render.sh`.

One screen with four tabs (buttons along the top): Command, Figure, Editor, Settings.

## Files
| File | Functionality |
|---|---|
| `EngineViewModel.kt` | owns the `Session` on one dedicated thread (16 MB stack), so runs never overlap and the session is used by one thread only. Keeps the console text (trimmed above 200,000 characters), figure scenes, command history and settings; survives rotation. Implements `Session.Host`: `input` (dialog), `ginput` (tap on the figure), `pause` (sleep). `tip` and `characteristics` run on the engine thread and call back on the main thread. Files live in `filesDir/scripts`, which is the engine's current folder |
| `MainActivity.kt` | tabs; Command Window with history buttons and Run; Figure tab (figure selector, reset, cancel for `ginput`); Editor (file name, Files list, Import, Save, Run; Import opens the system file picker and copies a `.m` or `.mdl` file into the scripts folder through `saveFile`, so `sim('name')` finds it; names must be letters, digits and underscores; a `.mdl` is not opened in the editor); Settings dialog (strict mode, format long, clear console). A run that produces figures switches to the Figure tab |
| `FigureView.kt` | custom `View` that draws a scene with `FigureRenderer`. One finger pans, pinch zooms, double tap resets that axes, tap shows a data tip, long press on a step, impulse or lsim axes opens the characteristics menu (peak, steady state, settling time, rise time) |
| `OpPainter.kt` | replays the engine's drawing operations on a `Canvas` (rectangles, dashed lines, markers, rotated text with superscripts, clipping) |

## Resources
`activity_main.xml` (tab bar and the three panes), `strings.xml`, Material 3 DayNight theme. No permissions; the app is fully offline.

## Added after the first write (also uncompiled)
- **Stop**: both Run buttons turn into Stop while a command runs. `Session.cancel()` sets a flag (`engine/Cancel.java`) that the interpreter checks before every statement and `ode45` and the Simulink fixed-step loop check every step; the run ends with `??? Operation terminated by user` and the session stays usable (`tools/check_cancel.sh`). A pending `input` dialog or `ginput` is released and `pause` is interrupted. `try/catch` in a script cannot swallow it. A single very long builtin call (a huge matrix operation) is only stopped when it returns.
- **Share figure**: the Share button on the Figure tab renders the figure on screen (same zoom) to a 1600 px wide PNG in the light MATLAB colours and opens the system share sheet (`FileProvider`, files in the cache folder `exports/`, no permissions).
- **Examples**: `app/src/main/assets/examples` (copy of `examples/` without `lab_probe`) is copied into the scripts folder on first start and when `EXAMPLES_VERSION` is raised, never over the user's own files. Settings has "Restore example scripts" which does overwrite. Keep the two copies in step by hand.
- **Dark figure window**: a Settings check box (default follows the system night mode). `OpPainter.theme` swaps the engine's colours at paint time; layout is unchanged. Export is always light.
- **Real text widths**: `FigureRenderer.measurer` is set to `OpPainter.measure` (Android `Paint`), so y tick-label space and legend/tip boxes use measured widths instead of the 0.56 em estimate. The headless tests keep the estimate.

## Not implemented
- Multiple windows side by side.
- Console and editor text are not saved if the process is killed (saved `.m` files are kept).
- Settings other than strict mode and `format long` (no theme or font size options).
