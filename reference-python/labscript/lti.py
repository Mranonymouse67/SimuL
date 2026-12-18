import numpy as np
from .values import *
from .errors import MError
from .builtins import bi, A, I_, need, trim
from . import display

def _expm(M, q=8):
    """Scaling-and-squaring Pade (Golub & Van Loan 11.3.1); no scipy needed."""
    n = M.shape[0]; nrm = np.linalg.norm(M, 1); s = max(0, int(np.ceil(np.log2(nrm / 0.5)))) if nrm > 0.5 else 0
    X0 = M / 2.0 ** s; c = 0.5; X = X0.copy(); N = np.eye(n) + c * X0; D = np.eye(n) - c * X0
    for k in range(2, q + 1):
        c = c * (q - k + 1) / (k * (2 * q - k + 1)); X = X0 @ X; N = N + c * X; D = D + (-1) ** k * c * X
    E = np.linalg.solve(D, N)
    for _ in range(s): E = E @ E
    return E

class LTI:
    cname = 'lti'
    def index(s, args): return s

def _fmt(x): return f'{x:.4g}'
def polystr(c, var='s'):
    c = trim(np.real_if_close(np.asarray(c))); n = len(c) - 1
    if n < 0: return '0'
    out = ''
    for k, a in enumerate(c):
        p = n - k
        if a == 0 and n > 0: continue
        mag = abs(a); co = '' if (mag == 1 and p > 0) else _fmt(mag)
        t = co + (' ' if co and p > 0 else '') + (var if p >= 1 else '') + (f'^{p}' if p > 1 else '')
        sign = '-' if a < 0 else '+'
        out += (('-' if sign == '-' else '') + t) if not out else f' {sign} {t}'
    return out or '0'

class TF(LTI):
    cname = 'tf'
    def __init__(s, num, den, Ts=0.0):
        n = trim(np.atleast_1d(num)); d = trim(np.atleast_1d(den))
        if d.size == 0: raise MError('Denominator must not be zero.', 'tf')
        s.num = n if n.size else np.zeros(1); s.den = d; s.Ts = float(Ts); s.name = ''
        if np.iscomplexobj(s.num) and not np.any(s.num.imag): s.num = s.num.real
        if np.iscomplexobj(s.den) and not np.any(s.den.imag): s.den = s.den.real
    def display(s, F):
        v = 'z' if s.Ts else 's'; n, d = polystr(s.num, v), polystr(s.den, v); w = max(len(n), len(d))
        t = f'\nTransfer function:\n{n.center(w) if False else (" " * ((w - len(n)) // 2) + n)}\n{"-" * w}\n{d}\n'
        if s.Ts: t += f'\nSampling time: {s.Ts:g}\n'
        return t + '\n'

class SS(LTI):
    cname = 'ss'
    def __init__(s, A_, B, C, D, Ts=0.0): s.A, s.B, s.C, s.D, s.Ts, s.name = A_, B, C, D, float(Ts), ''
    def display(s, F):
        def blk(nm, M, rl, cl):
            f = lambda v: f'{v:.4g}'; cells = [[f(v) for v in r] for r in M]
            w = [max(len(cl[j]), max(len(cells[i][j]) for i in range(len(M)))) + 2 for j in range(M.shape[1])]
            rw = max(len(x) for x in rl) + 2
            t = f'{nm} = \n' + ' ' * (rw + 3) + ''.join(cl[j].rjust(w[j]) for j in range(len(w))) + '\n'
            for i, r in enumerate(cells): t += '   ' + rl[i].ljust(rw) + ''.join(r[j].rjust(w[j]) for j in range(len(w))) + '\n'
            return t + ' \n'
        n, mi, p = s.A.shape[0], s.B.shape[1], s.C.shape[0]
        xs = [f'x{i + 1}' for i in range(n)]; us = [f'u{i + 1}' for i in range(mi)]; ys = [f'y{i + 1}' for i in range(p)]
        t = (blk('a', s.A, xs, xs) + blk('b', s.B, xs, us) + blk('c', s.C, ys, xs) + blk('d', s.D, ys, us)) if n else blk('d', s.D, ys, us)
        return t + ('Continuous-time model.\n\n' if not s.Ts else f'Sampling time: {s.Ts:g}\nDiscrete-time model.\n\n')

