import os, re
import numpy as np
from .values import *
from .errors import MError, MSyntax
from . import ops, display
from .parser import parse

class _Brk(Exception): pass
class _Cont(Exception): pass
class _Ret(Exception): pass

class Scope:
    def __init__(s, name=None): s.v, s.g, s.name, s.nargin, s.nargout = {}, set(), name, 0, 0

def _ids(n, acc):
    if isinstance(n, tuple):
        if len(n) == 2 and n[0] == 'id': acc.add(n[1])
        else:
            for x in n: _ids(x, acc)
    elif isinstance(n, list):
        for x in n: _ids(x, acc)

class NullHost:
    def input(s, prompt): raise MError('Interactive input is not available.', 'input')
    def ginput(s, fid, n=1): return None
    def pause(s, t): pass

class Interp:
    def __init__(s, strict=True, host=None, cwd='.'):
        from .plotting import Plotter
        s.strict, s.host, s.cwd = strict, host or NullHost(), cwd
        s.files, s.fcache, s.srcs = {}, {}, {}
        s.gv, s.base = {}, Scope(); s.stack = [s.base]; s.out = []; s.fmt = display.Fmt()
        s.endctx, s.argn, s.lasterr = [], [], ''
        s.plot = Plotter(s)
        ops.HOOK['warn'] = s.warn; ops.HOOK['strict'] = lambda: s.strict

    def w(s, t): s.out.append(t)
    def warn(s, msg): s.w('\nWarning: ' + msg + '\n')
    def get(s, sc, n): return s.gv.get(n) if n in sc.g else sc.v.get(n)
    def setv(s, sc, n, val):
        if n in sc.g: s.gv[n] = val
        else: sc.v[n] = val
    def show(s, name, v): s.w(display.show(name, v, s.fmt))

    # ---- entry points
    def exec_text(s, src):
        try: s.run(src)
        except MError as e: s.w(e.text() + '\n\n')  # [V] R2010a leaves a blank line after every error message
        except (_Brk, _Cont, _Ret): pass
        except RecursionError: s.w('??? Maximum recursion limit of 500 reached. Use set(0,\'RecursionLimit\',N)\nto change the limit.\n')
        except Exception as e: s.w(f'??? Internal error: {type(e).__name__}: {e}\n')
        s.stack[:] = [s.base]; s.endctx.clear()

    def run(s, src, sc=None):
        stmts, funcs, _ = parse(src, s.strict)
        if funcs and s.strict: raise MError('Function definitions are not permitted in scripts. Put each function in its own .m file.')
        s.fcache.update(funcs)
        s.block(stmts, sc or s.stack[-1])

    def block(s, stmts, sc):
        for st in stmts: s.exec(st, sc)

    def exec(s, st, sc):
        try: s._exec(st, sc)
        except MError as e:
            if not hasattr(e, 'ln'): e.ln = st[-1]
            raise

    def _exec(s, st, sc):
        k = st[0]
        if k == 'expr':
            e, pr = st[1], st[2]
            if e[0] == 'id' and s.get(sc, e[1]) is not None:
                if pr: s.show(e[1], s.get(sc, e[1]))
                return
            vals = s.evm(e, sc, 0)
            if vals:
                s.setv(sc, 'ans', vals[0])
                if pr: s.show('ans', vals[0])
        elif k == 'asg':
            lhs, rhs, pr = st[1], st[2], st[3]
            if len(lhs) == 1:
                vals = [s.ev(rhs, sc)] if lhs[0][0] != 'tilde' else s.evm(rhs, sc, 1)
            else:
                vals = s.evm(rhs, sc, len(lhs))
                if len(vals) < sum(1 for x in lhs if x[0] != 'tilde') and len(vals) < len(lhs):
                    raise MError('One or more output arguments not assigned during call.' if not vals else 'Too many output arguments.')
            for tgt, v in zip(lhs, vals):
                if tgt[0] == 'tilde': continue
                name = s.assign_to(tgt, v, sc)
                if pr: s.show(name, s.get(sc, name))
        elif k == 'if':
            for c, b in st[1]:
                if s.cond(c, sc): s.block(b, sc); return
            if st[2] is not None: s.block(st[2], sc)
        elif k == 'for':
            r = s.ev(st[2], sc)
            if isinstance(r, Cell): cols = [Cell(r.a[:, j:j + 1]) for j in range(r.a.shape[1])]
            else:
                a = num(r, 'for')
                cols = [m(a[:, j:j + 1]) for j in range(a.shape[1])] if a.size else []
            for col in cols:
                s.setv(sc, st[1], col)
                try: s.block(st[3], sc)
                except _Brk: break
                except _Cont: continue
        elif k == 'while':
            while s.cond(st[1], sc):
                try: s.block(st[2], sc)
                except _Brk: break
                except _Cont: continue
        elif k == 'switch':
            v = s.ev(st[1], sc)
            for c, b in st[2]:
                cv = s.ev(c, sc); opts = [e for e in cv.a.ravel(order='F')] if isinstance(cv, Cell) else [cv]
                if any(s.case_eq(v, o) for o in opts): s.block(b, sc); return
            if st[3] is not None: s.block(st[3], sc)
        elif k == 'break': raise _Brk()
        elif k == 'continue': raise _Cont()
        elif k == 'return': raise _Ret()
        elif k == 'try':
            try: s.block(st[1], sc)
            except MError as e:
                s.lasterr = e.msg
                if st[2]: s.setv(sc, st[2], Struct({'message': Char(e.msg), 'identifier': Char(e.id), 'stack': Struct({})}))
                s.block(st[3], sc)
        elif k == 'global':
            for n in st[1]:
                sc.g.add(n); s.gv.setdefault(n, np.zeros((0, 0)))

    def case_eq(s, v, o):
        if isinstance(v, Char) or isinstance(o, Char): return isinstance(v, Char) and isinstance(o, Char) and str(v) == str(o)
        a, b = num(v), num(o)
        return a.size > 0 and b.size > 0 and bool(a.ravel()[0] == b.ravel()[0])

    def cond(s, e, sc):
        return istrue(s.ev(e, sc))

    # ---- assignment
    def assign_to(s, tgt, val, sc):
        ch = []; e = tgt
        while e[0] != 'id':
            if e[0] == 'idx': ch.append(('()', e[2]))
            elif e[0] == 'cidx': ch.append(('{}', e[2]))
            else: ch.append(('.', e[2]))
            e = e[1]
        ch.reverse(); name = e[1]
        s.setv(sc, name, s.chain(s.get(sc, name), ch, val, sc) if ch else val)
        return name

    def chain(s, cur, ch, rhs, sc):
        op, a = ch[0]; last = len(ch) == 1
        if op == '.':
            if cur is not None and not isinstance(cur, Struct): raise MError('Attempt to reference field of non-structure array.')
            d = dict(cur.d) if cur else {}
            d[a] = rhs if last else s.chain(d.get(a), ch[1:], rhs, sc); return Struct(d)
        args = s.eargs(a, sc, cur)
        if op == '()':
            if not last: raise MError('Struct/cell array element chains are not supported in this build.')
            if isinstance(rhs, np.ndarray) and rhs.shape == (0, 0) and cur is not None and rhs.dtype != bool: return ops.delete(cur, args)
            if isinstance(cur, Cell): return ops.cell_set(cur, args, rhs.a.ravel()[0]) if isinstance(rhs, Cell) and rhs.a.size == 1 else ops.cell_set(cur, args, rhs)
            if hasattr(cur, 'index'): raise MError('Indexed assignment into LTI models is not supported.')
            return ops.assign(cur, args, rhs)
        if cur is not None and not isinstance(cur, Cell): raise MError('Matrix cannot be converted to cell with {} assignment. Clear the variable first.')
        if last: return ops.cell_set(cur, args, rhs)
        sub = None
        if cur is not None:
            try: sub = ops.cell_get(cur, args)[0]
            except MError: sub = None
        return ops.cell_set(cur, args, s.chain(sub, ch[1:], rhs, sc))

    # ---- expressions
    def eargs(s, nodes, sc, base):
        out = []; n = len(nodes)
        for k, a in enumerate(nodes):
            if a[0] == 'colon': out.append(COLON); continue
            if base is not None: s.endctx.append((base, k, n))
            try: out.extend(s.evl(a, sc))
            finally:
                if base is not None: s.endctx.pop()
        return out

    def evl(s, e, sc):
        if e[0] == 'cidx':
            v = s.ev(e[1], sc)
            if not isinstance(v, Cell): raise MError('Cell contents reference from a non-cell array object.')
            return ops.cell_get(v, s.eargs(e[2], sc, v))
        return [s.ev(e, sc)]

    def evm(s, e, sc, nargout):
        k = e[0]
        if k == 'id' and s.get(sc, e[1]) is None: return s.call(e[1], [], nargout)
        if k == 'idx': return s.ev_idx(e, sc, nargout)
        if k == 'cidx': return s.evl(e, sc)
        return [s.ev(e, sc)]

    def one(s, vals, name='?'):
        if not vals: raise MError('Too many output arguments.', name if isinstance(name, str) else None)
        return vals[0]

    def ev_idx(s, e, sc, nargout=1):
        base, an = e[1], e[2]
        if base[0] == 'id':
            v = s.get(sc, base[1])
            if v is None:
                args = s.eargs(an, sc, None); s.argn = [a[1] if a[0] == 'id' else '' for a in an]
                return s.call(base[1], args, nargout)
        else: v = s.ev(base, sc)
        if isinstance(v, FH): return s.call(v, s.eargs(an, sc, None), nargout)
        return [ops.index(v, s.eargs(an, sc, v))]

    def ev(s, e, sc):
        k = e[0]
        if k == 'num': return m(e[1])
        if k == 'str': return e[1]
        if k == 'id':
            v = s.get(sc, e[1])
            return v if v is not None else s.one(s.call(e[1], [], 1), e[1])
        if k == 'paren': return s.ev(e[1], sc)
        if k == 'bin':
            op = e[1]
            if op == '&&': return m(istrue(s.ev(e[2], sc)) and istrue(s.ev(e[3], sc)))
            if op == '||': return m(istrue(s.ev(e[2], sc)) or istrue(s.ev(e[3], sc)))
            return ops.binop(op, s.ev(e[2], sc), s.ev(e[3], sc))
        if k == 'un': return ops.unop(e[1], s.ev(e[2], sc))
        if k == 'post': return ops.transpose(s.ev(e[2], sc), e[1] == "'")
        if k == 'rng':
            a = s.ev(e[1], sc); b = s.ev(e[3], sc)
            return ops.rng(a, s.ev(e[2], sc) if e[2] is not None else m(1.0), b)
        if k == 'mat':
            rows = [ops.hcat([x for el in r for x in s.evl(el, sc)]) for r in e[1]]
            return ops.vcat(rows) if len(rows) > 1 else (rows[0] if rows else np.zeros((0, 0)))
        if k == 'cell':
            rows = [[x for el in r for x in s.evl(el, sc)] for r in e[1]]
            if not rows: return Cell(np.empty((0, 0), object))
            a = np.empty((len(rows), len(rows[0])), object)
            for i, r in enumerate(rows):
                if len(r) != len(rows[0]): raise MError('CAT arguments dimensions are not consistent.', 'vertcat')
                for j, x in enumerate(r): a[i, j] = x
            return Cell(a)
        if k == 'idx': return s.one(s.ev_idx(e, sc, 1), e[1][1] if e[1][0] == 'id' else None)
        if k == 'cidx':
            v = s.evl(e, sc)
            if not v: raise MError('Index exceeds matrix dimensions.')
            return v[0]
        if k == 'fld':
            v = s.ev(e[1], sc)
            if not isinstance(v, Struct): raise MError('Attempt to reference field of non-structure array.')
            if e[2] not in v.d: raise MError(f"Reference to non-existent field '{e[2]}'.")
            return v.d[e[2]]
        if k == 'anon':
            used = set(); _ids(e[2], used)
            env = {n: s.get(sc, n) for n in used if n not in e[1] and s.get(sc, n) is not None}
            return FH(None, e[1], e[2], env, e[3])
        if k == 'fh': return FH(e[1], text='@' + e[1])
        if k == 'end':
            if not s.endctx: raise MError("'end': Illegal use of reserved keyword \"end\".")
            v, i, n = s.endctx[-1]
            sh = v.a.shape if isinstance(v, Cell) else (num(v).shape if not hasattr(v, 'index') else (1, 1))
            return m(float(sh[0] * sh[1] if n == 1 else (sh[i] if i < 2 else 1)))
        if k == 'colon': return Char(':')
        raise MError(f'Unsupported expression {k}.')

    # ---- calls
    def call(s, f, args, nargout=1):
        if isinstance(f, FH):
            if f.name: return s.call(f.name, args, nargout)
            if len(args) > len(f.params) and not (f.params and f.params[-1] == 'varargin'): raise MError('Too many input arguments.')
            sc = Scope('@'); sc.v.update(f.env)
            for p, a in zip(f.params, args): sc.v[p] = a
            s.stack.append(sc)
            try: return s.evm(f.body, sc, nargout)
            finally: s.stack.pop()
        uf = s.userfunc(f)
        if uf:
            if uf[0] == 'script':
                s.run_script(f, uf); return []
            return s.call_user(f, uf, args, nargout)
        from .builtins import BI, STRICT_UNDEFINED
        if f in BI and not (s.strict and f in STRICT_UNDEFINED):
            r = BI[f](s, args, nargout)
            return [] if r is None else (list(r) if isinstance(r, (list, tuple)) else [r])
        if args: raise MError(f"Undefined function or method '{f}' for input arguments of type '{cls(args[0])}'.")
        raise MError(f"Undefined function or variable '{f}'.")

    def userfunc(s, name):
        if name in s.fcache: return s.fcache[name]
        src = s.files.get(name + '.m')
        if src is None:
            p = os.path.join(s.cwd, name + '.m')
            if os.path.isfile(p):
                with open(p) as fh: src = fh.read()
        if src is None: return None
        stmts, funcs, lines = parse(src, s.strict); s.srcs[name] = lines
        if funcs:
            for k, v in funcs.items(): s.fcache.setdefault(k, v)
            s.fcache[name] = next(iter(funcs.values())); return s.fcache[name]
        s.fcache[name] = ('script', stmts, lines); return s.fcache[name]

    def _trace(s, e, name):
        ln = getattr(e, 'ln', None)
        if ln:
            src = s.srcs.get(name); txt = src[ln - 1].strip() if src and ln <= len(src) else ''
            e.trace.append(f'Error in ==> {name} at {ln}\n{txt}'); del e.ln

    def run_script(s, name, uf):
        try: s.block(uf[1], s.stack[-1])
        except MError as e: s._trace(e, name); raise
        except _Ret: pass

    def call_user(s, name, f, args, nargout):
        _, nm, outs, params, body = f
        var_in = bool(params) and params[-1] == 'varargin'; var_out = bool(outs) and outs[-1] == 'varargout'
        if len(args) > len(params) and not var_in: raise MError('Too many input arguments.', name)
        if nargout > max(len(outs), 1) and not var_out: raise MError('Too many output arguments.', name)
        sc = Scope(name); sc.nargin, sc.nargout = len(args), nargout
        fixed = params[:-1] if var_in else params
        for p, a in zip(fixed, args): sc.v[p] = a
        if var_in:
            rest = args[len(fixed):]; c = np.empty((1, len(rest)), object)
            for i, x in enumerate(rest): c[0, i] = x
            sc.v['varargin'] = Cell(c)
        s.stack.append(sc)
        try: s.block(body, sc)
        except _Ret: pass
        except MError as e: s._trace(e, name); raise
        finally: s.stack.pop()
        res = []
        for i, o in enumerate(outs[:max(nargout, 1)]):
            if o == 'varargout':
                vo = sc.v.get('varargout')
                if vo is not None: res.extend(vo.a.ravel(order='F')[:max(nargout, 1) - len(res)])
                continue
            v = s.get(sc, o)
            if v is None:
                if i == 0 and nargout == 0: break
                raise MError(f'Output argument "{o}" (and maybe others) not assigned during call to "{name}".', name)
            res.append(v)
        return res
