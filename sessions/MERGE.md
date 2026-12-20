# Merge log (20 December 2026)

Inputs: `LabScript-sessions.zip` (common base, before S1), `LabScript-S1-done.zip`, `LabScript-S2.zip`, `LabScript-S3.zip`, `LabScript-S4.zip`, `LabScript-S5.zip`, and the older `LabScript-updated (6).zip` / `locusfix.zip`.

How: file ownership was disjoint, so each session's changed files were copied from its zip; five files were edited by more than one session and were three-way merged against the base (`ExtraLib.java`, `docs/LAB_COVERAGE.md`: clean; the three `FUNCTIONALITY.md` files: both sides kept, since every session only appended a section). `locusfix` differs from `updated (6)` in `control/Responses.java`, `control/FUNCTIONALITY.md` and `extras.txt`; those three changes were applied to the base (the base still had the old `Responses.java`).

Merge duties from `sessions/README.md` done: credits for the S1 ports; `docs/LAB_COVERAGE.md`, `docs/OCTAVE_BASELINE.md`, `docs/SPEC_MATLAB2010a_COMPAT.md` section 9, `docs/DEVIATIONS.md` (D13, D16 to D23); S1 to S4 capture requests added to `tools/lab_capture/cases.txt` (322 -> 397 cases); `WHAT_LEFT.md`, `WHAT_TO_DO.md`, `Gaplast.md` brought up to date. Not possible here: regenerating the S2/S3 Octave case files with S1's extractor (needs the Octave and Control Package sources), and the Python oracle sync.

Fixes found by running every check on the merged tree:
1. S2's `ss` argument check rejected any `C` with more than one row, which made `cs13_state_space` (S4) fail ("MIMO state-space models are not supported"). Now only multi-input models are rejected.
2. Because `ss` accepts multi-output models again, `SsAlg` (`* + - / ^`, `series`, `parallel`, `feedback`, `inv`) and `minreal` would have returned wrong or crashing results for them; they now raise "Models with more than one output are not supported in this build." Four cases in `extras_merge.txt`.

Result: all checks green (see `WHAT_LEFT.md` section 5).
