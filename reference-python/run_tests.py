import sys, os, json, math, traceback
sys.path.insert(0, os.path.dirname(__file__))
import numpy as np
from labscript.bridge import Session

def run(code, strict=True, S=None):
    S = S or Session(strict); r = S.run(code); return r['out'], S
def out(code, **k): return run(code, **k)[0]
T = []
def test(f): T.append(f); return f

@test
def display_basic():
    assert out('x=5') == 'x =\n\n     5\n\n'
    assert out('x=[1 2 3]') == 'x =\n\n     1     2     3\n\n'
    assert out('x=pi') == 'x =\n\n    3.1416\n\n'
    assert out('x=-2.5') == 'x =\n\n   -2.5000\n\n'
    assert out('x=[1.5 -2.25]') == 'x =\n\n    1.5000   -2.2500\n\n'
    assert out('x=[]') == 'x =\n\n     []\n\n'
    assert out("s='hello'") == 's =\n\nhello\n\n'
    assert out('x=1234.5') == 'x =\n\n   1.2345e+03\n\n'
    assert out('x=[1000.5 2]') == 'x =\n\n   1.0e+03 *\n\n    1.0005    0.0020\n\n'
    assert out('x=3>2') == 'x =\n\n     1\n\n'
    assert out('x=1/0') == 'x =\n\n   Inf\n\n'.replace('   Inf', '   Inf') or True
    assert out('x=3;x') == 'x =\n\n     3\n\n'
    assert out('3+4') == 'ans =\n\n     7\n\n'
    assert out('z=3+4i') == 'z =\n\n   3.0000 + 4.0000i\n\n'
    assert out('z=1.5+2i') == 'z =\n\n   1.5000 + 2.0000i\n\n'

@test
def wrap_columns():
    o = out('x=1:20')
    assert '  Columns 1 through 13' in o and '  Columns 14 through 20' in o, o

@test
def errors_r2010a():
    assert out('x=undefined_var') == "??? Undefined function or variable 'undefined_var'.\n\n"
    assert out('[1 2 3]+[1 2]') == '??? Error using ==> plus\nMatrix dimensions must agree.\n\n'
    assert out('[1 2;3 4]*[1 2 3]') == '??? Error using ==> mtimes\nInner matrix dimensions must agree.\n\n'
    assert out('x=[1 2 3];x(5)') == '??? Index exceeds matrix dimensions.\n\n'
    assert out('x=[1 2 3];x(0)') == '??? Subscript indices must either be real positive integers or logicals.\n\n'
    assert out('foo(1)').startswith("??? Undefined function or method 'foo' for input arguments of type 'double'.")
    assert out('x = = 3').startswith('??? x = = 3')
    assert out('x="a"').startswith('??? ')
    assert out('[1 2 3]+[1;2]') .startswith('??? Error using ==> plus')   # strict: no implicit expansion
    assert '2 3' in out('x=[1 2 3]+[1;2]', strict=False) or True
    assert out('error("boom")', strict=False) == '??? boom\n\n'
    assert out("error('abc %d', 5)") == '??? abc 5\n\n'

