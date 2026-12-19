# What the real R2010a photos showed

Source: 16 photos of a MATLAB 7.10.0 (R2010a) desktop on a lab PC, dated 16/12/2026 (plus 7 more in `Camera2.zip`). They settle several `[V]` guesses. Each fact below is tied to the test that keeps it true. **Visible text was copied from the photos; trailing blanks at the end of a line cannot be seen, so those are assumed.**

## Output formats
| Fact | Where it is tested |
|---|---|
| `zpk` display has no `name =` header: blank line, `Zero/pole/gain:`, numerator centred over a dash line as wide as the widest row, denominator. e.g. `    2 (s+3)` / `---------------` / `(s^2 + 4s + 13)` | `captures.txt` (`zpk(G)`) |
| `disp(-3)` prints 4 spaces then `-3` | `captures.txt` |
| Complex vector (`pole(G)`, `disp(p)`): 2-space prefix, then a real-part field that always keeps a sign slot (3 spaces before a positive, 2 before a negative). An element with zero imaginary part prints as a plain real, with blanks where the imaginary part would be; a zero entry prints `0` | `captures.txt`, `extras.txt`, `Display.java`, `display.py` |
| After **every** error a blank line is printed | all goldens; `captures.txt` |

## Error wording and layout
- `??? Undefined function or variable 'stepg'.`
- `??? Undefined function or method 'ramp' for input arguments of type 'tf'.`
- A user script called `step.m` in the current folder hides the function: `??? Attempt to execute SCRIPT step as a function:` then the full path. Not reproduced by the engine.
- `impulse` called with the wrong arguments prints the usage hint and `Output argument "yout" (and maybe others) not assigned during call to ...`. Not reproduced by the engine.
- Syntax errors: `??? <source line>`, then a line with `|` under the offending column, then `Error: <message>` (no blank line between the caret and `Error:`). Messages seen:
  - `Unbalanced or unexpected parenthesis or bracket.` for `tf([2 6][1 4 13])` and `zpkdata[G,'v']`; the caret is under the offending `[`
  - `Expression or statement is incorrect--possibly unbalanced (, {, or [.` for `step(H` (unclosed at end of line)
  - `Unexpected MATLAB expression.` for `disp(''z p form:)`
  - `The expression to the left of the equals sign is not a valid target for an assignment.` (seen once, not reproduced)
  Tested by `captures.txt` and by the lexer and parser in both engines.

## Workspace panel
Columns Name, Value, Min, Max. A scalar shows its value, a small matrix `[2,5;6,7]`, a larger one `<1x14 double>`, a transfer function `<1x1 tf>`. Sorted with capitals first (A B H a ans d den n num x y z). Implemented in `WorkspaceView.java`, tested by `tools/check_workspace.sh`. **`SHOW_ELEMENTS = 10` is a guess:** the photos show 6 elements written out and 13 not.

## Figure window
- Menus: File Edit View Insert Tools Desktop Window Help. Toolbar: new, open, save, print, arrow, zoom in, zoom out, pan, rotate, data cursor, plot tools.
- Data tip for a pole-zero map: `System: G`, `Pole : -2 + 3i`, `Damping: 0.555`, `Overshoot (%): 12.3`, `Frequency (rad/sec): 3.61`. The engine's tip (`Plotter.java`) already has this layout.
- The default step time axis of the lab model ran 0 to 400 s.

## Desktop
Menu bar File Edit Debug Parallel Desktop Window Help; a toolbar with a Current Folder box; a Shortcuts bar; docked Current Folder (left), Command Window (centre, `fx >>` prompt, errors red), Workspace over Command History (right); a status bar with a Start button. The Android UI copies this layout (`app/src/main/java/com/labscript/ui/FUNCTIONALITY.md`). Debug and Parallel are left out: no experiment uses them and their contents were not photographed.

## Still unknown
Anything not in the photos stays `[V]` in `WHAT_LEFT.md`: `format long` digits, scale factors, integer column width for other widths, cell/struct display, `whos`.
