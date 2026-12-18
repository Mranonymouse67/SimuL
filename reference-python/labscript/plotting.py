import re
import numpy as np
from .values import *
from .errors import MError
from .builtins import bi, A, I_, need, BI

COLORS = [(0, 0, 1), (0, .5, 0), (1, 0, 0), (0, .75, .75), (.75, 0, .75), (.75, .75, 0), (.25, .25, .25)]
SPEC_COLORS = {'b': (0, 0, 1), 'g': (0, 1, 0), 'r': (1, 0, 0), 'c': (0, 1, 1), 'm': (1, 0, 1), 'y': (1, 1, 0), 'k': (0, 0, 0), 'w': (1, 1, 1)}
MARKERS = '.ox+*sdv^<>ph'
LABELS = {'step': ('Step Response', 'Time (sec)', 'Amplitude'), 'impulse': ('Impulse Response', 'Time (sec)', 'Amplitude'),
          'lsim': ('Linear Simulation Results', 'Time (sec)', 'Amplitude'), 'nyquist': ('Nyquist Diagram', 'Real Axis', 'Imaginary Axis'),
          'rlocus': ('Root Locus', 'Real Axis', 'Imaginary Axis'), 'pzmap': ('Pole-Zero Map', 'Real Axis', 'Imaginary Axis')}

def parse_spec(s):
    s = str(s); col = ls = mk = None; i = 0
    while i < len(s):
        if s[i:i + 2] in ('--', '-.'): ls = s[i:i + 2]; i += 2
        elif s[i] in '-:': ls = s[i]; i += 1
        elif s[i] in SPEC_COLORS and col is None: col = SPEC_COLORS[s[i]]; i += 1
        elif s[i] in MARKERS and mk is None: mk = s[i]; i += 1
        else: return None
    return col, ls, mk

class Ax:
    def __init__(s, pos=(1, 1, 1)): s.pos = pos; s.hold = False; s.reset()
    def reset(s):
        s.lines, s.texts, s.vlines, s.hlines = [], [], [], []
        s.title = s.xlabel = s.ylabel = ''; s.xlim = s.ylim = None; s.grid = False; s.xscale = s.yscale = 'linear'
        s.legend = None; s.kind = 'plot'; s.meta = {}; s.ci = 0; s.axis = ''; s.sgrid = None
    def color(s): c = COLORS[s.ci % 7]; s.ci += 1; return c

class Fig:
    def __init__(s, fid): s.id = fid; s.axes = {}; s.cur = None

def _num(v): return None if not np.isfinite(v) else float(v)
def _lst(a): return [None if not np.isfinite(v) else float(v) for v in np.asarray(a, float).ravel()]

def nice_ticks(lo, hi, log=False):
    if log:
        a, b = int(np.floor(np.log10(lo))), int(np.ceil(np.log10(hi))); return 10.0 ** a, 10.0 ** b, [10.0 ** k for k in range(a, b + 1)]
    if hi == lo: d = abs(lo) * 0.1 or 1.0; lo, hi = lo - d, hi + d
    span = hi - lo; base = 10 ** np.floor(np.log10(span))
    step = next(s * base for s in (0.1, 0.2, 0.5, 1, 2, 5, 10) if span / (s * base) <= 10)
    l, h = np.floor(lo / step + 1e-9) * step, np.ceil(hi / step - 1e-9) * step
    return float(l), float(h), [float(round(v, 12)) for v in np.arange(l, h + step / 2, step)]