def tf2ss(num, den):
    n = trim(np.atleast_1d(num)).astype(float); d = trim(np.atleast_1d(den)).astype(float)
    if n.size > d.size: raise MError('Transfer function is not proper.', 'tf2ss')
    n = np.concatenate([np.zeros(d.size - n.size), n]) / d[0]; d = d / d[0]; k = d.size - 1
    if k == 0: return np.zeros((0, 0)), np.zeros((0, 1)), np.zeros((1, 0)), np.array([[n[0]]])
    Am = np.zeros((k, k)); Am[0, :] = -d[1:]; Am[1:, :-1] = np.eye(k - 1)
    B = np.zeros((k, 1)); B[0, 0] = 1
    return Am, B, (n[1:] - n[0] * d[1:]).reshape(1, -1), np.array([[n[0]]])
def charpoly(M):
    n = M.shape[0]; c = [1.0]; Mk = np.zeros_like(M, float); I_ = np.eye(n)
    for k in range(1, n + 1):
        Mk = M @ Mk + c[-1] * I_; c.append(-np.trace(M @ Mk) / k)
    return np.array(c)
def ss2tf(Am, B, C, D):
    k = Am.shape[0]; d = charpoly(Am) if k else np.ones(1)
    n = charpoly(Am - B @ C) + (D[0, 0] - 1) * d if k else np.array([D[0, 0]])
    return np.real_if_close(n), np.real_if_close(d)
def to_tf(s): return s if isinstance(s, TF) else TF(*ss2tf(s.A, s.B, s.C, s.D), s.Ts)
def to_ss(s):
    if isinstance(s, SS): return s.A, s.B, s.C, s.D
    return tf2ss(s.num, s.den)
def padnum(n, d): return np.concatenate([np.zeros(max(len(d) - len(n), 0)), n])

def _tf(x):
    if isinstance(x, TF): return x
    if isinstance(x, SS): return to_tf(x)
    v = num(x); 
    if v.size != 1: raise MError('MIMO/matrix operands are not supported in this build.')
    return TF([v.ravel()[0]], [1.0])
def binop(op, a, b):
    x, y = _tf(a), _tf(b)
    if op in ('+', '-'):
        f = np.polyadd if op == '+' else np.polysub
        if x.den.size == y.den.size and np.allclose(x.den, y.den): return TF(f(x.num, y.num), x.den, x.Ts or y.Ts)
        return TF(f(np.polymul(x.num, y.den), np.polymul(y.num, x.den)), np.polymul(x.den, y.den), x.Ts or y.Ts)
    if op in ('*', '.*'): return TF(np.polymul(x.num, y.num), np.polymul(x.den, y.den), x.Ts or y.Ts)
    if op in ('/', './'): return TF(np.polymul(x.num, y.den), np.polymul(x.den, y.num), x.Ts or y.Ts)
    if op in ('^', '.^'):
        k = int(np.real(scalar(b)))
        if k < 0: x, k = TF(x.den, x.num, x.Ts), -k
        n, d = np.ones(1), np.ones(1)
        for _ in range(k): n, d = np.polymul(n, x.num), np.polymul(d, x.den)
        return TF(n, d, x.Ts)
    raise MError(f"Undefined function or method '{ops_name(op)}' for input arguments of type 'tf'.")
def ops_name(op):
    from .ops import NAMES; return NAMES.get(op, op)
def unop(op, a):
    if op == '-': t = _tf(a); return TF(-t.num, t.den, t.Ts)
    if op == '+': return a
    raise MError("Undefined function or method 'not' for input arguments of type 'tf'.")

