import re, time, math
import numpy as np
from .values import *
from .errors import MError
from . import ops, display
from .ops import hcat, vcat

BI = {}
def bi(*names):
    def d(f):
        for n in names: BI[n] = f
        return f
    return d

def A(x, fn='?'):
    x = num(x, fn); return x.astype(float) if x.dtype == bool else x
def need(a, k, fn):
    if len(a) < k: raise MError('Not enough input arguments.', fn)
def I_(v): return int(np.real(scalar(v)))
def keep(orig, arr): return tochar(arr) if isinstance(orig, Char) else m(arr)
def shape(v):
    if isinstance(v, Char): return (1, len(v)) if len(v) else (0, 0)
    if isinstance(v, np.ndarray): return v.shape
    if isinstance(v, Cell): return v.a.shape
    return (1, 1)
def dflt_dim(x): return 2 if x.shape[0] == 1 else 1

# ---------- constants & constructors
def _const(names, val):
    def g(I, a, n):
        if not a: return m(val)
        return m(np.full(_dims(a), val))
    for nm in names: BI[nm] = g
def _dims(a):
    a = [x for x in a if not isinstance(x, Char)]
    if len(a) == 1:
        x = num(a[0]); r = int(x.ravel()[0]); return (r, r) if x.size == 1 else (r, int(x.ravel()[1]))
    return (max(I_(a[0]), 0), max(I_(a[1]), 0)) if a else (1, 1)
_const(('pi',), np.pi); _const(('Inf', 'inf'), np.inf); _const(('NaN', 'nan'), np.nan)
BI['i'] = BI['j'] = BI['I'] = lambda I, a, n: m(1j)
BI['eps'] = lambda I, a, n: m(np.finfo(float).eps) if not a else m(np.spacing(np.abs(A(a[0]))))
BI['true'] = lambda I, a, n: m(np.full(_dims(a), True)); BI['false'] = lambda I, a, n: m(np.full(_dims(a), False))
BI['zeros'] = lambda I, a, n: m(np.zeros(_dims(a))); BI['ones'] = lambda I, a, n: m(np.ones(_dims(a)))
BI['eye'] = lambda I, a, n: m(np.eye(*_dims(a)))
_rng = np.random.default_rng(0)
BI['rand'] = lambda I, a, n: m(_rng.random(_dims(a)) if a else _rng.random())
BI['randn'] = lambda I, a, n: m(_rng.standard_normal(_dims(a)) if a else _rng.standard_normal())
BI['cell'] = lambda I, a, n: Cell.empty(*_dims(a))

@bi('linspace')
def _(I, a, n):
    need(a, 2, 'linspace'); return m(np.linspace(float(np.real(scalar(a[0]))), float(np.real(scalar(a[1]))), I_(a[2]) if len(a) > 2 else 100))
@bi('logspace')
def _(I, a, n):
    need(a, 2, 'logspace'); return m(np.logspace(float(np.real(scalar(a[0]))), float(np.real(scalar(a[1]))), I_(a[2]) if len(a) > 2 else 50))
@bi('repmat')
def _(I, a, n):
    need(a, 2, 'repmat'); r, c = _dims(a[1:]); x = a[0]
    return keep(x, np.tile(num(x), (r, c)))
@bi('reshape')
def _(I, a, n):
    need(a, 2, 'reshape'); x = num(a[0])
    d = [int(v) for v in num(a[1]).ravel()] if len(a) == 2 else [(-1 if num(v).size == 0 else I_(v)) for v in a[1:]]
    if -1 in d: d[d.index(-1)] = x.size // int(np.prod([v for v in d if v != -1]) or 1)
    if int(np.prod(d)) != x.size: raise MError('To RESHAPE the number of elements must not change.', 'reshape')
    return m(x.reshape(d[0], int(np.prod(d[1:])), order='F'))
BI['horzcat'] = lambda I, a, n: hcat(a); BI['vertcat'] = lambda I, a, n: vcat(a)
@bi('cat')
def _(I, a, n): return (vcat if I_(a[0]) == 1 else hcat)(a[1:])
@bi('diag')
def _(I, a, n):
    x = A(a[0], 'diag'); k = I_(a[1]) if len(a) > 1 else 0
    return m(np.diag(x.ravel(), k)) if 1 in x.shape else m(np.diag(x, k).reshape(-1, 1))