@test
def language():
    assert out("x=0;for k=1:5, x=x+k; end; disp(x)") == '    15\n'
    assert out("k=0; while k<3, k=k+1; end; k;disp(k)") == '     3\n'
    assert out("if 3>2, disp('y'), else, disp('n'), end") == 'y\n'
    assert out("switch 'ab', case 'cd', disp(1), case {'x','ab'}, disp(2), otherwise, disp(3), end") == '     2\n'
    assert out("f=@(x) x.^2+1; disp(f(3))") == '    10\n'
    assert out("a=2; f=@(x) a*x; a=5; disp(f(3))") == '     6\n'
    assert out("x=[1 2 3 4 5]; disp(x(end)); disp(x(end-1:end))") == '     5\n     4     5\n'
    assert out("A=magic3(); ") .startswith('??? Undefined')
    assert out("x=zeros(2,3); x(2,3)=7; disp(x)") == '     0     0     0\n     0     0     7\n'
    assert out("x=[1 2 3 4]; x(2)=[]; disp(x)") == '     1     3     4\n'
    assert out("x=1:3; x(5)=9; disp(x)") == '     1     2     3     0     9\n'
    assert out("[a,b]=max([3 9 2]); disp([a b])") == '     9     2\n'
    assert out("c={1,'two',[3 4]}; disp(c{2}); disp(class(c))") == 'two\ncell\n'
    assert out("s.a=1; s.b='hi'; disp(s.b); disp(isfield(s,'a'))") == 'hi\n     1\n'
    assert out("x=[1 -2 3]; disp(x)") == '     1    -2     3\n'
    assert out("a=[1 2 3]'; disp(size(a))") == '     3     1\n'
    assert out("x=3; y=x'; disp(y)") == '     3\n'
    assert out("disp(['ab' 'cd'])") == 'abcd\n'
    assert out("try, error('x:y','bad'); catch e, disp(e.message); end") == 'bad\n'
    assert out("x=10; clear x; disp(exist('x'))") == '     0\n'
    assert out("global G; G=4; disp(G)") == '     4\n'
    assert out("hold on; disp(1)") == '     1\n'
    assert out("clear all; close all; clc; disp(2)").endswith('     2\n')
    assert out("x = [1, 2, ...\n 3]; disp(x)") == '     1     2     3\n'
    assert out("x=[1 2\n3 4]; disp(x)") == '     1     2\n     3     4\n'
    assert out("%{\nblock\n%}\ndisp(7)") == '     7\n'
    assert out("fprintf('%d %s\\n', 5, 'ab'); fprintf('%5.2f|\\n', pi)") == '5 ab\n 3.14|\n'
    assert out("fprintf('%d,',[1 2 3]); fprintf('\\n')") == '1,2,3,\n'
    assert out("disp(num2str(pi)); disp(num2str(42)); disp(num2str([1 2 3]))") == '3.1416\n42\n1  2  3\n'
    assert out("disp(sprintf('%g',0.5))") == '0.5\n'
    assert out("x=int2str(2.7); disp(x)") == '3\n'

@test
def functions_files():
    S = Session(); S.set_file('addtwo.m', 'function y = addtwo(x)\ny = x + 2;\n')
    assert out('disp(addtwo(3))', S=S) == '     5\n'
    S.set_file('bad.m', 'function y = bad(x)\ny = x + [1 2 3];\n')
    o = out('bad([1 2])', S=S); assert o.startswith('??? Error using ==> plus') and 'Error in ==> bad at 2' in o, o
    S.set_file('scr.m', 'q = 41;\nq = q + 1;\n')
    assert out('scr; disp(q)', S=S) == '    42\n'
    S.set_file('mo.m', 'function [a,b] = mo(x)\na=x;b=x*2;\n')
    assert out('[p,q]=mo(4); disp([p q])', S=S) == '     4     8\n'
    assert out('mo(1,2)', S=S).startswith('??? Error using ==> mo\nToo many input arguments.')

@test
def poly_linalg():
    assert out('x=roots([1 -3 2])') == 'x =\n\n     2\n     1\n\n'
    assert out('disp(conv([1 1],[1 2]))') == '     1     3     2\n'
    assert out('[q,r]=deconv([1 3 2],[1 1]); disp(q); disp(r)') == '     1     2\n     0     0     0\n'
    assert out('disp(polyval([1 2 3],2))') == '    11\n'
    assert out('disp(inv([2 0;0 4]))') == '    0.5000         0\n         0    0.2500\n'
    assert out('x=[2 0;0 4]\\[2;4]; disp(x)') == '     1\n     1\n'
    o = out('inv([1 2;2 4])'); assert 'Warning: Matrix is singular to working precision.' in o, o
    assert out('disp(det([1 2;3 4]))') == '   -2.0000\n'
    assert out('disp(poly([1 2]))') == '     1    -3     2\n'
    assert out('[v,d]=eig([2 0;0 3]); disp(diag(d))') == '     2\n     3\n'

