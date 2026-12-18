%%% P3b NR load flow (clean)
Y=[10-30j -5+15j -5+15j; -5+15j 12.5-35j -7.5+20j; -5+15j -7.5+20j 12.5-35j];
G=real(Y); B=imag(Y); V=[1.05 1 1.04]; th=zeros(1,3); Psp=[0 -2.566 0.2]; Qsp=[0 -1.102 0];
for it=1:20
  P=zeros(1,3); Q=zeros(1,3);
  for i=1:3
    for k=1:3
      P(i)=P(i)+V(i)*V(k)*(G(i,k)*cos(th(i)-th(k))+B(i,k)*sin(th(i)-th(k)));
      Q(i)=Q(i)+V(i)*V(k)*(G(i,k)*sin(th(i)-th(k))-B(i,k)*cos(th(i)-th(k)));
    end
  end
  mis=[Psp(2)-P(2); Psp(3)-P(3); Qsp(2)-Q(2)];
  if max(abs(mis))<1e-10, break; end
  pvpq=[2 3]; J=zeros(3,3);
  for r=1:2
    i=pvpq(r);
    for c=1:2
      k=pvpq(c);
      if i==k, J(r,c)=-Q(i)-B(i,i)*V(i)^2; else J(r,c)=V(i)*V(k)*(G(i,k)*sin(th(i)-th(k))-B(i,k)*cos(th(i)-th(k))); end
    end
    k=2; if i==k, J(r,3)=P(i)/V(i)+G(i,i)*V(i); else J(r,3)=V(i)*(G(i,k)*cos(th(i)-th(k))+B(i,k)*sin(th(i)-th(k))); end
  end
  i=2;
  for c=1:2
    k=pvpq(c);
    if i==k, J(3,c)=P(i)-G(i,i)*V(i)^2; else J(3,c)=-V(i)*V(k)*(G(i,k)*cos(th(i)-th(k))+B(i,k)*sin(th(i)-th(k))); end
  end
  J(3,3)=Q(2)/V(2)-B(2,2)*V(2);
  dx=J\mis; th(2)=th(2)+dx(1); th(3)=th(3)+dx(2); V(2)=V(2)+dx(3);
end
fprintf('NR iters=%d V2=%.6f th2=%.5f th3=%.5f\n',it,V(2),th(2)*180/pi,th(3)*180/pi);
%%% P7c AGC two-area ode45 (fixed)
Kp=120;Tp=20;Tt=0.3;Tg=0.08;R=2.4;Ki=0.1;
f=@(t,x) [(-x(1)+Kp*(x(2)-0.01*(t>1)))/Tp; (-x(2)+x(3))/Tt; (-x(3)-x(1)/R-x(4))/Tg; 0.425*Ki*x(1)];
[t,x]=ode45(f,[0 30],[0;0;0;0]); fprintf('df(end)=%.5f n=%d\n',x(end,1),length(t)); plot(t,x(:,1))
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
%%% P12c ode45 with function-file derivative and options
%@file swingf
function dx = swingf(t,x)
dx=[x(2); 50*(0.9-1.8*sin(x(1)))];
end
%@end
opts=odeset('RelTol',1e-6); [t,x]=ode45(@swingf,[0 1],[0.5;0],opts); disp(size(x))
%%% P12d strict mode: local function in script
x=sq(3); disp(x)
function y=sq(a)
y=a^2;
end
