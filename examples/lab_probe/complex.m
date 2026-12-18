%%% CX1
Y=[10-30j -5+15j 0; -5+15j 12.5-35j -7.5+20j; 0 -7.5+20j 7.5-20j]; Zb=inv(Y(2:3,2:3)); fprintf('%.10f %.10f\n',[real(Zb(:)) imag(Zb(:))]');
x=Y(2:3,2:3)\[1;2+1j]; fprintf('%.10f %.10f\n',[real(x) imag(x)]');
d=det(Y(2:3,2:3)); fprintf('%.10f %.10f\n',real(d),imag(d));
%%% CX2
z=0.05+0.4j; y=2.8e-6j; g=sqrt(z*y); l=300; fprintf('%.12g %.12g | %.12g %.12g\n',real(cosh(g*l)),imag(cosh(g*l)),real(sinh(g*l)),imag(sinh(g*l)));
w=1+2j; fprintf('%.12g %.12g | %.12g %.12g | %.12g %.12g | %.12g %.12g | %.12g %.12g\n',real(sin(w)),imag(sin(w)),real(cos(w)),imag(cos(w)),real(tan(w)),imag(tan(w)),real(tanh(w)),imag(tanh(w)),real(log(w)),imag(log(w)));
%%% CX3
v=[1+2j 3-1j 2]; s=sum(v); p=prod(v); m=mean(v); c=cumsum(v); q=cumprod(v);
fprintf('%g %g | %g %g | %g %g\n',real(s),imag(s),real(p),imag(p),real(m),imag(m)); disp(c); disp(q); disp(norm(v)); disp(any(v)); disp(all([0 1j]))
%%% CX4
a=complex(1,0); disp(isreal(a)); b=complex([1 2],[0 0]); disp(b); disp(complex(3,4))
%%% CX5
Y=[2+1j 1; 1 3-1j]; disp(Y'); disp(Y.'); disp(det(Y)); disp(sum(Y)); disp(sum(Y,2)); disp(diag(Y)')
%%% CX6 singular complex
inv([1+1j 2+2j; 1+1j 2+2j])
%%% CX7 old failing scripts: M1 M2 M3
Y=[2+1j 1; 1 3-1j]; b=[1;2]; x=Y\b
