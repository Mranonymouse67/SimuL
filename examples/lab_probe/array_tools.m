%%% magic
disp(magic(3)); disp(magic(4)); disp(magic(6)); disp(magic(5));
for n=3:12, M=magic(n); s=sum(M); ok = all(s==s(1)) && all(sum(M,2)==s(1)) && trace(M)==s(1) && trace(fliplr(M))==s(1) && numel(unique(M(:)))==n*n; if n==2, ok=1; end; if ~ok, disp(['bad ' num2str(n)]); end; end
disp('done')
%%% cell2mat
c = {1 2; 3 4}; disp(cell2mat(c));
d = {[1 2], [3]; [4 5], [6]}; disp(cell2mat(d));
disp(cell2mat({'ab','cd'}));
%%% bsxfun
A = [1 2 3; 4 5 6]; m = mean(A);
disp(bsxfun(@minus, A, m));
disp(bsxfun(@times, [1;2], [10 20 30]));
disp(bsxfun(@max, A, [2;5]));
%%% bsxfun error
bsxfun(@plus, [1 2 3], [1 2]);
