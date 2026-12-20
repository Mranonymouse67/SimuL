# S2 capture requests (R2010a facts only the lab PC can settle)

Type each command on the lab PC's R2010a and photograph the Command Window (and the figure where stated). Each answers one `[V]` in `S2_FINDINGS.md`.

1. **`damp` ordering and the zero case.**
   `damp(tf(1,conv([1 3],[1 2 5])))` then `[wn,z,p]=damp(tf([5 3 1],[1 6 4 4],0.01))` then `damp(tf(1,[1 0 0]))` then `damp(tf([1 1],[1 -1]))`.
   Photograph the table and the three outputs. Settles: sorted by frequency or in `roots` order; the damping printed for a pole at the origin (engine: -1); discrete poles shown as z or as s.
2. **`stepinfo` struct display.** `s = stepinfo(tf(4,[1 2 4]))` (no semicolon) and `s2 = stepinfo(tf(1,[1 1]))`. Photograph both. Settles field order, number format and what `Peak` is for a monotone response.
3. **`minreal` message.** `G = tf([1 1],conv([1 1],[1 2])); H = minreal(G)` then `minreal(ss(-2,3,4,5)/ss(-2,3,4,5))` then `minreal(G,1e-9,0)`. Photograph. Settles the wording printed ("1 pole-zero cancellation" / "2 states removed.") and what the third argument does.
4. **`margin` with an infinite margin.** `[gm,pm,wg,wp] = margin(tf(1,[1 1]))` and `[gm,pm,wg,wp] = margin(tf(4,[1 2 0]))`, show `[gm pm wg wp]`. Engine: `Inf Inf NaN NaN` and `Inf 51.8273 NaN 1.5723`.
5. **Bode phase with undamped pairs.** `G = tf([100 0 1],conv([1 0.00001 1],[1/100 0 1])); [m,p,w] = bode(G); p(end), numel(w)` and `[m,p] = bode(tf(1,[1 0 0 0]),{0.1,10}); p([1 end])'`. Settles how the phase continues across lightly damped poles (engine: +180, Octave: -180) and for several poles at the origin.
6. **`pole`/`zero` ordering for repeated roots.** `pole(tf(1,conv([1 1],conv([1 1],[1 2]))))` and `zero(tf(conv([1 3],[1 3]),[1 5 6 7]))`.
7. **`zpk(5)` and `tf(5)` display (static gain).** Type `zpk(5)` and `tf(5)` without a semicolon. Engine shows the bar form (`5` over `-` over `1`); MATLAB may show only `5`.
8. **`get` on a model.** `get(tf(1,[1 2]),'Ts')` and `get(tf(1,[1 2]),'nosuchprop')`. Settles the error wording (engine: `Invalid property name "nosuchprop".`).
