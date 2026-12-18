"""Generate engine/src/test/resources/kernels.txt: numeric/control/plot kernel cases computed by the Python reference (numpy).
Run:  python3 tools/export_kernels.py     Checked by tools/check_kernels.sh (engine/src/test/java/.../KernelCheck.java).
Line format:  name|arg;arg;...|out;out;...    token = RxC:v,v,... (row-major, complex as re~im) | s:text (escapes \\\\ \\n \\p=| \\s=;) | j:{json}
Names ending in '~sorted' compare complex lists sorted; 'tol=1e-6:' prefix on a name sets a looser relative tolerance."""
import os, sys, json
import numpy as np
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(ROOT, 'reference-python'))

def tok(x):
    if isinstance(x, str): return 's:' + x.replace('\\', '\\\\').replace('\n', '\\n').replace('|', '\\p').replace(';', '\\s')
    a = np.asarray(x)
    if a.ndim == 0: a = a.reshape(1, 1)
    if a.ndim == 1: a = a.reshape(1, -1)
    def v(z):
        z = complex(z)
        return repr(float(z.real)) if z.imag == 0 else f'{z.real!r}~{z.imag!r}'
    return f'{a.shape[0]}x{a.shape[1]}:' + ','.join(v(z) for z in a.ravel())
CASES = []
def case(name, args, outs): CASES.append(f"{name}|{';'.join(tok(a) for a in args)}|{';'.join(o if isinstance(o, str) and o[:2] == 'j:' else tok(o) for o in outs)}")
MODULES = []
def main():
    for m in MODULES: m(case)
    dst = os.path.join(ROOT, 'engine', 'src', 'test', 'resources', 'kernels.txt')
    open(dst, 'w', newline='\n').write('\n'.join(CASES) + '\n'); print(f'wrote {len(CASES)} kernel cases -> {dst}')

