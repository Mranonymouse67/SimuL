#!/usr/bin/env python3
"""Turn Octave / Octave-Control-Package `%!assert` and `%!test` blocks into LabScript test cases.

Usage:  python3 tools/octave_extract.py --octave DIR --control DIR [--list tools/octave_functions.txt]
  --octave   root of an octave source checkout (the folder that holds scripts/)
  --control  root of pkg-control (the folder that holds inst/)
Writes engine/src/test/resources/octave/<fn>.txt and .../pkgcontrol/<fn>.txt (committed; the source files are not).
Run the cases with tools/check_octave.sh.  Test data in the output is derived from GNU Octave and the Octave Control
Package (GPL-3.0-or-later, see CREDITS.md); each output file keeps the source path and copyright line.

Only plain assert/test blocks are kept. %!error, %!warning, %!fail, %!testif, %!xtest, %!demo are skipped because
Octave's error wording differs from MATLAB R2010a.  Octave syntax is lightly rewritten (# comments, !=, !, end* keywords,
printf, "double quoted" strings without escapes).  A case whose syntax cannot be rewritten is skipped and counted.
"""
import argparse, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DIRECT = re.compile(r'(assert|test|error|warning|shared|function|endfunction|testif|fail|xtest|demo|#)(?![A-Za-z_0-9])(.*)')
ENDKW = re.compile(r'\b(endif|endwhile|endfor|endfunction|end_try_catch|endswitch|end_unwind_protect)\b')

def norm_line(s):
    out = []; i = 0; n = len(s)
    while i < n:
        c = s[i]
        if c in '#%':
            out.append('%' + s[i+1:]); break
        if c == '"':
            j = i + 1; buf = []
            while j < n and s[j] != '"':
                if s[j] == '\\': return None
                buf.append(s[j]); j += 1
            if j >= n: return None
            out.append("'" + ''.join(buf).replace("'", "''") + "'"); i = j + 1; continue
        if c == "'":
            prev = ''.join(out).rstrip()[-1:]
            if prev and (prev.isalnum() or prev in ")]}'._"):
                out.append(c); i += 1; continue
            j = i + 1
            while j < n:
                if s[j] == "'":
                    if j + 1 < n and s[j+1] == "'": j += 2; continue
                    break
                j += 1
            if j >= n: return None
            out.append(s[i:j+1]); i = j + 1; continue
        if s.startswith('!=', i): out.append('~='); i += 2; continue
        if c == '!': out.append('~'); i += 1; continue
        out.append(c); i += 1
    line = ''.join(out)
    if re.search(r'(\+\+|--|\+=|-=|\*=|/=)(?!\s*[0-9a-zA-Z(])', line) and re.search(r'\w\s*(\+=|-=|\*=|/=|\+\+)', line): return None
    if re.search(r'\b(unwind_protect|unwind_protect_cleanup|end_unwind_protect)\b', line): return None   # Octave-only construct
    line = ENDKW.sub('end', line)
    line = re.sub(r'\bprintf\b', 'fprintf', line)
    return line

def parse_blocks(text):
    blocks = []; cur = None
    for ln, raw in enumerate(text.splitlines(), 1):
        if not raw.startswith('%!'):
            cur = None if cur and cur['kind'] != 'function' else cur
            continue
        rest = raw[2:]
        m = DIRECT.match(rest) if rest and not rest[0].isspace() else None
        if m:
            cur = {'kind': m.group(1), 'head': m.group(2), 'lines': [], 'line': ln}; blocks.append(cur)
        elif cur is not None:
            cur['lines'].append(rest)
    return blocks

