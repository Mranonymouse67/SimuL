# num: numeric kernels

Pure Java on `double[][]` (rows) and `double[]`; no interpreter types, no shared state.

| File | Functionality |
|---|---|
| `Linalg.java` | matrix basics, LU (solve, inverse, determinant, `rcond`), one-sided Jacobi SVD (`norm2`, `rank`, least squares as numpy `lstsq`), eigenvalues of general real matrices (Householder Hessenberg, shifted QR), Jacobi for symmetric matrices, eigenvectors by inverse iteration, `expm` (Pade 8, scaling and squaring), `charpoly` |
| `Poly.java` | `roots` (companion matrix, zeros appended), `poly`, `conv`, `polydiv` (numpy semantics, remainder terms up to 1e-8 dropped), `polyval` (real and complex), `polyfit`, `polyder`, `polyint`, `polyadd` |
| `Cplx.java` | immutable complex scalar |
| `CFmt.java` | C `%g`, `%e`, `%f` with exact round-half-even |

Limits: real matrices only for solve, inverse, determinant and expm. Eigenvalue order follows QR deflation and can differ from LAPACK for hard cases; eigenvector signs are arbitrary. Tested by `tools/check_kernels.sh`.
