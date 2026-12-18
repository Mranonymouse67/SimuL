t = 0:0.05:10; zeta = [0.2 0.5 0.8]; wn = 1;
y = zeros(length(t), 3);
for n = 1:3
    num = wn^2; den = [1 2*zeta(n)*wn wn^2];
    [y(:,n), x, t] = step(num, den, t);
end
plot(t, y); grid on; title('Step response'); xlabel('t (s)'); ylabel('y');
text(2.5, 1.5, '\zeta=0.2'); text(4, 1.2, '\zeta=0.5'); text(6, 1.0, '\zeta=0.8');
[ymax, k] = max(y(:,1));
fprintf('Peak %.4f at t=%.2f\n', ymax, t(k));
