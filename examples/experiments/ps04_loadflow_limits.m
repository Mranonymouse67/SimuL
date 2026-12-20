%%% ps04_loadflow_limits
% ===================================================================
% PS 4  Load flow with reactive power limits (PV -> PQ switching),
%       Newton-Raphson.  Same 3-bus system as PS 3.
% Bus 3 is a generator bus; its reactive output is limited to
% Qmax = 0.5 * (Q needed in the unlimited solution).
% ===================================================================
Y = [10-30j  -5+15j   -5+15j;
     -5+15j  12.5-35j -7.5+20j;
     -5+15j  -7.5+20j 12.5-35j];
G = real(Y); B = imag(Y);
Psp = [0 -2.566 0.2]; Qsp = [0 -1.102 0];
Qmax = Inf;
for run = 1:2
  Vm = [1.05 1 1.04]; th = [0 0 0];
  ang = [2 3];
  if run == 1, mag = 2; Qs = Qsp; else mag = [2 3]; Qs = Qsp; Qs(3) = Qmax; end
  na = length(ang); nm = length(mag);
  for it = 1:40
    P = zeros(3,1); Q = zeros(3,1);
    for i = 1:3
      for k = 1:3
        d = th(i) - th(k);
        P(i) = P(i) + Vm(i)*Vm(k)*(G(i,k)*cos(d) + B(i,k)*sin(d));
        Q(i) = Q(i) + Vm(i)*Vm(k)*(G(i,k)*sin(d) - B(i,k)*cos(d));
      end
    end
    mis = [Psp(ang)' - P(ang); Qs(mag)' - Q(mag)];
    if max(abs(mis)) < 1e-10, break; end
    Jm = zeros(na + nm, na + nm);
    for a = 1:na
      i = ang(a);
      for c = 1:na
        k = ang(c); d = th(i) - th(k);
        if i == k, Jm(a,c) = -Q(i) - B(i,i)*Vm(i)^2;
        else       Jm(a,c) = Vm(i)*Vm(k)*(G(i,k)*sin(d) - B(i,k)*cos(d)); end
      end
      for c = 1:nm
        k = mag(c); d = th(i) - th(k);
        if i == k, Jm(a,na+c) = P(i)/Vm(i) + G(i,i)*Vm(i);
        else       Jm(a,na+c) = Vm(i)*(G(i,k)*cos(d) + B(i,k)*sin(d)); end
      end
    end
    for a = 1:nm
      i = mag(a);
      for c = 1:na
        k = ang(c); d = th(i) - th(k);
        if i == k, Jm(na+a,c) = P(i) - G(i,i)*Vm(i)^2;
        else       Jm(na+a,c) = -Vm(i)*Vm(k)*(G(i,k)*cos(d) + B(i,k)*sin(d)); end
      end
      for c = 1:nm
        k = mag(c); d = th(i) - th(k);
        if i == k, Jm(na+a,na+c) = Q(i)/Vm(i) - B(i,i)*Vm(i);
        else       Jm(na+a,na+c) = Vm(i)*(G(i,k)*sin(d) - B(i,k)*cos(d)); end
      end
    end
    dx = Jm\mis;
    th(ang) = th(ang) + dx(1:na)';
    Vm(mag) = Vm(mag) + dx(na+1:na+nm)';
  end
  V = Vm.*exp(j*th); S = (V.').*conj(Y*V.');
  if run == 1, bt = 'PV'; else bt = 'PQ at Qmax'; end
  fprintf('Run %d (bus 3 is %s): %d iterations\n', run, bt, it);
  fprintf('  V2 = %.5f /_ %.4f   V3 = %.5f /_ %.4f deg\n', Vm(2), th(2)*180/pi, Vm(3), th(3)*180/pi);
  fprintf('  Q3 = %.5f   slack S = %.5f %+.5fj\n', imag(S(3)), real(S(1)), imag(S(1)));
  if run == 1
    Qmax = 0.5*imag(S(3));
    fprintf('  -> limit set to Qmax = %.5f pu; bus 3 must become PQ\n', Qmax);
  else
    fprintf('KEY ps4_Qmax %.8g\n', Qmax);
    fprintf('KEY ps4_V2 %.8g %.8g\n', Vm(2), th(2)*180/pi);
    fprintf('KEY ps4_V3 %.8g %.8g\n', Vm(3), th(3)*180/pi);
    fprintf('KEY ps4_slack %.8g %.8g\n', real(S(1)), imag(S(1)));
  end
end
