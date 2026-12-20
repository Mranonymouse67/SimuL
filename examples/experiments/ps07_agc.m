%%% ps07_agc
% ===================================================================
% PS 7  Automatic generation control: single area and two area
% Area data: Tg=0.08 s, Tt=0.3 s, Tp=20 s, Kp=120 Hz/pu, R=2.4 Hz/pu,
%            B=0.425 pu/Hz, T12=0.0707, integral gain Ki=0.1.
% Step load disturbance of 0.01 pu in area 1.  Script route (the
% Simulink models are in examples/simulink).
% ===================================================================
Tg = 0.08; Tt = 0.3; Tp = 20; Kp = 120; R = 2.4; B = 0.425; T12 = 0.0707; Ki = 0.1;
% ---------- single area, no integral control (primary control only) ----------
Gg = tf(1, [Tg 1]); Gt = tf(1, [Tt 1]); Gp = tf(Kp, [Tp 1]);
T1 = feedback(Gp, Gg*Gt/R);                 % df / (-dPd)
dfss = dcgain(-0.01*T1);
fprintf('Single area, droop only: steady-state df = %.6f Hz\n', dfss);
fprintf('KEY ps7_1area_dfss %.8g\n', dfss);
% with integral control the frequency error returns to zero
T2 = feedback(Gp, Gg*Gt*(tf(1,1)/R + tf(Ki, [1 0])));
[y, t] = step(-0.01*T2, 0:0.05:100);
fprintf('Single area with integral control: df(100 s) = %.3e Hz\n', y(end));
figure(1); step(-0.01*T1, -0.01*T2, 0:0.05:60); grid on; legend('droop only', 'with integral'); title('PS 7: single-area AGC');
% ---------- two area, integral control on ACE ----------
% states: [df1 dPm1 dPv1 I1 df2 dPm2 dPv2 I2 dPtie]
A = zeros(9, 9);
A(1,1) = -1/Tp; A(1,2) = Kp/Tp; A(1,9) = -Kp/Tp;
A(2,2) = -1/Tt; A(2,3) = 1/Tt;
A(3,1) = -1/(R*Tg); A(3,3) = -1/Tg; A(3,4) = 1/Tg;
A(4,1) = -Ki*B; A(4,9) = -Ki;
A(5,5) = -1/Tp; A(5,6) = Kp/Tp; A(5,9) = Kp/Tp;
A(6,6) = -1/Tt; A(6,7) = 1/Tt;
A(7,5) = -1/(R*Tg); A(7,7) = -1/Tg; A(7,8) = 1/Tg;
A(8,5) = -Ki*B; A(8,9) = Ki;
A(9,1) = 2*pi*T12; A(9,5) = -2*pi*T12;
Bd = zeros(9, 1); Bd(1) = -Kp/Tp;           % disturbance enters area 1
ev = eig(A);
fprintf('Two area: largest real part of eigenvalues = %.6f (stable if < 0)\n', max(real(ev)));
fprintf('KEY ps7_maxreal_eig %.8g\n', max(real(ev)));
t = 0:0.01:60;
C1 = zeros(1,9); C1(1) = 1;
C2 = zeros(1,9); C2(5) = 1;
C3 = zeros(1,9); C3(9) = 1;
C4 = zeros(1,9); C4(2) = 1;
[y1, t] = step(ss(A, 0.01*Bd, C1, 0), t);
[y2, t] = step(ss(A, 0.01*Bd, C2, 0), t);
[y3, t] = step(ss(A, 0.01*Bd, C3, 0), t);
[y4, t] = step(ss(A, 0.01*Bd, C4, 0), t);
[pk, ip] = min(y1);
fprintf('area 1: peak df1 = %.6f Hz at t = %.2f s\n', pk, t(ip));
fprintf('area 2: peak df2 = %.6f Hz;  peak tie-line change = %.6f pu\n', min(y2), min(y3));
fprintf('after 60 s: df1=%.3e  dPtie=%.3e  dPm1=%.6f (area 1 picks up the 0.01 pu load)\n', y1(end), y3(end), y4(end));
fprintf('KEY ps7_peak_df1 %.8g\n', pk);
fprintf('KEY ps7_tpeak_df1 %.8g\n', t(ip));
fprintf('KEY ps7_peak_df2 %.8g\n', min(y2));
fprintf('KEY ps7_peak_ptie %.8g\n', min(y3));
fprintf('KEY ps7_final_df1 %.8g\n', y1(end));
fprintf('KEY ps7_final_ptie %.8g\n', y3(end));
fprintf('KEY ps7_final_dPm1 %.8g\n', y4(end));
figure(2); plot(t, y1, t, y2, t, y3); grid on; legend('df1', 'df2', 'dPtie'); xlabel('Time (s)'); title('PS 7: two-area AGC');
% cross-check with ode45
f = @(t, x) A*x + Bd*0.01;
[to, xo] = ode45(f, [0 60], zeros(9,1), odeset('RelTol', 1e-9, 'AbsTol', 1e-12));
fprintf('ode45 cross-check: min df1 = %.6f\n', min(xo(:,1)));