class Plotter:
    def __init__(s, I): s.I = I; s.clear_state()
    def clear_state(s): s.figs, s.cur, s.dirty = {}, None, set()
    def fig(s):
        if s.cur is None or s.cur not in s.figs: s.new_fig()
        return s.figs[s.cur]
    def new_fig(s, n=None):
        n = n or (max(s.figs) + 1 if s.figs else 1)
        if n not in s.figs: s.figs[n] = Fig(n)
        s.cur = n; s.dirty.add(n); return s.figs[n]
    def ax(s, pos=None):
        f = s.fig(); pos = pos or f.cur or (1, 1, 1)
        if pos not in f.axes: f.axes[pos] = Ax(pos)
        f.cur = pos; s.dirty.add(f.id); return f.axes[pos]
    def fresh(s, pos=None):
        ax = s.ax(pos)
        if not ax.hold: ax.reset()
        return ax

    # ---- plot command
    def plot(s, args, xs='linear', ys='linear'):
        groups, props, i = [], {}, 0
        while i < len(args):
            a = args[i]
            if isinstance(a, Char):
                sp = parse_spec(a) if groups and groups[-1].get('spec') is None and not props else None
                if sp is not None: groups[-1]['spec'] = sp; i += 1; continue
                if i + 1 >= len(args): raise MError('Invalid line specification.', 'plot')
                props[str(a).lower()] = args[i + 1]; i += 2; continue
            if i + 1 < len(args) and not isinstance(args[i + 1], Char) and isinstance(args[i + 1], np.ndarray) and isinstance(a, np.ndarray):
                groups.append(dict(x=A(a), y=A(args[i + 1]))); i += 2
            else: groups.append(dict(x=None, y=A(a))); i += 1
        if not groups: raise MError('Not enough input arguments.', 'plot')
        ax = s.fresh(); ax.xscale, ax.yscale = xs, ys
        for g in groups:
            y = g['y']; x = g['x']
            if x is None:
                if np.iscomplexobj(y): x, y = y.real, y.imag
                else: x = None
            if y.ndim == 2 and y.shape[0] == 1: y = y.T
            if x is not None and x.shape[0] == 1: x = x.T
            if x is None: x = np.arange(1, y.shape[0] + 1, dtype=float).reshape(-1, 1)
            if x.shape[1] == 1 and y.shape[1] > 1 or y.shape[1] == 1 and x.shape[1] > 1: x = np.tile(x, (1, max(y.shape[1], 1))) if x.shape[1] == 1 else x
            if y.shape[1] == 1 and x.shape[1] > 1: y = np.tile(y, (1, x.shape[1]))
            if x.shape[0] != y.shape[0]: raise MError('Vectors must be the same lengths.', 'plot')
            sp = g.get('spec') or (None, None, None)
            for j in range(y.shape[1]):
                col = sp[0] or props.get('color') if not isinstance(props.get('color'), Char) else SPEC_COLORS.get(str(props['color']), None)
                if col is None and isinstance(props.get('color'), np.ndarray): col = tuple(props['color'].ravel())
                col = col or ax.color() if sp[0] is None and props.get('color') is None else (col or sp[0])
                ls = sp[1] or (str(props['linestyle']) if 'linestyle' in props else ('none' if sp[2] and not sp[1] else '-'))
                mk = sp[2] or (str(props['marker']) if 'marker' in props else None)
                ax.lines.append(dict(x=np.real(x[:, j]), y=np.real(y[:, j]), color=col, ls=ls, lw=float(np.real(scalar(props['linewidth']))) if 'linewidth' in props else 0.5,
                                     marker=mk, ms=float(np.real(scalar(props['markersize']))) if 'markersize' in props else 6, name='', meta={}))
        return None

    # ---- LTI plots
    def lti_plot(s, kind, curves, poles=(), zeros=(), **kw):
        ax = s.fresh(); ax.kind = kind; ax.title, ax.xlabel, ax.ylabel = LABELS[kind]
        if kind == 'rlocus': col = None
        for k, c in enumerate(curves):
            sp = parse_spec(c['style']) if c.get('style') else None
            col = (sp[0] if sp and sp[0] else None) or (COLORS[0] if kind == 'rlocus' and k == 0 and False else None)
            if col is None:
                if kind == 'rlocus': col = getattr(ax, '_rl', None) or ax.color(); ax._rl = col
                elif c['meta'].get('input'): col = SPEC_COLORS['g']
                else: col = ax.color()
            ls = (sp[1] if sp and sp[1] else '-'); mk = sp[2] if sp else None
            ax.lines.append(dict(x=np.real(c['x']), y=np.real(c['y']), color=col, ls=ls, lw=0.5, marker=mk, ms=6, name=c['name'], meta=dict(c['meta'], kind=kind)))
            if kind == 'nyquist':
                ax.lines.append(dict(x=np.real(c['x']), y=-np.real(c['y']), color=col, ls='--', lw=0.5, marker=None, ms=6, name=c['name'], meta=dict(kind='nyquist', mirror=True)))
        if kind == 'nyquist': ax.lines.append(dict(x=np.array([-1.0]), y=np.array([0.0]), color=SPEC_COLORS['r'], ls='none', lw=0.5, marker='+', ms=8, name='', meta=dict(kind='critical')))
        if kind in ('rlocus', 'pzmap'):
            col = getattr(ax, '_rl', None) or ax.color(); ax._rl = col
            for pts, mk in ((poles, 'x'), (zeros, 'o')):
                pts = np.asarray(pts, complex)
                if pts.size: ax.lines.append(dict(x=pts.real, y=pts.imag, color=col, ls='none', lw=0.5, marker=mk, ms=8, name='', meta=dict(kind='pz')))
            if kind == 'rlocus': ax.meta['tf'] = [list(map(float, np.real(kw['tf'][0]))), list(map(float, np.real(kw['tf'][1])))]
        s.dirty.add(s.cur)

    def bode_plot(s, curves, margin=None):
        f = s.fig(); a1 = s.fresh((2, 1, 1)); a2 = s.fresh((2, 1, 2)); f.cur = (2, 1, 2)
        for ax, lab in ((a1, 'Magnitude (dB)'), (a2, 'Phase (deg)')): ax.kind = 'bode'; ax.xscale = 'log'; ax.ylabel = lab
        a1.title = 'Bode Diagram'; a2.xlabel = 'Frequency (rad/sec)'
        for c in curves:
            sp = parse_spec(c['style']) if c.get('style') else None
            col = (sp[0] if sp and sp[0] else None) or a1.color(); a2.ci = a1.ci
            with np.errstate(all='ignore'):
                mag = 20 * np.log10(np.abs(c['h'])); ph = np.unwrap(np.angle(c['h'])) * 180 / np.pi
            for ax, y, q in ((a1, mag, 'mag'), (a2, ph, 'phase')):
                ax.lines.append(dict(x=c['w'], y=y, color=col, ls='-', lw=0.5, marker=None, ms=6, name=c['name'], meta=dict(kind='bode', q=q)))
        if margin:
            a1.title = margin['text']
            for x in (margin['wcg'], margin['wcp']):
                if np.isfinite(x): a1.vlines.append((float(x), 'k', '--')); a2.vlines.append((float(x), 'k', '--'))
            a1.hlines.append((0.0, 'k', '--')); a2.hlines.append((-180.0, 'k', '--'))
        s.dirty.add(f.id)

    # ---- serialization
    def lims(s, ax):
        xs = [l['x'] for l in ax.lines]; ys = [l['y'] for l in ax.lines]
        def rng(v, log):
            v = np.concatenate([np.asarray(q, float).ravel() for q in v]) if v else np.zeros(0)
            v = v[np.isfinite(v)]
            if log: v = v[v > 0]
            return (float(v.min()), float(v.max())) if v.size else None
        out = []
        for idx, (v, sc, man) in enumerate(((xs, ax.xscale, ax.xlim), (ys, ax.yscale, ax.ylim))):
            if man is not None: lo, hi = man; ticks = nice_ticks(lo, hi, sc == 'log')[2] if sc != 'log' or lo > 0 else []
            else:
                r = rng(v, sc == 'log')
                if r is None: lo, hi, ticks = 0.0, 1.0, [round(k / 10, 1) for k in range(11)] if sc == 'linear' else [1.0, 10.0]
                elif sc == 'log': lo, hi, ticks = nice_ticks(*r, log=True)
                elif ax.axis == 'tight' or (idx == 0 and ax.kind in ('step', 'impulse', 'lsim', 'bode')):
                    lo, hi = r; _, _, ticks = nice_ticks(lo, hi if hi > lo else lo + 1)
                    ticks = [t for t in ticks if lo - 1e-12 <= t <= hi + 1e-12]
                else:
                    lo, hi = r
                    if idx == 1 and ax.kind in ('step', 'impulse', 'lsim'): span = (hi - lo) or abs(hi) or 1; lo, hi = min(lo, 0), hi + 0.05 * span
                    lo, hi, ticks = nice_ticks(lo, hi)
            out.append((lo, hi, ticks))
        return out
    def scene(s, fid):
        f = s.figs[fid]; axes = []
        for pos, ax in f.axes.items():
            (xl, xh, xt), (yl, yh, yt) = s.lims(ax)
            axes.append(dict(pos=list(pos), kind=ax.kind, title=ax.title, xlabel=ax.xlabel, ylabel=ax.ylabel, xlim=[xl, xh], ylim=[yl, yh], xticks=xt, yticks=yt,
                             xscale=ax.xscale, yscale=ax.yscale, grid=ax.grid, legend=ax.legend, axis=ax.axis, sgrid=ax.sgrid, meta=ax.meta,
                             vlines=[list(v) for v in ax.vlines], hlines=[list(h) for h in ax.hlines],
                             lines=[dict(x=_lst(l['x']), y=_lst(l['y']), color=list(l['color']), ls=l['ls'], lw=l['lw'], marker=l['marker'], ms=l['ms'], name=l['name'],
                                         meta={k: (_lst(v) if isinstance(v, np.ndarray) else v) for k, v in l['meta'].items()}) for l in ax.lines],
                             texts=[dict(x=t[0], y=t[1], s=t[2]) for t in ax.texts]))
        return dict(id=fid, axes=axes)

    # ---- interaction helpers (engine side of data tips and menus)
    def tip(s, fid, axi, li, x, y):
        ax = list(s.figs[fid].axes.values())[axi]; l = ax.lines[li]
        lx, ly = np.asarray(l['x'], float), np.asarray(l['y'], float)
        (xl, xh, _), (yl, yh, _) = s.lims(ax)
        if ax.xscale == 'log': dx = (np.log10(np.maximum(lx, 1e-300)) - np.log10(max(x, 1e-300))) / max(np.log10(xh / xl), 1e-12)
        else: dx = (lx - x) / ((xh - xl) or 1)
        dy = (ly - y) / ((yh - yl) or 1); k = int(np.nanargmin(dx ** 2 + dy ** 2)); k0 = k
        kind = l['meta'].get('kind', ax.kind); name = l['name'] or 'sys'; px, py = float(lx[k]), float(ly[k]); lines = [f'System: {name}']
        if kind in ('step', 'impulse', 'lsim'): lines += [f'Time (sec): {px:.3g}', f'Amplitude: {py:.3g}']
        elif kind == 'bode': lines += [f'Frequency (rad/sec): {px:.3g}', (f'Magnitude (dB): {py:.3g}' if l['meta'].get('q') == 'mag' else f'Phase (deg): {py:.3g}')]
        elif kind == 'nyquist': lines += [f'Real: {px:.3g}', f'Imaginary: {py:.3g}'] + ([f'Frequency (rad/sec): {l["meta"]["w"][k]:.3g}'] if 'w' in l['meta'] and l['meta']['w'] is not None and not l['meta'].get('mirror') else [])
        elif kind == 'rlocus' and 'K' in l['meta']:
            p = complex(px, py); wn = abs(p); z = -p.real / wn if wn else 1.0; os_ = 100 * np.exp(-np.pi * z / np.sqrt(1 - z * z)) if 0 <= z < 1 else (0.0 if z >= 1 else float('inf'))
            lines += [f'Gain: {float(np.asarray(l["meta"]["K"])[k]):.3g}', f'Pole: {px:.3g} {"+" if py >= 0 else "-"} {abs(py):.3g}i', f'Damping: {z:.3g}', f'Overshoot (%): {os_:.3g}', f'Frequency (rad/sec): {wn:.3g}']
        else: lines = [f'X: {px:.4g}', f'Y: {py:.4g}']
        return dict(index=k0, x=px, y=py, lines=lines)

    def characteristics(s, fid, axi, li, item):
        ax = list(s.figs[fid].axes.values())[axi]; l = ax.lines[li]; t, y = np.asarray(l['x'], float), np.asarray(l['y'], float)
        yss = l['meta'].get('yss'); yss = y[-1] if yss is None else yss
        if item == 'peak':
            k = int(np.argmax(np.abs(y))); os_ = (y[k] - yss) / abs(yss) * 100 if yss else 0.0
            ln = ['Peak amplitude: %.3g' % y[k]] + (['Overshoot (%%): %.3g' % max(os_, 0)] if ax.kind == 'step' and l['meta'].get('yss') is not None else []) + ['At time (sec): %.3g' % t[k]]
            return dict(x=float(t[k]), y=float(y[k]), lines=ln)
        if item == 'steady': return dict(x=float(t[-1]), y=float(yss), lines=['Final value: %.3g' % yss])
        if item == 'settling':
            out = np.flatnonzero(np.abs(y - yss) > 0.02 * abs(yss if yss else 1)); k = min(out[-1] + 1, len(t) - 1) if out.size else 0
            return dict(x=float(t[k]), y=float(y[k]), lines=['Settling time (sec): %.3g' % t[k]])
        if item == 'rise':
            def cross(lv):
                idx = np.flatnonzero(y >= lv)
                if not idx.size: return float('nan')
                j = idx[0]; return float(t[j]) if j == 0 else float(np.interp(lv, [y[j - 1], y[j]], [t[j - 1], t[j]]))
            t1, t2 = cross(0.1 * yss), cross(0.9 * yss); return dict(x=t2, y=0.9 * yss, lines=['Rise time (sec): %.3g' % (t2 - t1)])
        raise MError('Unknown characteristic.', 'characteristics')

