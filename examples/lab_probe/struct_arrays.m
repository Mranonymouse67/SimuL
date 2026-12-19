%%% struct array build and read
bus(1).V = 1.05; bus(1).name = 'slack';
bus(2).V = 1.0;  bus(2).name = 'pq';
bus(3).V = 0.98;
disp(size(bus)); disp(numel(bus));
v = [bus.V]
bus(2)
names = {bus.name}
bus
%%% grow with end+1 and struct()
s = struct('a', 1, 'b', 'x');
s(end+1) = struct('a', 2, 'b', 'y');
s(3).a = 9;
disp(size(s)); disp([s.a]);
t = struct('k', {10, 20, 30});
disp(size(t)); disp(t(2).k);
%%% loops, nested, delete
for i = 1:3
    bus2(i).P = i*10; bus2(i).data.x = i;
end
total = 0;
for i = 1:numel(bus2), total = total + bus2(i).P + bus2(i).data.x; end
disp(total)
bus2(2) = [];
disp(numel(bus2)); disp([bus2.P]);
disp(isstruct(bus2)); disp(isfield(bus2,'P')); disp(fieldnames(bus2));
bus2(1).P(3) = 5; disp(bus2(1).P);
%%% arrayfun and concat
q = struct('v', {1,2,3});
disp(arrayfun(@(e) e.v*2, q));
w = [q(1) q(3)]; disp([w.v]);
disp(isequal(q, q));
r = rmfield(q, 'v'); disp(size(r));
%%% errors
s1 = struct('a',1); s1(2) = struct('b',2);
