%%% ps01_ybus
% ===================================================================
% PS 1  Formation of the bus admittance matrix from line data,
%       and the effect of a change in topology
% Line data: [from to R X B_total]  (per unit, B_total = line charging)
% ===================================================================
ld = [1 2 0.02 0.06 0.06;
      1 3 0.08 0.24 0.05;
      2 3 0.06 0.18 0.04;
      2 4 0.06 0.18 0.04;
      3 4 0.01 0.03 0.02];
nb = 4;
Y = zeros(nb, nb);
for k = 1:size(ld, 1)
  p = ld(k,1); q = ld(k,2);
  y = 1/(ld(k,3) + j*ld(k,4));
  Y(p,p) = Y(p,p) + y + j*ld(k,5)/2;
  Y(q,q) = Y(q,q) + y + j*ld(k,5)/2;
  Y(p,q) = Y(p,q) - y;
  Y(q,p) = Y(q,p) - y;
end
disp('Ybus ='); disp(Y);
fprintf('G (conductance) matrix:\n'); disp(real(Y));
fprintf('B (susceptance) matrix:\n'); disp(imag(Y));
fprintf('KEY ps1_Y11 %.8g %.8g\n', real(Y(1,1)), imag(Y(1,1)));
fprintf('KEY ps1_Y22 %.8g %.8g\n', real(Y(2,2)), imag(Y(2,2)));
fprintf('KEY ps1_Y34 %.8g %.8g\n', real(Y(3,4)), imag(Y(3,4)));
fprintf('KEY ps1_sumabs %.8g\n', sum(sum(abs(Y))));
% (ii) change in topology: outage of line 2-3
ld2 = ld([1 2 4 5], :);
Y2 = zeros(nb, nb);
for k = 1:size(ld2, 1)
  p = ld2(k,1); q = ld2(k,2); y = 1/(ld2(k,3) + j*ld2(k,4));
  Y2(p,p) = Y2(p,p) + y + j*ld2(k,5)/2; Y2(q,q) = Y2(q,q) + y + j*ld2(k,5)/2;
  Y2(p,q) = Y2(p,q) - y; Y2(q,p) = Y2(q,p) - y;
end
fprintf('After outage of line 2-3:  Y(2,2) = %.4f %+.4fj,  |Y(2,3)| = %g\n', real(Y2(2,2)), imag(Y2(2,2)), abs(Y2(2,3)));
fprintf('KEY ps1_out_Y22 %.8g %.8g\n', real(Y2(2,2)), imag(Y2(2,2)));
fprintf('KEY ps1_out_Y23 %.8g\n', abs(Y2(2,3)));
% same result by modifying Y directly (remove the line's contribution)
y23 = 1/(0.06 + j*0.18);
Y2b = Y; Y2b(2,2) = Y2b(2,2) - y23 - j*0.04/2; Y2b(3,3) = Y2b(3,3) - y23 - j*0.04/2;
Y2b(2,3) = Y2b(2,3) + y23; Y2b(3,2) = Y2b(3,2) + y23;
fprintf('direct modification agrees: max difference = %.2e\n', max(max(abs(Y2b - Y2))));
% adding a new line 1-4
y14 = 1/(0.05 + j*0.15); Y3 = Y;
Y3(1,1) = Y3(1,1) + y14 + j*0.02/2; Y3(4,4) = Y3(4,4) + y14 + j*0.02/2;
Y3(1,4) = Y3(1,4) - y14; Y3(4,1) = Y3(4,1) - y14;
fprintf('After adding line 1-4: Y(1,4) = %.4f %+.4fj,  Y(1,1) = %.4f %+.4fj\n', real(Y3(1,4)), imag(Y3(1,4)), real(Y3(1,1)), imag(Y3(1,1)));
fprintf('KEY ps1_new_Y14 %.8g %.8g\n', real(Y3(1,4)), imag(Y3(1,4)));
fprintf('KEY ps1_new_Y11 %.8g %.8g\n', real(Y3(1,1)), imag(Y3(1,1)));