# ---------- command wrappers
def _P(I): return I.plot
@bi('plot')
def _(I, a, n): _P(I).plot(a)
@bi('semilogx')
def _(I, a, n): _P(I).plot(a, 'log', 'linear')
@bi('semilogy')
def _(I, a, n): _P(I).plot(a, 'linear', 'log')
@bi('loglog')
def _(I, a, n): _P(I).plot(a, 'log', 'log')
@bi('figure')
def _(I, a, n):
    f = _P(I).new_fig(I_(a[0]) if a else None)
    return m(float(f.id)) if n else None
BI['gcf'] = lambda I, a, n: m(float(_P(I).fig().id))
@bi('close')
def _(I, a, n):
    P = _P(I)
    if a and str(a[0]) == 'all': P.figs.clear(); P.cur = None
    elif a and not isinstance(a[0], Char): P.figs.pop(I_(a[0]), None); P.cur = max(P.figs) if P.figs else None
    elif P.cur in P.figs: P.figs.pop(P.cur); P.cur = max(P.figs) if P.figs else None
@bi('clf')
def _(I, a, n): f = _P(I).fig(); f.axes.clear(); f.cur = None; _P(I).dirty.add(f.id)
@bi('hold')
def _(I, a, n):
    ax = _P(I).ax(); w = str(a[0]).lower() if a else 'toggle'
    ax.hold = (not ax.hold) if w == 'toggle' else (w == 'on')