def build_cases(fn, text):
    shared_init = []; shared_names = []; cases = []; skipped = {}
    def skip(why): skipped[why] = skipped.get(why, 0) + 1
    in_func = False; funcs = []; curf = None
    for b in parse_blocks(text):
        k = b['kind']
        if k == 'function':
            in_func = True; curf = ['function' + b['head']] + b['lines']; continue
        if k == 'endfunction':
            in_func = False
            if curf is not None:
                rs = [norm_line(x) for x in curf + ['end']]
                m3 = re.match(r'function\s+(?:\[?[^=]*=\s*)?(\w+)', curf[0])
                if None not in rs and m3: funcs.append((m3.group(1), '\n'.join(rs)))
                else: skip('function')
            curf = None; continue
        if in_func:
            if curf is not None and (k != 'function'): curf.append(k + b['head']); curf.extend(b['lines'])
            continue
        if k == 'shared':
            shared_names = [x for x in re.split(r'[,\s]+', b['head'].strip()) if x]
            shared_init = ['%s = [];' % x for x in shared_names] + [l for l in b['lines']]
            continue
        if k not in ('assert', 'test'):
            skip(k); continue
        if k == 'assert': body = ['assert' + re.sub(r'^\s*<[^>]*>', '', b['head'])] + b['lines']   # drop a bug-id tag
        else:
            head = re.sub(r'^<[^>]*>\s*', '', b['head'].strip())   # drop a bug-id tag such as <*12345>
            body = ([head] if head else []) + b['lines']
        lines = []; ok = True
        for l in shared_init + body:
            r = norm_line(l)
            if r is None: ok = False; break
            lines.append(r)
        if not ok: skip('syntax'); continue
        cases.append((b['line'], '\n'.join(lines)))
        if k == 'test' and shared_names:   # in Octave a test that assigns a shared variable keeps the value for later tests
            i = 0
            while i < len(body):
                m2 = re.match(r'\s*([A-Za-z_]\w*)\s*=[^=]', body[i])
                if m2 and m2.group(1) in shared_names:
                    stmt = [body[i]]
                    while stmt[-1].rstrip().endswith('...') and i + 1 < len(body):   # keep continuation lines of the statement
                        i += 1; stmt.append(body[i])
                    rs = [norm_line(x) for x in stmt]
                    if None not in rs: shared_init.extend(rs)
                i += 1
    return cases, skipped, funcs

def find(root, name, sub):
    hits = []
    for d, _, fs in os.walk(os.path.join(root, sub)):
        if name + '.m' in fs: hits.append(os.path.join(d, name + '.m'))
    hits.sort(key=lambda p: (p.count('@'), len(p)))
    return hits[0] if hits else None

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--octave'); ap.add_argument('--control'); ap.add_argument('--only', help='comma separated function names: regenerate only these')
    ap.add_argument('--list', default=os.path.join(HERE, 'octave_functions.txt'))
    a = ap.parse_args()
    total = 0
    for line in open(a.list):
        line = line.split('#')[0].strip()
        if not line: continue
        src, name = line.split()
        root, sub, outdir = (a.octave, 'scripts', 'octave') if src == 'octave' else (a.control, 'inst', 'pkgcontrol')
        if not root: continue
        if a.only and name not in a.only.split(','): continue
        p = find(root, name, sub)
        if not p: print('not found: %s %s' % (src, name)); continue
        text = open(p, encoding='utf-8', errors='replace').read()
        cases, skipped, funcs = build_cases(name, text)
        rel = os.path.relpath(p, root).replace(os.sep, '/')
        out = os.path.join(ROOT, 'engine/src/test/resources', outdir, name + '.txt')
        with open(out, 'w') as f:
            f.write('%% Derived from %s: %s (GPL-3.0-or-later; see CREDITS.md)\n' % ('GNU Octave' if src == 'octave' else 'Octave Control Package', rel))
            for fname, fcode in funcs: f.write('%%@file %s.m\n%s\n%%@end\n' % (fname, fcode))
            for ln, code in cases: f.write('%%%%%% %s#%d\n%s\n' % (name, ln, code))
        total += len(cases)
        print('%-12s %-10s %3d cases  skipped %s  <- %s' % (name, src, len(cases), skipped or '-', rel))
    print('total cases:', total)

if __name__ == '__main__': main()
