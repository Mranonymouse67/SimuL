# S3 capture requests (type on the lab PC with R2010a, photograph the Command Window)

1. `num2str(pi), num2str(-0.5), num2str(123.456), num2str([1.5 2.5]), num2str([10 -5]), num2str([1 2;3 4])`
2. `num2str(pi, 8), num2str([pi exp(1)], 3), num2str(1.234+27.3i), num2str([1+2i 3-4i])`
3. `num2str([inf -inf]), num2str([1 NaN 3]), num2str(1e10), num2str(1e16), num2str(123456789.123)`
4. `x = strcat('a ', 'b'), size(x), y = strcat({'a '}, 'b'), size(strtrim('   '))`
5. `[u,i,j] = unique([3 1 3 2])` and `[u,i,j] = unique([3 1 3 2]')` (last occurrence? row or column i, j?)
6. `[u,i,j] = unique({'b','a','b'})`
7. `int2str(2.5), int2str(-2.5), int2str(0.5)`
8. `logspace(1,pi,3), logspace(0,1,1), logspace(0,1,4.9)`
9. `[tf,loc] = ismember([1 1],[5 1 1])` (lowest or highest index?)
