%%% cs13_state_space
% ===================================================================
% CS 13 State space model, analysis and pole-placement design
% Armature-controlled DC motor, input = armature voltage, output = speed
%   states x = [ia; w]
% ===================================================================
Ra = 1; La = 0.5; Kt = 0.01; Kb = 0.01; J = 0.01; b = 0.1;
A = [-Ra/La -Kb/La; Kt/J -b/J];
B = [1/La; 0];
C = [0 1]; D = 0;
sys = ss(A, B, C, D);
% (a) open-loop stability, controllability, observability
ev = sort(eig(A));
fprintf('Open-loop eigenvalues: %.4f  %.4f\n', ev(1), ev(2));
fprintf('KEY cs13_eigA %.8g %.8g\n', ev(1), ev(2));
rc = rank(ctrb(A, B)); ro = rank(obsv(A, C));
fprintf('rank(ctrb)=%d  rank(obsv)=%d  (n = 2)\n', rc, ro);
fprintf('KEY cs13_rank_ctrb %d\n', rc);
fprintf('KEY cs13_rank_obsv %d\n', ro);
% (b) state feedback u = -Kx + Nbar r, closed-loop poles at -10, -12
K = place(A, B, [-10 -12]);
fprintf('K = [%.5f %.5f]\n', K(1), K(2));
fprintf('KEY cs13_K %.8g %.8g\n', K(1), K(2));
Ka = acker(A, B, [-10 -12]);
fprintf('acker agrees with place: max|dK| = %.3g\n', max(abs(K - Ka)));
Acl = A - B*K;
fprintf('closed-loop poles: %.4f %.4f\n', sort(eig(Acl)));
scl = ss(Acl, B, C, D);
dc = dcgain(scl); Nbar = 1/dc;
fprintf('dcgain = %.6f  Nbar = %.4f\n', dc, Nbar);
fprintf('KEY cs13_dcgain %.8g\n', dc);
fprintf('KEY cs13_Nbar %.8g\n', Nbar);
[y, t] = step(Nbar*scl, 0:0.0005:2);
idx = find(abs(y - 1) > 0.02);
ts = t(idx(end) + 1); Mp = max(0, (max(y) - 1)*100);
fprintf('closed-loop step: ts(2%%)=%.4f s, overshoot=%.3f %%\n', ts, Mp);
fprintf('KEY cs13_ts2 %.8g\n', ts);
fprintf('KEY cs13_Mp %.8g\n', Mp);
figure(1); step(sys, Nbar*scl, 0:0.01:3); grid on; legend('open loop', 'state feedback');
title('CS 13: speed response'); xlabel('Time (s)');
figure(2); initial(ss(Acl, B, eye(2), zeros(2,1)), [1; 1]); title('initial condition response');
