# S4 capture requests (R2010a facts only the lab PC can settle)

For each item: type the lines in the MATLAB 2010a Command Window of the lab PC, then photograph the Command Window (and the figure where noted). One photo per item is enough. Our engine's current output is in `docs/EXPERIMENTS.md`; the point of each capture is the **display layout and last digits**, not the maths.

| # | Experiment | Lines to type | Photograph |
|---|---|---|---|
| C-1 | CS 9 | `G = tf(4,[1 2 4]); S = stepinfo(G)` then `bandwidth(G)` | the struct display of `S` (field order, digits), the `bandwidth` value. Our `stepinfo` shows Overshoot 16.303, RiseTime 0.8188, SettlingTime 4.0404, PeakTime 1.8144 |
| C-2 | CS 9 | `[y,t]=step(tf(4,[1 2 4])); size(y), t(1:4)'` | the size and the first four time points (the default time grid) |
| C-3 | CS 10 | `G = tf(1,conv([1 0],conv([1 2],[1 4]))); [Gm,Pm,Wcg,Wcp] = margin(G)` then `margin(G)` | the four numbers and the margin plot title line (it prints Gm in dB and Pm) |
| C-4 | CS 10 | `rlocus(G); sgrid` then click **Gain** data tip on the imaginary-axis crossing | the figure with the tip (gain 48, frequency 2.83) |
| C-5 | CS 11 | `C = 16*tf([1 2],[1 4]); T = feedback(C*tf(1,[1 2 0]),1); pole(T), zpk(T)` | the `pole` column and the `zpk` display (`Zero/pole/gain:` layout) |
| C-6 | CS 12 | `G = tf(10,[1 1 0]); allmargin(G)` and `margin(G)` | the struct display of `allmargin` |
| C-7 | CS 13 | `A=[-2 -0.02;1 -10]; B=[2;0]; C=[0 1]; K = place(A,B,[-10 -12])` then `ctrb(A,B), rank(obsv(A,C))` | the K display and, if place prints a warning, the warning text |
| C-8 | CS 14 | `G=tf(1,conv([1 0],conv([1 2],[1 4]))); [Gm,Pm,Wg,Wp]=margin(G); Pcr=2*pi/Wg` | the numbers with `format long` as well (digits of Wg) |
| C-9 | CS 9 | `bandwidth(tf(4,[1 2 4]))` with `format long` | the digits: the engine gives 2.542372, exact is 2.544039 (see `S4_REQUESTS.md`) |
| C-10 | PS 1 | `Y = [6.25-18.695i 1; 1 1]` then `disp(Y)` and `Y` | complex matrix display: column spacing, sign layout |
| C-11 | PS 3 | the NR script `examples/experiments/ps03_loadflow.m` (copy the file to the lab PC) | the Command Window text from "Gauss-Seidel" to the last line, including the `%d iterations` lines (the iteration counts can differ with the stopping rule) |
| C-12 | PS 5 | `a = exp(j*2*pi/3); A = [1 1 1; 1 a^2 a; 1 a a^2]` | the complex matrix display (checks `0.5000 - 0.8660i` formatting) |
| C-13 | PS 6 | `opts = odeset('RelTol',1e-9); [t,x] = ode45(@(t,x)[x(2); (pi*50/5)*(0.8-0.4*sin(x(1)))],[0 0.1],[0.4605;0],opts); size(t), x(end,1)` | the size of `t` (step count of R2010a's `ode45`) and the last angle |
| C-14 | Simulink | a real `.mdl` saved by the lab's Simulink for **avr**, **agc** (single and two area), **swing** and the **PID/Ziegler-Nichols** model: File > Save as > `.mdl`, copy the files to the PC the project is on | the `.mdl` files themselves. In particular: how the **PID Controller** block is stored (open the `.mdl` in Notepad and photograph the `Block { ... }` section whose `Name` is the PID block), any **masked subsystems** (`MaskType`), and whether `BlockParameterDefaults` appears |
| C-15 | Simulink | run the avr model with default settings, open the scope, read the final value | the scope picture and `size(tout)` after `sim` with `Save to workspace` on (number of points of R2010a's default solver) |
| C-16 | PS 10 | `Vt = 1.2; Io = 1e-9; exp(26.8/Vt)*Io` and `fzero(@(v) 5-Io*(exp(v/Vt)-1)-v/100, 25)` with `format long` | the digits (checks `fzero` tolerance defaults) |
