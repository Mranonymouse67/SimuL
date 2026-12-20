# S5 findings

case | Octave | engine | oracle | R2010a known? | decision
---|---|---|---|---|---
format long, 100*pi | n/a (no Octave baseline for S5) | 314.159265358979326 (18 digits) | not covered | no, but 18 digits is impossible | fix to 16 significant digits, [V] D1
format long, 1e10 | n/a | 10000000000.000000000000000 | not covered | integer prints whole | fix
c(1,:) = {'a','b'} | n/a | each slot held the whole 1x2 cell | not covered | yes (language rule) | fix (`Ops.cellParenSet`)
lasterr after `[1 2;3 4]*[1 2 3]` | n/a | message only | n/a | believed to include `Error using ==> mtimes` | fix, [V] D8
bandwidth(tf(10,[1 3 10])) | n/a | 4.1100 | 4.1125 (exact root of w^4-11w^2-100=0) | exact value is mathematical | oracle right; engine is grid-limited: request to owner (S5_REQUESTS.md)
unique 3-output, ismember, cumtrapz, fzero, ord2, place, acker, lqr | n/a | matches | matches (17 goldens) | last-index rule for unique is R2010a documented behaviour | keep
format short e/long e/short g/long g/bank | n/a | ignored | n/a | layout unknown | [V] D2, capture request
struct display `a: [1]` | n/a | as shown | as shown | unknown | [V] D5

## Octave comparison of the functions S5 touched (`tools/check_octave.sh`, whole run: 358 ok, 96 FAIL, 314 MISSING, 187 ERROR, no regressions against `octave_pass`; same totals as before S5's engine edits)
Note: `check_octave.sh fn=NAME` prints REGRESSION for every other function because they were not run; only the full run counts.

case | Octave | engine | oracle (`lab.py`) | R2010a known? | decision
---|---|---|---|---|---
unique, vectors, 3 outputs (12 cases ok) | agrees | agrees | agrees | last index = R2010a rule | keep
unique `'rows'`, `[]`, NaN kept separate, cell strings (15 FAIL, 13 MISSING) | expects | not supported / NaNs merged | not supported | `'rows'` and NaN rule exist in R2010a; `'stable'`, `'legacy'` do not | fix later (Next 5); cases `unique_rows`, `unique_nan` in the kit
ismember vectors (10 ok) | agrees | agrees | agrees | | keep
ismember `'rows'`, cell strings (8 FAIL, 15 MISSING) | expects | not supported | not supported | `'rows'` exists in R2010a | fix later
ismember repeated value in S (#358 default vs 'legacy') | default: lowest index, 'legacy': highest | lowest | lowest | **unknown**: Octave says pre-R2013a MATLAB returned the highest | tried highest, it broke #280 and #290 (Octave's default), reverted; [V], kit case `ismember_dup` decides
cumtrapz vectors (5 ok) | agrees | agrees | agrees | | keep
cumtrapz matrix input, `cumtrapz(1,y)` scalar x (5 FAIL, 10 ERROR) | expects columnwise | vector only | vector only | columnwise is R2010a; scalar x is not | fix later; kit case `cumtrapz_matrix`
fzero (8 MISSING, 2 ERROR) | needs `optimset`, options | no `optimset` | no options | `optimset` exists in R2010a | missing function, not a fzero bug
place / lqr (pkgcontrol) | cases use `ss` objects and 3 outputs | numeric form only | numeric form only | | out of scope for the lab syllabus
