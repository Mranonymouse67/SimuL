"""Chaquopy entry points. Kotlin calls these; everything returns JSON strings."""
import json
from .interp import Interp

class Session:
    def __init__(s, strict=True, cwd='.', host=None): s.I = Interp(strict, host, cwd)
    def run(s, code):
        I = s.I; I.exec_text(code); out = ''.join(I.out); I.out.clear()
        ids = sorted(I.plot.dirty & set(I.plot.figs)); I.plot.dirty.clear()
        return dict(out=out, figs=ids, current=I.plot.cur)
    def scene(s, fid): return s.I.plot.scene(fid)
    def tip(s, *a): return s.I.plot.tip(*a)
    def characteristics(s, *a): return s.I.plot.characteristics(*a)
    def set_file(s, name, src): s.I.files[name] = src; s.I.fcache.pop(name[:-2] if name.endswith('.m') else name, None)
    def set_mode(s, strict): s.I.strict = bool(strict)

_S = None
def new(strict=True, cwd='.', host=None):
    global _S; _S = Session(strict, cwd, host); return 'ok'
def run(code): return json.dumps(_S.run(code))
def scene(fid): return json.dumps(_S.scene(int(fid)))
def tip(fid, ax, line, x, y): return json.dumps(_S.tip(int(fid), int(ax), int(line), float(x), float(y)))
def characteristics(fid, ax, line, item): return json.dumps(_S.characteristics(int(fid), int(ax), int(line), item))
def set_file(name, src): _S.set_file(name, src); return 'ok'
