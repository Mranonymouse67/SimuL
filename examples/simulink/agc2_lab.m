% PS 7 two-area AGC through Simulink: examples/simulink/agc2.mdl (copy the .mdl into the app's folder first)
Tg = 0.08; Tt = 0.3; Tp = 20; Kp = 120; R = 2.4; B = 0.425; Ki = 0.1; T12 = 0.0707;
sim('agc2');                          % writes tout, df1, df2, dPtie, dPm1 and draws the scope
[pk, i] = min(df1);
fprintf('peak df1 = %.6f Hz at t = %.2f s\n', pk, tout(i));
fprintf('after 60 s: df1 = %.2e, dPtie = %.2e, dPm1 = %.5f\n', df1(end), dPtie(end), dPm1(end));
