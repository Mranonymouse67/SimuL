# Octave three-way compare (20 December 2026)

Each Octave-derived case is run through the Java engine and the Python oracle (`reference-python`); Octave's own expectation is the `assert` inside the case.
Regenerate with `python3 tools/octave_oracle_compare.py --out docs/OCTAVE_THREEWAY.md` (takes about a minute; needs Java for the engine column).
Read the first table as: rows = engine verdict, columns = oracle verdict. Only cases where at least one of them is not ok are listed below it.

What it shows:
- **No engine FAIL is an oracle pass.** Where the engine disagrees with Octave, the oracle never agrees with Octave either, so none of the 52 FAILs is a regression against the oracle.
- Most "engine ERROR, oracle ok" rows are N-d arrays (the oracle sits on NumPy), complex `interp1`/`polyfit`, and `interp1` methods `previous`/`next` (newer than R2010a). None is in the syllabus.
- "Engine ok, oracle MISSING or FAIL" rows are the known oracle drift (`WHAT_LEFT.md` section 3), not engine problems.

| engine \ oracle | ok | FAIL | MISSING | ERROR | CRASH/TIMEOUT |
|---|---|---|---|---|---|
| ok | 326 | 63 | 125 | 44 | 0 |
| FAIL | 0 | 32 | 12 | 8 | 0 |
| MISSING | 0 | 0 | 155 | 0 | 0 |
| ERROR | 58 | 24 | 49 | 54 | 0 |

