%%% cs10_root_locus_freq
% ===================================================================
% CS 10 Root locus, Bode, Nyquist, Nichols; stability margins
% ===================================================================
% Part A: Root locus of G(s) = 1/(s(s+2)(s+4))
G = tf(1, conv([1 0], conv([1 2], [1 4])));
figure(1); rlocus(G); sgrid; title('CS 10: root locus of 1/(s(s+2)(s+4))');
% (a) critical gain and frequency of oscillation (jw-axis crossing)
[Gm, Pm, Wcg, Wcp] = margin(G);
fprintf('Critical gain Kcr = %.4f at w = %.4f rad/s\n', Gm, Wcg);
fprintf('KEY cs10_Kcr %.8g\n', Gm);
fprintf('KEY cs10_wcg %.8g\n', Wcg);
% (b) effect of gain K on stability: largest real part of closed-loop poles
for K = [5 20 48 60]
  p = roots(conv(conv([1 0], conv([1 2], [1 4])), 1) + [0 0 0 K]);
  fprintf('K=%3d  max Re(pole)=%8.4f\n', K, max(real(p)));
end
% (c) gain for zeta = 0.5 : scan K, find the complex pair whose zeta is 0.5
den = conv([1 0], conv([1 2], [1 4]));
% zeta of the complex pair: the pair member with positive imaginary part
r = @(K) roots(den + [0 0 0 K]);
pp = @(K) sum(r(K).*(imag(r(K)) > 1e-9));
f = @(K) -real(pp(K))/abs(pp(K)) - 0.5;
Kz = fzero(f, [4 40]);
pz = roots(den + [0 0 0 Kz]);
[~, ii] = max(imag(pz));
fprintf('Gain for zeta=0.5: K=%.5f, dominant pole %.5f %+.5fj\n', Kz, real(pz(ii)), imag(pz(ii)));
fprintf('KEY cs10_K_z05 %.8g\n', Kz);
fprintf('KEY cs10_pair %.8g %.8g\n', real(pz(ii)), imag(pz(ii)));
T = feedback(Kz*G, 1);
figure(2); step(T, 0:0.01:40); grid on; title('CS 10(c): closed loop step at zeta = 0.5');
[y, t] = step(T, 0:0.001:40);
fprintf('Overshoot at K=%.4f : %.4f %%\n', Kz, (max(y) - y(end))*100);
fprintf('KEY cs10_Mp_z05 %.8g\n', (max(y) - y(end))*100);
% (d) adding a pole and a zero
G1 = tf([1 3], conv([1 0], [1 2]));
G2 = tf([1 3], conv([1 0], conv([1 2], [1 5])));
figure(3); subplot(1,2,1); rlocus(G1); title('add zero at -3'); subplot(1,2,2); rlocus(G2); title('add pole at -5');

% Part B: frequency response of G2 = 10/((s+1)(s+2)(s+3))
G2 = tf(10, conv([1 1], conv([1 2], [1 3])));
figure(4); bode(G2); grid on;
figure(5); nyquist(G2); title('Nyquist plot');
figure(6); nichols(G2); ngrid; title('Nichols chart');
[Gm2, Pm2, Wcg2, Wcp2] = margin(G2);
fprintf('G2: Gm=%.4f (%.3f dB) at %.4f rad/s, Pm=%.4f deg at %.4f rad/s\n', Gm2, 20*log10(Gm2), Wcg2, Pm2, Wcp2);
fprintf('KEY cs10_Gm2 %.8g\n', Gm2);
fprintf('KEY cs10_wcg2 %.8g\n', Wcg2);
fprintf('KEY cs10_Pm2 %.8g\n', Pm2);
fprintf('KEY cs10_wcp2 %.8g\n', Wcp2);
% (f) effect of gain K on the margins
for K = [0.5 1 2 5]
  [g, p] = margin(K*G2);
  fprintf('K=%.1f  Gm=%.3f  Pm=%.2f\n', K, g, p);
end

% Part C: non-minimum phase system G3 = 10(1-s)/((s+2)(s+3)), unity feedback
G3 = tf([-10 10], conv([1 2], [1 3]));
[Gm3, Pm3, Wcg3, Wcp3] = margin(G3);
fprintf('G3 (NMP): Pm=%.4f deg at %.4f rad/s\n', Pm3, Wcp3);
pcl = roots([1 5 6] + [0 -10 10]);
fprintf('closed-loop poles of G3: Re = %.4f %.4f (right half plane => unstable)\n', real(pcl(1)), real(pcl(2)));
fprintf('KEY cs10_Pm3_K10 %.8g\n', Pm3);
fprintf('KEY cs10_wcp3_K10 %.8g\n', Wcp3);
fprintf('KEY cs10_nmp_poles_re %.8g\n', max(real(pcl)));
figure(7); nyquist(G3); title('Nyquist: non-minimum phase system');