# ---------- constructors / algebra
def model_options(a, i, fn):
    """Sample time from an optional positional Ts at a[i] plus property/value pairs; delays are rejected, label properties ignored."""
    ts = 0.0
    if i < len(a) and isinstance(a[i], np.ndarray): ts = float(np.real(scalar(a[i]))); i += 1
    if (len(a) - i) % 2: raise MError('Property/value pairs must come in pairs.', fn)
    while i + 1 < len(a):
        if not isinstance(a[i], Char): raise MError('Property names must be strings.', fn)
        p = str(a[i]); q = p.lower(); val = a[i + 1]
        if q in ('inputdelay', 'outputdelay', 'iodelay'):
            if not isinstance(val, np.ndarray): raise MError('Delay values must be numeric.', fn)
            if np.any(np.real(val) != 0): raise MError(f"Time delays are not supported in this build (property '{p}').", fn)
        elif q == 'ts': ts = float(np.real(scalar(val)))
        elif q in ('name', 'notes', 'userdata', 'inputname', 'outputname'): pass
        else: raise MError(f"Property '{p}' is not supported in this build.", fn)
        i += 2
    return ts
@bi('tf')
def _(I, a, n):
    need(a, 1, 'tf')
    if isinstance(a[0], Char):
        if str(a[0]) == 's': return TF([1, 0], [1])
        if str(a[0]) == 'z': return TF([1, 0], [1], 1.0)
    if isinstance(a[0], SS): return to_tf(a[0])
    if isinstance(a[0], TF): return a[0]
    if len(a) == 1: return TF(A(a[0]).ravel(), [1.0])
    for x in a[:2]:
        if not isinstance(x, np.ndarray): raise MError('Numerator and denominator must be numeric row vectors (MIMO is not supported in this build).', 'tf')
    return TF(A(a[0]).ravel(), A(a[1]).ravel(), model_options(a, 2, 'tf'))
@bi('ss')
def _(I, a, n):
    if len(a) == 1: s = a[0]; return s if isinstance(s, SS) else SS(*tf2ss(s.num, s.den), s.Ts)
    return SS(*(A(x).astype(float) for x in a[:4]), model_options(a, 4, 'ss'))
@bi('tf2ss')
def _(I, a, n): r = tf2ss(A(a[0]).ravel(), A(a[1]).ravel()); return tuple(m(x) for x in r)
@bi('ss2tf')
def _(I, a, n):
    nn, d = ss2tf(*(A(x).astype(float) for x in a[:4])); return (m(padnum(nn, d)), m(d))
@bi('tf2zp')
def _(I, a, n):
    nn, d = trim(A(a[0]).ravel()), trim(A(a[1]).ravel())
    return (m(simp(np.roots(nn)).reshape(-1, 1)) if nn.size > 1 else np.zeros((0, 1)), m(simp(np.roots(d)).reshape(-1, 1)) if d.size > 1 else np.zeros((0, 1)), m(nn[0] / d[0]))
@bi('zp2tf')
def _(I, a, n):
    z, p, k = A(a[0]).ravel(), A(a[1]).ravel(), scalar(a[2]); d = np.real_if_close(np.poly(p)); nn = np.real_if_close(k * np.poly(z))
    return (m(padnum(np.atleast_1d(nn), d)), m(np.atleast_1d(d)))

def _legacy_or_sys(a):
    if isinstance(a[0], LTI): return _tf(a[0]), a[1:], False
    return TF(A(a[0]).ravel(), A(a[1]).ravel()), a[2:], True
def _two(a, fn):
    if isinstance(a[0], LTI) or isinstance(a[1], LTI) or (len(a) == 2 or isinstance(a[2], Char)):
        return _tf(a[0]), _tf(a[1]), a[2:], False
    return TF(A(a[0]).ravel(), A(a[1]).ravel()), TF(A(a[2]).ravel(), A(a[3]).ravel()), a[4:], True
def _ret(t, legacy):
    return (m(padnum(t.num, t.den)), m(t.den)) if legacy else t
@bi('series')
def _(I, a, n): x, y, _r, lg = _two(a, 'series'); return _ret(binop('*', x, y), lg)
@bi('parallel')
def _(I, a, n): x, y, _r, lg = _two(a, 'parallel'); return _ret(binop('+', x, y), lg)
def _fb(g, h, sign):
    return TF(np.polymul(g.num, h.den), np.polyadd(np.polymul(g.den, h.den), -sign * np.polymul(g.num, h.num)), g.Ts or h.Ts)