@bi('subplot')
def _(I, a, n):
    if len(a) == 1: v = str(int(np.real(scalar(a[0])))); r, c, p = int(v[0]), int(v[1]), int(v[2])
    else: r, c, p = I_(a[0]), I_(a[1]), I_(a[2])
    _P(I).ax((r, c, p))
def _label(attr):
    def g(I, a, n):
        need(a, 1, attr); ax = _P(I).ax(); setattr(ax, attr, str(a[0])); _P(I).dirty.add(_P(I).cur)
    return g
BI['title'] = _label('title'); BI['xlabel'] = _label('xlabel'); BI['ylabel'] = _label('ylabel')
@bi('legend')
def _(I, a, n):
    ax = _P(I).ax(); names = [str(x) for x in a if isinstance(x, Char)]
    if names and names[0].lower() in ('off', 'hide'): ax.legend = None; return
    names = [x for i, x in enumerate(names) if not (i > 0 and names[i - 1].lower() == 'location') and x.lower() != 'location']
    ax.legend = names
    for l, nm in zip([l for l in ax.lines if l['marker'] != 'x' or l['ls'] != 'none'], names): l['name'] = nm
    _P(I).dirty.add(_P(I).cur)
@bi('grid')
def _(I, a, n):
    ax = _P(I).ax(); w = str(a[0]).lower() if a else 'toggle'; ax.grid = (not ax.grid) if w == 'toggle' else (w in ('on', 'minor'))
