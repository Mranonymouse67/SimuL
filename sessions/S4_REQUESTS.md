# S4 requests: changes needed in files S4 does not own

## 1. `bandwidth(sys)` is about 7e-4 low (ExtraLib.java, `bandwidth`)
Smallest script:
```
G = tf(4, [1 2 4]);          % wn = 2, zeta = 0.5
fprintf('%.6f\n', bandwidth(G))
```
Engine prints 2.542372; the exact -3 dB frequency is 2.544039 (`wn*sqrt(1-2z^2+sqrt(4z^4-4z^2+2))`). Other cases: zeta 0.2: 3.017998 (exact 3.019154); zeta 0.7071: 1.997646 (2.000019); zeta 1: 1.284582 (1.287189). The result is always low by 4e-4 to 2e-3, so it looks like a coarse grid with linear interpolation of the magnitude.
Wanted: find the crossing on a fine grid and refine it with a root finder, **or** keep it if R2010a's `bandwidth` is also grid based. R2010a's value is unknown [V]: see the capture request C-9 in `S4_CAPTURE.md`. Do not change before the capture.
Why it matters: CS 9 prints the bandwidth next to a hand calculation; the experiment script uses its own fine-grid search (2.5445) and passes.

## 2. `To Workspace` default `MaxDataPoints` (information, not a change)
The default of 1000 (kept as R2010a does) silently drops the early part of a long run. `pid_zn.mdl` with a fixed step of 0.001 lost its peak this way while writing `sl_models.m`. A warning in the app when the limit is hit would help students; R2010a gives none [V], so nothing to change in the engine.