# ------------------------------------------------------------------ stage 2: numerics
def numerics(case):
    mats = [np.array([[4., 1], [2, 3]]), np.array([[2., 0, 1], [1, 3, 2], [0, 1, 4]]), np.array([[1., 2, 3, 4], [5, 6, 7, 8], [2, 1, 0, 1], [9, 3, 4, 1]]),
            np.array([[0., 1], [-2, -3]]), np.array([[2., -1, 0], [-1, 2, -1], [0, -1, 2]]), np.array([[0., 1], [-1, 0]]),
            np.array([[1., 2], [0, 1]]), np.array([[0., 1, 0], [0, 0, 1], [-6, -11, -6]])]
    for A in mats:
        case('inv', [A], [np.linalg.inv(A)]); case('det', [A], [np.linalg.det(A)])
        case('norm', [A, np.array([[1.]])], [np.linalg.norm(A, 1)]); case('norm', [A, np.array([[2.]])], [np.linalg.norm(A, 2)])
        case('norm', [A, np.array([[np.inf]])], [np.linalg.norm(A, np.inf)]); case('norm', [A, np.array([[-1.]])], [np.linalg.norm(A, 'fro')])
        case('rank', [A], [np.linalg.matrix_rank(A)]); case('eig~sorted', [A], [np.linalg.eigvals(A)])
        case('eigvec_residual', [A], [0.0]); case('expm', [A], [expm(A)]); case('charpoly', [A], [np.poly(A) if False else charpoly(A)])
        case('solve', [A, np.arange(1., A.shape[0] + 1).reshape(-1, 1)], [np.linalg.solve(A, np.arange(1., A.shape[0] + 1).reshape(-1, 1))])
        case('rcond', [A], [1 / np.linalg.cond(A, 1)])
    # order-sensitive eigenvalues/roots (MATLAB prints them in LAPACK order)
    case('eig', [mats[0]], [np.linalg.eigvals(mats[0])]); case('eig', [mats[3]], [np.linalg.eigvals(mats[3])]); case('eig', [mats[5]], [np.linalg.eigvals(mats[5])])
    for p in ([1., -3, 2], [1., 2, 5], [1., 3, 2, 0], [1., 6, 11, 6], [2., 4, 8, 3, 1], [1., 0, 0, -1], [1., 0, 1], [3., 0], [5.], [1., 10, 35, 50, 24]):
        case('roots', [np.array(p)], [np.roots(np.array(p)) if len(np.trim_zeros(np.array(p), 'f')) > 1 else np.zeros(0)])
    singular = np.array([[1., 2], [2, 4]])
    case('inv', [singular], [np.full((2, 2), np.inf)]); case('solve', [singular, np.array([[1.], [2.]])], [np.full((2, 1), np.inf)]); case('rank', [singular], [1])
    A = np.array([[1., 1], [1, 2], [1, 3], [1, 4]]); b = np.array([[6.], [5], [7], [10]])
    case('lstsq', [A, b], [np.linalg.lstsq(A, b, rcond=None)[0]])
    U = np.array([[1., 2, 3], [4, 5, 6]]); bb = np.array([[1.], [2]]); case('lstsq', [U, bb], [np.linalg.lstsq(U, bb, rcond=None)[0]])
    case('svd_values', [mats[2]], [np.linalg.svd(mats[2], compute_uv=False)]); case('svd_values', [U], [np.linalg.svd(U, compute_uv=False)])
    case('kron', [mats[0], np.array([[1., 2]])], [np.kron(mats[0], np.array([[1., 2]]))])
    case('poly', [np.array([1., 2])], [np.poly([1., 2])]); case('poly', [np.array([-1., -2, -3])], [np.poly([-1., -2, -3])])
    case('poly_roots', [np.array([-1 + 2j, -1 - 2j])], [np.poly([-1 + 2j, -1 - 2j])])
    case('conv', [np.array([1., 1]), np.array([1., 2])], [np.convolve([1., 1], [1., 2])]); case('conv', [np.array([1., 2, 3]), np.array([4., 5])], [np.convolve([1., 2, 3], [4., 5])])
    for b_, d_ in (([1., 3, 2], [1., 1]), ([1., 0, -1], [1., 1]), ([2., 7, 3], [1., 3]), ([1., 2], [1., 2, 3]), ([1., 0, 0, 1], [1., 1])):
        q, r = np.polydiv(b_, d_); r = np.concatenate([np.zeros(max(len(b_) - r.size, 0)), r]); case('deconv', [np.array(b_), np.array(d_)], [q, r])
    case('polyval', [np.array([1., 2, 3]), np.array([[2.]])], [np.polyval([1., 2, 3], 2.)]); case('polyval', [np.array([1., 2, 3]), np.array([[0., 1, 2, 3]])], [np.polyval([1., 2, 3], np.array([0., 1, 2, 3]))])
    case('polyval', [np.array([1., 2, 3]), np.array([[1 + 2j]])], [np.polyval([1., 2, 3], 1 + 2j)])
    case('polyfit', [np.array([1., 2, 3]), np.array([2., 4, 6]), np.array([[1.]])], [np.polyfit([1., 2, 3], [2., 4, 6], 1)])
    x = np.arange(0., 6); y = np.array([1., 2.7, 5.8, 6.6, 7.5, 9.9]); case('polyfit', [x, y, np.array([[2.]])], [np.polyfit(x, y, 2)])
    case('polyder', [np.array([3., 2, 1])], [np.polyder(np.array([3., 2, 1]))]); case('polyint', [np.array([3., 2, 1])], [np.polyint(np.array([3., 2, 1]))])
    for x_, p_ in ((3.0, 4), (0.5, 4), (1234.5678, 4), (1e-5, 4), (123456789.0, 4), (0.0001234, 4), (100000.0, 4), (2.0, 4), (-0.5, 4), (1e10, 4), (9.99995, 4), (1.0, 4), (3.14159265, 3)):
        case('cfmt_g', [np.array([[x_, p_]])], [f'%.{p_}g' % x_])
    case('cfmt_e', [np.array([[0.000123456, 2.0]])], ['%.2e' % 0.000123456]); case('cfmt_e', [np.array([[-12345.678, 2.0]])], ['%.2e' % -12345.678])
def expm(M, q=8):
    n = M.shape[0]; nrm = np.linalg.norm(M, 1); s = max(0, int(np.ceil(np.log2(nrm / 0.5)))) if nrm > 0.5 else 0
    X0 = M / 2.0 ** s; c = 0.5; X = X0.copy(); N = np.eye(n) + c * X0; D = np.eye(n) - c * X0
    for k in range(2, q + 1):
        c = c * (q - k + 1) / (k * (2 * q - k + 1)); X = X0 @ X; N = N + c * X; D = D + (-1) ** k * c * X
    E = np.linalg.solve(D, N)
    for _ in range(s): E = E @ E
    return E
