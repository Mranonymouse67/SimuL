%%% sl_models
%@mdlfile examples/simulink/avr.mdl
%@mdlfile examples/simulink/agc1.mdl
%@mdlfile examples/simulink/agc2.mdl
%@mdlfile examples/simulink/swing.mdl
%@mdlfile examples/simulink/pid_zn.mdl
%@mdlfile examples/simulink/statefb.mdl
% ===================================================================
% Simulink route of the experiments: each .mdl in examples/simulink is run with sim()
% and compared with the script route of the same experiment.
% (copy the .mdl files into the app's folder first; here they are registered by the test harness)
% ===================================================================
% ---- PS 8: AVR (avr.mdl) ----
Ka = 10; Ta = 0.1; Te = 0.4; Tg = 1; Tr = 0.05;
sim('avr', 'Solver', 'ode4', 'FixedStep', '0.001');
Tcl = feedback(tf(Ka, conv([Ta 1], conv([Te 1], [Tg 1]))), tf(1, [Tr 1]));
ys = step(Tcl, tout);
fprintf('AVR: sim peak %.5f final %.5f ; step() peak %.5f ; max |diff| = %.2e\n', max(vt), vt(end), max(ys), max(abs(vt - ys)));
fprintf('KEY sl_avr_peak %.8g\n', max(vt));
fprintf('KEY sl_avr_end %.8g\n', vt(end));
% ---- PS 7: single-area AGC with integral control (agc1.mdl), disturbance 0.01 pu at t = 1 s ----
Tg = 0.08; Tt = 0.3; Tp = 20; Kp = 120; R = 2.4; Ki = 0.1;
sim('agc1', 'Solver', 'ode4', 'FixedStep', '0.005');
Gp = tf(Kp, [Tp 1]); Gg = tf(1, [Tg 1]); Gt = tf(1, [Tt 1]);
T1 = feedback(Gp, Gg*Gt*(tf(1,1)/R + tf(Ki, [1 0])));
ys = zeros(size(tout)); k = find(tout >= 1); ys(k) = -0.01*step(T1, tout(k) - 1);
fprintf('AGC1: sim min df %.6f ; tf route %.6f ; max |diff| = %.2e\n', min(df), min(ys), max(abs(df - ys)));
fprintf('KEY sl_agc1_peak %.8g\n', min(df));
fprintf('KEY sl_agc1_end %.8g\n', df(end));
% ---- PS 7: two-area AGC (agc2.mdl) ----
Tg = 0.08; Tt = 0.3; Tp = 20; Kp = 120; R = 2.4; B = 0.425; Ki = 0.1; T12 = 0.0707;
sim('agc2');
[pk, i] = min(df1);
fprintf('AGC2: peak df1 %.6f at %.2f s ; final df1 %.3e dPtie %.3e dPm1 %.6f\n', pk, tout(i), df1(end), dPtie(end), dPm1(end));
fprintf('KEY sl_agc2_peak_df1 %.8g\n', pk);
fprintf('KEY sl_agc2_peak_df2 %.8g\n', min(df2));
fprintf('KEY sl_agc2_peak_ptie %.8g\n', min(dPtie));
fprintf('KEY sl_agc2_final_df1 %.8g\n', df1(end));
fprintf('KEY sl_agc2_final_dPm1 %.8g\n', dPm1(end));
% ---- PS 6: swing equation (swing.mdl), ode4 step 0.001 ----
M = 5/(pi*50); D = 0.05; Pm = 0.8; Pmax = 1.4; d0 = asin(Pm/1.8);
sim('swing');
fprintf('Swing: max delta %.4f deg, delta(end) %.4f deg\n', max(delta)*180/pi, delta(end)*180/pi);
fprintf('KEY sl_swing_max %.8g\n', max(delta)*180/pi);
fprintf('KEY sl_swing_end %.8g\n', delta(end)*180/pi);
% ---- CS 14: Ziegler-Nichols PID (pid_zn.mdl), plant 1/(s(s+1)(s+5)) ----
G = tf(1, [1 6 5 0]); [Gm, Pm, Wg, Wp] = margin(G); Kcr = Gm; Pcr = 2*pi/Wg;
Kp = 0.6*Kcr; Ti = 0.5*Pcr; Td = 0.125*Pcr; Ki = Kp/Ti; Kd = Kp*Td;
sim('pid_zn');          % default solver; note To Workspace keeps only the last 1000 points (MaxDataPoints), so a very small step would lose the peak
fprintf('PID: Kcr %.4f Pcr %.4f ; sim overshoot %.3f %%, final %.5f\n', Kcr, Pcr, 100*(max(y) - y(end)), y(end));
fprintf('KEY sl_pid_Kcr %.8g\n', Kcr);
fprintf('KEY sl_pid_peak %.8g\n', max(y));
fprintf('KEY sl_pid_end %.8g\n', y(end));
% ---- CS 13: state feedback (statefb.mdl), x' = (A - BK)x, x(0) = [1; 0] ----
A = [0 1; -2 -3]; B = [0; 1]; K = place(A, B, [-4 -5]); x0 = [1; 0];   % the model reads A, B, K and x0 from the workspace
sim('statefb');
[dmin, ih] = min(abs(tout - 0.5));
fprintf('State feedback: K = [%.4f %.4f], x(0.5 s) = [%.6f %.6f]\n', K(1), K(2), x(ih,1), x(ih,2));
fprintf('KEY sl_statefb_K %.8g %.8g\n', K(1), K(2));
fprintf('KEY sl_statefb_x05 %.8g %.8g\n', x(ih,1), x(ih,2));
