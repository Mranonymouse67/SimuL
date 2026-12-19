import numpy as np
from .values import *

class Fmt:
    def __init__(s): s.long = False; s.compact = False

def _special(x):
    return 'NaN' if np.isnan(x) else ('Inf' if x > 0 else '-Inf')

def _isint(a):
    f = a[np.isfinite(a)]
    return f.size == 0 or bool((f == np.round(f)).all())

def _real_cells(a, F):
    """-> (cells[r][c] strings, width, header or None)"""
    a = np.real(a).astype(float)
    fin = a[np.isfinite(a)]; mx = np.abs(fin).max() if fin.size else 0.0
    if _isint(a) and mx < 1e9:
        d = len(str(int(mx))); w = max(d + (1 if (a < 0).any() else 0), 3) + 3
        return [[(_special(x) if not np.isfinite(x) else str(int(x))).rjust(w) for x in r] for r in a], w, None
    dec = 15 if F.long else 4; w = dec + (5 if F.long else 6)
    dig = int(np.floor(np.log10(mx))) + 1 if mx > 0 else 0
    if a.size == 1:
        x = a[0, 0]
        if not F.long and (abs(x) >= 1e3 or abs(x) <= 1e-3):
            return [[f'{x:.4e}'.rjust(13)]], 13, None
        return [[('0' if x == 0 else f'{x:.{dec}f}').rjust(w)]], w, None
    scale, hdr = 1.0, None
    if not F.long and (dig >= 4 or dig <= -2):
        ex = dig - 1; scale = 10.0 ** ex; hdr = f'   {scale:.1e} *'
    return [[(_special(x) if not np.isfinite(x) else ('0' if x == 0 else f'{x / scale:.{dec}f}')).rjust(w) for x in r] for r in a], w, hdr

def _cplx_cells(a, F):
    dec = 15 if F.long else 4
    dc = lambda x: _special(x) if not np.isfinite(x) else f'{x:.{dec}f}'
    sh = lambda x: '0' if x == 0 else dc(x)
    # [V] checked against R2010a photos: 2 spaces + real part in a field with a sign slot; zero-imaginary elements print as plain reals
    wr = max(len(dc(abs(z.real))) for z in a.ravel()) + 1; wi = max(len(dc(abs(z.imag))) for z in a.ravel())
    def one(z):
        re = '  ' + sh(z.real).rjust(wr)
        if z.imag == 0: return re.ljust(len(re) + 3 + wi + 1)
        return re + ' ' + ('-' if z.imag < 0 else '+') + ' ' + dc(abs(z.imag)).rjust(wi) + 'i'
    cells = [[one(z) for z in r] for r in a]
    return cells, len(cells[0][0]), None

def _assemble(cells, w, hdr):
    nr, nc = len(cells), len(cells[0]); per = max(1, 80 // w); lines = []
    if hdr: lines += [hdr, '']
    if nc <= per: return lines + [''.join(r) for r in cells]
    for st in range(0, nc, per):
        en = min(st + per, nc); k = en - st
        lines.append(f'  Column {st + 1}' if k == 1 else (f'  Columns {st + 1} and {en}' if k == 2 else f'  Columns {st + 1} through {en}'))
        lines.append('')
        lines += [''.join(r[st:en]) for r in cells]
        if en < nc: lines.append('')
    return lines

def body(v, F):
    if isinstance(v, Char): return [str(v)]
    if isinstance(v, np.ndarray):
        if v.shape == (0, 0): return ['     []']
        if v.size == 0: return [f'   Empty matrix: {v.shape[0]}-by-{v.shape[1]}']
        c = np.iscomplexobj(v)
        cells, w, hdr = _cplx_cells(v, F) if c else _real_cells(v.astype(float) if v.dtype == bool else v, F)
        return _assemble(cells, w, hdr)
    if isinstance(v, Cell):
        if v.a.size == 0: return ['     {}']
        return ['    ' + '    '.join(_cellstr(e) for e in r) for r in v.a]
    if isinstance(v, Struct):
        return ['    ' + f'{k}: {_cellstr(e)}' for k, e in v.d.items()]
    if isinstance(v, FH): return [v.text or '@' + str(v.name)]
    return [repr(v)]

def _cellstr(e):
    if isinstance(e, Char): return f"'{e}'"
    if isinstance(e, np.ndarray):
        if e.size == 1 and not np.iscomplexobj(e): return f'[{e[0, 0]:g}]'
        if e.size == 0: return '[]'
        return f'[{e.shape[0]}x{e.shape[1]} {cls(e)}]'
    if isinstance(e, Cell): return f'{{{e.a.shape[0]}x{e.a.shape[1]} cell}}'
    if isinstance(e, Struct): return '[1x1 struct]'
    return f'[1x1 {cls(e)}]'

def show(name, v, F):
    if hasattr(v, 'display'): return v.display(F)
    nl = '' if F.compact else '\n'
    gap = nl if isinstance(v, (Cell, Struct)) else nl
    return f'{name} =\n{nl}' + '\n'.join(body(v, F)) + f'\n{nl}'

def disp(v, F):
    if hasattr(v, 'display'): return v.display(F).strip('\n') + '\n'
    return '\n'.join(body(v, F)) + '\n'
