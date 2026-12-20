%%% cs14_pid_zn
% ===================================================================
% CS 14 PID controller design, Ziegler-Nichols ultimate-gain method
% Plant G(s) = 1/(s(s+2)(s+4))
% ===================================================================
G = tf(1, conv([1 0], conv([1 2], [1 4])));
[Gm, Pm, Wcg, Wcp] = margin(G);
Kcr = Gm; Pcr = 2*pi/Wcg;
fprintf('Ultimate gain Kcr = %.4f, ultimate period Pcr = %.5f s\n', Kcr, Pcr);
fprintf('KEY cs14_Kcr %.8g\n', Kcr);
fprintf('KEY cs14_Pcr %.8g\n', Pcr);
% Ziegler-Nichols table
Kp_P = 0.5*Kcr;
Kp_PI = 0.45*Kcr; Ti_PI = Pcr/1.2;
Kp = 0.6*Kcr; Ti = 0.5*Pcr; Td = 0.125*Pcr;
fprintf('P  : Kp=%.4f\nPI : Kp=%.4f Ti=%.4f\nPID: Kp=%.4f Ti=%.4f Td=%.4f\n', Kp_P, Kp_PI, Ti_PI, Kp, Ti, Td);
fprintf('KEY cs14_Kp %.8g\n', Kp);
fprintf('KEY cs14_Ti %.8g\n', Ti);
fprintf('KEY cs14_Td %.8g\n', Td);
Cp = Kp_P;
Cpi = tf([Kp_PI*Ti_PI Kp_PI], [Ti_PI 0]);
Cpid = tf([Kp*Ti*Td Kp*Ti Kp], [Ti 0]);
Tp = feedback(Cp*G, 1); Tpi = feedback(Cpi*G, 1); Tpid = feedback(Cpid*G, 1);
t = 0:0.002:30;
figure(1); step(Tp, Tpi, Tpid, t); grid on; legend('P', 'PI', 'PID'); title('CS 14: Ziegler-Nichols tuned controllers');
[y, t] = step(Tpid, t);
yf = y(end);
Mp = (max(y) - yf)/yf*100;
[~, i] = max(y);
idx = find(abs(y - yf) > 0.02*yf);
ts = t(idx(end) + 1);
fprintf('PID: overshoot %.3f %%, peak time %.4f s, settling %.4f s\n', Mp, t(i), ts);
fprintf('KEY cs14_Mp %.8g\n', Mp);
fprintf('KEY cs14_tp %.8g\n', t(i));
fprintf('KEY cs14_ts2 %.8g\n', ts);
[yp, tp] = step(Tp, t);
fprintf('P  : overshoot %.3f %%\n', (max(yp) - yp(end))*100);
fprintf('KEY cs14_P_Mp %.8g\n', (max(yp) - yp(end))*100);
[ypi, tpi] = step(Tpi, 0:0.002:60);
fprintf('PI : overshoot %.3f %%\n', (max(ypi) - ypi(end))*100);
fprintf('KEY cs14_PI_Mp %.8g\n', (max(ypi) - ypi(end))*100);
