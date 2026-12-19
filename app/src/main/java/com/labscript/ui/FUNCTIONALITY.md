# Android UI (`com.labscript.ui`)

**Status: written, not yet built.** There is no Kotlin or Android toolchain in the sandbox where this was written, so none of these files has been compiled or run. The first CI run (`build-debug.yml`) will show compile errors, if any. Everything that can be tested without Android (layout, drawing operations, hit testing, zoom, pan, workspace rows) lives in the engine and is covered by `tools/check_render.sh` and `tools/check_workspace.sh`. Only a cross-check of view IDs and resource names against the layout was run (all found).

The screen copies the R2010a desktop photographed on a lab PC (`docs/R2010A_CAPTURES.md`). The app is called **LabScript** and says on its About page that it is not MATLAB and not made by MathWorks; it uses no MathWorks logo or name as its title.

## Screen
- **Menu bar** (built in code): File, Edit, Desktop, Window, Help. Debug and Parallel are left out (no experiment uses them, and their contents were not photographed).
- **Toolbar**: New, Open, Cut, Copy, Paste, Undo, Redo, Help, a Current Folder box and a folder button (shows the Current Folder panel).
- **Shortcuts bar**: Examples (file list), Clear Command Window, Settings.
- **Docks**: Current Folder | Command Window or Editor | Workspace over Command History. The active dock has a blue title bar, the others grey; each (except the Command Window) has a close cross. On a **wide screen** (600 dp and up) the docks are side by side; on a **narrow** one only one is shown and the tabs in the status bar switch between them (Command Window, Editor, Current Folder, Workspace, Command History, Figure).
- **Status bar**: Start button (Examples, restore examples, Settings, Clear Command Window, About), the dock tabs, and "Busy" while a command runs.
- **Figure window** replaces the desktop while open: menus File (Save As and Print both share a PNG, Close runs `close(n)`), Edit (Clear Figure runs `clf`, Reset View), View (Figure Toolbar), Insert (X Label, Y Label, Title: asks for text and runs `figure(n); xlabel('...')` and so on), Tools (Edit Plot, Zoom In, Zoom Out, Pan, Data Cursor, Reset View), Desktop (Dock Figure: back to the desktop), Window, Help. The toolbar has Save, Print and the same tool modes.

## Files
| File | Functionality |
|---|---|
| `EngineViewModel.kt` | owns the `Session` on one dedicated thread (16 MB stack), so runs never overlap. Keeps the console text (trimmed above 200,000 characters), figure scenes, the Workspace rows (read from the session after every run), command history, recent files and settings; survives rotation. Implements `Session.Host`: `input` (dialog), `ginput` (tap on the figure), `pause` (sleep). `tip` and `characteristics` run on the engine thread and call back on the main thread. Files live in `filesDir/scripts`, which is the engine's current folder |
| `MainActivity.kt` | the desktop above. Panel state (`active`, which docks are shown, editor or command window in the centre, figure window open) is kept in the activity and saved across rotation. Console colouring: a block from a line starting `??? `, `Error: `, `Error in ==>` or `Error using ==>` up to the next `>>` line is red, a `Warning:` line is orange (a guess at MATLAB's behaviour, since the photos only show red errors). Workspace panel rows come from the engine (Name, Value, Min, Max). Command History: tap puts the command on the command line, long press runs it again. Current Folder: tap opens a `.m` in the editor, long press runs it; a `.mdl` shows how to run it with `sim`. Edit menu and toolbar act on the focused text box (command line when none). Editor: file name, Files, Import (system file picker, copies a `.m` or `.mdl` into the scripts folder; names must be letters, digits and underscores), Save, Run. A run that produces figures opens the figure window. Settings dialog: strict mode, format long, dark figure window, restore examples, clear |
| `FigureView.kt` | custom `View` that draws a scene with `FigureRenderer`. Pinch zooms in every mode. Modes (`mode`): Edit Plot (drag pans, tap shows a data tip), Zoom In and Zoom Out (a tap zooms by 2 at that place), Pan (drag only), Data Cursor (tap for a tip only). Double tap resets that axes (not in the zoom modes), long press on a step, impulse or lsim axes opens the characteristics menu (peak, steady state, settling time, rise time). While `ginput` waits, a tap always selects a point |
| `OpPainter.kt` | replays the engine's drawing operations on a `Canvas` (rectangles, dashed lines, markers, rotated text with superscripts, clipping) |

## Resources
`activity_main.xml` (menu bar, toolbars, shortcuts bar, dock bodies, figure window, status bar; the dock title bars and menus are added in code), 20 vector icons in `drawable/` (generated, see `tool_bg.xml` for the pressed-in tool button look), `colors.xml` (desktop colours), `styles.xml`, `strings.xml`, forced light Material 3 theme. No permissions; the app is fully offline.

## Behaviour kept from before
- **Stop**: both Run buttons turn into Stop while a command runs. `Session.cancel()` sets a flag (`engine/Cancel.java`) that the interpreter checks before every statement and `ode45` and the Simulink fixed-step loop check every step; the run ends with `??? Operation terminated by user` and the session stays usable (`tools/check_cancel.sh`). A pending `input` dialog or `ginput` is released and `pause` is interrupted.
- **Share figure**: renders the figure on screen (same zoom) to a 1600 px wide PNG in the light MATLAB colours and opens the share sheet (`FileProvider`, cache folder `exports/`).
- **Examples**: `app/src/main/assets/examples` is copied into the scripts folder on first start and when `EXAMPLES_VERSION` is raised, never over the user's own files; Settings and the Start menu can restore them. Keep the two copies in step by hand.
- **Dark figure window**: a Settings check box; the desktop itself is always light. Export is always light.
- **Real text widths**: `FigureRenderer.measurer` is `OpPainter.measure`.

## Not implemented
- Rotate 3D, Brush, Link, Insert Legend/Colorbar/shapes, Variable Editor (no experiment uses them).
- Save Workspace and Load (the engine has no `save` or `load`).
- Docks cannot be dragged or resized; panes are fixed at weights 1, 2 and 1.4.
- Console and editor text are not saved if the process is killed (saved `.m` files are kept).
