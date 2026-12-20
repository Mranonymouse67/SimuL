# Capture kit: getting real R2010a output back into the project

Goal: settle every `[V]` guess with text from a real MATLAB R2010a, with no photos for text output. Time: about 3 minutes of typing, 1 to 3 minutes of running, 10 minutes for the figure photos.

## What to type (lab PC, MATLAB R2010a)
1. Copy `tools/lab_capture/lab_capture.m` **and** `tools/lab_capture/lc_run.m` into one empty folder on the PC (USB stick or e-mail).
2. In MATLAB: `cd` to that folder (Current Folder box), then type `lab_capture` and press Enter.
3. Wait for `Done. Copy capture.txt (in the current folder) back.` Nothing on the PC is changed except `capture.txt` in that folder.
4. Copy `capture.txt` back. If MATLAB stops with an error, copy the red message and the last lines of `capture.txt` (it is written as it goes).

## What to photograph (figures cannot be captured as text)
Same list as spec section 12.3, one photo each: (a) a `step` plot with the right-click Characteristics menu open, (b) a root-locus plot with a data tip showing, (c) `margin(tf(10,[1 3 2 0]))` with no outputs, (d) the Command Window after typing `G = tf(10,[1 3 2])`, (e) after `sys = ss([0 1;-2 -3],[0;1],[1 0],0)`, (f) the Workspace browser with a matrix selected.
Also type these four lines by hand and photograph the Command Window, because script-level error layout cannot be captured by `eval`: `x = [1 2 3]; x(5)`, `[1 2;3 4]*[1 2 3]`, `foo(1)`, then create a file `bad.m` containing `y = [1 2 3] + [1 2];` and type `bad`.

## What happens next (S5 session)
`python3 tools/ingest_capture.py capture.txt` writes
- `engine/src/test/resources/captures_lab.txt`: cases the engine already reproduces exactly (run by `tools/check_captures.sh` from now on);
- `captures_lab_todo.txt` and `docs/CAPTURE_DIFF.md`: every case where the engine differs from the real text. Each is a fix (change the engine) or a documented decision in `docs/DEVIATIONS.md`. Real text is never edited to match the engine;
- `docs/R2010A_AVAILABILITY.md`: which functions exist in R2010a, compared with the engine in strict mode.

## How the kit works
`tools/lab_capture/cases.txt` holds one MATLAB line per case. `python3 tools/lab_capture/build_kit.py` writes `lab_capture.m`. Each case is run by `eval` inside the function `lc_run` (own workspace, `format short; format loose` first), wrapped in `@@CASE name`, `@@CODE`, `@@OUT`, `@@END` markers; errors print as `??? ` + `lasterr` + blank line. `diary` records the lot. Only R2010a syntax is used.
`sh tools/check_capture_kit.sh` self-tests the kit and the ingest tool using the engine's own output (so it proves the plumbing, not fidelity).
To ask for more captures, add a `## name` line and one code line to `cases.txt`, rebuild, and send the new `lab_capture.m`.

## Known limits
- Errors raised inside scripts and functions show `Error in ==> file at N` lines in the Command Window but not in `lasterr`; hence the hand-typed part above.
- The `err_*` cases assume `lasterr` keeps the `Error using ==> fn` line. If real R2010a does not, all `err_*` rows will differ in the same way; that is the answer, not 70 bugs.
