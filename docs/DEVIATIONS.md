# Known deviations from MATLAB R2010a

Rows tagged **[V]** are the engine's best guess; each is checked by the capture kit (`docs/CAPTURE_KIT.md`) and flips to verified or to a fix when real text arrives. Written by S5, 19 December 2026.

| # | Area | Engine now | Why / what R2010a probably does | Case names in `cases.txt` |
|---|---|---|---|---|
| D1 | `format long` | 16 significant digits: 15 decimals below 10, fewer above (`314.1592653589793`); e-format below 0.001 (`1.000000000000000e-05`); integers print whole up to 1e15. Was 15 decimals always, which printed 18 digits for 100*pi. | 15 vs 16 significant digits for values of 10 and above is unknown | `long_*` |
| D2 | `format short e / long e / short g / long g / bank` | accepted and ignored (output stays short) | not implemented; low priority per spec section 5 | `short_e long_e short_g long_g bank` |
| D3 | scalar short display | `1000.5` prints `1.0005e+03`, `100.5` prints `100.5000` (threshold 1e3, 3-digit-exponent question open) | oracle's guess | `scalar_*` |
| D4 | matrix scale factor / integer width | `1.0e+03 *`, width `max(digits,3)+3` | oracle's guess | `mat_*` |
| D5 | struct and cell display | scalar fields as `[1]`, matrices as `[1x3 double]` | R2010a may print `a: 1` and `[1 2 3]` for small values | `struct_*`, `cell_*` |
| D6 | `whos` | cell and struct show 0 bytes | R2010a reports real byte counts | `whos_*` |
| D7 | index errors | `x(5)`: `Index exceeds matrix dimensions.`; `x(0)` and `x(1.5)`: `Subscript indices must either be real positive integers or logicals.` | R2010a may use `Attempted to access x(0); index must be a positive integer or logical.` | `err_index_*` |
| D8 | `lasterr` | includes the `Error using ==> fn` line (S5 change) | believed R2010a behaviour | `err_*` |
| D9 | `version`, `ver`, `computer` | `7.10.0.499 (R2010a)`, MATLAB 7.10, Control System Toolbox 8.5, Simulink 7.5, `PCWIN` | from memory | header of capture |
| D10 | `diary` | writes the output text only (no echo of typed commands) | MATLAB also records typed commands | n/a |
| D11 | integer types, `single` | `int8` etc. display like doubles; `single` is undefined | real integer classes are a known gap | `int8_*`, `single_pi` |
| D12 | multi-row char arrays | `[a;b]`, `char(a,b)` and display now work (S6); `strcat`/`strvcat` of char matrices still not | partly [V] | `char_2row`, `s6_char_matrix_display`, `s6_char_multi_arg` |
| D13 | missing functions found by the kit | `lu`, `qr`, `realmin`, `xor` (`residue` exists since S1) | none is reachable from a syllabus experiment unless a lab script uses it | `residue_basic lu_basic qr_basic eps_realmax logical_ops` |
| D14 | printf exponent digits | 2-digit exponents (`1.000000e+00`) | Windows MATLAB of this era may print 3 digits | `fprintf_e*`, `fprintf_g` |
| D15 | warning layout | blank line, `Warning: ...` | per spec section 4 | `warn_*` |
| D16 | `conv`/`deconv` orientation and `'same'` | `conv` follows the longer input (tie: second); `deconv` returns rows; `conv(...,'same')` accepted | Octave rule; R2010a unknown | `s1_conv_*`, `s1_deconv_*` |
| D17 | `polyfit` `[p,S,mu]`, `polyval` delta | `mu` row, `S.R` diagonal negative, field order R, df, normr | from Octave and hand calculation | `s1_polyfit_*`, `s1_polyval_delta` |
| D18 | `residue` order | poles by descending magnitude, complex pair with positive imaginary part first | Octave's algorithm | `s1_residue_*` |
| D19 | `optimset`, `odeset`, `sol = ode45` display | `optimset` lists only the options set; `sol` has solver, x, y | R2010a layout unknown | `s1_optimset`, `s1_odeset`, `s1_ode45_sol` |
| D20 | solver defaults | `ode45` default step count, `quadl` count (Gauss-Legendre, not Gauss-Lobatto), `fzero` exit flags | R2010a numbers unknown | `s1_ode45_default_long`, `s1_quadl_long`, `s1_fzero_*` |
| D21 | `num2str` non-finite, complex, large; `unique` index orientation; `strtrim` of blanks; `int2str` ties; `ismember` index | S3's rules from the documented behaviour | R2010a unknown | `s3_*` |
| D22 | `damp` order and origin pole; `minreal` message; `margin` with infinite margin; Bode phase across undamped poles; static-gain `zpk`/`tf` display; `get` error wording | S2's decisions | R2010a unknown | `s2_*` |
| D23 | `bandwidth` is grid-limited (4.1100 vs exact 4.1125; 2.542372 vs 2.544039) | kept until R2010a's value is known | S4 C-9, S5 request | `s4_c1_bandwidth`, `s4_c9_bandwidth_long` |

## Files the specification refers to that are not in the project
`MAKE.md`, `FEATURE_MAP.md`, `TEXTBOOK_FINDINGS.md`. They are no longer treated as inputs; the spec amendments in section 13 stand on their own.
