%%% L1 lqr 2-state
A=[0 1;-2 -3]; B=[0;1]; [K,P,E]=lqr(A,B,eye(2),1); fprintf('K %.8f %.8f\n',K); fprintf('P %.8f %.8f %.8f %.8f\n',P); fprintf('E %.8f %.8f\n',real(E));
%%% L2 lqr 3-state unstable plant, Q diag
A=[0 1 0;0 0 1;1 2 -1]; B=[0;0;1]; K=lqr(A,B,diag([10 1 1]),0.5); fprintf('K %.8f %.8f %.8f\n',K); fprintf('%.6f ',real(eig(A-B*K))); fprintf('\n');
%%% L3 sys form
sys=ss([0 1;-2 -3],[0;1],[1 0],0); K=lqr(sys,eye(2),1); fprintf('K %.8f %.8f\n',K);
