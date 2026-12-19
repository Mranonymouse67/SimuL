# plot: figure model and scene JSON

| File | Functionality |
|---|---|
| `Plotter.java` | figures, current axes, subplots, hold; `plot` argument handling (line specs, `LineWidth`, `Color`, `Marker`, matrices, complex data); response plots (step, impulse, lsim, nyquist, rlocus, pzmap, bode with margin lines); MATLAB-style "nice" limits and ticks; `scene(fig)` JSON as in `WHAT_TO_BUILD.md` section 4; `tip` and `characteristics` (peak, steady, settling 2%, rise 10 to 90%); `takeDirty()` lists changed figures |
| `Curve.java`, `BodeCurve.java` | data handed over by control and ODE code |
| `Json.java` | tiny JSON writer (`NaN` and `Inf` become `null`) |

`bar(y)`, `bar(x, y)` and `bar(x, Y, width)` draw one filled series per column of `Y`, grouped; each series is a scene line with `meta.bar` and the axis reaches one spacing past the outer bars and down to zero. Not implemented: stacked or histogram bars, hist, pie, polar, 3-D, handle graphics (`gca`, `set`, `get`), legend location, `print`, `saveas`. Tested through `Session` by `tools/check_kernels.sh`.

## Scope figures
`Fig.name` (null for ordinary figures) is written to the scene JSON as `"name"` only when set; the Simulink scopes use it as the window title. Figure numbers from `Plotter.SCOPE_BASE` (1000) up are reserved for scopes: `figure`/`plot` never allocate them and closing a figure returns to the highest ordinary figure.
