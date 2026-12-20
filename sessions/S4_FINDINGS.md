# S4 findings (decision table)

No Octave baseline applies to S4 (its source of truth is independent numerics), so the table lists every item that did not work first time.
Format: item | Octave | engine | oracle (NumPy/SciPy) | R2010a known? | decision

| item | Octave | engine | independent value | R2010a known? | decision |
|---|---|---|---|---|---|
| `power_lab.m` P3b NR load flow | n/a | NaN (probe's own 3x3 Jacobian) | V2 = 0.99134027 at -4.6623033 deg | n/a | **fix the script**: full 4-block Jacobian, converges in 5 iterations, agrees |
| `power_lab.m` P7b/P7c two-area AGC | n/a | index error (x(7) of 4 states) | peak df1 -0.0231541 Hz, max Re(eig) -0.104086 | n/a | **fix the script**: 9-state model, `step` and `ode45` agree |
| `power_lab.m` P6d, `control_lab.m` C14e `sim` "model not found" | n/a | probe wiring (no model file in session) | n/a | n/a | **keep**; `LabProbe` now accepts `%@mdlfile PATH` so a probe can load models |
| P10b `plotyy`, C14c `pid`, C14f `pidtune` | n/a | undefined | n/a | `pid`/`pidtune` not in R2010a; `plotyy` is | **keep** (parked; `pid`/`pidtune` must stay undefined) |
| `bandwidth(G)` 7e-4 low | n/a | 2.542372 | 2.544039 | no | **[V]** keep, request in `S4_REQUESTS.md`, capture C-9 |
| `margin` of a loop with no gain crossover (K = 0.5 G2) | n/a | Pm = Inf, shown as `Inf` | no crossover | R2010a also returns Inf | keep |
| `.mdl` with a byte order mark | n/a | "no Model section" error | n/a | editors on Windows add it | **fix** (S4 owns the importer) |
| library-linked PID block (`BlockType Reference`) | n/a | unsupported block type | n/a | likely how the lab PID is stored [V] | **fix**: read as PID; **[V]** needs a real lab `.mdl` (C-14) |
| inline `Block { ... }` on one line | n/a | "block has no name" | n/a | not written by Simulink | **fix** (cheap): one-word unquoted values |
| `BlockParameterDefaults` values not applied | n/a | skipped, built-in defaults used | n/a | real Simulink applies them | **[V]** keep; only matters for a block that omits a parameter whose model default was changed |
| To Workspace `MaxDataPoints` 1000 | n/a | last 1000 points | n/a | R2010a does the same | keep |
