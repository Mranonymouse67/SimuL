# Octave comparison baseline (20 December 2026, after S6)

How it was made: `tools/octave_extract.py` turned the `%!assert` / `%!test` blocks of GNU Octave and the Octave Control Package into engine test cases
(`engine/src/test/resources/octave/` and `pkgcontrol/`, 950 cases, only for the functions listed in `tools/octave_functions.txt`).
`tools/check_octave.sh` runs them through the Java engine. Octave's `%!error`, `%!warning`, `%!demo` and `%!testif` blocks are not used (Octave's error wording is not R2010a's).

Result meanings: **ok** the engine agrees with Octave; **FAIL** an assert failed (the engine returns a different answer or shape); **MISSING** the case needs a function or syntax the engine lacks;
**ERROR** the engine raised some other error. A FAIL is a question, not automatically a bug: Octave is not R2010a (see `sessions/README.md`, rule 1).

```
function                      ok  FAIL MISSING ERROR CRASH TIMEOUT
octave/cell2mat                8     0       3     1     0       0
octave/circshift              10     0       0     0     0       0
octave/conv                   17     0       0     0     0       0
octave/cross                   2     1       0     3     0       0
octave/cumtrapz               14     0       0     6     0       0
octave/deconv                  5     5       0     0     0       0
octave/expm                    2     1       4     0     0       0
octave/fliplr                  4     0       0     3     0       0
octave/flipud                  4     0       0     3     0       0
octave/fminbnd                 5     1       0     0     0       0
octave/fminsearch              2     1       2     2     0       0
octave/fsolve                  0     0       8     0     0       0
octave/fzero                   5     2       0     3     0       0
octave/int2str                 6     0       0     0     0       0
octave/interp1               121     0      13    72     0       0
octave/interp2                 0     0      18    12     0       0
octave/isequal                74     1      38     0     0       0
octave/ismember               33     0       0     1     0       0
octave/logspace                1     5       0     0     0       0
octave/magic                   5     0       0     0     0       0
octave/meshgrid                0     0       3     1     0       0
octave/null                    0     0       4     0     0       0
octave/num2str                24     3       5     2     0       0
octave/ode23                  23     4       2     2     0       0
octave/ode45                  25     5       2     2     0       0
octave/poly                    5     0       0     0     0       0
octave/polyder                 2     0       0     0     0       0
octave/polyfit                 4     0       1     6     0       0
octave/polyint                 2     0       0     0     0       0
octave/polyval                 8     0       6     0     0       0
octave/quadl                   2     1       2     0     0       0
octave/rank                    9     0       0     0     0       0
octave/repmat                 24     4       0    16     0       0
octave/residue                 6     0       2     0     0       0
octave/roots                   5     1       0     1     0       0
octave/strcat                 12     7       0     0     0       0
octave/strtrim                 5     0       0     1     0       0
octave/trace                   2     0       0     4     0       0
octave/trapz                  14     0       0     5     0       0
octave/unique                 26     6       7     1     0       0
pkgcontrol/bode                2     2       1     0     0       0
pkgcontrol/c2d                 0     0       3     7     0       0
pkgcontrol/connect             0     0       4     0     0       0
pkgcontrol/ctrb                1     0       0     0     0       0
pkgcontrol/d2c                 0     0       0     3     0       0
pkgcontrol/damp                1     1       0     1     0       0
pkgcontrol/dcgain              5     0       0     0     0       0
pkgcontrol/feedback            4     0       0     1     0       0
pkgcontrol/impulse             1     1       1     0     0       0
pkgcontrol/initial             0     0       0     2     0       0
pkgcontrol/lqr                 1     0       0     0     0       0
pkgcontrol/lsim                0     0       0     1     0       0
pkgcontrol/margin              0     0       2     0     0       0
pkgcontrol/minreal             8     0       7     0     0       0
pkgcontrol/nyquist             1     0       0     0     0       0
pkgcontrol/obsv                1     0       0     0     0       0
pkgcontrol/pade                0     0       2     0     0       0
pkgcontrol/place               2     0       0     2     0       0
pkgcontrol/pole                0     0       4     1     0       0
pkgcontrol/pzmap               2     0       0     0     0       0
pkgcontrol/rlocus              0     0       0     1     0       0
pkgcontrol/ss                  0     0       0     1     0       0
pkgcontrol/ssdata              0     0       0     1     0       0
pkgcontrol/zero                6     0      10    11     0       0
pkgcontrol/zpk                 7     0       1     5     0       0
pkgcontrol/zpkdata             0     0       0     1     0       0
TOTAL                        558    52     155   185     0       0
```


Names that block the most cases (count of cases): fpol(47) sprand(36) NA(21) dss(20) optimset(20) interp2(17) ismember(15) ppval(14) c2d(13) single(12) inv(11) minreal(9) circshift(8) residue(8) fsolve(6) unique(6) fref(5) Boeing707(4) sparse(4) zpk(4) mat2cell(3) rows(3) size_equal(3) __sl_mb05nd__(2) e(2) evalc(2) fail(2) flintmax(2) full(2) get(2) pade(2) __sl_ab04md__(1) __sl_tb01pd__(1) a(1) ctranspose(1) gallery(1) null(1) ssdata(1)

How to read it: `fpol`, `sprand`, `sparse`, `single`, `NA`, `gallery`, `optimset`, `dss`, `__sl_*` are Octave-only or toolbox-only and mostly not needed. `inv`/`minreal`/`zpk`/`get` on models,
`ismember`, `circshift`, `residue`, `interp2`, `unique`, `c2d` and `pade` are real R2010a functions or model operations and are triaged in `sessions/`.
`tools/check_octave.sh` exits 1 if a case that passed at this baseline stops passing (`engine/src/test/resources/octave_pass/`).

Not compared: `stepinfo`, `series`, `parallel`, `step`, `tf`, `tfdata`, `append` have no testable asserts in the Control Package; `step` and plotting functions have only demos.

## After merging S1 to S5 and the rlocus fix
Run on the merged tree (`tools/check_octave.sh`, no regressions against `octave_pass/`). Whole project: 358 ok -> **539 ok** (superseded by the S6 numbers at the end of this file) (FAIL 48, MISSING 155, ERROR 208; 950 cases, S1 regenerated the case files for its 24 functions with the improved extractor, so the case count moved from 955).
Almost everything left is Octave-only behaviour, N-d arrays, multi-row char arrays or functions outside the syllabus (see the per-session `*_FINDINGS.md`).


History: 358 ok at the start, 539 after the five parallel sessions (19 December), **561 ok** after S6 (regenerated case files, multi-row char arrays, `strvcat`, `strcat` of char matrices, `rank` tolerance, `char(a,b,...)`, `struct([])`).
Three-way table (Octave expectation, engine, Python oracle): `docs/OCTAVE_THREEWAY.md` (`python3 tools/octave_oracle_compare.py --out docs/OCTAVE_THREEWAY.md`).
