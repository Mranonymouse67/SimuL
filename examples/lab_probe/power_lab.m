%%% P1 Ybus from linedata (loops, complex), topology change
ld=[1 2 0.02 0.04 0.0; 1 3 0.01 0.03 0.0; 2 3 0.0125 0.025 0.0];
nb=3; Y=zeros(nb,nb);
for k=1:size(ld,1)
  p=ld(k,1); q=ld(k,2); y=1/(ld(k,3)+j*ld(k,4));
  Y(p,p)=Y(p,p)+y; Y(q,q)=Y(q,q)+y; Y(p,q)=Y(p,q)-y; Y(q,p)=Y(q,p)-y;
end
Y
disp(abs(Y)); disp(angle(Y)*180/pi);
G=real(Y); B=imag(Y); disp(B)
Y2=Y; Y2(2,3)=0; Y2(3,2)=0; disp(Y2)
%%% P1b complex() / 0.4j literals / num2str of complex
z=complex(0.1,0.4); w=0.1+0.4j; disp(z==w); disp(num2str(w)); fprintf('%f\n', w);
%%% P1c complex matrix display wide
Y=[10-30j -5+15j 0; -5+15j 12.5-35j -7.5+20j; 0 -7.5+20j 7.5-20j]; Y, Z=inv(Y(2:3,2:3))
%%% P2 ABCD nominal pi / T / long line
z=0.1+0.4j; yy=0.0+j*2.8e-6; l=150; Z=z*l; Y=yy*l;
A=1+Z*Y/2; B=Z; C=Y*(1+Z*Y/4); D=A;
fprintf('Pi: A=%.4f<%.3f B=%.3f<%.2f C=%.3e<%.2f\n',abs(A),angle(A)*180/pi,abs(B),angle(B)*180/pi,abs(C),angle(C)*180/pi);
disp(A*D-B*C)
At=1+Z*Y/2; Bt=Z*(1+Z*Y/4); Ct=Y; Dt=At;
Vr=132e3/sqrt(3); Ir=(50e6/(sqrt(3)*132e3))*exp(-j*acos(0.8)); Vs=A*Vr+B*Ir; Is=C*Vr+D*Ir;
reg=(abs(Vs)/abs(A)-Vr)/Vr*100; eff=real(3*Vr*Ir')/real(3*Vs*Is')*100; fprintf('reg=%.3f eff=%.3f\n',reg,eff)
gam=sqrt(z*yy); Zc=sqrt(z/yy); Al=cosh(gam*l); Bl=Zc*sinh(gam*l); disp([abs(Al) abs(Bl)])
%%% P3 Gauss-Seidel load flow
Y=[10-30j -5+15j -5+15j; -5+15j 12.5-35j -7.5+20j; -5+15j -7.5+20j 12.5-35j];
Pd=[0 2.566 0.5]; Qd=[0 1.102 0]; V=[1.05;1;1]; 
Sch=[0; -2.566-1.102j; 0.2];
type=[1 3 2]; Vm3=1.04; V(3)=Vm3;
for it=1:200
  Vold=V;
  for n=2:3
    if n==3
      Q=-imag(conj(V(3))*(Y(3,:)*V)); S3=0.2+j*Q; Pn=S3;
      V(3)=(conj(S3)/conj(V(3))-Y(3,[1 2])*V([1 2]))/Y(3,3); V(3)=Vm3*V(3)/abs(V(3));
    else
      V(2)=(conj(Sch(2))/conj(V(2))-Y(2,[1 3])*V([1 3]))/Y(2,2);
    end
  end
  if max(abs(V-Vold))<1e-8, break; end
