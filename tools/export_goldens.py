"""Generate engine/src/test/resources/goldens.txt from the Python reference engine (the oracle for the Java port).
Run:  python3 tools/export_goldens.py      Format: see GoldenRunner.java. Add cases freely; keep outputs deterministic."""
import os, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'reference-python'))
from labscript.bridge import Session

S = 'strict'; X = 'extended'
FILES = {
    'addtwo.m': 'function y = addtwo(x)\ny = x + 2;\n',
    'bad.m': 'function y = bad(x)\ny = x + [1 2 3];\n',
    'scr.m': 'q = 41;\nq = q + 1;\n',
    'mo.m': 'function [a,b] = mo(x)\na=x;b=x*2;\n',
}
CASES = [  # (mode, files used, script)
 # --- display
 (S, '', 'x=5'), (S, '', 'x=[1 2 3]'), (S, '', 'x=pi'), (S, '', 'x=-2.5'), (S, '', 'x=[1.5 -2.25]'), (S, '', 'x=[]'),
 (S, '', "s='hello'"), (S, '', 'x=1234.5'), (S, '', 'x=[1000.5 2]'), (S, '', 'x=3>2'), (S, '', 'x=1/0'), (S, '', '3+4'),
 (S, '', 'z=3+4i'), (S, '', 'z=1.5+2i'), (S, '', 'x=sqrt(-4)'), (S, '', 'x=1:20'), (S, '', 'A=[1 2;3 4]; B=A*A'),
 (S, '', 'x=[0.5 0 2]'), (S, '', 'x=zeros(2,0)'), (S, '', 'format long\nx=pi'), (S, '', 'x=[0.001 0.002]'), (S, '', 'x=-[1 2;3 4]/7'),
 (S, '', 'x=3;x'), (S, '', 'x=[1 NaN Inf]'), (S, '', 'format compact\nx=[1 2]\nformat loose'), (S, '', 'x=100000'), (S, '', 'x=0.5'),
 # --- errors (R2010a text)
 (S, '', 'x=undefined_var'), (S, '', '[1 2 3]+[1 2]'), (S, '', '[1 2;3 4]*[1 2 3]'), (S, '', 'x=[1 2 3];x(5)'), (S, '', 'x=[1 2 3];x(0)'),
 (S, '', 'foo(1)'), (S, '', 'x = = 3'), (S, '', 'x="a"'), (S, '', '[1 2 3]+[1;2]'), (X, '', 'error("boom")'), (S, '', "error('abc %d', 5)"),
 (S, '', "x=[1 2 3]; x(1.5)"), (S, '', "ones(2,3)\\ones(3,1)"), (S, '', "[1 2;3 4](3,3)"), (S, '', "a={1}; a+1"),
 # --- R2010a strict mode: isrow/iscolumn arrived in R2010b; rlocfind with no arguments
 (S, '', 'x=isrow([1 2 3])'), (S, '', 'x=iscolumn([1;2])'), (X, '', 'x=isrow([1 2 3])'), (S, '', "disp(exist('isrow'))"), (S, '', 'rlocfind()'),
 # --- language
 (S, '', 'x=0;for k=1:5, x=x+k; end; disp(x)'), (S, '', 'k=0; while k<3, k=k+1; end; disp(k)'),
 (S, '', "if 3>2, disp('y'), else, disp('n'), end"), (S, '', "switch 'ab', case 'cd', disp(1), case {'x','ab'}, disp(2), otherwise, disp(3), end"),
 (S, '', 'f=@(x) x.^2+1; disp(f(3))'), (S, '', 'a=2; f=@(x) a*x; a=5; disp(f(3))'), (S, '', 'x=[1 2 3 4 5]; disp(x(end)); disp(x(end-1:end))'),
 (S, '', 'x=zeros(2,3); x(2,3)=7; disp(x)'), (S, '', 'x=[1 2 3 4]; x(2)=[]; disp(x)'), (S, '', 'x=1:3; x(5)=9; disp(x)'),
 (S, '', '[a,b]=max([3 9 2]); disp([a b])'), (S, '', "c={1,'two',[3 4]}; disp(c{2}); disp(class(c))"),
 (S, '', "s.a=1; s.b='hi'; disp(s.b); disp(isfield(s,'a'))"), (S, '', 'x=[1 -2 3]; disp(x)'), (S, '', "a=[1 2 3]'; disp(size(a))"),
 (S, '', "disp(['ab' 'cd'])"), (S, '', "try, error('x:y','bad'); catch e, disp(e.message); end"), (S, '', 'x=10; clear x; disp(exist(\'x\'))'),
 (S, '', 'global G; G=4; disp(G)'), (S, '', 'hold on; disp(1)'), (S, '', 'x = [1, 2, ...\n 3]; disp(x)'), (S, '', 'x=[1 2\n3 4]; disp(x)'),
 (S, '', '%{\nblock\n%}\ndisp(7)'), (S, '', "fprintf('%d %s\\n', 5, 'ab'); fprintf('%5.2f|\\n', pi)"), (S, '', "fprintf('%d,',[1 2 3]); fprintf('\\n')"),
 (S, '', "disp(num2str(pi)); disp(num2str(42)); disp(num2str([1 2 3]))"), (S, '', "disp(sprintf('%g',0.5))"), (S, '', 'disp(mod(-1,3)); disp(rem(-1,3))'),
 (S, '', 'disp(any([0 0 1])); disp(all([1 1 0]))'), (S, '', 'x=[3 1 2]; [s,i]=sort(x); disp(s); disp(i)'), (S, '', 'disp(find([0 1 0 1]))'),
 (S, '', 'disp(cumsum(1:4)); disp(sum([1 2;3 4])); disp(mean([1 2 3 4]))'), (S, '', 'c=cellfun(@(x) x*2,{1,2,3}); disp(c)'),
 (S, '', "disp(strcmp('a','a')); disp(upper('ab')); disp(strrep('aXb','X','-'))"), (S, '', 'x=linspace(0,1,5); disp(x)'),
 (S, '', 'z=3+4i; disp(abs(z)); disp(angle(z)*180/pi)'), (S, '', 'x=(1:3)''; disp(x'')'), (S, '', "for k=[1 2;3 4], disp(k'), end"),
 (S, '', 'x=5; y=x++1; disp(y)'), (S, '', "a.b.c=3; disp(a.b.c)"), (S, '', "x=[1 2 3]; x(x>1)=0; disp(x)"), (S, '', "disp(~[1 0 2])"),
 (S, '', "A=eye(3); A(2,:)=[]; disp(A)"), (S, '', "disp(2^-1); disp(-2^2); disp([1 2 3].^2)"), (S, '', "disp(1:0)"), (S, '', "x=1:0"),
 # --- files / functions
 (S, 'addtwo.m', 'disp(addtwo(3))'), (S, 'bad.m', 'bad([1 2])'), (S, 'scr.m', 'scr; disp(q)'), (S, 'mo.m', '[p,q]=mo(4); disp([p q])'),
 (S, 'mo.m', 'mo(1,2)'),
 # --- polynomials / linear algebra
 (S, '', 'x=roots([1 -3 2])'), (S, '', 'disp(conv([1 1],[1 2]))'), (S, '', '[q,r]=deconv([1 3 2],[1 1]); disp(q); disp(r)'),
 (S, '', 'disp(polyval([1 2 3],2))'), (S, '', 'disp(inv([2 0;0 4]))'), (S, '', 'x=[2 0;0 4]\\[2;4]; disp(x)'), (S, '', 'inv([1 2;2 4])'),
 (S, '', 'disp(det([1 2;3 4]))'), (S, '', 'disp(poly([1 2]))'), (S, '', '[v,d]=eig([2 0;0 3]); disp(diag(d))'),
 (S, '', "x=roots([1 2 5])"), (S, '', "A=[4 1;2 3]; e=eig(A); fprintf('%.4f\\n', e)"), (S, '', "p=polyfit([1 2 3],[2 4 6],1); fprintf('%.4f ',p); fprintf('\\n')"),
 # --- control: tf algebra / conversions
 (S, '', 'G=tf(10,[1 3 2])'), (S, '', 'G=tf(1,[1 1]); H=feedback(G,1)'), (S, '', 'g=tf([1 1],[1 2]); h=tf(1,[1 1]); t=feedback(g,h)'),
 (S, '', 'G=tf(1,[1 2 1]); disp(dcgain(G))'), (S, '', '[num,den]=ss2tf([0 1;-2 -3],[0;1],[1 0],0); disp(num); disp(den)'),
 (S, '', '[A,B,C,D]=tf2ss([1 5],[1 3 2]); disp(A); disp(C)'), (S, '', '[z,p,k]=tf2zp([2 4],[1 3 2]); disp(z); disp(k)'),
 (S, '', 'G=tf([1 2],[1 0 1])*tf(1,[1 1])'), (S, '', 's=tf([1 0],1); G=1/(s^2+3*s+2)'), (S, '', 'G=tf([1 -1],[1 2 5])+tf(1,[1 1])'),
 (S, '', 'p=pole(tf(1,[1 2 5])); fprintf("%.4f %.4f\\n", real(p(1)), imag(p(1)))'.replace('"', "'")),
 # --- control: responses, margins, locus
 (S, '', "[y,t]=step(tf(1,[1 1])); fprintf('%.6f %.6f\\n', y(end), y(2))"),
 (S, '', "t=0:0.1:5; [y,x,t2]=step(1,[1 1],t); disp(size(y)); disp(size(x)); fprintf('%.8f\\n', y(end))"),
 (S, '', "zeta=0.5; wn=2; [y,t]=step(tf(wn^2,[1 2*zeta*wn wn^2])); fprintf('%.3f\\n', (max(y)-1)*100)"),
 (S, '', "[y,t]=impulse(tf(1,[1 1])); fprintf('%.8f\\n', y(5)-exp(-t(5)))"),
 (S, '', "t=0:0.01:2; u=t; [y,tt]=lsim(tf(1,[1 1]),u,t); fprintf('%.6f\\n', y(end))"),
 (S, '', "G=tf(1,[1 1]); [m,p]=bode(G,1); fprintf('%.6f %.4f\\n', m, p)"),
 (S, '', "G=tf(1,[1 3 2 0]); [Gm,Pm,Wcg,Wcp]=margin(G); fprintf('%.4f %.3f %.4f %.4f\\n',Gm,Pm,Wcg,Wcp)"),
 (S, '', "G=tf(10,[1 2 10]); [Gm,Pm,Wcg,Wcp]=margin(G); disp(Gm); disp(isnan(Wcg))"),
 (S, '', "G=tf(1,[1 3 2 0]); [r,k]=rlocus(G); disp(size(r,1)); disp(k(1)); disp(all(isfinite(r(:))))"),
 (S, '', "[y,t]=step(tf(1,[1 0.5 1])); [m,i]=max(y); fprintf('%.4f %.2f\\n', m, t(i))"),
 # --- ode45
 (S, '', "[t,y]=ode45(@(t,y) -y,[0 1],1); fprintf('%d %.6f %.6f\\n', length(t), y(end), t(2))"),
 (S, '', "f=@(t,y) [y(2); -y(1)]; [t,y]=ode45(f,[0 pi],[0;1]); fprintf('%d %.6f\\n', length(t), y(end,1))"),
 (S, '', "[t,y]=ode45(@(t,y) -y,[0 0.5 1],1); disp(t')"),
 # --- control: display, operators, legacy forms, errors, interaction (added with the Java control/plot port)
 (S, '', 'G=ss([0 1;-2 -3],[0;1],[1 0],0)'), (S, '', 'G=ss(tf(1,[1 3 2]))'), (S, '', "G=tf(1,[1 -0.5],0.1)"), (S, '', "z=tf('z')"), (S, '', "s=tf('s'); G=1/(s+1)"),
 (S, '', 'damp(tf(1,[1 2 5]))'), (S, '', 'damp(tf(1,[1 3 2]))'), (S, '', '[wn,z]=damp(tf(4,[1 2 4])); fprintf("%.4f %.4f\\n", wn(1), z(1))'.replace('"', "'")),
 (S, '', "disp(class(tf(1,[1 1]))); disp(class(ss(1,1,1,0)))"), (S, '', 'G=tf(1,[1 1]); H=-G'), (S, '', 'G=tf(1,[1 1]); H=2*G'), (S, '', 'G=tf(1,[1 1]); H=G^2'),
 (S, '', 'G=tf(1,[1 1]); H=G/(G+1)'), (S, '', 'G=tf(1,[1 1]); H=G^-1'), (S, '', 'G=tf(1,[1 1]); H=G-G'), (S, '', 'G=tf([1 2],[1 3 2]); disp(tfdata(G,"v"))'.replace('"', "'")),
 (S, '', 'G=tf(1,[1 1]); [n,d]=tfdata(G); disp(n{1}); disp(d{1})'), (S, '', 'H=series(tf(1,[1 1]),tf(2,[1 2]))'), (S, '', 'H=parallel(tf(1,[1 1]),tf(2,[1 2]))'),
 (S, '', '[n,d]=series([1],[1 1],[2],[1 2]); disp(n); disp(d)'), (S, '', '[n,d]=feedback(1,[1 1],1,[1 2]); disp(n); disp(d)'), (S, '', '[n,d]=cloop([1],[1 1 0]); disp(n); disp(d)'),
 (S, '', 'H=feedback(tf(1,[1 1]),tf(1,[1 2]),1)'), (S, '', 'disp(zero(tf([1 2],[1 3 2]))); disp(pole(tf([1 2],[1 3 2])))'), (S, '', 'disp(evalfr(tf(1,[1 1]),1))'), (S, '', 'x=evalfr(tf(1,[1 1]),2i)'),
 (S, '', 'disp(dcgain(ss([0 1;-2 -3],[0;1],[1 0],0)))'), (S, '', '[n,d]=zp2tf([1],[-1 -2],3); disp(n); disp(d)'), (S, '', '[n,d]=zp2tf([],[-1+2i -1-2i],1); disp(n); disp(d)'),
 (S, '', 'disp(ctrb([0 1;-2 -3],[0;1])); disp(obsv([0 1;-2 -3],[1 0]))'), (S, '', 'K=acker([0 1;-2 -3],[0;1],[-4 -5]); disp(K)'), (S, '', 'K=acker([0 1 0;0 0 1;-6 -11 -6],[0;0;1],[-2 -3 -4]); fprintf("%.4f ", K); fprintf("\\n")'.replace('"', "'")),
 (S, '', 'disp(rlocfind(tf(1,[1 3 2 0]), -0.5+0.5i))'), (S, '', "[k,p]=rlocfind(tf([1 3],[1 2 5 0]), -0.5+0.8i); fprintf('%.4f %d\\n', k, numel(p))"),
 (S, '', "try, G=tf(1,[1 1],'InputDelay',1); catch e, disp(e.message); end"), (S, '', "G=tf(1,[1 1],'InputDelay',0,'Name','plant'); disp(dcgain(G))"),
 (S, '', "try, G=tf(1,[1 1],'Variable','p'); catch e, disp(e.message); end"), (S, '', "G=tf(1,[1 1],0.1,'Name','d'); disp(dcgain(G))"), (S, '', '[k,p]=rlocfind(tf(1,[1 2]), -3); disp(k); disp(p)'),
 (S, '', 'sys=ss([0 1;-2 -3],[0;1],[1 0],0); [y,t,x]=step(sys); fprintf("%d %d %d %.5f\\n", size(y,1)==size(t,1), size(x,2), size(y,2), y(end))'.replace('"', "'")),
 (S, '', 'G=tf(2,[1 2]); [y,t]=impulse(G,2); fprintf("%.4f %.4f\\n", t(end), y(1))'.replace('"', "'")), (S, '', 'G=tf(1,[1 1]); t=0:0.1:1; [y,t2,x]=lsim(G,ones(size(t)),t); fprintf("%.6f\\n", y(end))'.replace('"', "'")),
 (S, '', 'G=tf(1,[1 2 1]); [mag,ph,w]=bode(G,[0.1 1 10]); disp(size(mag)); fprintf("%.5f %.3f\\n", mag(2), ph(2))'),
 (S, '', 'G=tf(1,[1 2 1]); [re,im,w]=nyquist(G,[1 2]); fprintf("%.5f %.5f\\n", re(1), im(1))'), (S, '', 'G=tf(1,[1 3 2]); [p,z]=pzmap(G); disp(p); disp(size(z))'),
 (S, '', 'G=tf(1,[1 3 2 0]); [r,k]=rlocus(G,[0 1 2]); disp(size(r)); disp(k)'), (S, '', '[r,k]=rlocus(tf(1,[1 2 5])); disp(size(r,1)); disp(k(1))'),
 (S, '', 'G=tf(1,[1 1]); step(G); bode(G); nyquist(G); rlocus(G); pzmap(G); margin(tf(1,[1 3 2 0])); disp(1)'), (S, '', 'figure; plot([1 2 3]); disp(gcf)'),
 (S, '', 'h=figure(3); disp(h); h2=figure; disp(h2)'), (S, '', 'plot(1:3); close all; disp(1)'), (S, '', 'x=1:5; plot(x,x.^2,"r--"); hold on; plot(x,x); legend("a","b"); grid on; disp(1)'.replace('"', "'")),
 (S, '', "subplot(211); plot(1:3); subplot(212); plot(3:-1:1); title('t'); xlabel('x'); ylabel('y'); axis([0 4 0 4]); disp(1)"),
 (S, '', 'tf(1,[0 0])'), (S, '', 'step()'), (S, '', 'plot()'), (S, '', 'tf2ss([1 2 3],[1 1])'), (S, '', 'G=tf(1,[1 1]); G+[1 2]'), (S, '', 'G=tf(1,[1 1]); G<1'), (S, '', 'G=tf(1,[1 1]); ~G'),
 (S, '', 'plot([1 2 3],[1 2])'), (S, '', 'disp(polyder([3 2 1])); disp(polyder(5))'), (S, '', 'disp(polyint([3 2 1]))'), (S, '', 'x=[-1+2i -1-2i]; disp(size(x))'), (S, '', 'x=[2i -1]; disp(size(x))'), (S, '', 'z=[1+2i 3]\''), (S, '', "tf('a')"), (S, '', 'text(1,2)'), (S, '', 'legend'),
 (S, '', "opt=odeset('RelTol',1e-6,'AbsTol',1e-9); [t,y]=ode45(@(t,y) -y,[0 1],1,opt); fprintf('%d %.8f\\n', length(t), y(end))"),
 (S, '', "[t,y]=ode45('sq',[0 1],1)"), (S, '', "[t,y]=ode45(@(t,y) [y(2); 1-y(1)],[0 2],[0;0]); fprintf('%d %d %.5f\\n', size(y,1)==length(t), size(y,2), y(end,1))"),
 (S, '', "ode45(@(t,y) -y,[0 1],1); disp(1)"), (S, '', "[t,y]=ode45(@(t,y) y^2,[0 0.5],1); fprintf('%.4f\\n', y(end))"),

 # --- array, string, cell and workspace functions
 (S, '', 'x=reshape(1:6,2,3)'),
 (S, '', 'x=reshape(1:6,[],2)'),
 (S, '', 'x=repmat([1 2],2,3)'),
 (S, '', "c=repmat('ab',1,3)"),
 (S, '', '[X,Y]=meshgrid(1:3,1:2)'),
 (S, '', 'disp(trapz([0 1 4])); disp(trapz([0 2 4],[1 1 1]))'),
 (S, '', 'disp(interp1([1 2 3],[10 20 30],[1.5 2.5]))'),
 (S, '', 'x=diff([1 4 9 16],2)'),
 (S, '', 'disp(std([2 4 4 4 5 5 7 9])); disp(var([1 2 3 4]))'),
 (S, '', 'x=mat2str([1 2.5;3 4])'),
 (S, '', "disp(str2double('3.5e2')); disp(str2double('abc'))"),
 (S, '', "x=str2num('[1 2 3]*2')"),
 (S, '', "disp(strfind('abcabc','bc'))"),
 (S, '', "s=regexprep('abc123','(\\\\d+)','_$1')"),
 (S, '', 'disp(fliplr([1 2 3])); disp(flipud([1;2]))'),
 (S, '', 'x=tril([1 2;3 4])'),
 (S, '', "disp(isequal([1 2],[1 2])); disp(isequal('a','b'))"),
 (S, '', "s.a=1; s.b=2; s=rmfield(s,'a'); f=fieldnames(s); disp(f{1})"),
 (S, '', "a=1; b='xy'; c=[1 2;3 4]; who\nwhos"),
 (S, '', 'disp(dot([1 2 3],[4 5 6])); disp(cross([1 0 0],[0 1 0]))'),
 (S, '', 'disp(logspace(0,2,3))'),
 (S, '', "f=str2func('@(x) x+1'); disp(f(2)); disp(func2str(f))"),
 (S, '', 'disp(factorial([0 3 5])); disp(gamma(5))'),
 (S, '', 'c=num2cell([1 2]); disp(class(c))'),
 (S, '', 'x=horzcat([1 2],[3]); y=vertcat([1 2],[3 4]); z=cat(1,x,x)'),
 (S, '', "disp(isa(1,'numeric')); disp(asin(1)); disp(acos(1))"),
 (S, '', 'x=triu([1 2;3 4])'),
 # --- S5 oracle sync: lab-coverage functions (labscript/lab.py, NumPy/SciPy); bandwidth left out: engine value is grid-limited (see sessions/S5_REQUESTS.md)
 (S, '', '[u,i,j]=unique([3 1 1 2])'), (S, '', '[u,i,j]=unique([3;1;1;2]); disp(u'')'), (S, '', 'x=unique([5 5 4])'),
 (S, '', '[tf,loc]=ismember([1 5 2],[2 1 0])'), (S, '', 'x=ismember(3,[1 2 3])'),
 (S, '', 'x=cumtrapz([0 1 2],[0 1 4])'), (S, '', 'x=cumtrapz([1 2 3 4])'), (S, '', 'x=cumtrapz([1;2;3])'),
 (S, '', 'x=fzero(@(x) x^2-2,[0 2])'), (S, '', 'x=fzero(@(x) cos(x)-x,0.5)'), (S, '', 'x=fzero(@(x) x^3-8,[0 5])'),
 (S, '', '[n,d]=ord2(2,0.5)'), (S, '', '[n,d]=ord2(3,1); disp(d)'),
 (S, '', 'K=place([0 1;-2 -3],[0;1],[-4 -5])'), (S, '', 'K=acker([0 1;-2 -3],[0;1],[-4 -5])'),
 (S, '', 'K=lqr([0 1;-2 -3],[0;1],eye(2),1)'), (S, '', '[K,S,e]=lqr([0 1;-2 -3],[0;1],eye(2),1)'),
]

def main():
    out = []; bad = 0
    for mode, fnames, script in CASES:
        S_ = Session(mode == 'strict')
        names = [n for n in fnames.split(',') if n]
        for n in names: S_.set_file(n, FILES[n])
        o = S_.run(script)['out']
        if 'Internal error' in o: bad += 1; print('!! internal error in reference for:', script, '\n', o)
        out.append(f'@@CASE {mode}\n' + ''.join(f'@@FILE {n}\n{FILES[n]}\n@@ENDFILE\n' for n in names) + script + '\n@@OUT\n' + o + '\n@@END\n')
    dst = os.path.join(ROOT, 'engine', 'src', 'test', 'resources', 'goldens.txt')
    open(dst, 'w', encoding='utf-8', newline='\n').write(''.join(out))
    print(f'wrote {len(CASES)} cases -> {dst}  ({bad} internal errors)'); sys.exit(1 if bad else 0)
main()
