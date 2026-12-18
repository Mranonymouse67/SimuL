%%% C9a second-order step, several zeta, hold on, legend
wn=1; z=[0.2 0.5 0.8 1 2]; t=0:0.05:20;
figure(1); hold on;
for k=1:length(z)
  sys=tf(wn^2,[1 2*z(k)*wn wn^2]);
  step(sys,t);
end
grid on; legend('0.2','0.5','0.8','1','2'); title('Effect of damping');
%%% C9b manual time-domain specs from [y,t]=step
z=0.5; wn=2; sys=tf(wn^2,[1 2*z*wn wn^2]);
[y,t]=step(sys);
yss=dcgain(sys); [ymax,i]=max(y); Mp=(ymax-yss)/yss*100; tp=t(i);
i10=find(y>=0.1*yss,1); i90=find(y>=0.9*yss,1); tr=t(i90)-t(i10);
idx=find(abs(y-yss)>0.02*yss); ts=t(idx(end)+1);
td=t(find(y>=0.5*yss,1));
fprintf('Mp=%.2f tp=%.3f tr=%.3f ts=%.3f td=%.3f\n',Mp,tp,tr,ts,td);
wd=wn*sqrt(1-z^2); fprintf('theory tp=%.3f Mp=%.2f\n',pi/wd,100*exp(-pi*z/sqrt(1-z^2)));
%%% C9c stepinfo
sys=tf(4,[1 2 4]); s=stepinfo(sys); disp(s.Overshoot)
%%% C9d bode of 2nd order, mag/phase arrays, resonant peak, bandwidth
z=0.3; wn=2; sys=tf(wn^2,[1 2*z*wn wn^2]);
w=logspace(-1,2,2000); [mag,ph]=bode(sys,w); mag=squeeze(mag);
[Mr,i]=max(mag); wr=w(i);
fprintf('Mr=%.4f (th %.4f) wr=%.4f (th %.4f)\n',Mr,1/(2*z*sqrt(1-z^2)),wr,wn*sqrt(1-2*z^2));
ib=find(mag<1/sqrt(2),1); fprintf('BW=%.4f\n',w(ib));
%%% C9e bandwidth()
sys=tf(4,[1 1.2 4]); disp(bandwidth(sys))
%%% C9f ord2 and step
[n,d]=ord2(2,0.5); sys=tf(n,d); step(sys)
%%% C9g subplot + bode + title
sys=tf(4,[1 1.2 4]); subplot(2,1,1); step(sys); subplot(2,1,2); bode(sys); grid on
%%% C10a rlocus + sgrid + rlocfind
G=tf(1,conv([1 0],conv([1 2],[1 4]))); rlocus(G); sgrid; [k,p]=rlocfind(G)
%%% C10b rlocus w/o rlocfind: critical gain via margin
G=tf(1,conv([1 0],conv([1 2],[1 4]))); [Gm,Pm,Wcg,Wcp]=margin(G); fprintf('Kcr=%.3f wcg=%.3f\n',Gm,Wcg)
%%% C10c allmargin
G=tf(1,conv([1 0],conv([1 2],[1 4]))); allmargin(G)
%%% C10d closed-loop step at chosen gain
G=tf(1,conv([1 0],conv([1 2],[1 4]))); K=6; T=feedback(K*G,1); step(T); pole(T)
%%% C10e nyquist
G=tf(10,conv([1 1],conv([1 2],[1 3]))); nyquist(G)
%%% C10f nichols
G=tf(10,conv([1 1],conv([1 2],[1 3]))); nichols(G); ngrid
%%% C10g bode + margin no outputs
G=tf(10,conv([1 1],conv([1 2],[1 3]))); margin(G)
%%% C10h nonminimum phase
G=tf([-1 1],conv([1 2],[1 3])); bode(G); nyquist(G); margin(G)
%%% C10i pzmap, poles at origin type 2
G=tf(1,[1 0 0]); pzmap(G); bode(G)
%%% C10j rlocus with poles/zeros added
G1=tf([1 3],conv([1 0],[1 2])); G2=tf([1 3],conv([1 0],conv([1 2],[1 5]))); rlocus(G1); figure; rlocus(G2)
%%% C10k zgrid / zpk
G=zpk([-3],[0 -2],1)
%%% C10l isstable / damp
sys=tf(1,[1 2 5]); damp(sys)
%%% C11a lead design by root locus (angle calc + rlocus of compensated)
G=tf(4,[1 2 0]); zeta=0.5; wn=4; sd=-zeta*wn+j*wn*sqrt(1-zeta^2);
phi=180-angle(polyval([4],sd)/polyval([1 2 0],sd))*180/pi; 
disp(phi)
C=tf([1 2.5],[1 6]); rlocus(C*G); sgrid(0.5,4); hold on; T=feedback(10*C*G,1); figure; step(T)
%%% C11b lag compensator + step compare
G=tf(1,conv([1 0],[1 2])); C=tf([1 0.1],[1 0.01]); T1=feedback(G,1); T2=feedback(C*G,1); step(T1,T2); legend('un','comp')
%%% C11c series() / parallel
G=tf(1,[1 2]); C=tf([1 1],[1 5]); L=series(C,G); T=feedback(L,1)
%%% C11d zpk compensator
C=zpk(-2,-6,1); G=zpk([],[0 -2],4); L=C*G
%%% C12a lead design via bode: freq response eval
G=tf(10,[1 1 0]); w=logspace(-1,2,500); [m,p]=bode(G,w); m=squeeze(m); p=squeeze(p);
i=find(m<=1,1); fprintf('wgc=%.3f PM=%.2f\n',w(i),180+p(i));
phim=40-(180+p(i)); a=(1+sind(phim))/(1-sind(phim)); disp(a)
%%% C12b margin w/ outputs then compensated
G=tf(10,[1 1 0]); [Gm,Pm,Wcg,Wcp]=margin(G); C=tf([0.3 1],[0.07 1]); [Gm2,Pm2]=margin(C*G); fprintf('%.2f %.2f\n',Pm,Pm2)
%%% C12c evalfr / freqresp
G=tf(10,[1 1 0]); h=evalfr(G,j*3); disp(abs(h)); disp(angle(h)*180/pi)
%%% C13a state space ctrb obsv
A=[0 1;-2 -3]; B=[0;1]; C=[1 0]; D=0; sys=ss(A,B,C,D);
disp(rank(ctrb(A,B))); disp(rank(obsv(A,C))); disp(eig(A))
%%% C13b pole placement place
A=[0 1;-2 -3]; B=[0;1]; K=place(A,B,[-4 -5])
%%% C13c pole placement acker
A=[0 1;-2 -3]; B=[0;1]; K=acker(A,B,[-4 -5])
%%% C13d closed loop with K, initial response, step
A=[0 1;-2 -3]; B=[0;1]; C=[1 0]; D=0; K=acker(A,B,[-4 -5]); sys=ss(A-B*K,B,C,D); step(sys)
%%% C13e initial()
A=[0 1;-2 -3]; B=[0;1]; C=[1 0]; D=0; initial(ss(A,B,C,D),[1;0])
%%% C13f lsim with state-space
A=[0 1;-2 -3]; B=[0;1]; C=[1 0]; D=0; t=0:0.01:5; u=ones(size(t)); [y,t,x]=lsim(ss(A,B,C,D),u,t); disp(y(end))
%%% C13g ss2tf / tf2ss
[num,den]=ss2tf([0 1;-2 -3],[0;1],[1 0],0); disp(num); disp(den); [A,B,C,D]=tf2ss(num,den)
%%% C13h DC motor model, speed control state feedback with reference gain
Ra=1;La=0.5;Kt=0.01;Kb=0.01;J=0.01;b=0.1; A=[-Ra/La -Kb/La; Kt/J -b/J]; B=[1/La;0]; C=[0 1]; D=0;
sys=ss(A,B,C,D); disp(ctrb(A,B)); K=place(A,B,[-10 -12]); Nbar=1/dcgain(ss(A-B*K,B,C,D)); step(Nbar*ss(A-B*K,B,C,D))
%%% C13i canon / expm
A=[0 1;-2 -3]; disp(expm(A*0.5))
%%% C13j lqr
A=[0 1;-2 -3]; B=[0;1]; K=lqr(A,B,eye(2),1)
%%% C14a ZN PID via ultimate gain and plot
G=tf(1,conv([1 0],conv([1 2],[1 4]))); [Gm,Pm,Wcg]=margin(G); Kcr=Gm; Pcr=2*pi/Wcg;
Kp=0.6*Kcr; Ti=0.5*Pcr; Td=0.125*Pcr; C=tf([Kp*Ti*Td Kp*Ti Kp],[Ti 0]); T=feedback(C*G,1); step(T)
%%% C14b ZN reaction-curve from step: tangent method
G=tf(1,conv([1 1],conv([1 1],[1 1]))); [y,t]=step(G,0:0.01:15); dy=diff(y)./diff(t); [m,i]=max(dy); L=t(i)-y(i)/m; T=y(end)/m-L; fprintf('L=%.3f T=%.3f\n',L,T)
%%% C14c pid() object
C=pid(1,2,0.5); disp(C)
%%% C14d tf with derivative filter and step info
G=tf(1,[1 3 3 1]); C=tf([1 2 1],[1 0]); T=feedback(C*G,1); s=stepinfo(T); disp(s.SettlingTime)
%%% C14e Simulink sim
sim('pidmodel')
%%% C14f pidtune
G=tf(1,[1 3 3 1]); C=pidtune(G,'PID')
%%% C14g Routh via roots of characteristic polynomial
K=6; p=[1 6 8 K]; disp(roots(p))