@bi('feedback')
def _(I, a, n):
    need(a, 1, 'feedback')
    if isinstance(a[0], LTI) or (len(a) >= 2 and isinstance(a[1], LTI)):
        g = _tf(a[0]); h = _tf(a[1]) if len(a) > 1 else TF([1.0], [1.0]); sg = float(np.real(scalar(a[2]))) if len(a) > 2 else -1.0
        return _fb(g, h, 1.0 if sg == 1 else -1.0)
    g = TF(A(a[0]).ravel(), A(a[1]).ravel()); h = TF(A(a[2]).ravel(), A(a[3]).ravel()); sg = float(np.real(scalar(a[4]))) if len(a) > 4 else -1.0
    return _ret(_fb(g, h, 1.0 if sg == 1 else -1.0), True)
@bi('cloop')
def _(I, a, n):
    g = TF(A(a[0]).ravel(), A(a[1]).ravel()); sg = float(np.real(scalar(a[2]))) if len(a) > 2 else -1.0
    return _ret(_fb(g, TF([1.0], [1.0]), 1.0 if sg == 1 else -1.0), True)
@bi('pole')
def _(I, a, n): t = _tf(a[0]); return m(simp(np.roots(t.den)).reshape(-1, 1)) if t.den.size > 1 else np.zeros((0, 1))
@bi('zero')
def _(I, a, n): t = _tf(a[0]); return m(simp(np.roots(t.num)).reshape(-1, 1)) if t.num.size > 1 else np.zeros((0, 1))
@bi('dcgain')
def _(I, a, n):
    t, rest, lg = _legacy_or_sys(a)
    with np.errstate(all='ignore'): return m(simp(np.polyval(t.num, 0.0 if not t.Ts else 1.0) / np.polyval(t.den, 0.0 if not t.Ts else 1.0)))
@bi('evalfr')
def _(I, a, n): t = _tf(a[0]); s = scalar(a[1]); return m(simp(np.polyval(t.num, s) / np.polyval(t.den, s)))
@bi('tfdata')
def _(I, a, n):
    t = _tf(a[0]); nn = m(padnum(t.num, t.den)); dd = m(t.den)
    if len(a) > 1 and str(a[1]) == 'v': return (nn, dd)
    def c(v): a = np.empty((1, 1), dtype=object); a[0, 0] = v; return Cell(a)
    return (c(nn), c(dd))
@bi('ctrb')
def _(I, a, n):
    Am, B = A(a[0]), A(a[1]); return m(np.hstack([np.linalg.matrix_power(Am, k) @ B for k in range(Am.shape[0])]))
@bi('obsv')
def _(I, a, n):
    Am, C = A(a[0]), A(a[1]); return m(np.vstack([C @ np.linalg.matrix_power(Am, k) for k in range(Am.shape[0])]))
@bi('acker')
def _(I, a, n):
    Am, B, p = A(a[0]), A(a[1]), A(a[2]).ravel(); k = Am.shape[0]
    Cm = np.hstack([np.linalg.matrix_power(Am, i) @ B for i in range(k)]); c = np.poly(p)
    phi = sum(c[i] * np.linalg.matrix_power(Am, k - i) for i in range(k + 1))
    return m(simp(np.eye(k)[-1:] @ np.linalg.inv(Cm) @ phi))
@bi('damp')
def _(I, a, n):
    t = _tf(a[0]); p = np.roots(t.den); wn = np.abs(p); z = np.where(wn > 0, -np.real(p) / np.where(wn > 0, wn, 1), -np.sign(np.real(p)))
    if n >= 1: return (m(wn.reshape(-1, 1)), m(z.reshape(-1, 1)))
    I.w('        Eigenvalue          Damping     Freq. (rad/s)   \n')
    for pi, zi, wi in zip(p, z, wn):
        ev = f'{pi.real:.2e}' + (f' {"+" if pi.imag >= 0 else "-"} {abs(pi.imag):.2e}i' if pi.imag else '')
        I.w(f'  {ev.ljust(24)}{zi:.2e}        {wi:.2e}\n')

