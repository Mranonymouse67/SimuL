import numpy as np
from .values import *
from .errors import MError

HOOK = {'warn': lambda s: None, 'strict': lambda: True}
NAMES = {'+': 'plus', '-': 'minus', '.*': 'times', './': 'rdivide', '.\\': 'ldivide', '.^': 'power', '*': 'mtimes', '/': 'mrdivide',
         '\\': 'mldivide', '^': 'mpower', '<': 'lt', '>': 'gt', '<=': 'le', '>=': 'ge', '==': 'eq', '~=': 'ne', '&': 'and', '|': 'or'}
EPS = np.finfo(float).eps

def _f(x): return x.astype(float) if x.dtype == bool else x
def _pow(x, y):
    x, y = _f(x), _f(y)
    if np.isrealobj(x) and np.isrealobj(y) and ((x < 0) & (y != np.round(y))).any(): x = x.astype(complex)
    return np.power(x, y)
EW = {'+': lambda x, y: _f(x) + _f(y), '-': lambda x, y: _f(x) - _f(y), '.*': lambda x, y: _f(x) * _f(y),
      './': lambda x, y: _f(x) / _f(y), '.\\': lambda x, y: _f(y) / _f(x), '.^': _pow,
      '<': lambda x, y: np.real(x) < np.real(y), '>': lambda x, y: np.real(x) > np.real(y),
      '<=': lambda x, y: np.real(x) <= np.real(y), '>=': lambda x, y: np.real(x) >= np.real(y),
      '==': lambda x, y: x == y, '~=': lambda x, y: x != y,
      '&': lambda x, y: (x != 0) & (y != 0), '|': lambda x, y: (x != 0) | (y != 0)}

def lsolve(A, B):
    A, B = _f(A), _f(B)
    if A.shape[0] != A.shape[1]: return np.linalg.lstsq(A, B, rcond=None)[0]
    if A.size == 0: return np.zeros((A.shape[1], B.shape[1]))
    try: X = np.linalg.solve(A, B)
    except np.linalg.LinAlgError:
        HOOK['warn']('Matrix is singular to working precision.'); return np.full((A.shape[1], B.shape[1]), np.inf)
    with np.errstate(all='ignore'): rc = 1 / np.linalg.cond(A, 1)
    if rc < EPS: HOOK['warn'](f'Matrix is close to singular or badly scaled.\n         Results may be inaccurate. RCOND = {rc:e}.')
    return X

def binop(op, a, b):
    from .lti import LTI
    if isinstance(a, LTI) or isinstance(b, LTI):
        from . import lti; return lti.binop(op, a, b)
    fn = NAMES[op]; x, y = num(a, fn), num(b, fn)
    with np.errstate(all='ignore'):
        if op == '*':
            if x.size == 1 or y.size == 1: r = _f(x) * _f(y)
            elif x.shape[1] != y.shape[0]: raise MError('Inner matrix dimensions must agree.', fn)
            else: r = _f(x) @ _f(y)
        elif op == '/':
            if y.size == 1: r = _f(x) / _f(y)
            elif x.shape[1] != y.shape[1]: raise MError('Matrix dimensions must agree.', fn)
            else: r = lsolve(y.T, x.T).T
        elif op == '\\':
            if x.size == 1: r = _f(y) / _f(x)
            elif x.shape[0] != y.shape[0]: raise MError('Matrix dimensions must agree.', fn)
            else: r = lsolve(x, y)
        elif op == '^':
            if x.size == 1 and y.size == 1: r = _pow(x, y)
            elif y.size == 1 and x.shape[0] == x.shape[1] and float(np.real(y[0, 0])).is_integer():
                k = int(np.real(y[0, 0])); xf = _f(x)
                r = np.linalg.matrix_power(xf if k >= 0 else np.linalg.inv(xf), abs(k))
            elif y.size == 1 and x.shape[0] != x.shape[1]: raise MError('Matrix must be square.', fn)
            else: raise MError('Unsupported matrix power in this build.', fn)
        else:
            if not (x.size == 1 or y.size == 1 or x.shape == y.shape):
                ok = False
                if not HOOK['strict']():
                    try: np.broadcast_shapes(x.shape, y.shape); ok = True
                    except ValueError: pass
                if not ok: raise MError('Matrix dimensions must agree.', fn)
            r = EW[op](x, y)
    return m(simp(r))

