%%% ps03_loadflow
% ===================================================================
% PS 3  Load flow by Gauss-Seidel, Newton-Raphson and Fast Decoupled
%       methods; effect of a change in load.
% 3-bus system. Bus 1 slack |V|=1.05, bus 2 load 2.566+j1.102 pu,
% bus 3 generator P=0.2 pu, |V|=1.04.   Ybus given.
% ===================================================================
Y = [10-30j  -5+15j   -5+15j;
     -5+15j  12.5-35j -7.5+20j;
     -5+15j  -7.5+20j 12.5-35j];
G = real(Y); B = imag(Y);
Psp = [0 -2.566 0.2]; Qsp = [0 -1.102 0];

% ---------------- (1) Gauss-Seidel ----------------
V = [1.05; 1; 1.04];
for it = 1:500
  Vold = V;
  % bus 2 (PQ)
  V(2) = (conj(Psp(2) + j*Qsp(2))/conj(V(2)) - Y(2,[1 3])*V([1 3]))/Y(2,2);
  % bus 3 (PV): update Q, then V, then restore magnitude
  Q3 = -imag(conj(V(3))*(Y(3,:)*V));
  V(3) = (conj(Psp(3) + j*Q3)/conj(V(3)) - Y(3,[1 2])*V([1 2]))/Y(3,3);
  V(3) = 1.04*V(3)/abs(V(3));
  if max(abs(V - Vold)) < 1e-10, break; end
end
fprintf('Gauss-Seidel: %d iterations\n', it);
fprintf('  V2 = %.5f /_ %.4f deg   V3 = %.5f /_ %.4f deg\n', abs(V(2)), angle(V(2))*180/pi, abs(V(3)), angle(V(3))*180/pi);
Vgs = V;

% ---------------- (2) Newton-Raphson, full 4-block Jacobian ----------------
% unknowns x = [th2 th3 |V2|]; J = [J1 J2; J3 J4]
for pass = 1:2
  if pass == 1, scale = 1.0; else scale = 1.2; end
  Vm = [1.05 1 1.04]; th = [0 0 0];
  Pl = Psp; Ql = Qsp; Pl(2) = scale*Psp(2); Ql(2) = scale*Qsp(2);
  ang = [2 3]; mag = 2;                           % P mismatch buses, Q mismatch buses
  for it = 1:30
    P = zeros(3,1); Q = zeros(3,1);
    for i = 1:3
      for k = 1:3
        d = th(i) - th(k);
        P(i) = P(i) + Vm(i)*Vm(k)*(G(i,k)*cos(d) + B(i,k)*sin(d));
        Q(i) = Q(i) + Vm(i)*Vm(k)*(G(i,k)*sin(d) - B(i,k)*cos(d));
      end
    end
    mis = [Pl(ang)' - P(ang); Ql(mag)' - Q(mag)];
    if max(abs(mis)) < 1e-10, break; end
    J1 = zeros(2,2); J2 = zeros(2,1); J3 = zeros(1,2); J4 = zeros(1,1);
    for a = 1:2
      i = ang(a);
      for c = 1:2
        k = ang(c); d = th(i) - th(k);
        if i == k, J1(a,c) = -Q(i) - B(i,i)*Vm(i)^2;
        else       J1(a,c) = Vm(i)*Vm(k)*(G(i,k)*sin(d) - B(i,k)*cos(d)); end
      end
      for c = 1:1
        k = mag(c); d = th(i) - th(k);
        if i == k, J2(a,c) = P(i)/Vm(i) + G(i,i)*Vm(i);
        else       J2(a,c) = Vm(i)*(G(i,k)*cos(d) + B(i,k)*sin(d)); end
      end
    end
    for a = 1:1
      i = mag(a);
      for c = 1:2
        k = ang(c); d = th(i) - th(k);
        if i == k, J3(a,c) = P(i) - G(i,i)*Vm(i)^2;
        else       J3(a,c) = -Vm(i)*Vm(k)*(G(i,k)*cos(d) + B(i,k)*sin(d)); end
      end
      for c = 1:1
        k = mag(c); d = th(i) - th(k);
        J4(a,c) = Q(i)/Vm(i) - B(i,i)*Vm(i);
      end
    end
    Jm = [J1 J2; J3 J4];
    dx = Jm\mis;
    th(ang) = th(ang) + dx(1:2)';
    Vm(mag) = Vm(mag) + dx(3)';
  end
  fprintf('Newton-Raphson (load x%.1f): %d iterations\n', scale, it);
  fprintf('  V2 = %.5f /_ %.4f deg   V3 = %.5f /_ %.4f deg\n', Vm(2), th(2)*180/pi, Vm(3), th(3)*180/pi);
  if pass == 1
    Vnr = [Vm(1)*exp(j*th(1)); Vm(2)*exp(j*th(2)); Vm(3)*exp(j*th(3))];
    S = Vnr.*conj(Y*Vnr);
    fprintf('  Slack: P = %.5f  Q = %.5f pu;   Q3 = %.5f pu\n', real(S(1)), imag(S(1)), imag(S(3)));
    fprintf('KEY ps3_V2 %.8g %.8g\n', Vm(2), th(2)*180/pi);
    fprintf('KEY ps3_V3 %.8g %.8g\n', Vm(3), th(3)*180/pi);
    fprintf('KEY ps3_slack %.8g %.8g\n', real(S(1)), imag(S(1)));
    fprintf('KEY ps3_Q3 %.8g\n', imag(S(3)));
  else
    fprintf('KEY ps3_load120_V2 %.8g %.8g\n', Vm(2), th(2)*180/pi);
  end
end
fprintf('GS and NR agree: max|dV| = %.2e\n', max(abs(Vgs - Vnr)));

% ---------------- (3) Fast Decoupled ----------------
Bp = -B(2:3,2:3);              % B' (P-theta), buses 2,3
Bpp = -B(2,2);                 % B'' (Q-V), bus 2
Vm = [1.05 1 1.04]; th = [0 0 0];
for it = 1:200
  P = zeros(1,3); Q = zeros(1,3);
  for i = 1:3
    for k = 1:3
      d = th(i) - th(k);
      P(i) = P(i) + Vm(i)*Vm(k)*(G(i,k)*cos(d) + B(i,k)*sin(d));
      Q(i) = Q(i) + Vm(i)*Vm(k)*(G(i,k)*sin(d) - B(i,k)*cos(d));
    end
  end
  dP = (Psp(2:3) - P(2:3))./Vm(2:3);
  dth = Bp\dP';  th(2:3) = th(2:3) + dth';
  % recompute Q with the new angles
  Q2 = 0;
  for k = 1:3
    d = th(2) - th(k); Q2 = Q2 + Vm(2)*Vm(k)*(G(2,k)*sin(d) - B(2,k)*cos(d));
  end
  dQ = (Qsp(2) - Q2)/Vm(2);
  Vm(2) = Vm(2) + Bpp\dQ;
  if max(abs([dP dQ])) < 1e-10, break; end
end
fprintf('Fast decoupled: %d iterations\n', it);
fprintf('  V2 = %.5f /_ %.4f deg   V3 angle = %.4f deg\n', Vm(2), th(2)*180/pi, th(3)*180/pi);
fprintf('FDLF agrees with NR: |dV2| = %.2e\n', abs(Vm(2) - abs(Vnr(2))));
