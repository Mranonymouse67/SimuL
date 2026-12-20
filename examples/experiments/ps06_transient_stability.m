%%% ps06_transient_stability
% ===================================================================
% PS 6  Transient stability: swing equation, equal-area criterion,
%       critical clearing time.   Script route (ode45).
% Machine: H = 5 s, f = 50 Hz, Pm = 0.8 pu.
%   pre-fault   Pmax = 1.8,  during fault Pmax = 0.4,  post-fault Pmax = 1.4
% d2(delta)/dt2 = (pi f / H) (Pm - Pmax sin(delta))
% ===================================================================
H = 5; f0 = 50; Pm = 0.8; P1 = 1.8; P2 = 0.4; P3 = 1.4;
k = pi*f0/H;
d0 = asin(Pm/P1); dmax = pi - asin(Pm/P3);
dcr = acos((Pm*(dmax - d0) + P3*cos(dmax) - P2*cos(d0))/(P3 - P2));
fprintf('Equal-area: delta0=%.4f deg, delta_max=%.4f deg, critical clearing angle=%.4f deg\n', d0*180/pi, dmax*180/pi, dcr*180/pi);
fprintf('KEY ps6_d0 %.8g\n', d0*180/pi);
fprintf('KEY ps6_dmax %.8g\n', dmax*180/pi);
fprintf('KEY ps6_dcr %.8g\n', dcr*180/pi);
opts = odeset('RelTol', 1e-9, 'AbsTol', 1e-11, 'MaxStep', 0.005);
fa = @(t, x) [x(2); k*(Pm - P2*sin(x(1)))];
fb = @(t, x) [x(2); k*(Pm - P3*sin(x(1)))];
% swing curves for two clearing times
figure(1); hold on;
tcs = [0.1 0.2];
for q = 1:2
  tc = tcs(q);
  [t1, x1] = ode45(fa, [0 tc], [d0; 0], opts);
  [t2, x2] = ode45(fb, [tc 3], x1(end,:)', opts);
  t = [t1; t2]; d = [x1(:,1); x2(:,1)]*180/pi;
  plot(t, d);
  fprintf('tc = %.2f s : maximum swing = %.4f deg\n', tc, max(d));
  if q == 1, fprintf('KEY ps6_maxdelta_tc0.1 %.8g\n', max(d)); else fprintf('KEY ps6_maxdelta_tc0.2 %.8g\n', max(d)); end
end
grid on; xlabel('Time (s)'); ylabel('Rotor angle (deg)'); title('PS 6: swing curves, tc = 0.1 s and 0.2 s'); legend('tc=0.1', 'tc=0.2');
% critical clearing time by bisection: stable if the angle stays below 180 deg
lo = 0; hi = 0.5;
for n = 1:30
  tc = (lo + hi)/2;
  [t1, x1] = ode45(fa, [0 tc], [d0; 0], opts);
  [t2, x2] = ode45(fb, [tc 3], x1(end,:)', opts);
  if max([x1(:,1); x2(:,1)]) < pi, lo = tc; else hi = tc; end
end
fprintf('Critical clearing time = %.4f s\n', lo);
fprintf('KEY ps6_cct %.8g\n', lo);
