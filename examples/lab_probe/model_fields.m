%%% tf fields
G = tf([5 10],[1 2 3]);
n = G.num{1}
d = G.den{1}
G.Ts
class(G.num)
Gd = tf(1,[1 -0.5],0.1); Gd.Ts, Gd.Variable
%%% ss fields
S = ss([0 1;-2 -3],[0;1],[1 0],0);
S.a, S.b, S.c, S.d
A = S.a; disp(A(2,2));
%%% zpk fields
Z = zpk([-1],[-2 -3],4);
Z.k, Z.z{1}, Z.p{1}
%%% bad field
G.foo
