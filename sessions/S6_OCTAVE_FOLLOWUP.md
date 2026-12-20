# S6: Octave follow-up (single session, after the merge)

Prepared 20 December 2026. One session is enough: the parallel split (S1 to S5) only existed to avoid editing the same files, and the tree is now merged. Keep the scope narrow; the Octave comparison has reached diminishing returns (539 ok; the rest is Octave-only behaviour, N-d arrays, or functions outside the syllabus). R2010a, not Octave, is the target (`sessions/README.md`, "order of truth").

## Attach
The merged project zip, plus `octave-default.zip` and `pkg-control-main.zip` (needed for item 1).

## Do (in this order)
1. **Regenerate the S2 and S3 Octave case files** with the current `tools/octave_extract.py` (S1 improved it: continuation lines, `%!function` helpers as `%@file`, `unwind_protect`, bug-id tags, `--only`): `python3 tools/octave_extract.py --octave DIR --control DIR`. Re-pin `engine/src/test/resources/octave_pass/`. Case ids and counts will move a little. Then refresh the table in `docs/OCTAVE_BASELINE.md`.
2. **Multi-row char arrays in `Ops.cat`** (vertcat/horzcat). The engine can already hold them (`num2str` returns them). Then re-run `tools/check_octave.sh` for `num2str strtrim int2str isequal cell2mat` and record the new baselines (`check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass`).
3. **Triage the new not-ok cases** with the three-way compare (Octave's expected value, the engine, the Python oracle). Record each decision (fix / keep / `[V]`) in `sessions/S6_FINDINGS.md`. Fix only what is a real bug or what R2010a is known to do.
4. Optional, separate job: **Python oracle sync** (list in `WHAT_LEFT.md` section 3), with a golden in `tools/export_goldens.py` for each addition.

## Do not
- Chase the MISSING names (`sprand dss NA interp2 single fsolve c2d sparse mat2cell rows size_equal evalc flintmax full pade`). They are parked unless a lab script uses them.
- Change any behaviour to match Octave where R2010a is unknown. Keep the current behaviour, tag it `[V]`, and add a capture request to `tools/lab_capture/cases.txt`.

## Keep green
Every check in `WHAT_LEFT.md` section 5 (`check_engine`, `check_extras`, `check_kernels`, `check_simulink`, `check_experiments`, `check_captures`, `check_capture_kit`, `check_render`, `check_workspace`, `check_cancel`, `check_octave` with no regressions, `python3 reference-python/run_tests.py`). Report in `sessions/S6_REPORT.md` (copy `REPORT_TEMPLATE.md`).

## Prompt to paste
> Read `WHAT_LEFT.md` section 3 and `sessions/README.md`. Do items 1 to 3 of `sessions/S6_OCTAVE_FOLLOWUP.md`: regenerate the S2/S3 Octave case files with the current `tools/octave_extract.py`, re-pin `octave_pass/`, add multi-row char support to `Ops.cat`, re-run `check_octave.sh` and record new baselines, triage the new not-ok cases in `sessions/S6_FINDINGS.md`. Keep every check in `WHAT_LEFT.md` section 5 green and do not change any behaviour to match Octave where R2010a is unknown.
