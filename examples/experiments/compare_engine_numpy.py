#!/usr/bin/env python3
"""Run every examples/experiments/*.m script through the engine (LabProbe) and compare each
'KEY name v1 v2 ...' line with verify_numpy.py.  Exit code 1 on any mismatch.
Usage (from the repo root):  python3 examples/experiments/compare_engine_numpy.py [--table]"""
import glob, os, re, subprocess, sys, runpy
here = os.path.dirname(os.path.abspath(__file__)); root = os.path.abspath(os.path.join(here, '..', '..'))
files = sorted(glob.glob(os.path.join(here, '*.m')))
allm = os.path.join('/tmp', 'all_experiments.m')
with open(allm, 'w') as fo:
    for f in files: fo.write(open(f).read().rstrip() + '\n')
r = subprocess.run(['java', 'tools/CompileRun.java', 'com.labscript.engine.LabProbe', allm, 'v'], cwd=root, capture_output=True, text=True)
txt = r.stdout
bad = [l for l in txt.splitlines() if l.startswith('FAIL')]
nsec = len([l for l in txt.splitlines() if l.startswith(('ok ', 'FAIL'))])
eng = {}
for l in txt.splitlines():
    m = re.match(r'KEY (\S+) (.*)', l)
    if m: eng[m.group(1)] = [float(x) for x in m.group(2).split()]
ref = runpy.run_path(os.path.join(here, 'verify_numpy.py'))['out']
# tolerances: (relative, absolute). Quantities read off a sampled time/frequency grid get the grid's resolution.
SAMPLED = ('cs9_tp', 'cs9_tr', 'cs9_td', 'cs9_ts2', 'cs9_wr', 'cs9_BW', 'cs13_ts2', 'cs14_tp', 'cs14_ts2',
           'ps8_tp', 'ps8_tr', 'ps8_ts2', 'ps7_tpeak', 'ps7_peak', 'ps7_final', 'cs12_', 'ps6_maxdelta', 'cs9_Mp', 'ps8_Mp',
           'cs14_Mp', 'cs14_P_Mp', 'cs14_PI_Mp', 'ps8_Pm', 'ps8_Gm', 'ps8_wc', 'cs11_lag_Mp')
def tol(k):
    if k.startswith(('ps7_final', 'sl_agc2_final')): return (0, 1e-6)
    if k.startswith(('sl_agc1_end',)): return (0, 1e-5)
    if k.startswith(('sl_avr', 'sl_agc1_peak', 'sl_agc2_peak', 'sl_swing', 'sl_pid_end', 'sl_statefb_x')): return (3e-3, 1e-6)
    if k.startswith('sl_pid_peak'): return (6e-3, 1e-6)   # ode45 output points, MaxStep 0.02
    if k.startswith('ps7_tpeak'): return (0, 0.011)
    if k.startswith(SAMPLED): return (3e-3, 1e-6)
    if k.startswith(('ps7_maxreal', 'ps10_Vmpp')): return (1e-4, 1e-9)
    return (2e-6, 1e-9)
rows = []; nbad = 0
for k, rv in ref.items():
    ev = eng.get(k)
    if ev is None or len(ev) != len(rv):
        rows.append((k, rv, ev, None, 'MISSING')); nbad += 1; continue
    rt, at = tol(k); worst = 0; ok = True
    for a, b in zip(ev, rv):
        e = abs(a - b); rel = e/max(abs(b), 1e-300)
        if e > at + rt*abs(b): ok = False
        worst = max(worst, min(rel, e/max(at, 1e-300)) if False else rel if abs(b) > 1e-6 else e)
    rows.append((k, rv, ev, worst, 'ok' if ok else 'DIFF')); nbad += (not ok)
extra = sorted(set(eng) - set(ref))
if '--table' in sys.argv:
    print('| key | NumPy/SciPy | engine | worst rel. err | |\n|---|---|---|---|---|')
    for k, rv, ev, w, s in rows:
        f = lambda v: '-' if v is None else ' '.join('%.6g' % x for x in v)
        print('| %s | %s | %s | %s | %s |' % (k, f(rv), f(ev), '-' if w is None else '%.1e' % w, s))
print('%d scripts run, %d script failures, %d keys compared, %d mismatches, %d engine-only keys' % (nsec, len(bad), len(rows), nbad, len(extra)))
for l in bad: print(l)
for k, rv, ev, w, s in rows:
    if s != 'ok': print(s, k, rv, ev)
sys.exit(1 if (bad or nbad) else 0)
