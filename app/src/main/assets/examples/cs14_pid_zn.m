% CS 14 style run: Ziegler-Nichols PID tuning, closed loop in Simulink (load examples/simulink/pid_zn.mdl into the app's folder first)
G = tf(1, [1 6 5 0]);                 % plant, 1/(s(s+1)(s+5))
[Gm, Pm, Wg, Wp] = margin(G);         % ultimate gain Kcr = Gm and ultimate frequency Wg
Kcr = Gm; Pcr = 2*pi/Wg;
fprintf('Kcr = %.4f, Pcr = %.4f s\n', Kcr, Pcr);
Kp = 0.6*Kcr; Ti = 0.5*Pcr; Td = 0.125*Pcr;   % Ziegler-Nichols closed-loop rules
Ki = Kp/Ti; Kd = Kp*Td;
fprintf('Kp = %.4f, Ki = %.4f, Kd = %.4f\n', Kp, Ki, Kd);
sim('pid_zn');                        % block parameters Kp, Ki, Kd come from the workspace; the scope opens as a figure
C = Kp + Ki*tf(1,[1 0]) + Kd*100*tf([1 0],[1 100]);   % the PID block's transfer function with filter N = 100
T = feedback(C*G, 1);
figure; plot(tout, y, tout, step(T, tout), '--'); grid on; xlabel('t (s)'); ylabel('y'); legend('Simulink','transfer function');
fprintf('max difference %.2e, overshoot %.1f %%\n', max(abs(y - step(T, tout))), 100*(max(y)-1));
