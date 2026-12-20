%%% cs09_second_order
% ===================================================================
% CS 9  Step response and frequency response of a second order system
%       (simulation).  System: G(s) = wn^2 / (s^2 + 2*zeta*wn*s + wn^2)
% ===================================================================
% (a) Effect of the damping factor on the unit step response
wn = 2;
zetas = [0.2 0.5 0.8 1 2];          % under, under, under, critical, over
t = 0:0.01:12;
figure(1); hold on;
for k = 1:length(zetas)
  G = tf(wn^2, [1 2*zetas(k)*wn wn^2]);
  step(G, t);
end
grid on; xlabel('Time (s)'); ylabel('Amplitude');
title('CS 9(a): step response for zeta = 0.2, 0.5, 0.8, 1, 2');
legend('0.2', '0.5', '0.8', '1', '2');

% (b) Time domain specifications for 0 < zeta < 1 (zeta = 0.5)
zeta = 0.5;
G = tf(wn^2, [1 2*zeta*wn wn^2]);
[y, t] = step(G, 0:0.001:20);
yss = dcgain(G);
[ymax, i] = max(y);
Mp = (ymax - yss)/yss*100;                  % peak overshoot, %
tp = t(i);                                  % peak time
i10 = find(y >= 0.1*yss, 1); i90 = find(y >= 0.9*yss, 1);
tr = t(i90) - t(i10);                       % 10-90 % rise time
td = t(find(y >= 0.5*yss, 1));              % delay time
idx = find(abs(y - yss) > 0.02*yss);
ts = t(idx(end) + 1);                       % 2 % settling time
fprintf('Simulated : Mp=%.3f %%  tp=%.4f  tr=%.4f  td=%.4f  ts=%.4f\n', Mp, tp, tr, td, ts);
wd = wn*sqrt(1 - zeta^2);
fprintf('Theory    : Mp=%.3f %%  tp=%.4f  ts(2%%)~%.4f\n', 100*exp(-pi*zeta/sqrt(1-zeta^2)), pi/wd, 4/(zeta*wn));
S = stepinfo(G);
fprintf('stepinfo  : Overshoot=%.3f RiseTime=%.4f SettlingTime=%.4f PeakTime=%.4f\n', S.Overshoot, S.RiseTime, S.SettlingTime, S.PeakTime);
fprintf('KEY cs9_Mp %.8g\n', Mp);
fprintf('KEY cs9_tp %.8g\n', tp);
fprintf('KEY cs9_tr %.8g\n', tr);
fprintf('KEY cs9_td %.8g\n', td);
fprintf('KEY cs9_ts2 %.8g\n', ts);

% (c) Frequency response: effect of zeta on Bode magnitude
figure(2);
w = logspace(-1, 1.5, 1000);
for k = 1:length(zetas)
  Gk = tf(wn^2, [1 2*zetas(k)*wn wn^2]);
  [mag, ph] = bode(Gk, w);
  subplot(2,1,1); hold on; semilogx(w, 20*log10(squeeze(mag)));
  subplot(2,1,2); hold on; semilogx(w, squeeze(ph));
end
subplot(2,1,1); grid on; ylabel('Magnitude (dB)'); title('CS 9(c): Bode plot, effect of damping ratio');
subplot(2,1,2); grid on; ylabel('Phase (deg)'); xlabel('Frequency (rad/s)');

% (d) Resonant peak, resonant frequency and bandwidth for zeta = 0.5
w = logspace(-2, 2, 40001);
[mag, ph] = bode(G, w); mag = squeeze(mag);
[Mr, i] = max(mag); wr = w(i);
ib = find(mag < 1/sqrt(2), 1); BW = w(ib);
fprintf('Simulated : Mr=%.5f  wr=%.5f  BW=%.5f\n', Mr, wr, BW);
fprintf('Theory    : Mr=%.5f  wr=%.5f\n', 1/(2*zeta*sqrt(1-zeta^2)), wn*sqrt(1-2*zeta^2));
fprintf('bandwidth(): %.5f\n', bandwidth(G));
fprintf('KEY cs9_Mr %.8g\n', Mr);
fprintf('KEY cs9_wr %.8g\n', wr);
fprintf('KEY cs9_BW %.8g\n', BW);
