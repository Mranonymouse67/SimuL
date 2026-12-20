# Credits and licence

## Licence
LabScript is free software, released under the **GNU General Public License, version 3 or (at your option) any later version** (GPL-3.0-or-later). The full text is in `LICENSE`.
You may use, study, change and share it under those terms. Anything you distribute that is based on LabScript must also be GPL, with its source available.
LabScript comes with no warranty. Do not rely on its results for safety-critical work; check lab results against the real instrument.

## Built with / thanks to

### GNU Octave
<https://octave.org> - Copyright (C) The Octave Project Developers. GPL-3.0-or-later.
Used as a behavioural reference for the numerics, polynomial, optimisation, ODE, set and string functions. The `%!assert` and `%!test` blocks of the functions listed in `tools/octave_functions.txt` are converted into test cases (`engine/src/test/resources/octave/`, one file per function, each keeping its source path and the Octave copyright notice in its header line). Where code is ported from Octave, the file keeps the original copyright notice.

### Control Package for GNU Octave
<https://github.com/gnu-octave/pkg-control> - GPL-3.0-or-later.
Copyright (C) Lukas F. Reichlin (original author), Torsten Lilge, Mitchell Thompkins, Fabio Di Iorio, Mark Bronsfeld, Megan Zagrobelny and other contributors; maintained by Doug Stewart and Torsten Lilge.
Used as a behavioural reference (LTI models, `place`, `lqr`, `damp`, `margin`, `minreal` and others). Its `%!assert` and `%!test` blocks are converted into test cases (`engine/src/test/resources/pkgcontrol/`, header line keeps the source path). Where code is ported, the file keeps the original copyright notice.
The package's SLICOT routines (BSD 3-Clause, Copyright (c) 1996-2025 The SLICOT Team) are **not** included in LabScript.

### Code ported in the parallel sessions (merged)
- GNU Octave `scripts/polynomial/residue.m` and `mpoles.m` -> `engine/.../PortNumerics.java` (`residue`, `mpoles`, inverse form), GPL-3.0-or-later (S1).
- GNU Octave `scripts/polynomial/conv.m` -> `engine/.../PortNumerics.java` (orientation rule and `'same'`/`'valid'` index arithmetic), GPL-3.0-or-later. Written from the behaviour and the Octave test cases, no line-for-line copy (S1).
- S1 `spline`/`pchip` (textbook formulas), S2 `SsAlg`/`minreal`/`damp`, S3 `PortArrays`, S5 `lab.py`: written from textbook maths or the documented R2010a behaviour; nothing copied.

### Build system
The Gradle, Android Gradle Plugin and GitHub Actions setup is adopted from the EspM project.

## Not affiliated
MATLAB, Simulink and SimPowerSystems are trademarks of The MathWorks, Inc. LabScript is not MATLAB, is not made by or endorsed by MathWorks, and only imitates the R2010a style of its lab scripts.
GNU Octave and the Control Package are not responsible for LabScript.

## Rules for porting code from other projects
1. Keep the original copyright and licence lines at the top of every ported file, and add a line saying what was changed.
2. Only take code that is GPL-2.0-or-later or GPL-3.0-or-later (or a compatible licence such as BSD or MIT). Do not take GPL-2.0-only code.
3. Add the project to this file.
