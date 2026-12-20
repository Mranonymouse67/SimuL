%%% ps02_abcd
% ===================================================================
% PS 2  ABCD constants: nominal pi, nominal T and long-line model
% 132 kV, 100 km line, z = 0.1+j0.5 ohm/km, y = j3e-6 S/km,
% load 40 MW at 0.8 pf lagging, receiving end voltage 132 kV.
% ===================================================================
z = 0.1 + 0.5j; y = 3e-6j; l = 100;
Z = z*l; Y = y*l;
% nominal pi
A = 1 + Z*Y/2; B = Z; C = Y*(1 + Z*Y/4); D = A;
fprintf('Nominal pi: A=%.5f%+.5fj  B=%.4f%+.4fj  C=%.4e%+.4ej\n', real(A), imag(A), real(B), imag(B), real(C), imag(C));
fprintf('KEY ps2_pi_A %.8g %.8g\n', real(A), imag(A));
fprintf('KEY ps2_pi_C %.8g %.8g\n', real(C), imag(C));
fprintf('KEY ps2_det %.8g\n', abs(A*D - B*C));          % AD - BC must be 1
% nominal T
At = 1 + Z*Y/2; Bt = Z*(1 + Z*Y/4); Ct = Y; Dt = At;
fprintf('KEY ps2_T_B %.8g %.8g\n', real(Bt), imag(Bt));
% performance with the pi model
VR = 132e3/sqrt(3);
IR = 40e6/(sqrt(3)*132e3*0.8)*exp(-j*acos(0.8));
VS = A*VR + B*IR; IS = C*VR + D*IR;
fprintf('Sending end: VS(line-line)=%.4f kV, IS=%.4f A\n', abs(VS)*sqrt(3)/1e3, abs(IS));
fprintf('KEY ps2_Vs_kV_ll %.8g\n', abs(VS)*sqrt(3)/1e3);
fprintf('KEY ps2_Is %.8g\n', abs(IS));
reg = (abs(VS)/abs(A) - VR)/VR*100;
eff = real(3*VR*conj(IR))/real(3*VS*conj(IS))*100;
fprintf('Regulation = %.4f %%   Efficiency = %.4f %%\n', reg, eff);
fprintf('KEY ps2_reg %.8g\n', reg);
fprintf('KEY ps2_eff %.8g\n', eff);
VST = At*VR + Bt*IR;
fprintf('T model: VS(line-line)=%.4f kV\n', abs(VST)*sqrt(3)/1e3);
fprintf('KEY ps2_T_Vs_kV_ll %.8g\n', abs(VST)*sqrt(3)/1e3);
% long line (hyperbolic functions, complex argument)
gam = sqrt(z*y); Zc = sqrt(z/y);
Al = cosh(gam*l); Bl = Zc*sinh(gam*l);
fprintf('Long line: |A|=%.6f  |B|=%.4f ohm\n', abs(Al), abs(Bl));
fprintf('KEY ps2_long_A %.8g\n', abs(Al));
fprintf('KEY ps2_long_B %.8g\n', abs(Bl));