@bi('axis')
def _(I, a, n):
    ax = _P(I).ax()
    if a and isinstance(a[0], np.ndarray) and a[0].size >= 4: v = A(a[0]).ravel(); ax.xlim, ax.ylim = (v[0], v[1]), (v[2], v[3])
    elif a and isinstance(a[0], Char):
        w = str(a[0]).lower()
        if w == 'auto': ax.xlim = ax.ylim = None; ax.axis = ''
        else: ax.axis = w
    _P(I).dirty.add(_P(I).cur)
@bi('xlim')
def _(I, a, n): ax = _P(I).ax(); v = A(a[0]).ravel(); ax.xlim = (v[0], v[1])
@bi('ylim')
def _(I, a, n): ax = _P(I).ax(); v = A(a[0]).ravel(); ax.ylim = (v[0], v[1])
@bi('text')
def _(I, a, n):
    need(a, 3, 'text'); ax = _P(I).ax(); ax.texts.append((float(np.real(scalar(a[0]))), float(np.real(scalar(a[1]))), str(a[2]))); _P(I).dirty.add(_P(I).cur)
@bi('gtext')
def _(I, a, n):
    need(a, 1, 'gtext'); P = _P(I); ax = P.ax(); pts = I.host.ginput(P.cur, 1)
    if pts: ax.texts.append((float(pts[0][0]), float(pts[0][1]), str(a[0])))
    else:
        (xl, xh, _), (yl, yh, _) = P.lims(ax); ax.texts.append(((xl + xh) / 2, (yl + yh) / 2, str(a[0]))); ax.meta['pending_gtext'] = True
    P.dirty.add(P.cur)
@bi('sgrid')
def _(I, a, n):
    ax = _P(I).ax(); ax.sgrid = dict(zeta=list(np.round(np.arange(0, 1.01, 0.1), 1)) if not a else list(A(a[0]).ravel()), wn=list(A(a[1]).ravel()) if len(a) > 1 else None)
    _P(I).dirty.add(_P(I).cur)