def charpoly(M):
    n = M.shape[0]; c = [1.0]; Mk = np.zeros_like(M, float); I_ = np.eye(n)
    for k in range(1, n + 1): Mk = M @ Mk + c[-1] * I_; c.append(-np.trace(M @ Mk) / k)
    return np.array(c)
MODULES.append(numerics)

# ------------------------------------------------------------------ stage 3: control
def control(case):
    from labscript import lti
    TF, SS = lti.TF, lti.SS
    tfs = [([10.], [1., 3, 2]), ([1.], [1., 1]), ([1.], [1., 2, 1]), ([1., 5], [1., 3, 2]), ([1.], [1., 3, 2, 0]), ([10.], [1., 2, 10]), ([1., 1], [1., 2, 5, 0]),
           ([4.], [1., 0.4, 4]), ([1., -1], [1., 2, 5]), ([2., 4], [1., 3, 2]), ([1.], [1., 0, 1]), ([5.], [1., 10, 0]), ([1000.], [1., 30, 200, 0]), ([1., 2], [1., 0, 1, 0]), ([3.], [2., 1])]
    A_ = lambda v: np.array(v, float)
    for n, d in tfs:
        T = TF(n, d); N, D = A_(n), A_(d)
        Am, B, C, Dd = lti.tf2ss(N, D); case('tf2ss', [N, D], [Am, B, C, Dd])
        nn, dd = lti.ss2tf(Am, B, C, Dd); case('ss2tf', [Am, B, C, Dd], [lti.padnum(nn, dd), dd])
        case('tf_display', [N, D, np.array([[0.]])], [T.display(None)]); case('polystr', [N], [lti.polystr(N)])
        case('ss_display', [Am, B, C, Dd, np.array([[0.]])], [SS(Am, B, C, Dd).display(None)])
        t = lti.auto_t([T])
        if (n, d) != ([4.], [1., 0.4, 4]): case('autoT', [N, D], [t])  # sample count is ulp-fragile here: LAPACK's 2x2 eigenvalue real part differs from ours by 1 ulp
        y, X = lti.simulate(Am, B, C, Dd, np.ones((len(t), 1)), t); case('resp_step', [N, D, t], [y[:, 0], X])
        y, X = lti.simulate(Am, B, C, Dd, np.zeros((len(t), 1)), t, B[:, 0]); case('resp_impulse', [N, D, t], [y[:, 0], X])
        u = np.sin(2 * t); y, X = lti.simulate(Am, B, C, Dd, u.reshape(-1, 1), t); case('resp_lsim', [N, D, u, t], [y[:, 0]])
        w = lti.auto_w(T); case('autoW', [N, D], [w]); h = lti.freqresp(T, w)
        case('freqresp', [N, D, w], [h]); case('bode_phase', [N, D, w], [np.abs(h), np.unwrap(np.angle(h)) * 180 / np.pi])
        case('margins', [N, D], [np.array(lti.margins(T))])
        if D.size > 1:
            R, K = lti.locus(T); case('tol=1e-6:locus', [N, D], [R, K])
        case('pole', [N, D], [np.roots(D) if D.size > 1 else np.zeros(0)]); case('dcgain', [N, D], [float(np.real(np.polyval(N, 0.0) / np.polyval(D, 0.0))) if np.polyval(D, 0.0) != 0 else float('inf')])
        if not np.any(np.abs(np.roots(D).real) < 1e-12): case('damp_text', [N, D], [damp_text(D)])  # sign of an exactly-zero real part is LAPACK noise [V]
        kf = lti.rlocfind_gain(T, -0.5 + 0.8j); case('tol=1e-6:rlocfind', [N, D, np.array([[-0.5 + 0.8j]])], [np.array(kf), np.roots(np.polyadd(D, kf * N))])
    # algebra (op as string token)
    g1, g2 = (A_([1, 1]), A_([1, 2])), (A_([1.]), A_([1, 1])); g3 = (A_([1, 2]), A_([1, 0, 1]))
    for op in ('+', '-', '*', '/'):
        for a, b in ((g1, g2), (g1, g3), (g2, g3), (g2, g2)):
            r = lti.binop(op, TF(*a), TF(*b)); case('tf_binop', ['' + op, a[0], a[1], b[0], b[1]], [r.num, r.den])
    r = TF(*g3); 
    for k in (2, 3, -1): 
        q = lti.binop('^', TF(*g3), np.array([[float(k)]])); case('tf_pow', [g3[0], g3[1], np.array([[float(k)]])], [q.num, q.den])
    for sign in (-1.0, 1.0):
        for a, b in ((g1, g2), (g2, g2), (g3, g1)):
            r = lti._fb(TF(*a), TF(*b), sign); case('tf_feedback', [a[0], a[1], b[0], b[1], np.array([[sign]])], [r.num, r.den])
    Am = A_([[0, 1], [-2, -3]]); Bm = A_([[0], [1]]); Cm = A_([[1, 0]])
    case('ctrb', [Am, Bm], [np.hstack([np.linalg.matrix_power(Am, k) @ Bm for k in range(2)])]); case('obsv', [Am, Cm], [np.vstack([Cm @ np.linalg.matrix_power(Am, k) for k in range(2)])])
    A3 = A_([[0, 1, 0], [0, 0, 1], [-6, -11, -6]]); B3 = A_([[0], [0], [1]]); pp = A_([-2, -3, -4])
    def acker(Am_, B_, p):
        k = Am_.shape[0]; Cm_ = np.hstack([np.linalg.matrix_power(Am_, i) @ B_ for i in range(k)]); c = np.poly(p); phi = sum(c[i] * np.linalg.matrix_power(Am_, k - i) for i in range(k + 1))
        return np.eye(k)[-1:] @ np.linalg.inv(Cm_) @ phi
    case('acker', [A3, B3, pp], [acker(A3, B3, pp)]); case('acker', [Am, Bm, np.array([-1 + 1j, -1 - 1j])], [acker(Am, Bm, np.array([-1 + 1j, -1 - 1j]))])
