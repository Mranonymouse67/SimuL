%%% ps08_avr
% ===================================================================
% PS 8  Automatic voltage regulator: amplifier, exciter, generator
%       and sensor, step response and stability margins.
% Ka=10,Ta=0.1  Ke=1,Te=0.4  Kg=1,Tg=1  Kr=1,Tr=0.05
% ===================================================================
Ka = 10; Ta = 0.1; Ke = 1; Te = 0.4; Kg = 1; Tg = 1; Kr = 1; Tr = 0.05;
Ga = tf(Ka, [Ta 1]); Ge = tf(Ke, [Te 1]); Gg = tf(Kg, [Tg 1]); H = tf(Kr, [Tr 1]);
G = Ga*Ge*Gg;
T = feedback(G, H);
p = sort(real(pole(T)));
fprintf('Closed-loop poles (real parts): %.4f %.4f %.4f %.4f\n', p);
fprintf('KEY ps8_poles_re %.8g %.8g %.8g %.8g\n', p(1), p(2), p(3), p(4));
fprintf('KEY ps8_dc %.8g\n', dcgain(T));
t = 0:0.001:20;
[y, t] = step(T, t);
yf = y(end);
[ym, i] = max(y);
Mp = (ym - yf)/yf*100;
tr = t(find(y >= 0.9*yf, 1)) - t(find(y >= 0.1*yf, 1));
idx = find(abs(y - yf) > 0.02*yf); ts = t(idx(end) + 1);
fprintf('final value %.5f, overshoot %.3f %%, peak time %.3f s, rise %.4f s, settling %.3f s\n', yf, Mp, t(i), tr, ts);
fprintf('KEY ps8_Mp %.8g\n', Mp);
fprintf('KEY ps8_tp %.8g\n', t(i));
fprintf('KEY ps8_ts2 %.8g\n', ts);
fprintf('KEY ps8_tr %.8g\n', tr);
S = stepinfo(T);
fprintf('stepinfo: Overshoot=%.3f SettlingTime=%.3f PeakTime=%.4f\n', S.Overshoot, S.SettlingTime, S.PeakTime);
[Gm, Pm, Wcg, Wcp] = margin(G*H);
fprintf('Gm=%.4f at %.4f rad/s, Pm=%.4f deg at %.4f rad/s\n', Gm, Wcg, Pm, Wcp);
fprintf('KEY ps8_Gm %.8g\n', Gm);
fprintf('KEY ps8_wcg %.8g\n', Wcg);
fprintf('KEY ps8_Pm %.8g\n', Pm);
fprintf('KEY ps8_wcp %.8g\n', Wcp);
figure(1); step(T, 0:0.01:20); grid on; title('AVR step response');
figure(2); rlocus(G*H); title('AVR root locus'); figure(3); bode(G*H); grid on;
