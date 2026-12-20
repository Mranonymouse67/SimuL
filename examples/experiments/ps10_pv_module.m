%%% ps10_pv_module
% ===================================================================
% PS 10 I-V and P-V characteristics of a PV module; maximum power point
% Single-diode model: I = Iph - Io(exp((V+I Rs)/Vt) - 1) - (V+I Rs)/Rsh
% 36 cells, 25 C, Iph = 5 A.   Script route (no PV Array block).
% ===================================================================
q = 1.6e-19; kb = 1.38e-23; T = 298; n = 1.3; Iph = 5; Io = 1e-9;
Rs = 0.01; Rsh = 100; Ns = 36;
Vt = n*kb*T/q*Ns;
% open-circuit voltage: Newton on V with I = 0
V = 25;
for it = 1:60
  e = exp(V/Vt);
  fv = Iph - Io*(e - 1) - V/Rsh;
  dfv = -Io*e/Vt - 1/Rsh;
  V = V - fv/dfv;
end
Voc = V;
% I for a given V, Newton on I (with continuation from the previous point)
Vgrid = 0:0.05:Voc;
for stage = 1:2
  Iv = zeros(size(Vgrid)); i = Iph;
  for m = 1:length(Vgrid)
    for it = 1:60
      e = exp((Vgrid(m) + i*Rs)/Vt);
      fi = Iph - Io*(e - 1) - (Vgrid(m) + i*Rs)/Rsh - i;
      dfi = -Io*e*Rs/Vt - Rs/Rsh - 1;
      step_ = fi/dfi; i = i - step_;
      if abs(step_) < 1e-14, break; end
    end
    Iv(m) = i;
  end
  P = Vgrid.*Iv;
  [Pmax, k] = max(P);
  if stage == 1
    Vi = Vgrid; Ii = Iv; Pi_ = P;
    Vgrid = Vgrid(k) - 0.06:2e-4:Vgrid(k) + 0.06;       % refine around the maximum
  end
end
Isc = Ii(1);
fprintf('Voc = %.5f V   Isc = %.5f A\n', Voc, Isc);
fprintf('MPP: Vmpp = %.4f V  Impp = %.5f A  Pmax = %.4f W   fill factor = %.4f\n', Vgrid(k), Iv(k), Pmax, Pmax/(Voc*Isc));
fprintf('KEY ps10_Isc %.8g\n', Isc);
fprintf('KEY ps10_Voc %.8g\n', Voc);
fprintf('KEY ps10_Vmpp %.8g\n', Vgrid(k));
fprintf('KEY ps10_Impp %.8g\n', Iv(k));
fprintf('KEY ps10_Pmax %.8g\n', Pmax);
fprintf('KEY ps10_FF %.8g\n', Pmax/(Voc*Isc));
figure(1);
subplot(2,1,1); plot(Vi, Ii); grid on; ylabel('Current (A)'); title('PV module I-V and P-V characteristics');
subplot(2,1,2); plot(Vi, Pi_); hold on; plot(Vgrid(k), Pmax, 'ro'); grid on; xlabel('Voltage (V)'); ylabel('Power (W)');