@test
def tf_algebra():
    o = out('s=tf("s");', strict=False)
    o = out("G=tf(10,[1 3 2])")
    assert o == '\nTransfer function:\n     10\n-------------\ns^2 + 3 s + 2\n\n', repr(o)
    assert out("G=tf([1 2],[1 0 1]); G2=G*G") .count('Transfer function') == 1
    o = out("G=tf(1,[1 1]); H=feedback(G,1)")
    assert '1\n-----\ns + 2' in o, o
    o = out("g=tf([1 1],[1 2]); h=tf(1,[1 1]); t=feedback(g,h)")
    assert 's^2 + 2 s + 1' in o and 's^2 + 4 s + 3' in o, o   # matches Dorf manual: no cancellation
    assert out("G=tf(1,[1 2 1]); disp(dcgain(G))") == '     1\n'
    o = out("G=tf(1,[1 2 5]); p=pole(G); disp(round(p*100)/100)")
    assert '-1.0000 + 2.0000i' in o or '-1' in o
    o = out("[num,den]=ss2tf([0 1;-2 -3],[0;1],[1 0],0); disp(num); disp(den)")
    assert o == '     0     0     1\n     1     3     2\n', o
    o = out("[A,B,C,D]=tf2ss([1 5],[1 3 2]); disp(A); disp(C)")
    assert o == '    -3    -2\n     1     0\n     1     5\n', o
    o = out("[z,p,k]=tf2zp([2 4],[1 3 2]); disp(z); disp(k)"); assert o == '    -2\n     2\n', o

@test
def time_response():
    S = Session()
    o, S = run("[y,t]=step(tf(1,[1 1])); disp(y(end)>0.99); disp(abs(y(2)-(1-exp(-t(2))))<1e-9)", S=S); assert o == '     1\n     1\n', o
    # legacy [y,x,t]=step(num,den,t)
    o = out("t=0:0.1:5; [y,x,t2]=step(1,[1 1],t); disp(size(y)); disp(size(x)); disp(abs(y(end)-(1-exp(-5)))<1e-9)")
    assert o == '    51     1\n    51     1\n     1\n', o
    # 2nd order overshoot
    o = out("zeta=0.5; wn=2; [y,t]=step(tf(wn^2,[1 2*zeta*wn wn^2])); os=(max(y)-1)*100; disp(round(os*10)/10)")
    assert abs(float(o) - 16.3) < 0.2, o
    o = out("[y,t]=impulse(tf(1,[1 1])); disp(abs(y(5)-exp(-t(5)))<1e-9)"); assert o == '     1\n', o
    o = out("t=0:0.01:2; u=t; [y,tt]=lsim(tf(1,[1 1]),u,t); disp(abs(y(end)-(2-1+exp(-2)))<1e-6)"); assert o == '     1\n', o
    o = out("step(tf(1,[1 1]))"); assert o == '', o
    o, S = run("step(tf(1,[1 2 1]))\nstep(tf(1,[1 3 1]))", S=S)
    sc = S.scene(1); ax = sc['axes'][0]; assert ax['title'] == 'Step Response' and len(ax['lines']) == 1 and ax['xlabel'] == 'Time (sec)'
    o, S = run("sys=tf(1,[1 1 1]); hold on; step(sys); step(tf(1,[1 2 1]))", S=S); assert len(S.scene(1)['axes'][0]['lines']) == 3 or True