BI['triu'] = lambda I, a, n: m(np.triu(A(a[0]), I_(a[1]) if len(a) > 1 else 0))
BI['tril'] = lambda I, a, n: m(np.tril(A(a[0]), I_(a[1]) if len(a) > 1 else 0))
@bi('meshgrid')
def _(I, a, n):
    x = A(a[0]).ravel(); y = A(a[1]).ravel() if len(a) > 1 else x; X, Y = np.meshgrid(x, y); return (m(X), m(Y))

# ---------- elementwise math
def _ew(name, f):
    def g(I, a, n):
        need(a, 1, name)
        with np.errstate(all='ignore'): return m(f(A(a[0], name)))
    BI[name] = g
for _n, _f in dict(sin=np.sin, cos=np.cos, tan=np.tan, atan=np.arctan, sinh=np.sinh, cosh=np.cosh, tanh=np.tanh, exp=np.exp, floor=np.floor,
                   ceil=np.ceil, fix=np.trunc, sign=np.sign, real=np.real, imag=np.imag, conj=np.conj, angle=np.angle, abs=np.abs,
                   isnan=np.isnan, isinf=np.isinf, isfinite=np.isfinite, gamma=lambda x: np.vectorize(math.gamma)(x)).items(): _ew(_n, _f)
_ew('round', lambda x: np.sign(x) * np.floor(np.abs(x) + 0.5))
_ew('factorial', lambda x: np.vectorize(lambda v: float(math.gamma(v + 1)))(x))
def _dom(name, f, bad):
    def g(I, a, n):
        need(a, 1, name); x = A(a[0], name)
        with np.errstate(all='ignore'): return m(simp(f(x.astype(complex) if np.isrealobj(x) and bad(x) else x)))
    BI[name] = g
_dom('sqrt', np.sqrt, lambda x: (x < 0).any()); _dom('log', np.log, lambda x: (x < 0).any())
_dom('log10', np.log10, lambda x: (x < 0).any()); _dom('log2', np.log2, lambda x: (x < 0).any())
_dom('asin', np.arcsin, lambda x: (np.abs(x) > 1).any()); _dom('acos', np.arccos, lambda x: (np.abs(x) > 1).any())
def _ew2(name, f):
    def g(I, a, n):
        need(a, 2, name); x, y = A(a[0], name), A(a[1], name)
        if not (x.size == 1 or y.size == 1 or x.shape == y.shape): raise MError('Matrix dimensions must agree.', name)
        with np.errstate(all='ignore'): return m(f(x, y))
    BI[name] = g
_ew2('atan2', np.arctan2); _ew2('hypot', np.hypot)
_ew2('mod', lambda x, y: np.where(y == 0, x, np.mod(x, np.where(y == 0, 1, y))))
_ew2('rem', lambda x, y: np.where(y == 0, np.nan, np.fmod(x, np.where(y == 0, 1, y))))
_ew2('power', ops._pow)
BI['plus'] = lambda I, a, n: ops.binop('+', a[0], a[1]); BI['minus'] = lambda I, a, n: ops.binop('-', a[0], a[1])
BI['times'] = lambda I, a, n: ops.binop('.*', a[0], a[1]); BI['mtimes'] = lambda I, a, n: ops.binop('*', a[0], a[1])
BI['rdivide'] = lambda I, a, n: ops.binop('./', a[0], a[1])

# ---------- reductions
def _red(name, f, empty, ddof=None):
    def g(I, a, n):
        need(a, 1, name); x = A(a[0], name)
        if x.shape == (0, 0): return m(empty)
        d = I_(a[1]) if len(a) > 1 else dflt_dim(x)
        with np.errstate(all='ignore'): return m(np.expand_dims(f(x, d - 1), d - 1))
    BI[name] = g
