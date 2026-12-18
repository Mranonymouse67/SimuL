%%% N1 deg trig
fprintf('%g %g %g %g %.10f %.10f %.10f\n',sind(180),cosd(90),tand(45),asind(0.5),acosd(0.5),atand(1),sind(30));
%%% N2 squeeze via bode
G=tf(10,[1 2 0]); [m,p,w]=bode(G,logspace(-1,1,5)); m=squeeze(m); disp(size(m)); fprintf('%.6f\n',m(3));
%%% N3 expm
A=[0 1;-2 -3]; E=expm(A*0.5); fprintf('%.10f %.10f %.10f %.10f\n',E(1,1),E(1,2),E(2,1),E(2,2));
%%% N4 place
A=[0 1;-2 -3]; B=[0;1]; K=place(A,B,[-4 -5]); fprintf('%.8f %.8f\n',K); K2=place([0 1 0;0 0 1;-6 -11 -6],[0;0;1],[-2 -1+1j -1-1j]); fprintf('%.8f ',K2); fprintf('\n');
%%% N5 place repeated -> error
place([0 1;-2 -3],[0;1],[-4 -4])
%%% N6 initial numeric and plot
sys=ss([0 1;-2 -3],[0;1],[1 0],0); [y,t,x]=initial(sys,[1;0],0:0.5:2); fprintf('%.8f ',y); fprintf('\n'); initial(sys,[1;0])
%%% N7 stepinfo
sys=tf(4,[1 2 4]); s=stepinfo(sys); fprintf('%.4f %.4f %.4f %.4f %.4f %.4f %.4f %.4f\n',s.RiseTime,s.SettlingTime,s.SettlingMin,s.SettlingMax,s.Overshoot,s.Undershoot,s.Peak,s.PeakTime); s
%%% N8 bandwidth
fprintf('%.6f\n',bandwidth(tf(4,[1 1.2 4]))); fprintf('%.6f\n',bandwidth(tf(1,[1 1])));
%%% N9 allmargin
G=tf(1,conv([1 0],conv([1 2],[1 4]))); s=allmargin(G); fprintf('%.5f %.5f %.5f %.5f %.5f %d\n',s.GainMargin,s.GMFrequency,s.PhaseMargin,s.PMFrequency,s.DelayMargin,s.Stable);
%%% N10 ord2
[n,d]=ord2(2,0.5); disp(n); disp(d)
%%% N11 nichols + ngrid
G=tf(10,conv([1 1],conv([1 2],[1 3]))); nichols(G); ngrid
%%% N12 fzero
r=fzero(@(x) x^2-2,[0 2]); fprintf('%.12f\n',r); r=fzero(@cos,1); fprintf('%.12f\n',r); f=@(x) exp(x)-3; fprintf('%.12f\n',fzero(f,0));
%%% N13 unique ismember cumtrapz
[u,i,j]=unique([3 1 1 2 3]); disp(u); disp(i); disp(j); disp(ismember([1 5 2],[2 1])); disp(cumtrapz([0 1 2 3],[0 1 4 9]))
%%% N14 inline
g=inline('x^2+1'); disp(g(2)); h=inline('a*x+b','x','a','b'); disp(h(2,3,4)); k=inline('t.^2+u'); disp(k(2,1))
%%% N15 stairs stem
stairs([1 2 3],[4 5 6]); figure; stem(1:4,[1 4 2 3])
%%% N16 svd cond
A=[1 2;3 4]; fprintf('%.8f ',svd(A)); fprintf('%.8f\n',cond(A));
%%% N17 asinh etc
fprintf('%.8f %.8f %.8f %.8f\n',asinh(1),acosh(2),atanh(0.5),sec(1));
%%% N18 tf plus place for DC motor example
Ra=1;La=0.5;Kt=0.01;Kb=0.01;J=0.01;bb=0.1; A=[-Ra/La -Kb/La; Kt/J -bb/J]; B=[1/La;0]; C=[0 1]; K=place(A,B,[-10 -12]); fprintf('%.6f %.6f\n',K); Ac=A-B*K; fprintf('%.6f ',eig(Ac)); fprintf('\n');
