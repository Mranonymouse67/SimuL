# S6 findings: three-way triage (Octave expectation, engine, Python oracle)

Date: 20 December 2026. Source: `docs/OCTAVE_THREEWAY.md`. Order of truth: R2010a, then the oracle where R2010a is unknown, Octave last (`sessions/README.md`).
Decision key: **fix** (real bug or known R2010a behaviour), **keep** (engine is right for R2010a or out of scope), **[V]** (R2010a unknown; behaviour unchanged, capture requested in `tools/lab_capture/cases.txt`).

## Fixed
| Case(s) | What was wrong | Evidence |
|---|---|---|
| `rank(A, tol)` (`rank#157`) | the tolerance argument was ignored: the engine returned 3 for every `tol` | NumPy `matrix_rank` gives `[3 1 2 3]` for the four tolerances; pinned in `extras_S6.txt`; the oracle has the same bug (not fixed there) |
| multi-row char via `[a;b]` (num2str, strcat, strtrim, isequal, cell2mat cases) | `Ops.cat` refused multi-row char; once allowed, `Display` printed the matrix column-major (`acbd`) | MATLAB prints one row per line; width mismatch still raises "CAT arguments dimensions are not consistent." |
| `char(a, b, ...)` and `char(cellstr)` (`strtrim#88`) | only the first argument was used | rows padded with blanks to the widest, as in R2010a |
| `struct([])` (`isequal#399`, `#400`) | "Wrong number of arguments" | gives a 0x0 struct array |
| multi-row char inside a cell | would print the text flat | now `[2x2 char]` |

## Kept (engine right for R2010a, or outside the syllabus)
- `trace` of a non-square matrix (`trace#55-59`): Octave sums the diagonal, R2010a raises "Matrix must be square."
- `unique(...,'stable')` (`unique#331`, `#362`, `#383`, `#390`, `#397`): `'stable'` is believed to be newer than R2010a (R2012a). Index outputs as columns are also the newer MATLAB/Octave rule (see `[V]` below).
- `interp1` methods `previous`/`next`/`*previous`/`*next`: newer than R2010a.
- Complex input to `interp1`/`polyfit`, N-d arrays (`fliplr`, `flipud`, `repmat`, `isequal#353`, `cross#162`): parked list.
- `ode45`/`ode23` with `NonNegative`, `Events` fields in `sol`, `Refine`, complex y0: not used by any experiment (`ode45#481`, `#503`, `#553`).
- `fminbnd#347` (step function) and `roots#137` (leading coefficient 1e-200): numerical edge cases, no lab use.
- `impulse#99`: error 5.6e-16 against a 2*eps tolerance (rounding noise), `expm#155`: `expm(10)` is not bit-identical to `exp(10)`.
- `logspace` with Inf endpoints (5 cases): Octave-only edge.

## [V] (behaviour unchanged, capture requested)
| Case(s) | Question for R2010a | Capture case |
|---|---|---|
| `damp#203` | order of the output (Octave sorts by ascending Wn; the engine keeps root order). The values themselves already agree: the engine converts a discrete model with `log(p)/Ts` (356.5264, 193.4924, zeta 0.0774 / -0.4728). | existing `damp` cases (S2) |
| `strcat#134`, `#135`, `#153` | does a char argument lose its trailing blank when another argument is a cell? Engine keeps it; Octave trims it | `strcat_cell`, `s6_strcat_cell_char_blank` |
| `strcat#140`, `#144`, `#150` (now pass, S6b) | strcat of char matrices: implemented as Octave does (each row trimmed, joined, padded); blank rule unverified for R2010a | `s6_strcat_charmatrix` |
| `unique#344` etc. | orientation of the index outputs `i`, `j` for row and cell inputs (believed: R2010a keeps the input orientation for vectors; unverified) | S3 cases |
| `deconv#107-#145`, `num2str#233/#272/#274`, `fzero#553/#587`, `fminsearch#548`, `quadl#191`, `bode#252/#263` | already listed in `WHAT_LEFT.md` section 2 (deconv orientation, num2str of non-finite/huge, fzero exit flags and MaxIter, fminsearch iteration limits, quadl `fcnt`, Bode grid and phase unwrapping) | existing S1/S2/S3 cases |
| `cross#174` | `cross(x',y)` with mixed orientation (Octave warns and returns a row; the engine returns a column) | not requested: unlikely in a lab script |

## Correction recorded during triage
A first reading suggested `damp` ignored the sample time of a discrete model. It does not: `Lti.damp` already applies `log(p)/Ts`. Only the output order differs (see above).

## Not done (separate jobs)
- Python oracle sync (`WHAT_LEFT.md` section 3): the oracle still lacks `cell2mat`, the `rank` tolerance, multi-row char, `char(a,b)`, `struct([])` and the earlier list. `extras_S6.txt` holds these as NumPy-checked snapshots until then.
- Case files were regenerated with the current extractor. Only `fsolve`, `num2str` and `strcat` changed; case count 955 -> 950 (bug-id tags such as `assert <*36133> (...)` are now stripped, which unblocked cases).