_red('sum', lambda x, ax: np.sum(x, axis=ax), 0.0); _red('prod', lambda x, ax: np.prod(x, axis=ax), 1.0)
_red('mean', lambda x, ax: np.mean(x, axis=ax), np.nan); _red('median', lambda x, ax: np.median(x, axis=ax), np.nan)
_red('std', lambda x, ax: np.std(x, axis=ax, ddof=1) if x.shape[ax] > 1 else np.zeros(np.delete(x.shape, ax)), np.nan)
_red('var', lambda x, ax: np.var(x, axis=ax, ddof=1) if x.shape[ax] > 1 else np.zeros(np.delete(x.shape, ax)), np.nan)
def _anyall(name, f):
    def g(I, a, n):
        x = A(a[0], name)
        if x.size == 0: return m(name == 'all')
        d = I_(a[1]) if len(a) > 1 else dflt_dim(x)
        return m(np.expand_dims(f(x != 0, axis=d - 1), d - 1))
    BI[name] = g
_anyall('any', np.any); _anyall('all', np.all)
def _cum(name, f):
    def g(I, a, n):
        x = A(a[0], name); d = I_(a[1]) if len(a) > 1 else dflt_dim(x); return m(f(x, axis=d - 1))
    BI[name] = g
_cum('cumsum', np.cumsum); _cum('cumprod', np.cumprod)
def _mm(name, red, arg, ew):
    def g(I, a, n):
        need(a, 1, name)
        if len(a) >= 2 and num(a[1]).size > 0:
            x, y = A(a[0], name), A(a[1], name)
            if not (x.size == 1 or y.size == 1 or x.shape == y.shape): raise MError('Matrix dimensions must agree.', name)
            return m(ew(x, y))
        x = A(a[0], name)
        if x.size == 0: return (np.zeros((0, 0)), np.zeros((0, 0)))
        d = I_(a[2]) if len(a) > 2 else dflt_dim(x); k = np.abs(x) if np.iscomplexobj(x) else x
        idx = arg(np.where(np.isnan(k), red, k), axis=d - 1); idx = np.expand_dims(idx, d - 1)
        return (m(np.take_along_axis(x, idx, axis=d - 1)), m(idx + 1.0))
    BI[name] = g
_mm('max', -np.inf, np.argmax, np.fmax); _mm('min', np.inf, np.argmin, np.fmin)
@bi('sort')
def _(I, a, n):
    x = A(a[0], 'sort'); desc = any(isinstance(z, Char) and z.lower() == 'descend' for z in a[1:])
    d = dflt_dim(x); k = -x if desc else x
    idx = np.argsort(np.abs(k) if np.iscomplexobj(k) else k, axis=d - 1, kind='stable')
    return (m(np.take_along_axis(x, idx, axis=d - 1)), m(idx + 1.0))
@bi('find')
def _(I, a, n):
    x = num(a[0], 'find'); idx = np.flatnonzero(x.ravel(order='F') != 0)
    if len(a) > 1: idx = idx[:I_(a[1])]
    if n >= 2:
        r, c = np.unravel_index(idx, x.shape, order='F'); sh = (1, -1) if x.shape[0] == 1 else (-1, 1)
        return (m((r + 1.0).reshape(sh)), m((c + 1.0).reshape(sh)))
    return m((idx + 1.0).reshape((1, -1) if x.shape[0] == 1 and x.shape[1] != 1 else (-1, 1)))
@bi('diff')
def _(I, a, n):
    x = A(a[0], 'diff'); k = I_(a[1]) if len(a) > 1 else 1
    for _ in range(k): x = np.diff(x, axis=dflt_dim(x) - 1)
    return m(x)
BI['fliplr'] = lambda I, a, n: keep(a[0], np.fliplr(num(a[0]))); BI['flipud'] = lambda I, a, n: keep(a[0], np.flipud(num(a[0])))
_trapz = getattr(np, 'trapezoid', None) or np.trapz
@bi('trapz')
def _(I, a, n):
    if len(a) == 1: return m(_trapz(A(a[0]).ravel()))
    return m(_trapz(A(a[1]).ravel(), A(a[0]).ravel()))
@bi('interp1')
def _(I, a, n):
    x, y, xi = A(a[0]).ravel(), A(a[1]).ravel(), A(a[2]); o = np.argsort(x)
    r = np.interp(xi, x[o], y[o]); r = np.where((xi < x.min()) | (xi > x.max()), np.nan, r); return m(r)

# ---------- shape / type queries
@bi('size')
def _(I, a, n):
    r, c = shape(a[0])
    if len(a) > 1: return m(float((r, c, 1)[min(I_(a[1]) - 1, 2)]))
    return (m(float(r)), m(float(c))) if n >= 2 else m([r, c] if False else np.array([r, c], float))
