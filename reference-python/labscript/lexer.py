import re
from .errors import MSyntax
from .values import Char

KW = frozenset('if elseif else end for while switch case otherwise break continue return function try catch global persistent'.split())
CMD_SET = frozenset('hold close clear clc format grid axis help type which who whos cd addpath rmpath more echo clf shg'.split())
NUM_RE = re.compile(r'(?:\d+\.?\d*|\.\d+)(?:[eEdD][+-]?\d+)?')
ID_RE = re.compile(r'[A-Za-z_]\w*')
CMDARG_RE = re.compile(r'[ \t]+([A-Za-z0-9_.:/\\-][^;,%\n]*)')
OPS2 = ('==', '~=', '<=', '>=', '&&', '||', '.*', './', '.\\', '.^', ".'")
OPS1 = '+-*/\\^<>=&|~:()[]{},;@.'
BADCHAR = 'The input character is not valid in MATLAB statements or expressions.'
UNBAL = 'Expression or statement is incorrect--possibly unbalanced (, {, or [.'
# [V] both checked against R2010a photos: a stray or mismatched bracket, and two operands side by side
BADBR = 'Unbalanced or unexpected parenthesis or bracket.'
UNEXP = 'Unexpected MATLAB expression.'

class Tok:
    __slots__ = ('t', 'v', 'ln', 'col', 'sp', 'pos', 'end', 'noend')
    def __init__(s, t, v, ln, col, sp, pos, end):
        s.t, s.v, s.ln, s.col, s.sp, s.pos, s.end, s.noend = t, v, ln, col, sp, pos, end, False

def _prep(src):
    out, blk = [], 0
    for L in src.replace('\r\n', '\n').replace('\r', '\n').split('\n'):
        st = L.strip()
        if blk:
            blk += (st == '%{') - (st == '%}'); out.append(''); continue
        if st == '%{': blk = 1; out.append(''); continue
        out.append(L)
    return out

def _pe(t):
    return t is not None and not t.noend and (t.t in ('num', 'str', 'id') or (t.t == 'op' and t.v in (')', ']', '}', "'", ".'")) or (t.t == 'kw' and t.v == 'end'))

def lex(src, strict=True):
    lines = _prep(src); text = '\n'.join(lines); n = len(text)
    toks, br = [], []
    i = 0; ln = 1; ls = 0; sp = True

    def err(msg, at):
        raise MSyntax(msg, lines[ln - 1] if ln <= len(lines) else '', at - ls)
    def add(t, v, st, e):
        k = Tok(t, v, ln, st - ls, sp, st, e); toks.append(k); return k

    while i < n:
        c = text[i]
        if c in ' \t': i += 1; sp = True; continue
        if text.startswith('...', i):
            j = text.find('\n', i); i = n if j < 0 else j + 1; ln += 1; ls = i; sp = True; continue
        if c == '%':
            j = text.find('\n', i); i = n if j < 0 else j; continue
        if c == '\n':
            if br and br[-1][0] in '[{': add('op', ';', i, i + 1)
            elif not br: add('nl', '\n', i, i + 1)
            i += 1; ln += 1; ls = i; sp = True; continue
        top = br[-1][0] if br else ''
        inbr = top in ('[', '{')
        prev = toks[-1] if toks else None
        pe = _pe(prev)
        st = i
        if c.isdigit() or (c == '.' and i + 1 < n and text[i + 1].isdigit()):
            s = NUM_RE.match(text, i).group()
            if s.endswith('.') and i + len(s) < n and text[i + len(s)] in "*/\\^'": s = s[:-1]
            j = i + len(s); val = float(s.lower().replace('d', 'e'))
            if j < n and text[j] in 'ij' and not (j + 1 < n and (text[j + 1].isalnum() or text[j + 1] == '_')):
                val = complex(0, val); j += 1
            kind, v, e, starts = 'num', val, j, True
        elif c.isalpha() or c == '_':
            v = ID_RE.match(text, i).group(); e = i + len(v)
            kind = 'kw' if v in KW else 'id'; starts = kind == 'id' or v == 'end'
            if kind == 'id' and v in CMD_SET and not br and (prev is None or prev.t == 'nl' or (prev.t == 'op' and prev.v in ';,')):
                mt = CMDARG_RE.match(text, e)
                if mt and not re.match(r'\s*=', text[mt.end(1):]):
                    add('id', v, st, e); sp = False
                    add('op', '(', e, e); 
                    for k, w in enumerate(mt.group(1).split()):
                        if k: add('op', ',', e, e)
                        add('str', w, e, e)
                    add('op', ')', e, e); add('op', ';', e, e)
                    i = mt.end(); sp = False; continue
        elif c == "'":
            if pe and not (inbr and sp): kind, v, e, starts = 'op', "'", i + 1, False
            else:
                j = i + 1; buf = []
                while True:
                    if j >= n or text[j] == '\n': err('A MATLAB string constant is not terminated properly.', i)
                    if text[j] == "'":
                        if j + 1 < n and text[j + 1] == "'": buf.append("'"); j += 2; continue
                        break
                    buf.append(text[j]); j += 1
                kind, v, e, starts = 'str', ''.join(buf), j + 1, True
        elif c == '"':
            if strict: err(BADCHAR, i)
            j = text.find('"', i + 1)
            if j < 0: err('A MATLAB string constant is not terminated properly.', i)
            kind, v, e, starts = 'str', text[i + 1:j], j + 1, True
        else:
            two = text[i:i + 2]
            if two in OPS2: kind, v, e = 'op', two, i + 2
            elif not strict and two == '!=': kind, v, e = 'op', '~=', i + 2
            elif c in OPS1: kind, v, e = 'op', c, i + 1
            else: err(BADCHAR, i)
            nx = text[e] if e < n else ' '
            starts = v in ('(', '[', '{', '@') or (v in ('+', '-') and nx not in ' \t=') or (v == '~' and nx != '=')
        if inbr and sp and pe and starts:
            add('op', ',', st, st)
        if kind == 'op' and v in ('(', '[', '{'):
            br.append((v, prev is not None and prev.t == 'op' and prev.v == '@'))
        elif kind == 'op' and v in (')', ']', '}'):
            if not br or '([{'.index(br[-1][0]) != ')]}'.index(v): err(BADBR, st)
            flag = br.pop()[1]
        tk = add(kind, Char(v) if kind == 'str' else v, st, e)
        if kind == 'op' and v == ')' and flag: tk.noend = True
        i = e; sp = False
    if br: err(UNBAL, n)
    add('eof', None, n, n)
    return toks, lines, text
