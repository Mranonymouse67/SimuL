%%% cs12_compensator_freq
% ===================================================================
% CS 12 Lead and lag compensator design using frequency response
% (a) Lead: G(s) = 10/(s(s+1)), required phase margin 45 deg
% (b) Lag : G(s) = 5/(s(s+1)(0.5s+1)), Kv = 5 kept, PM >= 40 deg
% ===================================================================
w = logspace(-2, 3, 20001);
% ---------------- (a) lead ----------------
G = tf(10, [1 1 0]);
[m, p] = bode(G, w); m = squeeze(m); p = squeeze(p);
i = find(m <= 1, 1); wgc0 = w(i); pm0 = 180 + p(i);
fprintf('Uncompensated: wgc=%.4f rad/s  PM=%.4f deg\n', wgc0, pm0);
fprintf('KEY cs12_wgc0 %.8g\n', wgc0);
fprintf('KEY cs12_pm0 %.8g\n', pm0);
phim = 45 - pm0 + 5;                       % 5 deg safety margin
alpha = (1 + sind(phim))/(1 - sind(phim));
fprintf('phi_m = %.4f deg  alpha = %.4f\n', phim, alpha);
fprintf('KEY cs12_phim %.8g\n', phim);
fprintf('KEY cs12_alpha %.8g\n', alpha);
% new gain crossover where |G| = -10 log10(alpha) dB
j = find(20*log10(m) <= -10*log10(alpha), 1); wm = w(j);
T = 1/(wm*sqrt(alpha));
fprintf('wm = %.4f rad/s   T = %.5f\n', wm, T);
fprintf('KEY cs12_wm %.8g\n', wm);
fprintf('KEY cs12_T %.8g\n', T);
Clead = tf([alpha*T 1], [T 1]);
[Gm1, Pm1, Wcg1, Wcp1] = margin(Clead*G);
fprintf('Compensated: PM=%.4f deg at %.4f rad/s\n', Pm1, Wcp1);
fprintf('KEY cs12_pm_new %.8g\n', Pm1);
fprintf('KEY cs12_wgc_new %.8g\n', Wcp1);
figure(1); bode(G, Clead*G); grid on; legend('G', 'C G'); title('Lead design (Bode)');
figure(2); step(feedback(G, 1), feedback(Clead*G, 1), 0:0.01:6); grid on; legend('uncompensated', 'lead');
% ---------------- (b) lag ----------------
Gl = tf(5, conv([1 0], conv([1 1], [0.5 1])));
[m, p] = bode(Gl, w); m = squeeze(m); p = squeeze(p);
i = find(m <= 1, 1); pm0 = 180 + p(i);
fprintf('Lag case, uncompensated PM = %.4f deg\n', pm0);
fprintf('KEY cs12_lag_pm0 %.8g\n', pm0);
target = -180 + 40 + 12;                   % phase needed at the new crossover
k = find(p <= target, 1); wc = w(k);
beta = m(k);                               % |G(jwc)| must be brought down to 1
Tl = 10/wc;                                % zero a decade below wc
fprintf('new wc = %.5f  beta = %.4f  T = %.4f\n', wc, beta, Tl);
fprintf('KEY cs12_lag_wc %.8g\n', wc);
fprintf('KEY cs12_lag_beta %.8g\n', beta);
fprintf('KEY cs12_lag_T %.8g\n', Tl);
Clag = tf([Tl 1], [beta*Tl 1]);
[Gm2, Pm2, Wcg2, Wcp2] = margin(Clag*Gl);
fprintf('Compensated: PM=%.4f deg at %.5f rad/s\n', Pm2, Wcp2);
fprintf('KEY cs12_lag_pm %.8g\n', Pm2);
fprintf('KEY cs12_lag_wgc %.8g\n', Wcp2);
figure(3); margin(Clag*Gl); grid on;
