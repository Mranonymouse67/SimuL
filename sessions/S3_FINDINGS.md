# S3 findings (case | Octave | engine | oracle | R2010a known? | decision)

Oracle: the Python oracle has none of these helpers, so values were checked by hand (`extras_S3.txt`).

| case | Octave | engine (before) | R2010a known? | decision |
|---|---|---|---|---|
| num2str non-integer vector `[1.5 2.5]` | `1.5         2.5` | narrow spacing | formula `%{n+7+neg}.{n}g`, n=max(floor(log10 max)+5,5) | **fix** (PortArrays) |
| num2str integer vector, negatives `[10 -5]` | width floor(log10 max)+neg+3 | width = longest+2 | same formula | **fix** |
| num2str complex scalar `1.234+27.3i` | `1.234+27.3i` | wrong | complex form existed | **fix** |
| num2str `[inf -inf]`, `[inf NaN -inf]` | `Inf -Inf`, `Inf  NaN -Inf` | wrong | unknown | **fix**, tagged [V] (min width 5 when non-finite) |
| num2str complex matrix `[Inf+0i, 0-Infi]` (#233) | aligned columns | common width | unknown | **keep** [V] |
| num2str `[1,1.34;3,3.56],'%5.1f'` (#219) | 2-row char | ok in engine | n/a | engine fine; test builds it with `vertcat` of multi-row char (Ops, not owned) -> S3_REQUESTS |
| num2str 1e16 -> `1e+16`, 2^512, `[2.1 1e23 pi]` (#272-276, bug-number cases) | Octave-specific large-number rules | n/a | unknown | **keep** [V] |
| num2str `NA`, `flintmax` | Octave only | undefined | not in R2010a | **keep** undefined |
| int2str x.5 | rounds away from zero | same | R2010a `round` is away from zero | **keep** (capture still requested) |
| strtrim cell, char matrix | cell result / common blank columns | cell not handled | doc | **fix** |
| strtrim('  ') size | `''` | `''` (0x0) | unknown | **keep** 0x0 [V] |
| strcat char inputs | Octave keeps trailing blanks | removed | R2010a removes trailing whitespace of char args | **keep** (spec); cell inputs now fixed: result is a cell, nothing trimmed |
| unique default index | first (Octave 'legacy' = last) | last | R2010a last occurrence [V] | **keep** last |
| unique 'rows', cellstr, NaN not equal, empty | Octave | partly missing | n/a | **fix** |
| unique 'stable' | exists | ignored | not in R2010a | **fix**: error in strict mode, supported in Extended |
| unique 'legacy' | Octave | ignored | not in R2010a | accepted in Extended only (alias of last occurrence) |
| unique with sparse, single, uint8 `rows`, gallery | Octave | missing types | not needed | **keep** (types not supported) |
| ismember numbers/rows/cellstr, `loc` lowest index | Octave | numbers only | doc | **fix** (12 -> 32 ok) |
| circshift | missing | missing | existed | **fix** (0 -> 10 ok), vector shift and `dim` |
| repmat with `[]` count, matrix size args (#150-160) | Octave-only | error | not in R2010a | **keep** |
| repmat/fliplr/flipud on N-d (#194...) | N-d | unsupported | n/a | **keep** (no N-d arrays in this build) |
| logspace non-integer N, `pi` upper end | floors N; b==pi means pi | wrong | documented in R2010a | **fix** |
| logspace Inf cases (#119-139) | special-cased | NaN | unknown | **keep** [V] (R2010a linspace gives NaN) |
| meshgrid 3 outputs, `size_equal` | Octave | error | not in R2010a | **keep** |
| cell2mat of cells, mixed classes | allowed for cells | error | doc: cells allowed | **fix**; mixed classes still error |
| cell2mat `[]`, `cell(2,0)` | returns empty | ok | unknown | **keep** [V] |
| isequal | n/a | NaN not equal, many args ok | known | **keep**; remaining failures are N-d, multi-row vertcat, `single`, `sprand` |