# ---------- time responses
def simulate(Am, B, C, D, u, t, x0=None):
    n = Am.shape[0]; N = len(t); y = np.zeros((N, C.shape[0] if n else D.shape[0])); X = np.zeros((N, n))
    u = u.reshape(N, -1)
    if n == 0: return (u @ D.T), X
    x = np.zeros(n) if x0 is None else x0.astype(float); cache = {}; mi = B.shape[1]
    for k in range(N):
        X[k] = x; y[k] = C @ x + D @ u[k]
        if k < N - 1:
            dt = t[k + 1] - t[k]; key = round(dt, 12)
            if key not in cache:
                M = np.zeros((n + 2 * mi, n + 2 * mi)); M[:n, :n] = Am; M[:n, n:n + mi] = B; M[n:n + mi, n + mi:] = np.eye(mi)
                E = _expm(M * dt); cache[key] = (E[:n, :n], E[:n, n:n + mi], E[:n, n + mi:] / dt)
            Ad, G1, G2 = cache[key]; x = Ad @ x + G1 @ u[k] + G2 @ (u[k + 1] - u[k])
    return y, X

def auto_tf_end(poles):
    p = np.asarray(poles, complex)
    if p.size == 0: return 1.0, 0.0
    wmax = np.abs(p).max(); re = np.abs(p.real); nz = re[re > 1e-8 * max(1.0, wmax)]
    if nz.size: tf = 7.0 / nz.min()
    elif wmax > 0: tf = 10 * 2 * np.pi / wmax
    else: tf = 10.0
    return float(tf), float(wmax)
def auto_t(systems):
    tf_, wm = 0.0, 0.0
    for s in systems:
        Am = to_ss(s)[0]; a, w = auto_tf_end(np.linalg.eigvals(Am) if Am.size else []); tf_, wm = max(tf_, a), max(wm, w)
    dt = tf_ / 500.0
    if wm > 0: dt = min(dt, 2 * np.pi / (20 * wm))
    N = min(int(tf_ / dt) + 1, 20000); return np.linspace(0, tf_, N)

def _parse(I, a, fn, legacy_extra=1):
    names = list(I.argn); systems, nm, sty, i = [], [], [], 0
    if isinstance(a[0], LTI):
        while i < len(a) and isinstance(a[i], LTI):
            systems.append(a[i]); nm.append(names[i] if i < len(names) and names[i] else 'sys'); i += 1
            if i < len(a) and isinstance(a[i], Char): sty.append(str(a[i])); i += 1
            else: sty.append(None)
        return systems, nm, sty, list(a[i:]), False
    if len(a) >= 4 and all(isinstance(x, np.ndarray) for x in a[:4]) and fn not in ('lsim',) or (fn == 'lsim' and len(a) >= 6):
        s = SS(*(A(x).astype(float) for x in a[:4])); return [s], ['sys'], [None], list(a[4:]), True
    return [TF(A(a[0]).ravel(), A(a[1]).ravel())], ['sys'], [None], list(a[2:]), True

def _tgrid(systems, rest):
    for r in reversed(rest):
        if isinstance(r, np.ndarray) and r.size >= 1:
            v = r.ravel().astype(float)
            if v.size == 1:
                base = auto_t(systems); dt = base[1] - base[0] if base.size > 1 else v[0] / 500
                return np.linspace(0, v[0], max(int(v[0] / dt) + 1, 2))
            return v
    return auto_t(systems)

def _respond(I, a, n, fn):
    need(a, 1, fn); systems, nm, sty, rest, legacy = _parse(I, a, fn); t = _tgrid(systems, rest)
    if legacy and len(rest) >= 2 and isinstance(systems[0], SS): pass
    ys, xs = [], []
    for s in systems:
        Am, B, C, D = to_ss(s)
        if fn == 'step': y, x = simulate(Am, B, C, D, np.ones((len(t), 1)), t)
        else: y, x = simulate(Am, B, C, D, np.zeros((len(t), 1)), t, B[:, 0] if Am.size else None)
        ys.append(y[:, 0]); xs.append(x)
    if n == 0:
        curves = []
        for s, y, nme, st in zip(systems, ys, nm, sty):
            yss = float(np.real(np.polyval(to_tf(s).num, 0) / np.polyval(to_tf(s).den, 0))) if fn == 'step' and abs(np.polyval(to_tf(s).den, 0)) > 1e-12 else None
            curves.append(dict(x=t, y=y, name=nme, style=st, meta=dict(yss=yss)))
        I.plot.lti_plot(fn, curves); return None
    y = m(ys[0].reshape(-1, 1)); tt = m(t.reshape(-1, 1)); x = m(xs[0])
    return (y, x, tt) if legacy else (y, tt, x)

