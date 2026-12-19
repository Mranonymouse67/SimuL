from .errors import MSyntax
from .lexer import lex, UNBAL, BADBR, UNEXP
from .values import Char

LEVELS = [('||',), ('&&',), ('|',), ('&',), ('<', '<=', '>', '>=', '==', '~='), None, ('+', '-'), ('*', '/', '\\', '.*', './', '.\\')]

class P:
    def __init__(s, toks, lines, text):
        s.t, s.i, s.d, s.lines, s.text, s.funcs = toks, 0, 0, lines, text, {}
    def pk(s, k=0): return s.t[min(s.i + k, len(s.t) - 1)]
    def nx(s): t = s.t[s.i]; s.i += min(1, len(s.t) - 1 - s.i) or 0; return t
    def isop(s, *v): t = s.pk(); return t.t == 'op' and t.v in v
    def iskw(s, *v): t = s.pk(); return t.t == 'kw' and t.v in v
    def err(s, tok=None, msg=None):
        tok = tok or s.pk()
        if msg is None:
            msg = BADBR if tok.t == 'op' and tok.v in ('(', '[', '{') else UNEXP if tok.t in ('num', 'imag', 'str', 'id') else UNBAL
        raise MSyntax(msg, s.lines[tok.ln - 1] if tok.ln <= len(s.lines) else '', tok.col)
    def eat(s, v):
        if not s.isop(v): s.err()
        return s.nx()
    def eatkw(s, v):
        if not s.iskw(v): s.err()
        return s.nx()
    def seps(s):
        while s.pk().t == 'nl' or s.isop(';', ','): s.nx()
    def endstmt(s):
        t = s.pk()
        if t.t == 'op' and t.v == ';': s.nx(); return False
        if (t.t == 'op' and t.v == ',') or t.t == 'nl': s.nx(); return True
        if t.t == 'eof' or t.t == 'kw': return True
        s.err()
    def block(s, stops):
        out = []
        while True:
            s.seps(); t = s.pk()
            if t.t == 'eof' or (t.t == 'kw' and t.v in stops): return out
            out.append(s.stmt())

    def stmt(s):
        t = s.pk(); ln = t.ln
        if t.t == 'kw':
            v = t.v
            if v == 'if':
                s.nx(); cl = [(s.expr(), None)]; cl[0] = (cl[0][0], s.block(('elseif', 'else', 'end'))); els = None
                while s.iskw('elseif'):
                    s.nx(); c = s.expr(); cl.append((c, s.block(('elseif', 'else', 'end'))))
                if s.iskw('else'): s.nx(); els = s.block(('end',))
                s.eatkw('end'); return ('if', cl, els, ln)
            if v == 'for':
                s.nx(); par = s.isop('(')
                if par: s.nx()
                var = s.nx()
                if var.t != 'id': s.err(var)
                s.eat('='); e = s.expr()
                if par: s.eat(')')
                b = s.block(('end',)); s.eatkw('end'); return ('for', var.v, e, b, ln)
            if v == 'while':
                s.nx(); c = s.expr(); b = s.block(('end',)); s.eatkw('end'); return ('while', c, b, ln)
            if v == 'switch':
                s.nx(); e = s.expr(); s.seps(); cases, dflt = [], None
                while s.iskw('case'):
                    s.nx(); c = s.expr(); cases.append((c, s.block(('case', 'otherwise', 'end'))))
                if s.iskw('otherwise'): s.nx(); dflt = s.block(('end',))
                s.eatkw('end'); return ('switch', e, cases, dflt, ln)
            if v in ('break', 'continue', 'return'):
                s.nx(); s.endstmt(); return (v, ln)
            if v in ('global', 'persistent'):
                s.nx(); names = []
                while s.pk().t == 'id': names.append(s.nx().v)
                s.endstmt(); return ('global', names, ln)
            if v == 'try':
                s.nx(); b = s.block(('catch', 'end')); var = None; cb = []
                if s.iskw('catch'):
                    c = s.nx()
                    if s.pk().t == 'id' and s.pk().ln == c.ln and (s.pk(1).t == 'nl' or (s.pk(1).t == 'op' and s.pk(1).v in (';', ','))): var = s.nx().v
                    cb = s.block(('end',))
                s.eatkw('end'); return ('try', b, var, cb, ln)
            if v == 'function':
                s.funcdef(); return ('nop', ln)
            s.err(t)
        e = s.expr()
        if s.isop('='):
            s.nx(); rhs = s.expr()
            lhs = list(e[1][0]) if e[0] == 'mat' and len(e[1]) == 1 else [e]
            for x in lhs:
                b = x
                while b[0] in ('idx', 'cidx', 'fld'): b = b[1]
                if b[0] not in ('id', 'tilde'): s.err(t)
            return ('asg', lhs, rhs, s.endstmt(), ln)
        return ('expr', e, s.endstmt(), ln)

    def funcdef(s):
        s.nx(); outs = []
        if s.isop('['):
            s.nx()
            while s.pk().t == 'id' or s.isop(','):
                t = s.nx()
                if t.t == 'id': outs.append(t.v)
            s.eat(']'); s.eat('=')
        elif s.pk().t == 'id' and s.pk(1).t == 'op' and s.pk(1).v == '=':
            outs = [s.nx().v]; s.nx()
        name = s.nx()
        if name.t != 'id': s.err(name)
        params = []
        if s.isop('('):
            s.nx()
            while not s.isop(')'):
                t = s.nx()
                if t.t == 'id': params.append(t.v)
                elif t.t == 'op' and t.v == '~': params.append('~')
                elif not (t.t == 'op' and t.v == ','): s.err(t)
            s.nx()
        body = s.block(('end', 'function'))
        if s.iskw('end'): s.nx()
        s.funcs[name.v] = ('func', name.v, outs, params, body)

    def expr(s): return s.bin(0)
    def bin(s, lv):
        if lv == len(LEVELS): return s.unary()
        if LEVELS[lv] is None: return s.rng()
        e = s.bin(lv + 1)
        while s.isop(*LEVELS[lv]):
            op = s.nx().v; e = ('bin', op, e, s.bin(lv + 1))
        return e
    def rng(s):
        a = s.bin(6)
        if s.isop(':') and not (s.pk(1).t == 'op' and s.pk(1).v in (')', ',', ']', ';')):
            s.nx(); b = s.bin(6)
            if s.isop(':') and not (s.pk(1).t == 'op' and s.pk(1).v in (')', ',', ']', ';')):
                s.nx(); return ('rng', a, b, s.bin(6))
            return ('rng', a, None, b)
        return a
    def unary(s):
        if s.isop('+', '-', '~'):
            op = s.nx().v
            if op == '~' and s.isop(',', ']'): return ('tilde',)
            return ('un', op, s.unary())
        return s.pow()
    def pow(s):
        e = s.postfix()
        while s.isop('^', '.^'):
            op = s.nx().v; e = ('bin', op, e, s.pexp())
        return e
    def pexp(s):
        if s.isop('-', '+', '~'): op = s.nx().v; return ('un', op, s.pexp())
        return s.postfix()
    def postfix(s):
        e = s.primary()
        while True:
            t = s.pk()
            if t.t != 'op': break
            if t.v == '(': s.nx(); e = ('idx', e, s.args(')'))
            elif t.v == '{': s.nx(); e = ('cidx', e, s.args('}'))
            elif t.v == '.' and s.pk(1).t == 'id': s.nx(); e = ('fld', e, s.nx().v)
            elif t.v in ("'", ".'"): s.nx(); e = ('post', t.v, e)
            else: break
        return e
    def args(s, close):
        s.d += 1; a = []
        if s.isop(close): s.nx(); s.d -= 1; return a
        while True:
            if s.isop(':') and s.pk(1).t == 'op' and s.pk(1).v in (',', close): s.nx(); a.append(('colon',))
            else: a.append(s.expr())
            if s.isop(','): s.nx(); continue
            break
        s.eat(close); s.d -= 1; return a
    def primary(s):
        t = s.pk()
        if t.t == 'num': s.nx(); return ('num', t.v)
        if t.t == 'str': s.nx(); return ('str', Char(t.v))
        if t.t == 'id': s.nx(); return ('id', t.v)
        if t.t == 'kw' and t.v == 'end' and s.d > 0: s.nx(); return ('end',)
        if t.t == 'op':
            if t.v == '(':
                s.nx(); e = s.expr(); s.eat(')'); return ('paren', e)
            if t.v in ('[', '{'):
                close = ']' if t.v == '[' else '}'; s.nx(); rows, row = [], []
                while True:
                    k = s.pk()
                    if k.t == 'op' and k.v == close: s.nx(); break
                    if k.t == 'eof': s.err(k)
                    if k.t in ('nl',) or (k.t == 'op' and k.v == ';'):
                        s.nx()
                        if row: rows.append(row); row = []
                        continue
                    if k.t == 'op' and k.v == ',': s.nx(); continue
                    row.append(s.expr())
                if row: rows.append(row)
                return ('mat' if close == ']' else 'cell', rows)
            if t.v == '@':
                s.nx()
                if s.isop('('):
                    s.nx(); ps = []
                    while not s.isop(')'):
                        k = s.nx()
                        if k.t == 'id': ps.append(k.v)
                        elif k.t == 'op' and k.v == '~': ps.append('~')
                        elif not (k.t == 'op' and k.v == ','): s.err(k)
                    s.nx(); i0 = s.i; body = s.expr(); i1 = s.i - 1
                    txt = s.text[s.t[i0].pos:s.t[i1].end].strip()
                    return ('anon', ps, body, '@(' + ','.join(ps) + ') ' + txt)
                k = s.nx()
                if k.t != 'id': s.err(k)
                return ('fh', k.v)
        s.err(t)

def parse(src, strict=True):
    toks, lines, text = lex(src, strict)
    p = P(toks, lines, text); stmts = []
    while True:
        p.seps()
        if p.pk().t == 'eof': break
        if p.iskw('function'): p.funcdef()
        else: stmts.append(p.stmt())
    return stmts, p.funcs, lines