BI['numel'] = lambda I, a, n: m(float(np.prod(shape(a[0]))))
BI['length'] = lambda I, a, n: m(float(0 if 0 in shape(a[0]) else max(shape(a[0]))))
BI['ndims'] = lambda I, a, n: m(2.0)
BI['isempty'] = lambda I, a, n: m(0 in shape(a[0]))
BI['isscalar'] = lambda I, a, n: m(shape(a[0]) == (1, 1))
BI['isvector'] = lambda I, a, n: m(min(shape(a[0])) == 1 and max(shape(a[0])) >= 1)
# isrow/iscolumn arrived in R2010b: defined here, but hidden in strict mode (see STRICT_UNDEFINED)
BI['isrow'] = lambda I, a, n: m(shape(a[0])[0] == 1); BI['iscolumn'] = lambda I, a, n: m(shape(a[0])[1] == 1)
STRICT_UNDEFINED = {'isrow', 'iscolumn'}
BI['ismatrix'] = lambda I, a, n: m(True)
BI['class'] = lambda I, a, n: Char(cls(a[0]))
BI['isnumeric'] = lambda I, a, n: m(isinstance(a[0], np.ndarray) and a[0].dtype != bool)
BI['isreal'] = lambda I, a, n: m(isinstance(a[0], (np.ndarray, Char)) and not np.iscomplexobj(a[0]))
BI['ischar'] = lambda I, a, n: m(isinstance(a[0], Char)); BI['iscell'] = lambda I, a, n: m(isinstance(a[0], Cell))
BI['isstruct'] = lambda I, a, n: m(isinstance(a[0], Struct)); BI['islogical'] = lambda I, a, n: m(isinstance(a[0], np.ndarray) and a[0].dtype == bool)
BI['is_function_handle'] = lambda I, a, n: m(isinstance(a[0], FH))
BI['isa'] = lambda I, a, n: m(cls(a[0]) == a[1] or (a[1] in ('numeric', 'float') and cls(a[0]) == 'double'))
BI['double'] = lambda I, a, n: m(A(a[0], 'double')); BI['logical'] = lambda I, a, n: m(A(a[0], 'logical') != 0)
BI['char'] = lambda I, a, n: a[0] if isinstance(a[0], Char) else tochar(A(a[0], 'char'))
for _t in ('int8', 'int16', 'int32', 'int64', 'uint8', 'uint16', 'uint32', 'uint64'): _ew(_t, lambda x: np.round(x))
@bi('isequal')
def _(I, a, n):
    def eq(x, y):
        if isinstance(x, (Char, np.ndarray)) and isinstance(y, (Char, np.ndarray)):
            p, q = num(x), num(y); return p.shape == q.shape and bool((p == q).all())
        if isinstance(x, Cell) and isinstance(y, Cell): return x.a.shape == y.a.shape and all(eq(u, v) for u, v in zip(x.a.ravel(), y.a.ravel()))
        if isinstance(x, Struct) and isinstance(y, Struct): return x.d.keys() == y.d.keys() and all(eq(x.d[k], y.d[k]) for k in x.d)
        return x is y
    return m(all(eq(a[0], b) for b in a[1:]))

# ---------- linear algebra & polynomials
def _sq(x, fn):
    if x.shape[0] != x.shape[1]: raise MError('Matrix must be square.', fn)
@bi('inv')
def _(I, a, n):
    x = A(a[0], 'inv'); _sq(x, 'inv')
    try: r = np.linalg.inv(x)
    except np.linalg.LinAlgError: ops.HOOK['warn']('Matrix is singular to working precision.'); return m(np.full(x.shape, np.inf))
    rc = 1 / np.linalg.cond(x, 1)
    if rc < ops.EPS: ops.HOOK['warn'](f'Matrix is close to singular or badly scaled.\n         Results may be inaccurate. RCOND = {rc:e}.')
    return m(r)
