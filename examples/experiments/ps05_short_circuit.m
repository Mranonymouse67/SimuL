%%% ps05_short_circuit
% ===================================================================
% PS 5  Symmetrical and unsymmetrical fault analysis using Zbus
% 3-bus network (pu). Line reactances (positive/negative sequence):
%   1-2: j0.10   1-3: j0.20   2-3: j0.10; zero sequence = 3 x positive.
% Generators at bus 1 (X''=0.15) and bus 3 (X''=0.20); zero-sequence
% generator reactance 0.05.  Prefault voltage 1 pu; fault at bus 2, Zf=0.
% ===================================================================
lines = [1 2 0.10; 1 3 0.20; 2 3 0.10];
Y1 = zeros(3,3);
for k = 1:3
  p = lines(k,1); q = lines(k,2); y = 1/(j*lines(k,3));
  Y1(p,p) = Y1(p,p) + y; Y1(q,q) = Y1(q,q) + y; Y1(p,q) = Y1(p,q) - y; Y1(q,p) = Y1(q,p) - y;
end
Y2 = Y1; Y0 = 3*Y1*0;
for k = 1:3
  p = lines(k,1); q = lines(k,2); y = 1/(j*3*lines(k,3));
  Y0(p,p) = Y0(p,p) + y; Y0(q,q) = Y0(q,q) + y; Y0(p,q) = Y0(p,q) - y; Y0(q,p) = Y0(q,p) - y;
end
Y1(1,1) = Y1(1,1) + 1/(j*0.15); Y1(3,3) = Y1(3,3) + 1/(j*0.20);
Y2 = Y1;
Y0(1,1) = Y0(1,1) + 1/(j*0.05); Y0(3,3) = Y0(3,3) + 1/(j*0.05);
Z1 = inv(Y1); Z2 = inv(Y2); Z0 = inv(Y0);
disp('Z1bus (imaginary part):'); disp(imag(Z1));
Vf = 1; f = 2;
% symmetrical (three phase) fault
Isym = Vf/Z1(f,f);
fprintf('Three-phase fault current at bus 2 = %.5f pu  (Z22 = j%.5f)\n', abs(Isym), imag(Z1(f,f)));
fprintf('KEY ps5_Z11_22 %.8g\n', imag(Z1(f,f)));
fprintf('KEY ps5_Isym %.8g\n', abs(Isym));
Vpost = zeros(3,1);
for i = 1:3, Vpost(i) = Vf - Z1(i,f)*Isym; end
fprintf('Post-fault bus voltages: %.5f %.5f %.5f\n', abs(Vpost));
fprintf('KEY ps5_Vpost %.8g %.8g %.8g\n', abs(Vpost(1)), abs(Vpost(2)), abs(Vpost(3)));
a = exp(j*2*pi/3); A = [1 1 1; 1 a^2 a; 1 a a^2];
% single line-to-ground fault (phase a)
I0 = Vf/(Z0(f,f) + Z1(f,f) + Z2(f,f));
Iabc = A*[I0; I0; I0];
fprintf('LG  fault: |Ia| = %.5f pu\n', abs(Iabc(1)));
fprintf('KEY ps5_LG %.8g\n', abs(Iabc(1)));
% line-to-line fault (b-c)
Ia1 = Vf/(Z1(f,f) + Z2(f,f));
Iabc = A*[0; Ia1; -Ia1];
fprintf('LL  fault: |Ib| = %.5f pu\n', abs(Iabc(2)));
fprintf('KEY ps5_LL %.8g\n', abs(Iabc(2)));
% double line-to-ground fault (b-c-g)
Ia1 = Vf/(Z1(f,f) + (Z2(f,f)*Z0(f,f))/(Z2(f,f) + Z0(f,f)));
Ia2 = -Ia1*Z0(f,f)/(Z0(f,f) + Z2(f,f));
Ia0 = -Ia1*Z2(f,f)/(Z0(f,f) + Z2(f,f));
Iabc = A*[Ia0; Ia1; Ia2];
fprintf('LLG fault: |Ib| = %.5f  |Ic| = %.5f  |In| = %.5f pu\n', abs(Iabc(2)), abs(Iabc(3)), abs(3*Ia0));
fprintf('KEY ps5_LLG_Ib %.8g\n', abs(Iabc(2)));
fprintf('KEY ps5_LLG_Ic %.8g\n', abs(Iabc(3)));
fprintf('KEY ps5_LLG_In %.8g\n', abs(3*Ia0));
