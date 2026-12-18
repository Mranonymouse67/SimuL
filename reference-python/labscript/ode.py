import numpy as np
from .values import *
from .errors import MError
from .builtins import bi, A, I_, need

_Ac = [[1/5], [3/40, 9/40], [44/45, -56/15, 32/9], [19372/6561, -25360/2187, 64448/6561, -212/729],
       [9017/3168, -355/33, 46732/5247, 49/176, -5103/18656], [35/384, 0, 500/1113, 125/192, -2187/6784, 11/84]]
_Cc = np.array([1/5, 3/10, 4/5, 8/9, 1, 1])
_E = np.array([71/57600, 0, -71/16695, 71/1920, -17253/339200, 22/525, -1/40])
_BI = np.array([[1, -183/64, 37/12, -145/128], [0, 0, 0, 0], [0, 1500/371, -1000/159, 1000/371], [0, -125/32, 125/12, -375/64],
                [0, 9477/3392, -729/106, 25515/6784], [0, -11/7, 11/3, -55/28], [0, 3/2, -4, 5/2]])

def ntrp(ti, t, y, h, f):
    s = (np.asarray(ti) - t) / h; P = np.vstack([s, s ** 2, s ** 3, s ** 4])
    return y[:, None] + f @ (h * _BI) @ P

def ode45(fun, tspan, y0, rtol=1e-3, atol=1e-6, hmax=None, h0=None, refine=4):
    tspan = np.asarray(tspan, float).ravel(); t0, tf = tspan[0], tspan[-1]; tdir = np.sign(tf - t0) or 1.0
    y = np.asarray(y0, float).ravel().copy(); neq = y.size; t = t0
    hmax = abs(0.1 * (tf - t0)) if hmax is None else hmax; htspan = abs(tf - t0); thr = atol / rtol; pw = 1 / 5
    f = np.zeros((neq, 7)); f[:, 0] = np.asarray(fun(t, y), float).ravel()
    hmin = 16 * np.spacing(abs(t)); absh = min(hmax, htspan)
    if h0: absh = min(hmax, abs(h0))
    else:
        rh = np.linalg.norm(f[:, 0] / np.maximum(np.abs(y), thr), np.inf) / (0.8 * rtol ** pw)
        if absh * rh > 1: absh = 1 / rh
    absh = max(absh, hmin); T, Y = [t], [y.copy()]; multi = tspan.size > 2; nxt = 1; done = False; steps = 0
    while not done and steps < 200000:
        hmin = 16 * np.spacing(abs(t)); absh = min(hmax, max(hmin, absh)); h = tdir * absh
        if 1.1 * absh >= abs(tf - t): h = tf - t; absh = abs(h); done = True
        nofailed = True
        while True:
            for k in range(6):
                f[:, k + 1] = np.asarray(fun(t + _Cc[k] * h, y + h * (f[:, :k + 1] @ np.array(_Ac[k]))), float).ravel()
            tnew = tf if done else t + h; h = tnew - t
            ynew = y + h * (f[:, :6] @ np.array(_Ac[5])); f[:, 6] = np.asarray(fun(tnew, ynew), float).ravel()
            err = absh * np.linalg.norm((f @ _E) / np.maximum(np.maximum(np.abs(y), np.abs(ynew)), thr), np.inf)
            if err <= rtol: break
            if absh <= hmin: break
            if nofailed: nofailed = False; absh = max(hmin, absh * max(0.1, 0.8 * (rtol / err) ** pw))
            else: absh = max(hmin, 0.5 * absh)
            h = tdir * absh; done = False
        steps += 1
        if multi:
            while nxt < tspan.size and tdir * (tspan[nxt] - tnew) <= 0:
                T.append(tspan[nxt]); Y.append(ntrp([tspan[nxt]], t, y, h, f)[:, 0]); nxt += 1
        else:
            if refine > 1:
                tr = t + (tnew - t) * np.arange(1, refine) / refine; yr = ntrp(tr, t, y, h, f)
                for a, b in zip(tr, yr.T): T.append(a); Y.append(b)
            T.append(tnew); Y.append(ynew.copy())
        if nofailed:
            temp = 1.25 * (err / rtol) ** pw; absh = absh / temp if temp > 0.2 else 5.0 * absh
        t, y = tnew, ynew; f[:, 0] = f[:, 6]
    return np.array(T), np.array(Y)

@bi('odeset')
def _(I, a, n):
    d = {}
    for k in range(0, len(a) - 1, 2): d[str(a[k])] = a[k + 1]
    return Struct(d)
@bi('ode45')
def _(I, a, n):
    need(a, 3, 'ode45'); f = a[0]; f = str(f) if isinstance(f, Char) else f
    o = a[3].d if len(a) > 3 and isinstance(a[3], Struct) else {}
    g = lambda k, d: float(np.real(scalar(o[k]))) if k in o and num(o[k]).size else d
    def rhs(t, y):
        r = I.call(f, [m(float(t)), m(y.reshape(-1, 1))], 1)
        if not r: raise MError('ODE function returned no value.', 'ode45')
        return A(r[0]).ravel()
    T, Y = ode45(rhs, A(a[1]).ravel(), A(a[2]).ravel(), g('RelTol', 1e-3), g('AbsTol', 1e-6), g('MaxStep', None), g('InitialStep', None), int(g('Refine', 4)))
    if n == 0: I.plot.plot([m(T.reshape(-1, 1)), m(Y)]); return None
    return (m(T.reshape(-1, 1)), m(Y))
