%%% M1 complex backslash
Y=[2+1j 1; 1 3-1j]; b=[1;2]; x=Y\b
%%% M2 complex det / Y' / sum / diag / prod
Y=[2+1j 1; 1 3-1j]; disp(det(Y)); disp(Y'); disp(sum(Y)); disp(diag(Y))
%%% M3 sinh complex / log complex / sqrt complex / exp complex
disp(sqrt(-4+0j)); disp(exp(1j*pi/3)); disp(log(1+1j)); disp(sinh(1+1j))
%%% M4 roots with complex coefficients; polyval complex x
disp(polyval([1 2 3],1+1j)); disp(roots([1 0 1]))
%%% M5 struct array bus data
bus(1).V=1.05; bus(2).V=1.0; bus(3).V=1.04; disp(numel(bus)); disp([bus.V])
%%% M6 struct simple & fieldnames
b.V=1; b.type='slack'; disp(fieldnames(b))
%%% M7 cell of strings, fprintf loop
names={'Bus1','Bus2','Bus3'}; for k=1:3, fprintf('%s : %d\n',names{k},k); end
%%% M8 plot formatting
x=0:0.1:5; plot(x,sin(x),'r--','LineWidth',2); hold on; plot(x,cos(x),'b-.'); axis([0 5 -1.5 1.5]); legend('sin','cos','Location','best'); xlabel('x'); ylabel('y'); title('t')
%%% M9 set/gca/print/saveas
plot(1:3); set(gca,'FontSize',12); print('-dpng','a.png')
%%% M10 stem/bar/stairs
stem(1:5); figure; bar(1:5); figure; stairs(1:5)
%%% M11 num2str with matrix and disp concat
v=[1.5 2.25]; disp(['V = ' num2str(v)]); disp(['n = ' num2str(5)]); fprintf('%6.2f',v); fprintf('\n');
%%% M12 sum(A,2), min with dims, sort descend, logical idx, end+1, deletion
A=magic(3); disp(sum(A,2)'); [m,i]=min(A,[],2); disp(m'); x=[3 1 2]; x(end+1)=7; x(2)=[]; disp(x); disp(A(A>5)')
%%% M13 magic/unique/ismember/cell2mat
disp(unique([3 1 1 2]))
%%% M14 isstable-like: all(real(pole(sys))<0)
s=tf(1,[1 2 5]); disp(all(real(pole(s))<0))
%%% M15 tf arithmetic: scalar+tf, tf^2, tf*tf, tf/tf, -tf, ctranspose
G=tf(1,[1 1]); H=1+G; K=G*G; L=G/(1+G); M=2*G; disp(H); disp(L)
%%% M16 tf with 's' = tf('s')
s=tf('s'); G=10/(s*(s+2)); disp(G)
%%% M17 step of closed loop w/ named outputs & numeric array
G=tf(10,[1 2 0]); T=feedback(G,1); [y,t]=step(T); disp(size(y)); disp(y(end))
%%% M18 lsim with sinusoid, plot
G=tf(1,[1 2 1]); t=0:0.01:10; u=sin(2*t); y=lsim(G,u,t); plot(t,y,t,u)
%%% M19 bode with outputs and phase unwrap; margin outputs; dB conv
G=tf(10,[1 2 0]); [m,p,w]=bode(G); disp(size(m)); 
%%% M20 [num,den]=tfdata(G,'v')
G=tf([1 2],[1 3 2]); [n,d]=tfdata(G,'v'); disp(n); disp(d)
%%% M21 dcgain/series/parallel/cloop
G=tf(5,[1 1]); disp(dcgain(G)); disp(parallel(G,G)); 
%%% M22 rlocus returning values [r,k]=rlocus(G)
G=tf(1,[1 3 2 0]); [r,k]=rlocus(G); disp(size(r));
%%% M23 gain at zeta via rlocfind with host point; step
G=tf(1,[1 3 2 0]); rlocus(G); [k,p]=rlocfind(G,-0.5+0.5j); disp(k)
%%% M24 sgrid(zeta,wn)
G=tf(1,[1 3 2 0]); rlocus(G); sgrid(0.5,2)
%%% M25 nyquist with outputs
G=tf(10,[1 2 3]); [re,im,w]=nyquist(G); disp(size(re))
%%% M26 MIMO tf / ss
G=tf({1 2;3 4},{[1 1] [1 2];[1 3] [1 4]})
%%% M27 delay: tf with InputDelay / pade
G=tf(1,[1 1],'InputDelay',1); step(G)
%%% M28 ss display & ss with D, eig(sys.a)? sys.a access
sys=ss([0 1;-2 -3],[0;1],[1 0],0); disp(sys.a)
%%% M29 dot-access to tf
G=tf(1,[1 2 3]); disp(G.num); disp(G.den)
%%% M30 format long, fprintf %g, disp of scalar
format long; disp(pi); format short; fprintf('%g\n',0.1+0.2); x=1/3
%%% M31 eval, feval, evalin, str2func, inline
f=@(x) x.^2; disp(feval(f,3)); eval('y=4;'); disp(y); g=inline('x^2+1'); disp(g(2))
%%% M32 tic/toc, clock, date
tic; x=0; for i=1:1000, x=x+i; end; t=toc; disp(x)
%%% M33 meshgrid + surf/mesh
[X,Y]=meshgrid(-2:2); Z=X.^2+Y.^2; mesh(X,Y,Z)
%%% M34 polyfit/polyval/plot
x=0:5; y=2*x+1+0.1*randn(1,6); p=polyfit(x,y,1); disp(size(p))
%%% M35 interp1/trapz/cumsum numeric integration
x=0:0.1:1; disp(trapz(x,x.^2)); disp(interp1(x,x.^2,0.55))
%%% M36 'x' ops: A.^B, A', A.*B, ./ , nested anonymous with captured vars
a=2; f=@(x) a*x.^2; disp(f(3))
%%% M37 hold on plotting inside loops with colors & text(…) & annotation
for k=1:3, plot(1:3,k*(1:3)); hold on; end; text(2,3,'\zeta=0.5'); gtext('hi');
%%% M38 fix: 2 subplot figures w/ grid minor
subplot(211); plot(1:3); grid on; grid minor
%%% M39 warning on singular
inv([1 2;2 4])
%%% M40 error() / try catch
try, error('my:id','bad %d',3); catch e, disp(e.message); end
%%% M41 lasterr / fprintf to fid 1
fprintf(1,'hello %d\n',5);
%%% M42 num2str(pi,8)  / sprintf('%s',..)/ disp(sprintf)
disp(num2str(pi,8)); disp(sprintf('%5.3f|%-8s|',pi,'ab'))
%%% M43 clear/clc/close all/ format compact
close all; clear all; clc; x=1;
%%% M44 while with abs tolerance & norm
x=10; while abs(x^2-2)>1e-10, x=x-(x^2-2)/(2*x); end, disp(x)