@bi('step')
def _(I, a, n): return _respond(I, a, n, 'step')
@bi('impulse')
def _(I, a, n): return _respond(I, a, n, 'impulse')
@bi('lsim')
def _(I, a, n):
    need(a, 3, 'lsim'); systems, nm, sty, rest, legacy = _parse(I, a, 'lsim')
    u = A(rest[0]).ravel().astype(float); t = A(rest[1]).ravel().astype(float)
    x0 = A(rest[2]).ravel() if len(rest) > 2 else None
    Am, B, C, D = to_ss(systems[0]); y, x = simulate(Am, B, C, D, u.reshape(-1, 1), t, x0)
    if n == 0:
        I.plot.lti_plot('lsim', [dict(x=t, y=y[:, 0], name=nm[0], style=sty[0], meta={}), dict(x=t, y=u, name='input', style='g', meta={'input': True})]); return None
    return (m(y[:, :1]), m(x)) if legacy else (m(y[:, :1]), m(t.reshape(-1, 1)), m(x))

# ---------- frequency responses
def freqresp(t, w):
    s = 1j * w if not t.Ts else np.exp(1j * w * t.Ts)
    with np.errstate(all='ignore'): return np.polyval(t.num, s) / np.polyval(t.den, s)
def auto_w(t):
    f = [abs(r) for r in np.concatenate([np.roots(t.den) if t.den.size > 1 else [], np.roots(t.num) if t.num.size > 1 else []]) if abs(r) > 1e-8]
    if t.Ts: return np.logspace(-3, np.log10(np.pi / t.Ts), 400)
    lo, hi = (min(f), max(f)) if f else (1.0, 1.0)
    lo, hi = 10 ** (np.floor(np.log10(lo)) - 1), 10 ** (np.ceil(np.log10(hi)) + 1)
    return np.logspace(np.log10(lo), np.log10(hi), int(max(200, 30 * np.log10(hi / lo))))
def _wvec(rest, t):
    for r in rest:
        if isinstance(r, Cell): return np.logspace(np.log10(scalar(r.a[0, 0])), np.log10(scalar(r.a[0, 1])), 200)
        if isinstance(r, np.ndarray) and r.size >= 1: return r.ravel().astype(float)
    return auto_w(t)
def _freq_common(I, a, fn):
    systems, nm, sty, rest, legacy = _parse(I, a, fn); ts = [to_tf(s) for s in systems]
    return ts, nm, sty, _wvec(rest, ts[0]), legacy
@bi('bode')
def _(I, a, n):
    need(a, 1, 'bode'); ts, nm, sty, w, legacy = _freq_common(I, a, 'bode'); h = freqresp(ts[0], w)
    if n == 0:
        I.plot.bode_plot([dict(w=w, h=freqresp(t, w), name=nme, style=st) for t, nme, st in zip(ts, nm, sty)]); return None
    return (m(np.abs(h).reshape(-1, 1)), m((np.unwrap(np.angle(h)) * 180 / np.pi).reshape(-1, 1)), m(w.reshape(-1, 1)))
@bi('nyquist')
def _(I, a, n):
    need(a, 1, 'nyquist'); ts, nm, sty, w, legacy = _freq_common(I, a, 'nyquist'); h = freqresp(ts[0], w)
    if n == 0:
        I.plot.lti_plot('nyquist', [dict(x=freqresp(t, w).real, y=freqresp(t, w).imag, name=nme, style=st, meta=dict(w=w)) for t, nme, st in zip(ts, nm, sty)]); return None
    return (m(h.real.reshape(-1, 1)), m(h.imag.reshape(-1, 1)), m(w.reshape(-1, 1)))