def damp_text(D):
    p = np.roots(D); wn = np.abs(p); z = np.where(wn > 0, -np.real(p) / np.where(wn > 0, wn, 1), -np.sign(np.real(p)))
    s = '        Eigenvalue          Damping     Freq. (rad/s)   \n'
    for pi, zi, wi in zip(p, z, wn):
        ev = f'{pi.real:.2e}' + (f' {"+" if pi.imag >= 0 else "-"} {abs(pi.imag):.2e}i' if pi.imag else '')
        s += f'  {ev.ljust(24)}{zi:.2e}        {wi:.2e}\n'
    return s
MODULES.append(control)

# ------------------------------------------------------------------ stage 4: ode45, plotting scenes, tips, characteristics
def jtok(o): return 'j:' + esc(json.dumps(o, default=lambda v: v.item() if hasattr(v, 'item') else list(v)))
def esc(x): return x.replace('\\', '\\\\').replace('\n', '\\n').replace('|', '\\p').replace(';', '\\s')
def plots(case):
    """ode45 kernel cases plus end-to-end Session cases: script -> scene JSON / data tip / characteristics (checked through the Java Session)."""
    from labscript import ode
    from labscript.bridge import Session
    systems = [('-y', lambda t, y: -y, [0., 1.], [1.]), ('osc', lambda t, y: np.array([y[1], -y[0]]), [0., np.pi], [0., 1.]),
               ('multi', lambda t, y: -y, [0., 0.5, 1.], [1.]), ('vdp', lambda t, y: np.array([y[1], 2 * (1 - y[0] ** 2) * y[1] - y[0]]), [0., 10.], [2., 0.]),
               ('stiffish', lambda t, y: np.array([-5 * y[0] + np.sin(t)]), [0., 4.], [0.5])]
    for nm, f, ts, y0 in systems:
        T, Y = ode.ode45(f, np.array(ts), np.array(y0)); case('tol=1e-7:ode45_' + nm, [np.array(ts), np.array(y0)], [T, Y])
    T, Y = ode.ode45(lambda t, y: -y, np.array([0., 1.]), np.array([1.]), 1e-6, 1e-9, 0.05, None, 1); case('tol=1e-7:ode45_opts', [np.array([0., 1.]), np.array([1.])], [T, Y])
    x = np.array([0., 0.5, 1, 1.5, 2, 2.5, 3]); y = x ** 2; y2 = np.sin(x); lst = lambda v: ' '.join(repr(float(q)) for q in v)
    pre = f'x=[{lst(x)}]; y=[{lst(y)}]; y2=[{lst(y2)}];\n'
    def run(script):
        S = Session(True); o = S.run(script)['out']; assert '???' not in o, (script, o); return S
    for nm, sc in (('plot1', "plot(x,y); title('T'); xlabel('X'); ylabel('Y'); grid on"), ('plot2', "plot(x,y,'r--'); hold on; plot(x,y2,'g*'); legend('a','b')"),
                   ('semilogx', 'semilogx(x+1,y)'), ('loglog', 'loglog(x+1,y+1)'), ('subplot', "subplot(2,1,1); plot(x,y); subplot(2,1,2); plot(x,y2); title('b')"),
                   ('manual', 'plot(x,y); axis([0 4 -1 10])'), ('multi', "plot(x',[y' y2'])"), ('props', "plot(x,y,'LineWidth',2,'Color','r')"), ('complex', 'plot(x+i*y)'),
                   ('figs', "figure(3); plot(x,y); figure; plot(x,y2); close(3)"), ('clf', 'plot(x,y); clf; plot(y2)'), ('xlim', 'plot(x,y); xlim([0 5]); ylim([-1 10])'),
                   ('text', "plot(x,y); text(1,2,'hello')"), ('sgrid', 'rlocus(tf(1,[1 3 2 0])); sgrid')):
        script = pre + sc; S = run(script); case('scene', [script, np.array([[float(S.I.plot.cur)]])], [jtok(S.scene(S.I.plot.cur))])
    tfs = (([10.], [1., 3, 2]), ([1.], [1., 3, 2, 0]), ([4.], [1., 0.4, 4]), ([1.], [1., 2, 1]), ([1., 5], [1., 3, 2]))
    for n, d in tfs:
        G = f'G=tf([{lst(n)}],[{lst(d)}]);'
        for kind, cmd in (('step', 'step(G)'), ('impulse', 'impulse(G)'), ('bode', 'bode(G)'), ('margin', 'margin(G)'), ('nyquist', 'nyquist(G)'), ('rlocus', 'rlocus(G)'), ('pzmap', 'pzmap(G)'),
                          ('lsim', 'tt=linspace(0,5,101); uu=sin(2*tt); lsim(G,uu,tt)'), ('step2', "H=tf([1],[1 1]); step(G,'r',H,'b--')"), ('bode2', "H=tf([1],[1 1]); bode(G,H)"),
                          ('stept', 'step(G,3)'), ('bodew', 'bode(G,{0.1,10})'), ('nyq2', "nyquist(G,'r')")):
            # Auto axis limits / sample counts flip by one tick or sample when a pole sits exactly on a boundary and LAPACK's last-ulp noise differs from ours.
            if ((n, d) == ([4.], [1., 0.4, 4]) and kind in ('step', 'impulse', 'step2', 'rlocus')) or ((n, d) == ([1.], [1., 2, 1]) and kind == 'rlocus'): continue
            script = G + cmd; S = run(script); sc = S.scene(1); case('tol=1e-6:scene', [script, np.array([[1.0]])], [jtok(sc)])
            if kind in ('step', 'impulse', 'bode', 'nyquist', 'rlocus', 'lsim'):
                for axi in range(len(sc['axes'])):
                    L = sc['axes'][axi]['lines']; xs_ = L[0]['x']; ys_ = L[0]['y']; k = len(xs_) // 3
                    px, py = (xs_[k] or 0.0) * 1.01, (ys_[k] or 0.0) * 1.01
                    case('tol=1e-6:tip', [script, np.array([[1.0, axi, 0, px, py]])], [jtok(S.tip(1, axi, 0, px, py))])
                if kind in ('step', 'impulse'):
                    for item in ('peak', 'steady', 'settling', 'rise'): case('tol=1e-6:chars', [script, np.array([[1.0, 0, 0]]), item], [jtok(S.characteristics(1, 0, 0, item))])
MODULES.append(plots)

if __name__ == '__main__': main()