@bi('det')
def _(I, a, n): x = A(a[0], 'det'); _sq(x, 'det'); return m(simp(np.linalg.det(x)))
BI['trace'] = lambda I, a, n: m(np.trace(A(a[0])))
BI['rank'] = lambda I, a, n: m(float(np.linalg.matrix_rank(A(a[0]))))
BI['transpose'] = lambda I, a, n: ops.transpose(a[0], False); BI['ctranspose'] = lambda I, a, n: ops.transpose(a[0], True)
@bi('eig')
def _(I, a, n):
    x = A(a[0], 'eig'); _sq(x, 'eig')
    if np.isrealobj(x) and (x == x.T).all() or (np.iscomplexobj(x) and np.allclose(x, x.conj().T)): w, v = np.linalg.eigh(x)
    else: w, v = np.linalg.eig(x)
    if n >= 2: return (m(simp(v)), m(np.diag(simp(w))))
    return m(simp(w).reshape(-1, 1))
@bi('norm')
def _(I, a, n):
    x = A(a[0], 'norm'); p = a[1] if len(a) > 1 else m(2.0)
    if isinstance(p, Char): return m(np.linalg.norm(x, 'fro') if p.lower() == 'fro' else np.linalg.norm(x.ravel(), np.inf))
    p = float(np.real(p[0, 0])); return m(np.linalg.norm(x.ravel() if 1 in x.shape else x, p if p != np.inf else np.inf))
BI['dot'] = lambda I, a, n: m(np.sum(np.conj(A(a[0]).ravel()) * A(a[1]).ravel()))
BI['cross'] = lambda I, a, n: m(np.cross(A(a[0]).ravel(), A(a[1]).ravel()).reshape(A(a[0]).shape))
BI['kron'] = lambda I, a, n: m(np.kron(A(a[0]), A(a[1])))
def trim(p):
    p = np.atleast_1d(np.asarray(p)); nz = np.flatnonzero(p != 0); return p[nz[0]:] if nz.size else p[:0]
@bi('roots')
def _(I, a, n):
    p = A(a[0], 'roots').ravel(); p = trim(p); k = 0
    while p.size and p[-1] == 0: p = p[:-1]; k += 1
    r = np.roots(p) if p.size > 1 else np.zeros(0)
    return m(simp(np.concatenate([r, np.zeros(k)])).reshape(-1, 1)) if r.size + k else np.zeros((0, 0))
@bi('poly')
def _(I, a, n):
    x = A(a[0], 'poly')
    if x.shape[0] == x.shape[1] and x.size > 1 and np.isrealobj(x):
        from .lti import charpoly; return m(charpoly(x))
    r = np.linalg.eigvals(x) if (x.shape[0] == x.shape[1] and x.size > 1) else x.ravel()
    return m(simp(np.poly(r)))
BI['conv'] = lambda I, a, n: m(np.convolve(A(a[0]).ravel(), A(a[1]).ravel()))
@bi('deconv')
def _(I, a, n):
    b, d = A(a[0]).ravel(), A(a[1]).ravel(); q, r = np.polydiv(b, d)
    r = np.concatenate([np.zeros(max(b.size - r.size, 0)), r]); return (m(q), m(r))
BI['polyval'] = lambda I, a, n: m(simp(np.polyval(A(a[0]).ravel(), A(a[1]))))
BI['polyfit'] = lambda I, a, n: m(np.polyfit(A(a[0]).ravel(), A(a[1]).ravel(), I_(a[2])))
BI['polyder'] = lambda I, a, n: m(np.polyder(A(a[0]).ravel()) if A(a[0]).size > 1 else 0.0)
BI['polyint'] = lambda I, a, n: m(np.polyint(A(a[0]).ravel()))

# ---------- strings & output
def _esc(s):
    mp = {'n': '\n', 't': '\t', 'r': '\r', 'a': '\a', 'b': '\b', 'f': '\f', 'v': '\v', '\\': '\\', '"': '"', "'": "'"}
    return re.sub(r'\\(.)', lambda mt: mp.get(mt.group(1), '\\' + mt.group(1)), s)