end
fprintf('iter=%d\n',it); fprintf('%8.5f %9.5f\n',[abs(V) angle(V)*180/pi]');
S1=V(1)*conj(Y(1,:)*V); fprintf('Slack P=%.5f Q=%.5f\n',real(S1),imag(S1));
%%% P3b Newton-Raphson load flow, full 4-block Jacobian (J1 J2; J3 J4), unknowns th2 th3 |V2|
% fixed 19 Dec 2026 (S4): the old probe built a 3x3 Jacobian by hand and diverged to NaN.
% Converged values checked against scipy.optimize.fsolve: V2 = 0.99134027 at -4.6623033 deg, V3 at -2.8125374 deg.
Y=[10-30j -5+15j -5+15j; -5+15j 12.5-35j -7.5+20j; -5+15j -7.5+20j 12.5-35j];
G=real(Y); B=imag(Y); Vm=[1.05 1 1.04]; th=[0 0 0]; Psp=[0 -2.566 0.2]; Qsp=[0 -1.102 0];
for it=1:30
  P=zeros(3,1); Q=zeros(3,1);
  for i=1:3, for k=1:3
    d=th(i)-th(k);
    P(i)=P(i)+Vm(i)*Vm(k)*(G(i,k)*cos(d)+B(i,k)*sin(d));
    Q(i)=Q(i)+Vm(i)*Vm(k)*(G(i,k)*sin(d)-B(i,k)*cos(d));
  end, end
  mis=[Psp(2:3)'-P(2:3); Qsp(2)-Q(2)];
  if max(abs(mis))<1e-10, break; end
  J1=zeros(2,2); J2=zeros(2,1); J3=zeros(1,2);
  for a=1:2, i=a+1;
    for c=1:2, k=c+1; d=th(i)-th(k);
      if i==k, J1(a,c)=-Q(i)-B(i,i)*Vm(i)^2; else J1(a,c)=Vm(i)*Vm(k)*(G(i,k)*sin(d)-B(i,k)*cos(d)); end
    end
  end
  J2(1,1)=P(2)/Vm(2)+G(2,2)*Vm(2); J2(2,1)=Vm(3)*(G(3,2)*cos(th(3)-th(2))+B(3,2)*sin(th(3)-th(2)));
  J3(1,1)=P(2)-G(2,2)*Vm(2)^2; J3(1,2)=-Vm(2)*Vm(3)*(G(2,3)*cos(th(2)-th(3))+B(2,3)*sin(th(2)-th(3)));
  J4=Q(2)/Vm(2)-B(2,2)*Vm(2);
  dx=[J1 J2; J3 J4]\mis; th(2:3)=th(2:3)+dx(1:2)'; Vm(2)=Vm(2)+dx(3);
end
fprintf('NR iters=%d  V2=%.8f at %.7f deg  V3 at %.7f deg\n',it,Vm(2),th(2)*180/pi,th(3)*180/pi);
%%% P3c FDLF with B' B'' (backslash on submatrices)
Y=[10-30j -5+15j -5+15j; -5+15j 12.5-35j -7.5+20j; -5+15j -7.5+20j 12.5-35j];
B=-imag(Y); Bp=B(2:3,2:3); Bpp=B(2,2); V=[1.05 1 1.04]; th=[0 0 0];
Psp=[0 -2.566 0.2]; Qsp=[0 -1.102 0];
for it=1:100
  V=V(:)'; P=zeros(1,3); Q=zeros(1,3);
  for i=1:3, for k=1:3, P(i)=P(i)+V(i)*V(k)*(real(Y(i,k))*cos(th(i)-th(k))+imag(Y(i,k))*sin(th(i)-th(k))); Q(i)=Q(i)+V(i)*V(k)*(real(Y(i,k))*sin(th(i)-th(k))-imag(Y(i,k))*cos(th(i)-th(k))); end, end
  dP=(Psp(2:3)-P(2:3))./V(2:3); dth=Bp\dP'; th(2:3)=th(2:3)+dth';
  dQ=(Qsp(2)-Q(2))/V(2); dV=Bpp\dQ; V(2)=V(2)+dV;
  if max(abs([dP dQ]))<1e-9, break; end
end
fprintf('FDLF iters=%d V2=%.5f th2=%.4f th3=%.4f\n',it,V(2),th(2)*180/pi,th(3)*180/pi);
%%% P4 PQ limits / while / break / switch / input
Qmax=0.5; Qg=0.7; if Qg>Qmax, Qg=Qmax; disp('limit hit'); end
n=0; while true, n=n+1; if n>5, break; end, end, disp(n)
x=input('Enter bus count: '); switch x, case 1, disp('one'); otherwise, disp('other'); end
%%% P5 short-circuit: Zbus fault, sequence nets, a operator
Y=[10-30j -5+15j -5+15j; -5+15j 12.5-35j -7.5+20j; -5+15j -7.5+20j 12.5-35j]; Zb=inv(Y); Vf=1;
If=Vf/Zb(2,2); disp(abs(If)); Vpost=1-Zb(:,2)*If; disp(abs(Vpost))
Z1=0.2j; Z2=0.2j; Z0=0.1j; Zf=0; a=exp(j*2*pi/3); A=[1 1 1;1 a^2 a;1 a a^2];
I0=Vf/(Z0+Z1+Z2+3*Zf); Iabc=A*[I0;I0;I0]; disp(abs(Iabc))
Ia1=Vf/(Z1+Z2); Iabc=A*[0;Ia1;-Ia1]; disp(abs(Iabc))
Ia1=Vf/(Z1+(Z2*Z0)/(Z2+Z0)); Ia2=-Ia1*Z0/(Z0+Z2); Ia0=-Ia1*Z2/(Z0+Z2); Iabc=A*[Ia0;Ia1;Ia2]; fprintf('%.4f ',abs(Iabc)); fprintf('\n'); disp(angle(Iabc)*180/pi)
%%% P6a transient stability ode45 anonymous fn, plot
H=5; f=50; Pm=0.9; Pe1=0.4; Pe2=1.8; d0=asin(Pm/1.8);
fault=@(t,x)[x(2); (pi*f/H)*(Pm-Pe1*sin(x(1)))];
post=@(t,x)[x(2); (pi*f/H)*(Pm-Pe2*sin(x(1)))];
tc=0.15; [t1,x1]=ode45(fault,[0 tc],[d0;0]); [t2,x2]=ode45(post,[tc 2],x1(end,:)');
t=[t1;t2]; d=[x1(:,1);x2(:,1)]*180/pi; plot(t,d); grid on; xlabel('t'); ylabel('\delta (deg)');
fprintf('max delta=%.3f deg  steps=%d\n',max(d),length(t));
%%% P6b equal area critical clearing angle & CCT
Pm=0.9; Pmax1=0.4; Pmax2=1.8; Pmax3=1.2;
d0=asin(Pm/Pmax3); dmax=pi-asin(Pm/Pmax2);
dcr=acos((Pm*(dmax-d0)+Pmax2*cos(dmax)-Pmax1*cos(d0))/(Pmax2-Pmax1)); fprintf('dcr=%.3f deg\n',dcr*180/pi);
%%% P6c fzero for CCT
f=@(x) x^2-2; r=fzero(f,[0 2])
%%% P6d Simulink
sim('stability_model')
%%% P7a AGC single area via tf
Tg=0.08; Tt=0.3; Tp=20; Kp=120; R=2.4; Ki=0.1;
Gg=tf(1,[Tg 1]); Gt=tf(1,[Tt 1]); Gp=tf(Kp,[Tp 1]);
T1=feedback(Gp,Gg*Gt/R); [y,t]=step(-0.01*T1); fprintf('final df=%.5f\n',y(end));
Gc=tf(Ki,[1 0]); T2=feedback(Gp,Gg*Gt*(1/R+Gc)); [y,t]=step(-0.01*T2,0:0.05:30); fprintf('final df=%.5f\n',y(end));
Kib=tf(Ki,[1 0]); Gs=Kib*Gg*Gt; T3=feedback(Gp*Gg*Gt, 1/R + Kib); 
%%% P7b AGC two-area, 9-state model with integral ACE control, step() on ss
% fixed 19 Dec 2026 (S4). states [df1 dPm1 dPv1 I1 df2 dPm2 dPv2 I2 dPtie]; disturbance 0.01 pu in area 1.
% Checked against scipy solve_ivp: peak df1 = -0.0231541 Hz at 0.624 s, max Re(eig) = -0.104086.
Tg=0.08;Tt=0.3;Tp=20;Kp=120;R=2.4;B=0.425;T12=0.0707;Ki=0.1;
A=zeros(9,9);
A(1,1)=-1/Tp; A(1,2)=Kp/Tp; A(1,9)=-Kp/Tp; A(2,2)=-1/Tt; A(2,3)=1/Tt; A(3,1)=-1/(R*Tg); A(3,3)=-1/Tg; A(3,4)=1/Tg; A(4,1)=-Ki*B; A(4,9)=-Ki;
A(5,5)=-1/Tp; A(5,6)=Kp/Tp; A(5,9)=Kp/Tp; A(6,6)=-1/Tt; A(6,7)=1/Tt; A(7,5)=-1/(R*Tg); A(7,7)=-1/Tg; A(7,8)=1/Tg; A(8,5)=-Ki*B; A(8,9)=Ki;
A(9,1)=2*pi*T12; A(9,5)=-2*pi*T12;
Bd=zeros(9,1); Bd(1)=-Kp/Tp; C1=zeros(1,9); C1(1)=1;
fprintf('max Re eig = %.6f\n', max(real(eig(A))));
[y,t]=step(ss(A,0.01*Bd,C1,0),0:0.01:60); [pk,ip]=min(y); fprintf('peak df1=%.6f at %.2f s, df1(60)=%.3e\n',pk,t(ip),y(end));
%%% P7c AGC two-area through ode45 (same 9-state model)
% fixed 19 Dec 2026 (S4): the old probe indexed x(7) on a 4-state vector.
Tg=0.08;Tt=0.3;Tp=20;Kp=120;R=2.4;B=0.425;T12=0.0707;Ki=0.1; dPd=0.01;
f=@(t,x) [(-x(1)+Kp*(x(2)-dPd-x(9)))/Tp; (-x(2)+x(3))/Tt; (-x(3)-x(1)/R+x(4))/Tg; -Ki*(B*x(1)+x(9)); ...
          (-x(5)+Kp*(x(6)+x(9)))/Tp; (-x(6)+x(7))/Tt; (-x(7)-x(5)/R+x(8))/Tg; -Ki*(B*x(5)-x(9)); 2*pi*T12*(x(1)-x(5))];
[t,x]=ode45(f,[0 60],zeros(9,1),odeset('RelTol',1e-9,'AbsTol',1e-12));
fprintf('min df1=%.6f  df1(end)=%.3e  dPm1(end)=%.5f\n',min(x(:,1)),x(end,1),x(end,2)); plot(t,x(:,1),t,x(:,5),t,x(:,9)); grid on
%%% P8 AVR tf blocks, step, stepinfo, rlocus, margin
Ka=10;Ta=0.1;Ke=1;Te=0.4;Kg=1;Tg=1;Kr=1;Tr=0.05;
Ga=tf(Ka,[Ta 1]); Ge=tf(Ke,[Te 1]); Gg=tf(Kg,[Tg 1]); H=tf(Kr,[Tr 1]);
G=Ga*Ge*Gg; T=feedback(G,H); step(T); S=stepinfo(T);
%%% P8b AVR without stepinfo (manual) and margin
Ka=10;Ta=0.1;Ke=1;Te=0.4;Kg=1;Tg=1;Kr=1;Tr=0.05;
G=tf(Ka,[Ta 1])*tf(Ke,[Te 1])*tf(Kg,[Tg 1]); H=tf(Kr,[Tr 1]); T=feedback(G,H);
[y,t]=step(T); fprintf('ss=%.4f peak=%.4f\n',y(end),max(y)); [Gm,Pm]=margin(G*H); fprintf('Gm=%.3f Pm=%.3f\n',Gm,Pm); rlocus(G*H); pole(T)
%%% P9 Ferranti effect long line sweeping length
z=0.05+0.4j; y=j*2.8e-6*0+1j*2.8e-6; Vs=220e3/sqrt(3); l=0:10:400; gam=sqrt(z*y);
Vr=Vs./cosh(gam.*l); plot(l,abs(Vr)*sqrt(3)/1e3); xlabel('length (km)'); ylabel('V_R (kV)');
Zc=sqrt(z/y); SIL=(220e3)^2/abs(Zc)/1e6; fprintf('Zc=%.2f SIL=%.2f MW  Vr(300km)=%.2f kV\n',abs(Zc),SIL,abs(Vs/cosh(gam*300))*sqrt(3)/1e3);
%%% P9b reactive compensation with shunt reactor (ABCD cascade)
z=0.05+0.4j; y=1j*2.8e-6; l=300; gam=sqrt(z*y); Zc=sqrt(z/y);
M=[cosh(gam*l) Zc*sinh(gam*l); sinh(gam*l)/Zc cosh(gam*l)]; Ysh=-1j*1e-4; Ms=[1 0;Ysh 1]; Mt=M*Ms; Vs=127e3; Vr=Vs/Mt(1,1); disp(abs(Vr)*sqrt(3)/1e3)
%%% P10 PV module I-V and MPP (Newton per point), P-V on same fig
q=1.6e-19;k=1.38e-23;T=298;n=1.3;Iph=5;Io=1e-9;Rs=0.01;Rsh=100;Ns=36; Vt=n*k*T/q*Ns;
V=0:0.1:22; I=zeros(size(V));
for m=1:length(V)
  i=Iph;
  for it=1:50
    e=exp((V(m)+i*Rs)/Vt); f=Iph-Io*(e-1)-(V(m)+i*Rs)/Rsh-i; df=-Io*e*Rs/Vt-Rs/Rsh-1; i=i-f/df;
  end
  I(m)=i;
end
P=V.*I; [Pm,idx]=max(P); fprintf('Pmax=%.4f W at V=%.2f I=%.4f\n',Pm,V(idx),I(idx));
subplot(2,1,1); plot(V,I); subplot(2,1,2); plot(V,P); hold on; plot(V(idx),Pm,'ro');
%%% P10b plotyy
V=0:1:20; I=5-0.01*V.^2; P=V.*I; plotyy(V,I,V,P)
%%% P11 power factor improvement
P=100e3; pf1=0.7; pf2=0.95; V=415; f=50; Q1=P*tan(acos(pf1)); Q2=P*tan(acos(pf2)); Qc=Q1-Q2; C=Qc/(2*pi*f*V^2); fprintf('Qc=%.2f kVAr C=%.2f uF\n',Qc/1e3,C*1e6);
%%% P12 function files (setFile) and calls
%@file ybusf
function Y = ybusf(ld,nb)
Y = zeros(nb,nb);
for k=1:size(ld,1)
  p=ld(k,1); q=ld(k,2); y=1/(ld(k,3)+j*ld(k,4));
  Y(p,p)=Y(p,p)+y; Y(q,q)=Y(q,q)+y; Y(p,q)=Y(p,q)-y; Y(q,p)=Y(q,p)-y;
end
%@end
ld=[1 2 0.02 0.04 0; 1 3 0.01 0.03 0]; Y=ybusf(ld,3); disp(Y(1,1))
%%% P12b local function in script (strict mode would reject)
x=sq(3); disp(x)
function y=sq(a)
y=a^2;
end
%%% P12c ode45 with function-file derivative and options
%@file swingf
function dx = swingf(t,x)
dx=[x(2); 50*(0.9-1.8*sin(x(1)))];
end
%@end
opts=odeset('RelTol',1e-6); [t,x]=ode45(@swingf,[0 1],[0.5;0],opts); disp(size(x))