def unop(op, a):
    from .lti import LTI
    if isinstance(a, LTI):
        from . import lti; return lti.unop(op, a)
    x = num(a, {'-': 'uminus', '+': 'uplus', '~': 'not'}[op])
    if op == '~': return m(x == 0)
    return m(-_f(x)) if op == '-' else m(_f(x))

def transpose(a, conj=True):
    x = num(a, 'ctranspose'); r = x.T
    return m(np.conj(r) if conj else r)

def rng(a, s, b):
    a, s, b = [float(np.real(scalar(v, 'colon'))) for v in (a, s, b)]
    if s == 0 or (s > 0 and a > b) or (s < 0 and a < b) or np.isnan(a + s + b): return np.zeros((1, 0))
    n = int(np.floor((b - a) / s + 1e-10)) + 1
    return m(a + s * np.arange(n))

# ---- indexing
BADSUB = 'Subscript indices must either be real positive integers or logicals.'
def _ix(a, n):
    if a is COLON: return np.arange(n)
    x = num(a)
    if x.dtype == bool:
        f = x.ravel(order='F')
        if f.size > n and f[n:].any(): raise MError('Index exceeds matrix dimensions.')
        return np.flatnonzero(f)
    f = np.real(x).ravel(order='F')
    if f.size and ((f != np.round(f)).any() or f.min() < 1): raise MError(BADSUB)
    return f.astype(int) - 1

def _index(a, args):
    if len(args) == 1:
        ar = args[0]; i = _ix(ar, a.size)
        if i.size and i.max() >= a.size: raise MError('Index exceeds matrix dimensions.')
        flat = a.ravel(order='F')[i]
        if ar is COLON: return flat.reshape(-1, 1)
        x = num(ar)
        sh = ((1, i.size) if x.shape[0] == 1 else (i.size, 1)) if x.dtype == bool else x.shape
        if (a.shape[0] == 1) != (a.shape[1] == 1) and min(sh) == 1:
            sh = (1, i.size) if a.shape[0] == 1 else (i.size, 1)
        return flat.reshape(sh, order='F')
    if len(args) > 2:
        for e in args[2:]:
            if e is not COLON and not (num(e).size == 1 and num(e).ravel()[0] == 1): raise MError('Index exceeds matrix dimensions.')
    r = _ix(args[0], a.shape[0]); c = _ix(args[1], a.shape[1])
    if (r.size and r.max() >= a.shape[0]) or (c.size and c.max() >= a.shape[1]): raise MError('Index exceeds matrix dimensions.')
    return a[np.ix_(r, c)]

def index(v, args):
    if isinstance(v, Cell): return Cell(_index(v.a, args))
    if isinstance(v, Char):
        r = _index(num(v), args); return tochar(r) if r.shape[0] <= 1 else r
    if not isinstance(v, np.ndarray):
        if hasattr(v, 'index'): return v.index(args)
        raise MError(f"Undefined function or method 'subsref' for input arguments of type '{cls(v)}'.")
    return _index(v, args)

def cell_get(c, args):
    return list(_index(c.a, args).ravel(order='F'))

def _grow(a, R, C, fill):
    if R <= a.shape[0] and C <= a.shape[1]: return a
    b = np.full((max(R, a.shape[0]), max(C, a.shape[1])), fill, dtype=a.dtype)
    b[:a.shape[0], :a.shape[1]] = a; return b

def _assign(a, args, r, fill):
    if len(args) == 1:
        idx = np.arange(a.size) if args[0] is COLON else _ix(args[0], a.size)
        if r.size != 1 and r.size != idx.size: raise MError('In an assignment  A(I) = B, the number of elements in B and I must be the same.')
        if idx.size and idx.max() >= a.size:
            need = int(idx.max()) + 1
            if a.size == 0: a = _grow(np.zeros((1, 0), a.dtype) if a.dtype != object else np.empty((1, 0), object), 1, need, fill)
            elif a.shape[0] == 1: a = _grow(a, 1, need, fill)
            elif a.shape[1] == 1: a = _grow(a, need, 1, fill)
            else: raise MError('Attempt to grow array along ambiguous dimension.')
        rr, cc = np.unravel_index(idx, a.shape, order='F')
        a[rr, cc] = r.ravel(order='F')[0] if r.size == 1 and idx.size != 1 or r.size == 1 else r.ravel(order='F')
        return a
    R, C = a.shape
    rr = np.arange(r.shape[0] if r.size > 1 else 1) if (args[0] is COLON and R == 0) else _ix(args[0], R)
    cc = np.arange(r.shape[1] if r.size > 1 else 1) if (args[1] is COLON and C == 0) else _ix(args[1], C)
    a = _grow(a, int(rr.max()) + 1 if rr.size else R, int(cc.max()) + 1 if cc.size else C, fill)
    tgt = (rr.size, cc.size)
    if r.size == 1: a[np.ix_(rr, cc)] = r.ravel()[0]
    elif r.shape == tgt: a[np.ix_(rr, cc)] = r
    elif r.size == rr.size * cc.size and 1 in tgt: a[np.ix_(rr, cc)] = r.reshape(tgt, order='F')
    else: raise MError('Subscripted assignment dimension mismatch.')
    return a

