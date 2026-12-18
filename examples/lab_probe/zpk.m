%%% Z1 zpk display
C=zpk(-2,-6,1)
G=zpk([],[0 -2],4)
H=zpk([-1+2j -1-2j],[0 -3 -3],10)
%%% Z2 propagation
C=zpk(-2,-6,1); G=zpk([],[0 -2],4); L=C*G
T=feedback(L,1); disp(class(T)); disp(class(tf(1,[1 1]))); disp(class(C*tf(1,[1 1])))
%%% Z3 tf conversion + data
G=zpk([],[0 -2],4); t=tf(G); disp(class(t)); t
[z,p,k]=zpkdata(G); disp(z); disp(p'); disp(k)
%%% Z4 step/rlocus/margin accept zpk
G=zpk([],[0 -2 -4],1); [Gm,Pm]=margin(G); fprintf('%.4f\n',Gm); rlocus(G); step(feedback(6*G,1)); pole(G)
%%% Z5 unit gain and negative gain
G=zpk([-1],[-2 -3],1)
G2=zpk([],[-2],-5)