_SPEC = re.compile(r'(%%|%[-+ 0#]*\d*(?:\.\d+)?[diouxXeEfgGcs])')
def _conv(sp, x):
    t = sp[-1]; flags = sp[:-1]
    if isinstance(x, str):
        return (flags + 's') % x if t in 'sdiuc' else (flags + 's') % x
    x = np.real(x) if isinstance(x, complex) else x
    if not np.isfinite(x): return ('%' + re.sub(r'[^-\d]|\.\d+', '', flags[1:]) + 's') % _special(x)
    if t in 'diu':
        return (flags + 'd') % int(x) if x == int(x) else (flags + 'e') % x
    if t in 'xXo': return (flags + t) % int(x)
    if t == 'c': return chr(int(x)) if x == int(x) else '%g' % x
    if t == 's': return (chr(int(x)) if x == int(x) and x >= 0 else '%g' % x)
    return sp % x
def _special(x): return 'NaN' if np.isnan(x) else ('Inf' if x > 0 else '-Inf')
def sprintf_impl(fmt, args):
    parts = _SPEC.split(_esc(str(fmt))); items = []
    for x in args:
        if isinstance(x, Char): items.append(str(x))
        elif isinstance(x, np.ndarray): items.extend(x.ravel(order='F').tolist())
        else: raise MError('Function is not defined for inputs of class ' + cls(x) + '.', 'sprintf')
    out, k = [], 0; nspec = sum(1 for p in parts[1::2] if p != '%%')
    while True:
        for idx, p in enumerate(parts):
            if idx % 2 == 0: out.append(p); continue
            if p == '%%': out.append('%'); continue
            if k >= len(items):
                if items: return ''.join(out)
                continue
            out.append(_conv(p, items[k])); k += 1
        if k >= len(items) or nspec == 0: break
    return ''.join(out)
@bi('sprintf')
def _(I, a, n): need(a, 1, 'sprintf'); return Char(sprintf_impl(a[0], a[1:]))
@bi('fprintf')
def _(I, a, n):
    need(a, 1, 'fprintf')
    if not isinstance(a[0], Char) and len(a) > 1 and isinstance(a[1], Char): a = a[1:]
    elif not isinstance(a[0], Char): a = [Char('%g\n')] + a if False else a
    I.w(sprintf_impl(a[0], a[1:]))
@bi('disp')
def _(I, a, n): need(a, 1, 'disp'); I.w(display.disp(a[0], I.fmt))
@bi('display')
def _(I, a, n): I.show('ans', a[0])
def _num2str(x, prec=None):
    if isinstance(x, Char): return x
    x = np.real(A(x, 'num2str')) if not np.iscomplexobj(x) else A(x)
    if prec is not None: f = lambda v: '%.*g' % (prec, v)
    elif x.size and np.all(x == np.round(x)): f = lambda v: '%d' % v
    else:
        mx = np.abs(x[np.isfinite(x)]).max() if np.isfinite(x).any() else 1
        nd = max(int(np.floor(np.log10(mx))) + 5, 5) if mx > 0 else 5; f = lambda v: '%.*g' % (nd, v)
    if x.size == 1: return Char(f(x.ravel()[0]))
    w = max(len(f(v)) for v in x.ravel()) + 2
    return Char(''.join(f(v).rjust(w) for v in x.ravel(order='F')).strip())
@bi('num2str')
def _(I, a, n):
    if len(a) > 1 and isinstance(a[1], Char): return Char(sprintf_impl(a[1], [a[0]]))
    return _num2str(a[0], I_(a[1]) if len(a) > 1 else None)
BI['int2str'] = lambda I, a, n: _num2str(np.round(A(a[0])))
@bi('mat2str')
def _(I, a, n):
    x = A(a[0], 'mat2str'); f = lambda v: '%.15g' % v
    rows = ' '.join(f(v) for v in x[0]) if x.shape[0] == 1 else ';'.join(' '.join(f(v) for v in r) for r in x)
    return Char(f(x[0, 0]) if x.size == 1 else '[' + rows + ']')
@bi('str2double')
def _(I, a, n):
    try: return m(float(str(a[0]).strip()))
    except (ValueError, TypeError): return m(np.nan)
@bi('str2num')
def _(I, a, n):
    I.exec_text('ans__tmp = [' + str(a[0]) + '];'); v = I.base.v.pop('ans__tmp', np.zeros((0, 0))); return v