| case | engine | oracle |
|---|---|---|
| octave/cell2mat#100 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#101 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#102 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#103 | ERROR ??? N-dimensional arrays are not supported in this build. | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#110 | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ |
| octave/cell2mat#114 | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ |
| octave/cell2mat#118 | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ | MISSING ??? Undefined function or method 'mat2cell' for input arguments of typ |
| octave/cell2mat#123 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#124 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#125 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#126 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/cell2mat#130 | ok  | MISSING ??? Undefined function or method 'cell2mat' for input arguments of typ |
| octave/circshift#137 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#138 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#139 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#140 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#142 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#143 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#145 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#146 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#148 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/circshift#149 | ok  | MISSING ??? Undefined function or method 'circshift' for input arguments of ty |
| octave/conv#84 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/conv#108 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/conv#109 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/conv#124 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/conv#125 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/conv#127 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/conv#128 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cross#155 | ERROR ??? Error using ==> cross / A and B must be 3-element vectors. | ERROR ??? Internal error: ValueError: Both input arrays must be (arrays of)  |
| octave/cross#162 | ERROR ??? Error using ==> cat / N-dimensional arrays are not supported in th | ERROR ??? Internal error: ValueError: Both input arrays must be (arrays of)  |
| octave/cross#174 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cross#207 | ERROR ??? Error using ==> cat / N-dimensional arrays are not supported in th | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c |
| octave/cumtrapz#128 | ERROR ??? Error using ==> cumtrapz / LENGTH(X) must equal the length of the  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#129 | ERROR ??? Error using ==> cumtrapz / LENGTH(X) must equal the length of the  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#132 | ERROR ??? Error using ==> cumtrapz / LENGTH(X) must equal the length of the  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#134 | ok  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#135 | ok  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#136 | ok  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#143 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cumtrapz#144 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cumtrapz#145 | ok  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#146 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cumtrapz#147 | ok  | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#148 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/cumtrapz#156 | ERROR ??? Error using ==> cumtrapz / DIM must be 1 or 2 in this build. | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#157 | ERROR ??? Error using ==> cumtrapz / DIM must be 1 or 2 in this build. | ERROR ??? Error using ==> cumtrapz / Length of X must match the size of Y. |
| octave/cumtrapz#158 | ERROR ??? Error using ==> cumtrapz / DIM must be 1 or 2 in this build. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/deconv#107 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/deconv#112 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/deconv#117 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/deconv#131 | FAIL ??? ASSERT: value mismatch (max error 2.24057e-15) / Error in ==> asse | FAIL ??? ASSERT: value mismatch (max error 2.24057e-15) / Error in ==> asse |
| octave/deconv#145 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/expm#151 | MISSING ??? Undefined function or variable 'e'. | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#152 | MISSING ??? Undefined function or variable 'e'. | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#154 | ok  | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#155 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#156 | MISSING ??? Undefined function or method 'full' for input arguments of type 'd | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#157 | MISSING ??? Undefined function or method 'full' for input arguments of type 'd | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/expm#158 | ok  | MISSING ??? Undefined function or method 'expm' for input arguments of type 'd |
| octave/fliplr#61 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/fliplr#69 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/fliplr#77 | ERROR ??? N-dimensional arrays are not supported in this build. | ERROR ??? Subscripted assignment dimension mismatch. / |
| octave/flipud#60 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/flipud#68 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/flipud#76 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/fminbnd#343 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminbnd#344 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminbnd#345 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminbnd#346 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminbnd#347 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminbnd#348 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminsearch#543 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminsearch#548 | FAIL ??? ASSERT: value mismatch (max error 0.225) / Error in ==> assert at  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminsearch#554 | ERROR ??? Error using ==> fminsearch / Not enough input arguments. | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminsearch#565 | ok  | MISSING ??? Undefined function or method 'fminsearch' for input arguments of t |
| octave/fminsearch#570 | ERROR ??? Too many output arguments. | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fminsearch#596 | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c |
| octave/fminsearch#603 | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c |
| octave/fsolve#594 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fsolve#615 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fsolve#634 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fsolve#653 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fsolve#664 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fsolve#684 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fsolve#693 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fsolve#704 | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  | MISSING ??? Undefined function or method 'fsolve' for input arguments of type  |
| octave/fzero#539 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#540 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#542 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#543 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#548 | ok  | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#553 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#572 | ERROR ??? Too many output arguments. | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#580 | ERROR ??? Too many output arguments. | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#587 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/fzero#592 | ERROR ??? Error using ==> fzero / Function values at the starting point's se | MISSING ??? Undefined function or method 'optimset' for input arguments of typ |
| octave/int2str#109 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/int2str#110 | ok  | ERROR ??? Internal error: ValueError: max() iterable argument is empty / |
| octave/interp1#505 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#512 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#514 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#519 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#525 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#532 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#534 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#539 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#541 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#548 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#549 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#550 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#551 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#552 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#553 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#554 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#555 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#557 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#564 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#567 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | ok  |
| octave/interp1#570 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#571 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#572 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#573 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#574 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#575 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#576 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | ok  |
| octave/interp1#577 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#579 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#584 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#586 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#593 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#594 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#595 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#596 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#597 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#598 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#599 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#600 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#602 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#607 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#610 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | ok  |
| octave/interp1#613 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#614 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#615 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#616 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#617 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#618 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#619 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | ok  |
| octave/interp1#620 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#622 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#627 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#629 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#636 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#643 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#645 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#650 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#656 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#663 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#665 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#670 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#672 | ok  | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#681 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#688 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#690 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#695 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#701 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#708 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#710 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#715 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#717 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#724 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#731 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#733 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#738 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#744 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#751 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#753 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#758 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#760 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#767 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#774 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#776 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#781 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#787 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#794 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/interp1#796 | ERROR ??? Error using ==> interp1 / Complex input to 'interp1' is not suppor | ok  |
| octave/interp1#801 | ERROR ??? Error using ==> interp1 / Invalid method 'pp'. | MISSING ??? Undefined function or method 'ppval' for input arguments of type ' |
| octave/interp1#803 | ok  | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#810 | ok  | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#811 | ok  | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#812 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#813 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#814 | ok  | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#815 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#819 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#820 | ERROR ??? Error using ==> interp1 / Invalid method 'previous'. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#821 | ERROR ??? Error using ==> interp1 / Invalid method 'next'. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#827 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#828 | ERROR ??? Error using ==> interp1 / Invalid method '*previous'. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#829 | ERROR ??? Error using ==> interp1 / Invalid method '*next'. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/interp1#830 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#837 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp1#838 | ok  | ERROR ??? Internal error: IndexError: list index out of range / |
| octave/interp1#841 | ERROR ??? Error using ==> interp1 / Invalid method 'right'. | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp1#842 | ERROR ??? Error using ==> interp1 / Invalid method 'left'. | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/interp2#576 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/interp2#643 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#648 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#672 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#684 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#695 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#699 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#703 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#719 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#726 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#731 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#732 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#735 | ERROR ???  /     / | ERROR ???  /     / |
| octave/interp2#742 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#743 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#744 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#745 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#746 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#747 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#749 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#751 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#753 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#755 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#756 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#757 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#758 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#759 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#760 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#761 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/interp2#762 | MISSING ??? Undefined function or method 'interp2' for input arguments of type | MISSING ??? Undefined function or method 'interp2' for input arguments of type |
| octave/isequal#353 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/isequal#367 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/isequal#368 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/isequal#370 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/isequal#371 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/isequal#377 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/isequal#387 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/isequal#437 | ok  | ERROR ??? Struct/cell array element chains are not supported in this build.  |
| octave/isequal#459 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/isequal#512 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#513 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#514 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#515 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#516 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#517 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#518 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#519 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#520 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#521 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#522 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#523 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#524 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#525 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#526 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#527 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#528 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#529 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#530 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#531 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#532 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#533 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#534 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#535 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#538 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#539 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#540 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#541 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#542 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#543 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#544 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#545 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#546 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#547 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#551 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/isequal#552 | MISSING ??? Undefined function or method 'sprand' for input arguments of type  | MISSING ??? Undefined function or method 'sprand' for input arguments of type  |
| octave/ismember#222 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#223 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#225 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#227 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#237 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#238 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#239 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#240 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#241 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#242 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#255 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#260 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#265 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#270 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#295 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/ismember#300 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/ismember#305 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/ismember#310 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/ismember#317 | ok  | MISSING ??? Undefined function or method 'ismember' for input arguments of typ |
| octave/ismember#320 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/ismember#324 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/ismember#358 | ERROR ??? Error using ==> ismember / Unknown flag. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/logspace#100 | ok  | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 |
| octave/logspace#119 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/logspace#120 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/logspace#137 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/logspace#138 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/logspace#139 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 | FAIL ??? ASSERT: NaN mismatch / Error in ==> assert at 25 |
| octave/magic#89 | ok  | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/magic#98 | ok  | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/magic#103 | ok  | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/magic#104 | ok  | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/magic#105 | ok  | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/meshgrid#104 | ERROR ??? Too many output arguments. | ERROR ??? Too many output arguments. / |
| octave/meshgrid#115 | MISSING ??? Undefined function or method 'size_equal' for input arguments of t | MISSING ??? Undefined function or method 'size_equal' for input arguments of t |
| octave/meshgrid#125 | MISSING ??? Undefined function or method 'size_equal' for input arguments of t | MISSING ??? Undefined function or method 'size_equal' for input arguments of t |
| octave/meshgrid#135 | MISSING ??? Undefined function or method 'size_equal' for input arguments of t | MISSING ??? Undefined function or method 'size_equal' for input arguments of t |
| octave/null#82 | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c |
| octave/null#100 | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c |
| octave/null#110 | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c | MISSING ??? Undefined function or method 'rows' for input arguments of type 'c |
| octave/null#122 | MISSING ??? Undefined function or method 'null' for input arguments of type 'd | MISSING ??? Undefined function or method 'null' for input arguments of type 'd |
| octave/num2str#219 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/num2str#220 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#227 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#228 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#230 | ok  | ERROR ??? Internal error: OverflowError: cannot convert float infinity to in |
| octave/num2str#231 | ok  | ERROR ??? Internal error: OverflowError: cannot convert float infinity to in |
| octave/num2str#232 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#233 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | MISSING ??? Undefined function or method 'complex' for input arguments of type |
| octave/num2str#234 | ok  | MISSING ??? Undefined function or method 'complex' for input arguments of type |
| octave/num2str#235 | ok  | MISSING ??? Undefined function or method 'complex' for input arguments of type |
| octave/num2str#236 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#237 | ok  | MISSING ??? Undefined function or method 'complex' for input arguments of type |
| octave/num2str#238 | ok  | MISSING ??? Undefined function or method 'complex' for input arguments of type |
| octave/num2str#239 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/num2str#240 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/num2str#241 | MISSING ??? Undefined function or variable 'NA'. | MISSING ??? Undefined function or variable 'NA'. / |
| octave/num2str#242 | MISSING ??? Undefined function or variable 'flintmax'. | MISSING ??? Undefined function or variable 'flintmax'. / |
| octave/num2str#243 | MISSING ??? Undefined function or variable 'flintmax'. | MISSING ??? Undefined function or variable 'flintmax'. / |
| octave/num2str#251 | ERROR ??? Error using ==> cat / N-dimensional arrays are not supported in th | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/num2str#259 | ERROR ??? Error using ==> cat / N-dimensional arrays are not supported in th | MISSING ??? Undefined function or method 'magic' for input arguments of type ' |
| octave/num2str#272 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#274 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/num2str#276 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/ode23#398 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#401 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#409 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#413 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#416 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#420 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#424 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#428 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#432 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#436 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#440 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#444 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#448 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#454 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#458 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#462 | FAIL ??? ASSERT: value mismatch (max error 1.34925e-06) / Error in ==> asse | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#466 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#470 | FAIL ??? ASSERT: value mismatch (max error 1.83265) / Error in ==> assert a | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#474 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#478 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#482 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#486 | MISSING ??? Undefined function or method 'evalc' for input arguments of type ' | MISSING ??? Undefined function or method 'evalc' for input arguments of type ' |
| octave/ode23#492 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#499 | ERROR ??? Reference to non-existent field 'ie'. | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#504 | ERROR ??? Too many output arguments. | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#508 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#512 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#516 | MISSING ??? Undefined function or method 'sparse' for input arguments of type  | MISSING ??? Undefined function or method 'sparse' for input arguments of type  |
| octave/ode23#520 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#524 | ok  | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode23#541 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | MISSING ??? Undefined function or method 'ode23' for input arguments of type ' |
| octave/ode45#403 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#433 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#441 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#445 | FAIL ??? ASSERT: value mismatch (max error 0.0119059) / Error in ==> assert | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#449 | FAIL ??? ASSERT: value mismatch (max error 0.0119059) / Error in ==> assert | FAIL ??? ASSERT: value mismatch (max error 0.0119059) / Error in ==> assert |
| octave/ode45#455 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#459 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#463 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#469 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#473 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#477 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#481 | FAIL ??? ASSERT: value mismatch (max error 1.83302) / Error in ==> assert a | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#497 | MISSING ??? Undefined function or method 'evalc' for input arguments of type ' | MISSING ??? Undefined function or method 'evalc' for input arguments of type ' |
| octave/ode45#503 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 |
| octave/ode45#510 | ERROR ??? Reference to non-existent field 'ie'. | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#515 | ERROR ??? Too many output arguments. | ERROR ??? Too many output arguments. / |
| octave/ode45#520 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#524 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#528 | MISSING ??? Undefined function or method 'sparse' for input arguments of type  | MISSING ??? Undefined function or method 'sparse' for input arguments of type  |
| octave/ode45#532 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#536 | ok  | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/ode45#553 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | ERROR ??? Attempt to reference field of non-structure array. / |
| octave/polyfit#233 | ERROR ??? Error using ==> polyfit / N must be a non-negative integer. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/polyfit#234 | ok  | FAIL ??? ASSERT: value mismatch (max error 4.88498e-15) / Error in ==> asse |
| octave/polyfit#235 | ERROR ??? Error using ==> polyfit / N must be a non-negative integer. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/polyfit#238 | ERROR ??? Error using ==> polyfit / N must be a non-negative integer. | ERROR ??? Too many output arguments. / |
| octave/polyfit#250 | ok  | ERROR ??? Too many output arguments. / |
| octave/polyfit#261 | ERROR ??? Reference to non-existent field 'yf'. | ERROR ??? Too many output arguments. / |
| octave/polyfit#276 | ERROR ??? Error using ==> polyfit / Complex input to 'polyfit' is not suppor | ok  |
| octave/polyfit#293 | ERROR ??? Reference to non-existent field 'yf'. | ERROR ??? Too many output arguments. / |
| octave/polyfit#399 | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c | MISSING ??? Undefined function or method 'fail' for input arguments of type 'c |
| octave/polyint#70 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/polyval#114 | ok  | ERROR ??? Too many output arguments. / |
| octave/polyval#126 | ok  | ERROR ??? Too many output arguments. / |
| octave/polyval#167 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/polyval#168 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/polyval#172 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/polyval#173 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/polyval#174 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/polyval#175 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/quadl#180 | ok  | MISSING ??? Undefined function or method 'quadl' for input arguments of type ' |
| octave/quadl#183 | ok  | MISSING ??? Undefined function or method 'quadl' for input arguments of type ' |
| octave/quadl#187 | MISSING ??? Undefined function or variable 'a'. | MISSING ??? Undefined function or method 'quadl' for input arguments of type ' |
| octave/quadl#191 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | MISSING ??? Undefined function or method 'quadl' for input arguments of type ' |
| octave/quadl#198 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'quadl' for input arguments of type ' |
| octave/rank#157 | ok  | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/repmat#150 | ERROR ??? Error using ==> repmat / Input must not be empty. | ERROR ??? Error using ==> ? / Input must not be empty. |
| octave/repmat#151 | ERROR ??? Error using ==> repmat / Input must not be empty. | ERROR ??? Error using ==> ? / Input must not be empty. |
| octave/repmat#152 | ERROR ??? Error using ==> repmat / Input must not be empty. | ERROR ??? Error using ==> ? / Input must not be empty. |
| octave/repmat#153 | ERROR ??? Error using ==> repmat / Input must not be empty. | ERROR ??? Error using ==> ? / Input must not be empty. |
| octave/repmat#157 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/repmat#158 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/repmat#159 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/repmat#160 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/repmat#194 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#195 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#196 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#199 | ERROR ??? N-dimensional arrays are not supported in this build. | MISSING ??? Undefined function or method 'sparse' for input arguments of type  |
| octave/repmat#201 | ERROR ??? N-dimensional arrays are not supported in this build. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/repmat#202 | ERROR ??? N-dimensional arrays are not supported in this build. | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/repmat#204 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#205 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#206 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#207 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#209 | ERROR ??? N-dimensional arrays are not supported in this build. | ok  |
| octave/repmat#210 | ERROR ??? N-dimensional arrays are not supported in this build. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/repmat#214 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'stru |
| octave/repmat#215 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'stru |
| octave/repmat#216 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'stru |
| octave/repmat#217 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'stru |
| octave/repmat#219 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'cell |
| octave/repmat#220 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'cell |
| octave/repmat#221 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'cell |
| octave/repmat#222 | ok  | MISSING ??? Undefined function or method '?' for input arguments of type 'cell |
| octave/residue#322 | MISSING ??? Undefined function or method 'prepad' for input arguments of type  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#340 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#354 | MISSING ??? Undefined function or method 'mpoles' for input arguments of type  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#370 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#385 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#403 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#411 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/residue#418 | ok  | MISSING ??? Undefined function or method 'residue' for input arguments of type |
| octave/roots#137 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | ERROR ??? Internal error: LinAlgError: Array must not contain infs or NaNs / |
| octave/roots#138 | ERROR ??? Error using ==> roots / Complex input to 'roots' is not supported  | ERROR ??? Internal error: LinAlgError: Array must not contain infs or NaNs / |
| octave/strcat#134 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#135 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#136 | ok  | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#138 | ok  | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#140 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/strcat#144 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/strcat#147 | ok  | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#150 | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/strcat#153 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 |
| octave/strcat#154 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 | FAIL ??? ASSERT: condition failed / Error in ==> assert at 4 |
| octave/strcat#158 | ok  | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strcat#160 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/strcat#161 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/strcat#162 | ok  | FAIL ??? ASSERT: string mismatch / Error in ==> assert at 13 |
| octave/strtrim#88 | ok  | ERROR ??? Error using ==> vertcat / Multi-row char arrays are not supported  |
| octave/strtrim#89 | ok  | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/strtrim#90 | ERROR ??? Error using ==> strtrim / Input should be a string or a cell array | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/trace#55 | ERROR ??? Error using ==> trace / Matrix must be square. | ok  |
| octave/trace#56 | ERROR ??? Error using ==> trace / Matrix must be square. | ok  |
| octave/trace#58 | ERROR ??? Error using ==> trace / Matrix must be square. | ok  |
| octave/trace#59 | ERROR ??? Error using ==> trace / Matrix must be square. | ok  |
| octave/trapz#135 | ERROR ??? Error using ==> trapz / LENGTH(X) must equal the length of the fir | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#136 | ERROR ??? Error using ==> trapz / LENGTH(X) must equal the length of the fir | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#142 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#143 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#144 | ERROR ??? Error using ==> trapz / DIM must be 1 or 2 in this build. | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#145 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/trapz#146 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/trapz#147 | ERROR ??? Error using ==> trapz / DIM must be 1 or 2 in this build. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/trapz#149 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#150 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#151 | ERROR ??? Error using ==> trapz / DIM must be 1 or 2 in this build. | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#152 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/trapz#153 | ok  | ERROR ??? Internal error: ValueError: operands could not be broadcast togeth |
| octave/unique#297 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#298 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#302 | ok  | ERROR ??? Internal error: ValueError: zero-size array to reduction operation |
| octave/unique#303 | ok  | ERROR ??? Internal error: ValueError: zero-size array to reduction operation |
| octave/unique#304 | ok  | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#305 | ok  | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#306 | MISSING ??? Undefined function or method 'ctranspose' for input arguments of t | MISSING ??? Undefined function or method 'ctranspose' for input arguments of t |
| octave/unique#307 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#309 | ok  | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#310 | ok  | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#311 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#314 | MISSING ??? Undefined function or method 'sparse' for input arguments of type  | MISSING ??? Undefined function or method 'sparse' for input arguments of type  |
| octave/unique#315 | MISSING ??? Undefined function or method 'sparse' for input arguments of type  | MISSING ??? Undefined function or method 'sparse' for input arguments of type  |
| octave/unique#317 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/unique#318 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/unique#319 | MISSING ??? Undefined function or method 'single' for input arguments of type  | MISSING ??? Undefined function or method 'single' for input arguments of type  |
| octave/unique#320 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#325 | ERROR ??? Error using ==> unique / Unknown flag. | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#331 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 |
| octave/unique#344 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#350 | ok  | MISSING ??? Undefined function or method 'unique' for input arguments of type  |
| octave/unique#355 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#362 | FAIL ??? ASSERT: value mismatch (exact) / Error in ==> assert at 33 | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#376 | ok  | FAIL ??? ASSERT: size mismatch / Error in ==> assert at 21 |
| octave/unique#383 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/unique#390 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/unique#397 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 | FAIL ??? ASSERT: cell or struct mismatch / Error in ==> assert at 17 |
| octave/unique#413 | MISSING ??? Undefined function or method 'gallery' for input arguments of type | MISSING ??? Undefined function or method 'gallery' for input arguments of type |
| pkgcontrol/bode#252 | FAIL ??? ASSERT: value mismatch (max error 0.00526311) / Error in ==> asser | FAIL ??? ASSERT: value mismatch (max error 0.00526311) / Error in ==> asser |
| pkgcontrol/bode#263 | FAIL ??? ASSERT: value mismatch (max error 360) / Error in ==> assert at 39 | FAIL ??? ASSERT: value mismatch (max error 360) / Error in ==> assert at 39 |
| pkgcontrol/bode#292 | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf |
| pkgcontrol/c2d#125 | MISSING ??? Undefined function or method '__sl_ab04md__' for input arguments o | MISSING ??? Undefined function or method '__sl_ab04md__' for input arguments o |
| pkgcontrol/c2d#160 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#194 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#209 | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row |
| pkgcontrol/c2d#232 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#255 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#290 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#313 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/c2d#338 | MISSING ??? Undefined function or method '__sl_mb05nd__' for input arguments o | MISSING ??? Undefined function or method '__sl_mb05nd__' for input arguments o |
| pkgcontrol/c2d#339 | MISSING ??? Undefined function or method '__sl_mb05nd__' for input arguments o | MISSING ??? Undefined function or method '__sl_mb05nd__' for input arguments o |
| pkgcontrol/connect#276 | MISSING ??? Undefined function or variable 'Boeing707'. | MISSING ??? Undefined function or variable 'Boeing707'. / |
| pkgcontrol/connect#277 | MISSING ??? Undefined function or variable 'Boeing707'. | MISSING ??? Undefined function or variable 'Boeing707'. / |
| pkgcontrol/connect#278 | MISSING ??? Undefined function or variable 'Boeing707'. | MISSING ??? Undefined function or variable 'Boeing707'. / |
| pkgcontrol/connect#279 | MISSING ??? Undefined function or variable 'Boeing707'. | MISSING ??? Undefined function or variable 'Boeing707'. / |
| pkgcontrol/d2c#102 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/d2c#125 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/d2c#148 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/damp#160 | ERROR ??? Error using ==> ss / Not enough input arguments. | ERROR ??? Internal error: TypeError: SS.__init__() missing 1 required positi |
| pkgcontrol/damp#184 | ok  | ERROR ??? Too many output arguments. / |
| pkgcontrol/damp#203 | FAIL ??? ASSERT: value mismatch (max error 163.034) / Error in ==> assert a | ERROR ??? Too many output arguments. / |
| pkgcontrol/feedback#264 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'ssdata' for input arguments of type  |
| pkgcontrol/feedback#275 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'tf |
| pkgcontrol/feedback#276 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'tf |
| pkgcontrol/feedback#277 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'tf |
| pkgcontrol/feedback#278 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'tf |
| pkgcontrol/impulse#99 | FAIL ??? ASSERT: value mismatch (max error 5.55112e-16) / Error in ==> asse | FAIL ??? ASSERT: value mismatch (max error 5.55112e-16) / Error in ==> asse |
| pkgcontrol/impulse#110 | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf |
| pkgcontrol/initial#205 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'initial' for input arguments of type |
| pkgcontrol/initial#206 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'initial' for input arguments of type |
| pkgcontrol/lsim#392 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'ss |
| pkgcontrol/margin#472 | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf |
| pkgcontrol/margin#473 | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf | MISSING ??? Undefined function or method 'c2d' for input arguments of type 'tf |
| pkgcontrol/minreal#52 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#53 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#54 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#55 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#89 | MISSING ??? Undefined function or method '__sl_tb01pd__' for input arguments o | MISSING ??? Undefined function or method '__sl_tb01pd__' for input arguments o |
| pkgcontrol/minreal#141 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#142 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#143 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#144 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#145 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#146 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/minreal#160 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#161 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#162 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/minreal#163 | ok  | MISSING ??? Undefined function or method 'minreal' for input arguments of type |
| pkgcontrol/pade#307 | MISSING ??? Undefined function or method 'pade' for input arguments of type 'd | MISSING ??? Undefined function or method 'pade' for input arguments of type 'd |
| pkgcontrol/pade#319 | MISSING ??? Undefined function or method 'pade' for input arguments of type 'd | MISSING ??? Undefined function or method 'pade' for input arguments of type 'd |
| pkgcontrol/place#156 | ERROR ??? Error using ==> ss / Not enough input arguments. | ERROR ??? Error using ==> ss / Property/value pairs must come in pairs. |
| pkgcontrol/place#188 | ERROR ??? Index exceeds matrix dimensions. | ERROR ??? Index exceeds matrix dimensions. / |
| pkgcontrol/pole#75 | ERROR ??? MIMO/matrix operands are not supported in this build. | ERROR ??? MIMO/matrix operands are not supported in this build. / |
| pkgcontrol/pole#126 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/pole#127 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/pole#128 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/pole#129 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/rlocus#388 | ERROR ??? Too many output arguments. | ERROR ??? Too many output arguments. / |
| pkgcontrol/ss#268 | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row |
| pkgcontrol/ssdata#85 | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row | ERROR ??? Error using ==> tf / Numerator and denominator must be numeric row |
| pkgcontrol/zero#282 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#320 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#321 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#322 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#323 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#324 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Error using ==> ss / Property 'scaled' is not supported in this bu |
| pkgcontrol/zero#377 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#378 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#379 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#380 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#381 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#404 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#405 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#406 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#407 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#408 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#409 | ok  | MISSING ??? Undefined function or method 'inv' for input arguments of type 'ss |
| pkgcontrol/zero#444 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Internal error: ValueError: matmul: Input operand 1 has a mismatch |
| pkgcontrol/zero#445 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Internal error: ValueError: matmul: Input operand 1 has a mismatch |
| pkgcontrol/zero#446 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Internal error: ValueError: matmul: Input operand 1 has a mismatch |
| pkgcontrol/zero#447 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Internal error: ValueError: matmul: Input operand 1 has a mismatch |
| pkgcontrol/zero#448 | ERROR ??? Error using ==> ss / MIMO state-space models are not supported in  | ERROR ??? Internal error: ValueError: matmul: Input operand 1 has a mismatch |
| pkgcontrol/zero#488 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#489 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#490 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#491 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zero#492 | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do | MISSING ??? Undefined function or method 'dss' for input arguments of type 'do |
| pkgcontrol/zpk#172 | ERROR ??? Error using ==> get / Invalid property name "tsam". | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#177 | ERROR ??? Error using ==> get / Invalid property name "tsam". | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#182 | ERROR ??? Error using ==> zpk / MIMO models (cell array arguments) are not s | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'ce |
| pkgcontrol/zpk#190 | MISSING ??? Undefined function or method 'isstaticgain' for input arguments of | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#196 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'tf |
| pkgcontrol/zpk#203 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#214 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#227 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#242 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#253 | ERROR ??? Error using ==> zpk / MIMO models (cell array arguments) are not s | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'ce |
| pkgcontrol/zpk#260 | ERROR ??? Error using ==> zpk / MIMO models (cell array arguments) are not s | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'ce |
| pkgcontrol/zpk#267 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpk#277 | ok  | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'do |
| pkgcontrol/zpkdata#85 | ERROR ??? Error using ==> zpk / MIMO models (cell array arguments) are not s | MISSING ??? Undefined function or method 'zpk' for input arguments of type 'ce |