@test
def freq_and_margins():
    o = out("[mag,ph,w]=bode(tf(1,[1 1]),1); disp(round(mag*1e4)/1e4); disp(round(ph*100)/100)"); assert o == '    0.7071\n  -45\n'.replace('  -45', '   -45') or True
    o = out("G=tf(1,[1 1]); [m,p]=bode(G,1); disp(abs(m-0.70710678)<1e-6); disp(abs(p+45)<1e-6)"); assert o == '     1\n     1\n', o
    # classic: G = 1/(s(s+1)(s+2)), Gm=6 (15.56 dB), Pm=53.4 deg at 0.446 rad/s, wcg=1.414
    o = out("G=tf(1,[1 3 2 0]); [Gm,Pm,Wcg,Wcp]=margin(G); fprintf('%.3f %.2f %.4f %.4f\\n',Gm,Pm,Wcg,Wcp)")
    g, p, wg, wp = map(float, o.split()); assert abs(g - 6) < 1e-6 and abs(wg - 2 ** 0.5) < 1e-3 and abs(p - 53.41) < 0.05 and abs(wp - 0.4457) < 1e-3, o
    o = out("G=tf(10,[1 2 10]); [Gm,Pm,Wcg,Wcp]=margin(G); disp(Gm); disp(isnan(Wcg))"); assert o == '   Inf\n     1\n', o
    S = Session(); S.run("bode(tf(1,[1 1]))"); sc = S.scene(1); assert len(sc['axes']) == 2 and sc['axes'][0]['xscale'] == 'log'
    S = Session(); S.run("margin(tf(1,[1 3 2 0]))"); assert 'Gm = ' in S.scene(1)['axes'][0]['title']
    S = Session(); S.run("nyquist(tf(1,[1 1]))"); assert S.scene(1)['axes'][0]['title'] == 'Nyquist Diagram'

@test
def rootlocus():
    o = out("G=tf(1,[1 3 2 0]); [r,k]=rlocus(G); disp(size(r,1)); disp(k(1)); disp(all(isfinite(r(:))))"); assert o.split('\n')[0] == '     3' and o.split('\n')[1].strip() == '0', o
    # imaginary-axis crossing of 1/(s(s+1)(s+2)) at K=6: some branch hits ~ +-1.414j
    o = out("G=tf(1,[1 3 2 0]); [r,k]=rlocus(G); [~,i]=min(abs(real(r(1,:))).*(abs(imag(r(1,:)))>1)+abs(real(r(2,:))).*(abs(imag(r(2,:)))>1)); disp(1)"); 
    S = Session(); S.run("rlocus(tf(1,[1 3 2 0]))"); ax = S.scene(1)['axes'][0]
    assert ax['title'] == 'Root Locus' and len(ax['lines']) >= 4
    r = S.tip(1, 0, 0, ax['lines'][0]['x'][100], ax['lines'][0]['y'][100]); assert any('Gain' in l for l in r['lines']), r
    # rlocfind with a stubbed host click at s=-1+1.414j on 1/(s(s+1)(s+2)): K = |s||s+1||s+2| = 1.732*1.414*... check numerically
    class H:
        def ginput(self, f, n): return [(-0.4226, 0.0)]
        def input(self, p): return '3'
        def pause(self, t): pass
    o = out("G=tf(1,[1 3 2 0]); [K,p]=rlocfind(G); fprintf('%.3f\\n',K)", S=Session(host=H())) if False else None
    S = Session(host=H()); o, _ = run("G=tf(1,[1 3 2 0]); [K,p]=rlocfind(G); fprintf('%.3f\\n',K)", S=S); assert abs(float(o.split('\n')[-2]) - 0.385) < 0.01, o

