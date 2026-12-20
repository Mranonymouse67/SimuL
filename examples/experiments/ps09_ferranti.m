%%% ps09_ferranti
% ===================================================================
% PS 9  Ferranti effect, shunt-reactor compensation, surge impedance
%       loading.  220 kV line, z = 0.05+j0.4 ohm/km, y = j2.8e-6 S/km.
%       (script route: SimPowerSystems blocks are not available)
% ===================================================================
z = 0.05 + 0.4j; y = 2.8e-6j; gam = sqrt(z*y); Zc = sqrt(z/y);
Vs = 220e3/sqrt(3);
SIL = (220e3)^2/abs(Zc)/1e6;
fprintf('Characteristic impedance |Zc| = %.4f ohm,  SIL = %.4f MW\n', abs(Zc), SIL);
fprintf('KEY ps9_Zc %.8g\n', abs(Zc));
fprintf('KEY ps9_SIL %.8g\n', SIL);
% open-circuited line, receiving-end voltage versus length (Vs held at 220 kV)
l = 0:5:400;
Vr = Vs./cosh(gam.*l);
figure(1); plot(l, abs(Vr)*sqrt(3)/1e3); grid on; xlabel('Line length (km)'); ylabel('Receiving-end voltage (kV)');
title('Ferranti effect: no-load receiving-end voltage');
for L = [100 200 300]
  v = abs(Vs/cosh(gam*L))*sqrt(3)/1e3;
  fprintf('%3d km: Vr(no load) = %.4f kV (%.2f %% rise)\n', L, v, (v/220 - 1)*100);
end
fprintf('KEY ps9_Vr_kV_100 %.8g\n', abs(Vs/cosh(gam*100))*sqrt(3)/1e3);
fprintf('KEY ps9_Vr_kV_200 %.8g\n', abs(Vs/cosh(gam*200))*sqrt(3)/1e3);
fprintf('KEY ps9_Vr_kV_300 %.8g\n', abs(Vs/cosh(gam*300))*sqrt(3)/1e3);
% compensation: shunt reactor at the receiving end so that Vr = Vs (300 km)
L = 300; A = cosh(gam*L); Bq = Zc*sinh(gam*L);
f = @(b) abs(A + Bq*(-1j*b)) - 1;
bsh = fzero(f, [1e-6 5e-3]);
Qsh = (220e3)^2*bsh/1e6;
fprintf('Shunt reactor: B = %.6e S  (X = %.2f ohm)  Q = %.4f MVAr\n', bsh, 1/bsh, Qsh);
fprintf('KEY ps9_Bsh %.8g\n', bsh);
fprintf('KEY ps9_Xsh %.8g\n', 1/bsh);
fprintf('KEY ps9_Qsh_Mvar %.8g\n', Qsh);
Vc = abs(Vs/(A + Bq*(-1j*bsh)))*sqrt(3)/1e3;
fprintf('Receiving-end voltage with reactor = %.4f kV\n', Vc);
fprintf('KEY ps9_Vr_comp_kV %.8g\n', Vc);