def assign(v, args, rhs):
    ischar = isinstance(v, Char) and isinstance(rhs, Char)
    a = num(v) if v is not None else np.zeros((0, 0)); r = num(rhs)
    if a.dtype == bool and r.dtype != bool: a = a.astype(float)
    if np.iscomplexobj(r) and not np.iscomplexobj(a): a = a.astype(complex)
    a = _assign(a.copy(), args, r, 0)
    return tochar(a) if ischar and a.shape[0] <= 1 else a

def cell_set(c, args, val):
    a = c.a.copy() if c is not None else np.empty((0, 0), object)
    holder = np.empty((1, 1), object); holder[0, 0] = val
    fill = np.zeros((0, 0)); n0 = a.shape
    a = _assign(a, args, holder, fill)
    for k in np.ndindex(*a.shape):
        if a[k] is None: a[k] = np.zeros((0, 0))
    return Cell(a)

def delete(v, args):
    isc = isinstance(v, Cell); ch = isinstance(v, Char)
    a = v.a if isc else num(v)
    if len(args) == 1:
        idx = _ix(args[0], a.size)
        if idx.size and idx.max() >= a.size: raise MError('Index exceeds matrix dimensions.')
        flat = np.delete(a.ravel(order='F'), idx)
        r = flat.reshape(-1, 1) if a.shape[1] == 1 and a.shape[0] != 1 else flat.reshape(1, -1)
    else:
        if args[0] is COLON or (len(_ix(args[0], a.shape[0])) == a.shape[0] and args[1] is not COLON):
            r = np.delete(a, _ix(args[1], a.shape[1]), axis=1)
        elif args[1] is COLON or len(_ix(args[1], a.shape[1])) == a.shape[1]:
            r = np.delete(a, _ix(args[0], a.shape[0]), axis=0)
        else: raise MError('A null assignment can have only one non-colon index.')
    return Cell(r) if isc else (tochar(r) if ch else r)

def _cat(vals, ax):
    from .lti import LTI
    fn = 'horzcat' if ax == 1 else 'vertcat'
    if any(isinstance(v, LTI) for v in vals):
        if len(vals) == 1: return vals[0]
        raise MError('Concatenation of LTI models (MIMO) is not supported in this build.', fn)
    if any(isinstance(v, Cell) for v in vals):
        arrs = [v.a if isinstance(v, Cell) else None for v in vals]
        arrs = [a if a is not None else _wrap(v) for a, v in zip(arrs, vals)]
        arrs = [a for a in arrs if a.size]
        if not arrs: return Cell(np.empty((0, 0), object))
        try: return Cell(np.concatenate(arrs, axis=1 - ax if False else (1 if ax == 1 else 0)))
        except ValueError: raise MError('CAT arguments dimensions are not consistent.', fn)
    for v in vals:
        if not isinstance(v, (np.ndarray, Char)): raise MError(f'{fn}: unsupported operand of class {cls(v)}.', fn)
    ischar = any(isinstance(v, Char) for v in vals)
    arrs = [num(v) for v in vals]; arrs = [a for a in arrs if a.shape != (0, 0)]
    if not arrs: return Char('') if ischar else np.zeros((0, 0))
    if len(arrs) == 1 and len(vals) == 1: return vals[0]
    try: r = np.concatenate(arrs, axis=ax)
    except ValueError: raise MError('CAT arguments dimensions are not consistent.', fn)
    if ischar:
        if r.shape[0] > 1: raise MError('Multi-row char arrays are not supported in this build.', fn)
        return tochar(r)
    return r
def _wrap(v):
    a = np.empty((1, 1), object); a[0, 0] = v; return a
def hcat(vals): return _cat(vals, 1)
def vcat(vals): return _cat(vals, 0)