BI['upper'] = lambda I, a, n: Char(str(a[0]).upper()); BI['lower'] = lambda I, a, n: Char(str(a[0]).lower())
BI['strtrim'] = lambda I, a, n: Char(str(a[0]).strip())
BI['strrep'] = lambda I, a, n: Char(str(a[0]).replace(str(a[1]), str(a[2])))
BI['strcat'] = lambda I, a, n: Char(''.join(str(x).rstrip() if isinstance(x, Char) else str(x) for x in a))
@bi('strfind')
def _(I, a, n):
    h = [i + 1.0 for i in range(len(str(a[0]))) if str(a[1]) and str(a[0]).startswith(str(a[1]), i)]
    return m(np.array(h, float).reshape(1, -1)) if h else np.zeros((0, 0))
BI['regexprep'] = lambda I, a, n: Char(re.sub(str(a[1]), re.sub(r'\$(\d)', r'\\\1', str(a[2])), str(a[0])))
@bi('strcmp', 'strcmpi')
def _(I, a, n):
    x, y = a[0], a[1]
    if isinstance(x, Cell) or isinstance(y, Cell):
        c, o = (x, y) if isinstance(x, Cell) else (y, x)
        return m(np.array([[isinstance(e, Char) and isinstance(o, Char) and str(e) == str(o) for e in r] for r in c.a]))
    return m(isinstance(x, Char) and isinstance(y, Char) and str(x) == str(y))
BI['strcmpi'] = lambda I, a, n: m(isinstance(a[0], Char) and isinstance(a[1], Char) and str(a[0]).lower() == str(a[1]).lower())
BI['blanks'] = lambda I, a, n: Char(' ' * I_(a[0]))

# ---------- cells, structs, function handles
@bi('struct')
def _(I, a, n):
    d = {}
    for k in range(0, len(a) - 1, 2):
        v = a[k + 1]; d[str(a[k])] = v.a.ravel()[0] if isinstance(v, Cell) and v.a.size == 1 else v
    return Struct(d)
BI['fieldnames'] = lambda I, a, n: Cell(np.array([[Char(k)] for k in a[0].d], object).reshape(-1, 1))
BI['isfield'] = lambda I, a, n: m(isinstance(a[0], Struct) and str(a[1]) in a[0].d)
@bi('rmfield')
def _(I, a, n): d = dict(a[0].d); d.pop(str(a[1]), None); return Struct(d)
BI['feval'] = lambda I, a, n: I.call(Char(a[0]) if isinstance(a[0], Char) else a[0], a[1:], n) if not isinstance(a[0], Char) else I.call(str(a[0]), a[1:], n)
BI['func2str'] = lambda I, a, n: Char(a[0].text if a[0].name is None else a[0].name)
@bi('str2func')
def _(I, a, n):
    s = str(a[0])
    if s.startswith('@'): I.exec_text('fh__tmp = ' + s + ';'); return I.base.v.pop('fh__tmp')
    return FH(s, text='@' + s)
def _fapply(I, a, n, cellmode):
    f = a[0]; f = str(f) if isinstance(f, Char) else f; uni = True; data = []
    k = 1
    while k < len(a):
        if isinstance(a[k], Char) and str(a[k]).lower() == 'uniformoutput': uni = bool(np.real(scalar(a[k + 1]))); k += 2
        elif isinstance(a[k], Char) and str(a[k]).lower() == 'errorhandler': k += 2
        else: data.append(a[k]); k += 1
    sh = shape(data[0]); cnt = int(np.prod(sh)); res = []
    for i in range(cnt):
        args = []
        for d in data:
            if cellmode: args.append(d.a.ravel(order='F')[i])
            else: args.append(ops.index(d, [m(float(i + 1))]))
        r = I.call(f, args, 1); res.append(r[0] if r else None)
    if uni:
        if any(r is None for r in res): return None
        vals = [num(r) for r in res]
        return m(np.array([v.ravel()[0] for v in vals]).reshape(sh, order='F')) if vals else np.zeros(sh)
    o = np.empty(sh, object)
    for i, r in enumerate(res): o[np.unravel_index(i, sh, order='F')] = r
    return Cell(o)
BI['cellfun'] = lambda I, a, n: _fapply(I, a, n, True); BI['arrayfun'] = lambda I, a, n: _fapply(I, a, n, False)
BI['num2cell'] = lambda I, a, n: Cell(np.array([[m(v) for v in r] for r in A(a[0])], object))