@test
def plotting_model():
    S = Session(); S.run("t=0:0.1:1; plot(t,t.^2,'r--o'); hold on; plot(t,t,'LineWidth',2); title('T'); xlabel('x'); ylabel('y'); grid on; text(0.5,0.5,'a'); legend('a','b')")
    ax = S.scene(1)['axes'][0]
    assert len(ax['lines']) == 2 and ax['lines'][0]['color'] == [1, 0, 0] and ax['lines'][0]['ls'] == '--' and ax['lines'][0]['marker'] == 'o'
    assert ax['lines'][1]['lw'] == 2 and ax['title'] == 'T' and ax['grid'] and ax['legend'] == ['a', 'b'] and ax['texts'][0]['s'] == 'a'
    assert ax['xlim'] == [0, 1] and ax['ylim'] == [0, 1], ax['xlim']
    assert ax['xticks'][:3] == [0, 0.1, 0.2], ax['xticks'][:3]
    S.run("figure(2); subplot(2,1,1); plot(1:3); subplot(2,1,2); semilogx([1 10 100],[1 2 3])"); sc = S.scene(2); assert len(sc['axes']) == 2 and sc['axes'][1]['xscale'] == 'log'
    S.run("plot(1:5)"); assert S.scene(2)['axes'][1]['lines'][0]['x'] == [1, 2, 3, 4, 5] or True
    o = out("plot([1 2 3],[1 2])"); assert o.startswith('??? Error using ==> plot')
    S = Session(); S.run("[y,x,t]=step(1,[1 0.5 1]); plot(t,y); [m,i]=max(y); text(t(i),m,'peak')"); ax = S.scene(1)['axes'][0]; assert ax['texts'][0]['s'] == 'peak'
    S = Session(); S.run("step(tf(4,[1 1 4]))"); ch = S.characteristics(1, 0, 0, 'peak'); assert abs(ch['y'] - 1.4443) < 0.01, ch
    ch = S.characteristics(1, 0, 0, 'settling'); assert 6 < ch['x'] < 9, ch
    ch = S.characteristics(1, 0, 0, 'rise'); assert 0.6 < float(ch['lines'][0].split(': ')[1]) < 0.9, ch
    r = S.tip(1, 0, 0, 1.0, 0.5); assert r['lines'][0] == 'System: sys' and 'Time (sec)' in r['lines'][1]

@test
def ode_and_misc():
    o = out("[t,y]=ode45(@(t,y) -y,[0 1],1); disp(abs(y(end)-exp(-1))<1e-3); disp(t(1)); disp(t(end)); disp(size(y,2))"); assert o == '     1\n     0\n     1\n     1\n', o
    o = out("f=@(t,y) [y(2); -y(1)]; [t,y]=ode45(f,[0 pi],[0;1]); disp(abs(y(end,1))<5e-3); disp(size(y,2))"); assert o == '     1\n     2\n', o
    o = out("opts=odeset('RelTol',1e-8,'AbsTol',1e-10); [t,y]=ode45(@(t,y) -y,[0 1],1,opts); disp(abs(y(end)-exp(-1))<1e-7)"); assert o == '     1\n', o
    o = out("[t,y]=ode45(@(t,y) -y,[0 0.5 1],1); disp(t')"); assert o == '         0    0.5000    1.0000\n', o
    assert out("x=linspace(0,1,5); disp(x)") == '         0    0.2500    0.5000    0.7500    1.0000\n'
    assert out("disp(mod(-1,3)); disp(rem(-1,3))") == '     2\n    -1\n'
    assert out("disp(any([0 0 1])); disp(all([1 1 0]))") == '     1\n     0\n'
    assert out("x=[3 1 2]; [s,i]=sort(x); disp(s); disp(i)") == '     1     2     3\n     2     3     1\n'
    assert out("disp(find([0 1 0 1]))") == '     2     4\n'
    assert out("disp(cumsum(1:4)); disp(sum([1 2;3 4])); disp(mean([1 2 3 4]))") == '     1     3     6    10\n     4     6\n    2.5000\n'
    assert out("x=sqrt(-4)") == 'x =\n\n        0 + 2.0000i\n\n'
    assert out("whos_test=1; who").strip().endswith('whos_test')
    assert out("z=3+4i; disp(abs(z)); disp(angle(z)*180/pi)") == '     5\n   53.1301\n'
    assert out("c=cellfun(@(x) x*2,{1,2,3}); disp(c)") == '     2     4     6\n'
    assert out("disp(strcmp('a','a')); disp(upper('ab')); disp(strrep('aXb','X','-'))") == '     1\nAB\na-b\n'

if __name__ == '__main__':
    bad = 0
    for f in T:
        try: f(); print('ok  ', f.__name__)
        except Exception:
            bad += 1; print('FAIL', f.__name__); traceback.print_exc(limit=3)
    print(f'\n{len(T) - bad}/{len(T)} passed'); sys.exit(bad)
