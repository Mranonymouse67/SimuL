#!/usr/bin/env python3
"""Three-way compare for the Octave-derived cases: Octave's expected value (the assert in the case), the Java engine
and the Python oracle (reference-python).  Usage: python3 tools/octave_oracle_compare.py [--out docs/OCTAVE_THREEWAY.md]
Runs tools/check_octave.sh v for the engine, runs every case through reference-python for the oracle, and prints a table of
the cases the engine does not pass, with the oracle's verdict next to it."""
import os, re, signal, subprocess, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE)
sys.path.insert(0, os.path.join(ROOT, 'reference-python'))
from labscript.bridge import Session
RES = os.path.join(ROOT, 'engine/src/test/resources')
ASSERT = open(os.path.join(RES, 'octave_assert.m')).read()
UNDEF = re.compile(r"Undefined function or (?:method|variable) '([^']+)'")

def cases(path):
    files, out, name, buf, fname = {}, [], None, [], None
    for l in open(path).read().split('\n'):
        if l.startswith('%@file '): fname = l[7:].strip(); buf = []; continue
        if l == '%@end' and fname: files[fname] = '\n'.join(buf) + '\n'; fname = None; buf = []; continue
        if fname: buf.append(l); continue
        if l.startswith('%%% '):
            if name: out.append((name, '\n'.join(buf) + '\n'))
            name = l[4:].strip(); buf = []
        elif name: buf.append(l)
    if name: out.append((name, '\n'.join(buf) + '\n'))
    return files, out

class TO(Exception): pass
def alarm(*a): raise TO()

def oracle(code, files):
    signal.signal(signal.SIGALRM, alarm); signal.alarm(10)
    try:
        s = Session(False)
        s.set_file('assert.m', ASSERT)
        for k, v in files.items(): s.set_file(k, v)
        o = s.run(code)['out']
    except TO: return 'TIMEOUT', ''
    except BaseException as e: return 'CRASH', repr(e)[:80]
    finally: signal.alarm(0)
    if '???' not in o: return 'ok', ''
    d = o[o.index('???'):].split('\n'); d = (d[0] + (' | ' + d[1] if len(d) > 1 else '')).strip()
    if 'ASSERT:' in o: return 'FAIL', d
    if UNDEF.search(o): return 'MISSING', d
    return 'ERROR', d

def main():
    outp = sys.argv[sys.argv.index('--out') + 1] if '--out' in sys.argv else None
    eng = {}
    r = subprocess.run(['sh', os.path.join(HERE, 'check_octave.sh'), 'v'], cwd=ROOT, capture_output=True, text=True).stdout
    for l in r.splitlines():
        m = re.match(r'(ok|FAIL|MISSING|ERROR|CRASH|TIMEOUT)\s+(\S+)\s*(.*)', l)
        if m: eng[m.group(2)] = (m.group(1), m.group(3))
    rows, tally = [], {}
    for d in ('octave', 'pkgcontrol'):
        for f in sorted(os.listdir(os.path.join(RES, d))):
            files, cs = cases(os.path.join(RES, d, f))
            for name, code in cs:
                cid = d + '/' + name
                e = eng.get(cid, ('ok', ''))
                o = oracle(code, files)
                tally[(e[0], o[0])] = tally.get((e[0], o[0]), 0) + 1
                if e[0] != 'ok' or o[0] != 'ok': rows.append((cid, e, o))
    lines = ['| engine \\ oracle | ok | FAIL | MISSING | ERROR | CRASH/TIMEOUT |', '|---|---|---|---|---|---|']
    for ek in ('ok', 'FAIL', 'MISSING', 'ERROR'):
        cell = lambda ok_: sum(v for (a, b), v in tally.items() if a == ek and b in ok_)
        lines.append('| %s | %d | %d | %d | %d | %d |' % (ek, cell(['ok']), cell(['FAIL']), cell(['MISSING']), cell(['ERROR']), cell(['CRASH', 'TIMEOUT'])))
    text = '\n'.join(lines) + '\n\n'
    text += '| case | engine | oracle |\n|---|---|---|\n' + '\n'.join('| %s | %s %s | %s %s |' % (c, e[0], e[1][:70].replace('|', '/'), o[0], o[1][:70].replace('|', '/')) for c, e, o in rows) + '\n'
    if outp: open(os.path.join(ROOT, outp), 'w').write(text)
    else: print(text)
if __name__ == '__main__': main()
