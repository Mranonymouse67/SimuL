import numpy as np
from .errors import MError

class Char(str): pass

class _Colon:
    def __repr__(s): return ':'
COLON = _Colon()

class Cell:
    def __init__(s, a): s.a = a
    @staticmethod
    def empty(r, c):
        a = np.empty((r, c), dtype=object)
        for i in np.ndindex(r, c): a[i] = np.zeros((0, 0))
        return Cell(a)

class Struct:
    def __init__(s, d=None): s.d = {} if d is None else d

class FH:
    def __init__(s, name=None, params=(), body=None, env=None, text=''):
        s.name, s.params, s.body, s.env, s.text = name, list(params), body, env or {}, text

def m(x):
    if isinstance(x, np.ndarray):
        if x.ndim == 2: return x
        return x.reshape(1, -1) if x.ndim == 1 else x.reshape(1, 1)
    if isinstance(x, np.generic): x = x.item()
    if isinstance(x, bool): return np.array([[x]])
    return np.array([[x]], dtype=complex if isinstance(x, complex) else float)

def tochar(a):
    return Char(''.join(chr(int(round(x))) for x in np.real(a).ravel(order='F')))

def cls(v):
    if isinstance(v, Char): return 'char'
    if isinstance(v, np.ndarray): return 'logical' if v.dtype == bool else 'double'
    if isinstance(v, Cell): return 'cell'
    if isinstance(v, Struct): return 'struct'
    if isinstance(v, FH): return 'function_handle'
    return getattr(v, 'cname', 'object')

def num(v, fn='?'):
    if isinstance(v, np.ndarray): return v
    if isinstance(v, Char):
        return np.array([[ord(c) for c in v]], float) if len(v) else np.zeros((0, 0))
    raise MError(f"Undefined function or method '{fn}' for input arguments of type '{cls(v)}'.")

def scalar(v, fn='?'):
    x = num(v, fn)
    if x.size < 1: raise MError('Input must not be empty.', fn)
    return x.ravel(order='F')[0]

def istrue(v):
    if isinstance(v, Char): return len(v) > 0 and all(ord(c) != 0 for c in v)
    if isinstance(v, np.ndarray): return v.size > 0 and bool((v != 0).all())
    raise MError(f"Undefined function or method 'if' for input arguments of type '{cls(v)}'.")

def simp(z):
    return np.real(z) if np.iscomplexobj(z) and not np.any(np.imag(z)) else z
