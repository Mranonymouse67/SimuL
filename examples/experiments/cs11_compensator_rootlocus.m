%%% cs11_compensator_rootlocus
% ===================================================================
% CS 11 Lead, lag and lag-lead compensator design using the root locus
% Plant G(s) = 1/(s(s+2)).  Spec: zeta = 0.5, wn = 4 rad/s.
% ===================================================================
G = tf(1, [1 2 0]);
zeta = 0.5; wn = 4;
sd = -zeta*wn + j*wn*sqrt(1 - zeta^2);        % desired closed-loop pole
fprintf('Desired pole sd = %.4f %+.4fj\n', real(sd), imag(sd));
figure(1); rlocus(G); sgrid(zeta, wn); title('Uncompensated root locus');
% Step 1: angle deficiency.  Angle condition: angle(C(sd)G(sd)) = -180
angG = angle(1/(sd*(sd + 2)))*180/pi;           % angle of G(sd)
phi = mod(-180 - angG, 360);                    % angle the compensator must add
fprintf('Angle deficiency phi = %.4f deg\n', phi);
fprintf('KEY cs11_phi_needed %.8g\n', phi);
% Step 2: place the compensator zero on the plant pole at -2 (cancellation)
zc = 2;
angz = angle(sd + zc)*180/pi;
angp = angz - phi;                              % angle of (sd + pc)
pc = imag(sd)/tan(angp*pi/180) - real(sd);
fprintf('Lead compensator pole at s = -%.4f\n', pc);
fprintf('KEY cs11_pole %.8g\n', pc);
% Step 3: gain from the magnitude condition
Kc = abs(sd*(sd + 2)*(sd + pc)/(sd + zc));
fprintf('Compensator gain Kc = %.4f\n', Kc);
fprintf('KEY cs11_Kc %.8g\n', Kc);
C = Kc*tf([1 zc], [1 pc]);
L = C*G; T = feedback(L, 1);
figure(2); rlocus(L); sgrid(zeta, wn); title('Compensated root locus');
p = pole(T); [~, k] = max(imag(p));
fprintf('Closed-loop poles: %.4f %+.4fj\n', real(p(k)), imag(p(k)));
fprintf('KEY cs11_cl_pair %.8g %.8g\n', real(p(k)), imag(p(k)));
[y, t] = step(T, 0:0.001:10);
fprintf('Overshoot = %.4f %%   final value = %.5f\n', (max(y) - y(end))*100, y(end));
fprintf('KEY cs11_Mp %.8g\n', (max(y) - y(end))*100);
fprintf('KEY cs11_yss %.8g\n', y(end));
figure(3); step(feedback(G, 1), T, 0:0.01:10); grid on; legend('uncompensated', 'lead'); title('CS 11: step responses');
% Step 4: lag compensator to raise the velocity constant Kv ten times
Kv_lead = Kc/pc;                          % lim s*C(s)G(s) after cancellation
Clag = tf([1 0.1], [1 0.01]);
Kv_lag = 10*Kv_lead;
fprintf('Kv: lead only = %.3f, lead + lag = %.3f\n', Kv_lead, Kv_lag);
fprintf('KEY cs11_Kv_lead %.8g\n', Kv_lead);
fprintf('KEY cs11_Kv_lag %.8g\n', Kv_lag);
T2 = feedback(Clag*C*G, 1);
p2 = pole(T2); k2 = find(imag(p2) > 0);
fprintf('Lag-lead dominant pole: %.4f %+.4fj\n', real(p2(k2(1))), imag(p2(k2(1))));
fprintf('KEY cs11_lag_pair %.8g %.8g\n', real(p2(k2(1))), imag(p2(k2(1))));
[y2, t2] = step(T2, 0:0.01:400);
fprintf('Lag-lead overshoot = %.4f %%\n', (max(y2) - y2(end))*100);
fprintf('KEY cs11_lag_Mp %.8g\n', (max(y2) - y2(end))*100);
figure(4); step(T, T2, 0:0.05:100); legend('lead', 'lag-lead'); grid on;
