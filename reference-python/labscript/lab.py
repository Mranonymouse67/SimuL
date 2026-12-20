"""Lab-coverage functions the Java engine already has (S5 oracle sync, 19 Dec 2026): cumtrapz, unique, ismember, fzero, ord2, place, acker, lqr, bandwidth.
Written with NumPy/SciPy as an independent cross-check; R2010a conventions where known ([V] where not): unique returns the LAST index by default,
outputs follow the orientation of the input; ismember gives the lowest index ([V]). Not yet ported: zpk, initial, stepinfo, allmargin, nichols, ngrid, stairs, stem, inline (see sessions/S5_REPORT.md, Next)."""
import numpy as np
from scipy import linalg, optimize
from .values import *
from .errors import MError
from .builtins import bi, A, I_, need
from .lti import _tf

def _like(x, v):
    """Row for a row input, column otherwise (R2010a unique/ismember orientation)."""
    v = np.asarray(v, float).ravel(); return m(v.reshape(1, -1) if x.shape[0] == 1 else v.reshape(-1, 1))

@bi('cumtrapz')
def _(I, a, n):
    need(a, 1, 'cumtrapz')
    if len(a) == 1: y = A(a[0], 'cumtrapz'); x = None
    else: x = A(a[0], 'cumtrapz').ravel(); y = A(a[1], 'cumtrapz')
    yv = y.ravel(); xv = np.arange(len(yv), dtype=float) if x is None else x
    if len(xv) != len(yv): raise MError('Length of X must match the size of Y.', 'cumtrapz')
    c = np.concatenate([[0.0], np.cumsum(np.diff(xv) * (yv[1:] + yv[:-1]) / 2)])
    return m(c.reshape(y.shape) if y.shape[0] == 1 or y.shape[1] == 1 else c.reshape(-1, 1))

@bi('unique')
def _(I, a, n):
    need(a, 1, 'unique'); x = A(a[0], 'unique'); v = x.ravel(order='F')
    u, first, inv = np.unique(v, return_index=True, return_inverse=True)
    last = np.array([np.max(np.nonzero(v == k)[0]) for k in u]) if len(v) else np.array([], int)
    res = (_like(x, u), _like(x, last + 1), _like(x, inv + 1))
    return res if n >= 2 else res[0]

@bi('ismember')
def _(I, a, n):
    need(a, 2, 'ismember'); x = A(a[0], 'ismember'); s = A(a[1], 'ismember').ravel(order='F')
    loc = np.zeros(x.shape)
    for idx, val in np.ndenumerate(x):
        w = np.nonzero(s == val)[0]
        if len(w): loc[idx] = w[0] + 1   # lowest index ([V]: R2010a may give the highest, see capture case ismember_dup)
    tf = m(loc > 0)
    return (tf, m(loc)) if n >= 2 else tf

@bi('fzero')
def _(I, a, n):
    need(a, 2, 'fzero'); f = a[0]; f = str(f) if isinstance(f, Char) else f
    def g(x): return float(np.real(A(I.call(f, [m(float(x))], 1)[0], 'fzero').ravel()[0]))
    x0 = A(a[1], 'fzero').ravel()
    if len(x0) == 2: lo, hi = float(x0[0]), float(x0[1])
    else:   # MATLAB's bracket search around x0
        lo = hi = float(x0[0]); fa = g(lo)
        if fa == 0: return (m(lo), m(0.0), m(1.0)) if n >= 2 else m(lo)
        dx = abs(lo) / 50 if lo != 0 else 0.02; found = False
        for mult in (-1, 1, -2, 2, -4, 4, -8, 8, -16, 16, -32, 32, -64, 64, -128, 128):
            b = lo + mult * dx if lo != 0 else mult * 0.02 * 1
            if np.sign(g(b)) != np.sign(fa): hi, found = b, True; break
        if not found: raise MError('Function values at interval endpoints must differ in sign.', 'fzero')
        lo, hi = (lo, hi) if lo < hi else (hi, lo)
    if np.sign(g(lo)) == np.sign(g(hi)) and g(lo) != 0 and g(hi) != 0:
        raise MError('The function values at the interval endpoints must differ in sign.', 'fzero')
    r = optimize.brentq(g, lo, hi, xtol=2e-16, rtol=4 * np.finfo(float).eps, maxiter=200)
    return (m(r), m(g(r)), m(1.0)) if n >= 2 else m(r)

@bi('ord2')
def _(I, a, n):
    need(a, 2, 'ord2'); wn = float(np.real(A(a[0]).ravel()[0])); z = float(np.real(A(a[1]).ravel()[0]))
    if n < 2: raise MError('ord2 with one output (LTI model) is not supported in this build.', 'ord2')
    return (m(wn ** 2), m(np.array([1.0, 2 * z * wn, wn ** 2])))

def _acker(Am, B, p):
    nn = Am.shape[0]; c = np.poly(p).real
    Cm = np.hstack([np.linalg.matrix_power(Am, k) @ B for k in range(nn)])
    if np.linalg.matrix_rank(Cm) < nn: raise MError('The system must be controllable.', 'place')
    phi = sum(c[i] * np.linalg.matrix_power(Am, nn - i) for i in range(nn + 1))
    return np.eye(nn)[-1:] @ np.linalg.inv(Cm) @ phi

@bi('place', 'acker')
def _(I, a, n):
    need(a, 3, 'place'); Am, B, p = A(a[0]), A(a[1]), A(a[2]).ravel()
    if B.shape[1] != 1: raise MError('Only single-input systems are supported in this build.', 'place')
    return m(_acker(Am, B, p))

@bi('lqr')
def _(I, a, n):
    need(a, 4, 'lqr'); Am, B, Q, R = A(a[0]), A(a[1]), A(a[2]), A(a[3])
    S = linalg.solve_continuous_are(Am, B, Q, R); K = np.linalg.solve(R, B.T @ S)
    e = np.linalg.eigvals(Am - B @ K)
    e = e[np.argsort(-e.real)]
    if np.all(e.imag == 0): e = e.real
    return (m(K), m(S), m(e.reshape(-1, 1)))[:max(n, 1)] if n >= 2 else m(K)

@bi('bandwidth')
def _(I, a, n):
    need(a, 1, 'bandwidth'); t = _tf(a[0]); dc = abs(np.polyval(t.num, 0) / np.polyval(t.den, 0))
    g = lambda lw: abs(np.polyval(t.num, 1j * 10 ** lw) / np.polyval(t.den, 1j * 10 ** lw)) - dc / np.sqrt(2)
    ws = np.linspace(-4, 6, 4001); vals = [g(x) for x in ws]
    for k in range(len(ws) - 1):
        if vals[k] > 0 and vals[k + 1] <= 0:
            return m(10 ** optimize.brentq(g, ws[k], ws[k + 1], xtol=1e-14))
    return m(float('inf'))