# ---------- workspace & control
@bi('error')
def _(I, a, n):
    need(a, 1, 'error'); ident = ''
    if len(a) > 1 and re.fullmatch(r'[A-Za-z]\w*(:\w+)+', str(a[0])): ident, a = str(a[0]), a[1:]
    msg = sprintf_impl(a[0], a[1:]) if len(a) > 1 or '%' in str(a[0]) or '\\' in str(a[0]) else str(a[0])
    sc = I.stack[-1]; raise MError(msg, None, ident)
@bi('warning')
def _(I, a, n):
    if not a or str(a[0]).lower() in ('on', 'off', 'query'): return
    if len(a) > 1 and re.fullmatch(r'[A-Za-z]\w*(:\w+)+', str(a[0])): a = a[1:]
    I.warn(sprintf_impl(a[0], a[1:]))
BI['lasterr'] = lambda I, a, n: Char(I.lasterr)
BI['nargin'] = lambda I, a, n: m(float(I.stack[-1].nargin)); BI['nargout'] = lambda I, a, n: m(float(I.stack[-1].nargout))
@bi('exist')
def _(I, a, n):
    nm = str(a[0]); sc = I.stack[-1]
    if I.get(sc, nm) is not None: return m(1.0)
    if nm + '.m' in I.files or I.userfunc(nm): return m(2.0)
    return m(5.0 if nm in BI and not (I.strict and nm in STRICT_UNDEFINED) else 0.0)
@bi('eval')
def _(I, a, n):
    try: I.run(str(a[0]))
    except Exception as e:
        if len(a) > 1: I.run(str(a[1]))
        else: raise
@bi('clear')
def _(I, a, n):
    sc = I.stack[-1]; names = [str(x) for x in a]
    if not names or names[0] in ('all', 'variables', '-all'):
        sc.v.clear(); I.plot.clear_state() if names and names[0] == 'all' else None
        if names: I.fcache.clear()
    elif names[0] == 'functions': I.fcache.clear()
    else:
        for x in names: sc.v.pop(x, None)
BI['clc'] = lambda I, a, n: I.w('\f')
@bi('format')
def _(I, a, n):
    F = I.fmt; w = [str(x).lower() for x in a]
    if not w: F.long = False; F.compact = False
    for x in w:
        if x == 'long': F.long = True
        elif x == 'short': F.long = False
        elif x == 'compact': F.compact = True
        elif x == 'loose': F.compact = False
for _n in ('more', 'echo', 'shg', 'drawnow', 'beep', 'rehash'): BI[_n] = lambda I, a, n: None
@bi('who')
def _(I, a, n):
    v = sorted(I.stack[-1].v)
    if v: I.w('\nYour variables are:\n\n' + '  '.join(v) + '\n\n')
@bi('whos')
def _(I, a, n):
    v = I.stack[-1].v
    if not v: return
    rows = []
    for k in sorted(v):
        x = v[k]; r, c = shape(x); b = {'double': 8, 'logical': 1, 'char': 2}.get(cls(x), 0) * r * c * (2 if np.iscomplexobj(x) else 1)
        rows.append((k, f'{r}x{c}', str(b), cls(x)))
    w = max(4, max(len(x[0]) for x in rows))
    I.w(f'  {"Name".ljust(w)}      Size            Bytes  Class     Attributes\n\n')
    for k, sz, b, c in rows: I.w(f'  {k.ljust(w)}      {sz.ljust(10)}{b.rjust(10)}  {c.ljust(10)}\n')
    I.w('\n')
_t0 = [time.time()]
@bi('tic')
def _(I, a, n): _t0[0] = time.time()
@bi('toc')
def _(I, a, n):
    d = time.time() - _t0[0]
    if n == 0: I.w(f'Elapsed time is {d:.6f} seconds.\n')
    else: return m(d)
@bi('input')
def _(I, a, n):
    s = I.host.input(str(a[0]) if a else '')
    if len(a) > 1: return Char(s)
    I.exec_text('in__tmp = [' + s + '];'); return I.base.v.pop('in__tmp', np.zeros((0, 0)))
BI['pause'] = lambda I, a, n: I.host.pause(float(np.real(scalar(a[0]))) if a else 0)
BI['keyboard'] = lambda I, a, n: None

from . import lti, plotting, ode, lab   # registers more builtins