def _even(p):
    p = np.atleast_1d(p)[::-1]; q = np.zeros((len(p) + 1) // 2)
    for k in range(0, len(p), 2): q[k // 2] = p[k] * (-1) ** (k // 2)
    return q[::-1]  # descending in x = w^2
def _neg(p): p = np.atleast_1d(p).astype(float); k = np.arange(len(p))[::-1]; return p * (-1.0) ** k
def margins(t):
    nn, d = t.num.real.astype(float), t.den.real.astype(float)
    gm, wcg, pm, wcp = np.inf, np.nan, np.inf, np.nan
    # gain crossover |G|=1
    q = np.polysub(_even(np.polymul(nn, _neg(nn))), _even(np.polymul(d, _neg(d))))
    cands = []
    if q.size > 1 and np.any(q != 0):
        for x in np.roots(trim(q)):
            if abs(x.imag) < 1e-9 * max(1, abs(x)) and x.real > 0: cands.append(np.sqrt(x.real))
    best = None
    for w in cands:
        ph = np.angle(freqresp(t, np.array([w]))[0], deg=True); pmv = (ph + 180.0 + 180.0) % 360.0 - 180.0
        if best is None or abs(pmv) < abs(best[0]): best = (pmv, w)
    if best: pm, wcp = best
    # phase crossover Im(G)=0 with Re<0
    r = np.polymul(nn, _neg(d))[::-1]; im = np.zeros((len(r) + 1) // 2)
    for k in range(1, len(r), 2): im[(k - 1) // 2] = r[k] * (-1) ** ((k - 1) // 2)
    im = trim(im[::-1]); best = None
    if im.size > 1:
        for x in np.roots(im):
            if abs(x.imag) < 1e-9 * max(1, abs(x)) and x.real > 0:
                w = np.sqrt(x.real); g = freqresp(t, np.array([w]))[0]
                if g.real < 0 and (best is None or abs(np.log(1 / abs(g))) < abs(np.log(best[0]))): best = (1 / abs(g), w)
    if best: gm, wcg = best
    return gm, pm, wcg, wcp
@bi('margin')
def _(I, a, n):
    need(a, 1, 'margin'); t, rest, lg = _legacy_or_sys(a); gm, pm, wcg, wcp = margins(t)
    if n == 0:
        w = auto_w(t)
        for x in (wcg, wcp):
            if np.isfinite(x): w = np.sort(np.append(w, x))
        db = 20 * np.log10(gm) if np.isfinite(gm) else np.inf
        s1 = f'Gm = {db:.3g} dB (at {wcg:.3g} rad/sec)' if np.isfinite(gm) else 'Gm = Inf'
        s2 = f'Pm = {pm:.3g} deg (at {wcp:.3g} rad/sec)' if np.isfinite(pm) else 'Pm = Inf'
        I.plot.bode_plot([dict(w=w, h=freqresp(t, w), name=I.argn[0] if I.argn and I.argn[0] else 'sys', style=None)], margin=dict(wcg=wcg, wcp=wcp, text=f'Bode Diagram\n{s1}, {s2}')); return None
    return (m(gm), m(pm), m(wcg), m(wcp))

# ---------- root locus
def _match(prev, new):
    n = len(prev); res = np.zeros(n, complex); D = np.abs(prev[:, None] - new[None, :]); used_r, used_c = set(), set()
    for flat in np.argsort(D, axis=None):
        i, j = divmod(int(flat), n)
        if i in used_r or j in used_c: continue
        res[i] = new[j]; used_r.add(i); used_c.add(j)
        if len(used_r) == n: break
    return res
def locus(t, K=None):
    nn, d = t.num, t.den; deg = max(len(d), len(nn))
    def roots_at(k):
        p = np.polyadd(d, k * nn); p = np.concatenate([np.zeros(deg - len(p)), p]) if len(p) < deg else p
        r = np.roots(trim(p)); return r
    n = d.size - 1
    if K is None:
        scale = max(1.0, np.abs(np.concatenate([np.roots(d) if n else [0], np.roots(nn) if nn.size > 1 else [0]])).max())
        k0 = np.abs(d[-1] / nn[-1]) if nn[-1] != 0 and d[-1] != 0 else 1.0; kmax = max(k0, 1e-3)
        for _ in range(80):
            if np.abs(roots_at(kmax)).max() > 12 * scale or kmax > 1e12: break
            kmax *= 1.5
        K = np.concatenate([[0], np.logspace(np.log10(kmax) - 6, np.log10(kmax), 500)])
    K = np.asarray(K, float); R = np.zeros((n, len(K)), complex); R[:, 0] = np.sort_complex(roots_at(K[0]))[:n] if n else []
    for i in range(1, len(K)):
        r = roots_at(K[i])
        if len(r) != n: r = np.concatenate([r, np.full(n - len(r), np.inf)])[:n]
        R[:, i] = _match(R[:, i - 1], r)
    return R, K
@bi('rlocus')
def _(I, a, n):
    need(a, 1, 'rlocus'); systems, nm, sty, rest, legacy = _parse(I, a, 'rlocus'); t = to_tf(systems[0])
    K = rest[0].ravel() if rest and isinstance(rest[0], np.ndarray) and rest[0].size else None
    R, K = locus(t, K)
    if n == 0:
        I.plot.lti_plot('rlocus', [dict(x=r.real, y=r.imag, name=nm[0], style=sty[0], meta=dict(K=K, branch=i)) for i, r in enumerate(R)],
                        poles=np.roots(t.den) if t.den.size > 1 else [], zeros=np.roots(t.num) if t.num.size > 1 else [], tf=(t.num, t.den)); return None
    return (m(R), m(K.reshape(1, -1)))
def rlocfind_gain(t, s0):
    """Real gain K >= 0 whose closed-loop poles come closest to s0 (exact when s0 lies on the locus) [V against R2010a]."""
    with np.errstate(all='ignore'): k = -np.polyval(t.den, s0) / np.polyval(t.num, s0)
    if np.isfinite(k) and abs(np.imag(k)) < 1e-6 * max(1, abs(k)) and np.real(k) >= 0: return float(np.real(k))
    k0 = float(abs(k)) if np.isfinite(k) and abs(k) > 0 else 1.0
    def dist(kk):
        r = np.roots(np.polyadd(t.den, kk * t.num))
        return float(np.min(np.abs(r - s0))) if r.size else float('inf')
    grid = np.concatenate(([0.0], np.logspace(np.log10(k0) - 4, np.log10(k0) + 4, 2001))); ds = [dist(x) for x in grid]; i = int(np.argmin(ds))
    a, b = float(grid[max(i - 1, 0)]), float(grid[min(i + 1, len(grid) - 1)]); g = (np.sqrt(5) - 1) / 2
    c = b - g * (b - a); d = a + g * (b - a); fc, fd = dist(c), dist(d)
    for _ in range(120):
        if fc < fd: b, d, fd = d, c, fc; c = b - g * (b - a); fc = dist(c)
        else: a, c, fc = c, d, fd; d = a + g * (b - a); fd = dist(d)
    kb = (a + b) / 2
    return float(kb) if dist(kb) <= ds[i] else float(grid[i])
@bi('rlocfind')
def _(I, a, n):
    if not a: raise MError('Not enough input arguments.', 'rlocfind')
    t = _tf(a[0])
    if len(a) > 1: s0 = scalar(a[1])
    else:
        I.w('Select a point in the graphics window\n'); pts = I.host.ginput(I.plot.cur, 1)
        if not pts: raise MError('Interactive point selection is not available.', 'rlocfind')
        s0 = complex(pts[0][0], pts[0][1])
    k = rlocfind_gain(t, s0)
    if n == 0 and len(a) == 1: I.w(f'\nselected_point =\n\n   {s0.real:.4f} + {s0.imag:.4f}i\n\n')
    return (m(k), m(simp(np.roots(np.polyadd(t.den, k * t.num))).reshape(-1, 1)))
@bi('pzmap')
def _(I, a, n):
    systems, nm, sty, rest, legacy = _parse(I, a, 'pzmap'); t = to_tf(systems[0])
    p = np.roots(t.den) if t.den.size > 1 else np.zeros(0); z = np.roots(t.num) if t.num.size > 1 else np.zeros(0)
    if n == 0: I.plot.lti_plot('pzmap', [], poles=p, zeros=z, name=nm[0]); return None
    return (m(p.reshape(-1, 1)), m(z.reshape(-1, 1)))
