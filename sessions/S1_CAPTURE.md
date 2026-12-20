# S1 capture requests (run on the lab PC with MATLAB R2010a; photograph or `diary` the output)

Each item settles one `[V]` guess made in S1. Type the lines exactly. After the run, S5 turns the output into `captures.txt` cases.

**C1: conv orientation and shape argument**
```
size(conv([1;2],[1 3]))
size(conv([1;2;3],[1 1]))
size(conv([1 1],[1;2;3]))
size(conv(2,[1;1;1]))
size(conv([1 2 3],[4;5]))
conv(1:10,1:3,'same')
```
Engine now says: `1 3`, `4 1`, `4 1`, `3 1`, `1 4`, and accepts `'same'` (R2010a may print `??? Error using ==> conv  Too many input arguments.`).

**C2: deconv orientation**
```
[q,r]=deconv([2;5;7],[1 1])
[q,r]=deconv([2 5 7],[1;1])
```
Engine returns rows for both.

**C3: polyint**
```
polyint([3;2;1])
polyint([3 2 1],5)
```
Engine returns a row for both.

**C4: polyfit S and mu**
```
[p,S,mu]=polyfit(0:4,[1 3 2 5 4],2)
S.R
[p2,S2]=polyfit(0:4,[1 3 2 5 4],2); S2
```
Check: is `mu` a row or a column; the signs on the diagonal of `S.R` (engine: negative, -18.8149 for the unscaled fit); the field order of `S` (engine: R, df, normr).

**C5: polyval delta**
```
[p,S,mu]=polyfit(0:4,[1 3 2 5 4],2);
[y,d]=polyval(p,[0.5 2.5],S,mu)
```
Engine: `d = 1.5391 1.5468`.

**C6: residue ordering**
```
[r,p,k]=residue([1 0 0 2],[1 3 2])
[r,p,k]=residue(1,[1 4 5 2])
[r,p,k]=residue([1 2],[1 2 5])
[b,a]=residue([1;-1;1],[-2;-1;-1],[])
```
Engine: poles by descending magnitude (`-2, -1` first), complex pair with the positive imaginary part first, multiple poles `-1, -1` with residues `-1, 1`.

**C7: trapz forms**
```
trapz([1 2 3;4 5 6],2)
trapz(1,1:5)
cumtrapz(1,1:5)
```
Engine: the first works, the second and third give an error. Is a scalar X accepted as spacing in R2010a?

**C8/C9: option structures and solution structure** (display layout matters here)
```
o=optimset('TolX',1e-8)
od=odeset('RelTol',1e-4)
sol=ode45(@(t,y)-y,[0 1],1)
optimget(o,'tol')
```
Check: does `optimset` list every option field (engine: only the ones set), the field list and order of `odeset` (engine: AbsTol, BDF, Events, InitialStep, Jacobian, JConstant, JPattern, Mass, MassSingular, MaxOrder, MaxStep, MStateDependence, MvPattern, NonNegative, NormControl, OutputFcn, OutputSel, Refine, RelTol, Stats, Vectorized, InitialSlope), and the fields of `sol` (engine: solver, x, y).

**C10: fzero failures**
```
[x,f,flag]=fzero(@(x) x.^2+1,0)
fzero(@sin,[-2 1],optimset('MaxIter',1))
```
Engine: an error for the first. Does R2010a return an exit flag or error?

**C11: interp1 details**
```
interp1([1 2],[10 20],1.5,'nearest')
interp1([1 2 2 3],[1 2 3 4],2)
interp1(1:3,1:3,2,'previous')
interp1([1 2 3],[10 20 40],[0 4])
```
Engine: `20` (a tie goes up), `3`, an "Invalid method" error, `NaN NaN`.

**C12: default solver output (tier T2)**
```
format long
[t,y]=ode45(@(t,y)-y,[0 1],1); size(t), t(end), y(end)
[q,n]=quadl(@(x) exp(-x.^2),0,2); q, n
```
Needed to confirm the default tolerances and `Refine` behaviour and how many function evaluations `quadl` reports.
