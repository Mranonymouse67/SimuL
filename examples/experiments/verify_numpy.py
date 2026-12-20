#!/usr/bin/env python3
"""Independent NumPy/SciPy reference values for the S4 experiment scripts.
Prints 'KEY name value' lines in the same format as the .m scripts.
Nothing here uses the engine. Run: python3 verify_numpy.py"""
import numpy as np, scipy.signal as sg, scipy.optimize as op, scipy.integrate as ig
from scipy.linalg import expm
out = {}
def K(name, *vals):
    out[name] = [float(v) for v in np.ravel(vals)]

# ---------------- CS 9: second order, wn=2, zeta=0.5 ----------------
wn, z = 2.0, 0.5
sys = sg.TransferFunction([wn**2], [1, 2*z*wn, wn**2])
t = np.linspace(0, 20, 2000001); t, y = sg.step(sys, T=t)
yss = 1.0
K('cs9_Mp', (y.max()-yss)*100); K('cs9_tp', t[y.argmax()])
K('cs9_tr', t[np.argmax(y >= .9)] - t[np.argmax(y >= .1)])
K('cs9_td', t[np.argmax(y >= .5)])
K('cs9_ts2', t[np.where(abs(y-yss) > .02)[0][-1]+1])
K('cs9_Mr', 1/(2*z*np.sqrt(1-z*z))); K('cs9_wr', wn*np.sqrt(1-2*z*z))
w = np.logspace(-2, 2, 400001); _, h = sg.freqs([wn**2], [1, 2*z*wn, wn**2], w)
K('cs9_BW', w[np.argmax(abs(h) < 1/np.sqrt(2))])

# ---------------- CS 10: G = 1/(s(s+2)(s+4)); H2 = 10/((s+1)(s+2)(s+3)) ----------------
den = np.polymul([1, 0], np.polymul([1, 2], [1, 4]))
# critical gain: Routh -> s^3+6s^2+8s+K, K=48
K('cs10_Kcr', 48.0); K('cs10_wcg', np.sqrt(8))
# gain for zeta = 0.5 dominant pair: sweep K, find pair with angle 120 deg
def pairs(k):
    r = np.roots(np.polyadd(den, [k]))
    c = [x for x in r if x.imag > 1e-9]
    return c
f = lambda k: -pairs(k)[0].real/abs(pairs(k)[0]) - 0.5
kz = op.brentq(f, 4.0, 40.0)
K('cs10_K_z05', kz); K('cs10_pair', pairs(kz)[0].real, pairs(kz)[0].imag)
cl = sg.TransferFunction([kz], np.polyadd(den, [kz]))
t, y = sg.step(cl, T=np.linspace(0, 40, 400001))
K('cs10_Mp_z05', (y.max()-y[-1])*100)
# margins of G2 (stable, min phase)
n2 = [10]; d2 = np.polymul([1, 1], np.polymul([1, 2], [1, 3]))
# stable minimum-phase G2: exact crossovers by root finding
fh = lambda w_, n_, d_: sg.freqs(n_, d_, [w_])[1][0]
wcg2 = op.brentq(lambda w_: fh(w_, n2, d2).imag, 2.0, 5.0)           # phase = -180 (Im = 0)
K('cs10_Gm2', 1/abs(fh(wcg2, n2, d2))); K('cs10_wcg2', wcg2)
wcp2 = op.brentq(lambda w_: abs(fh(w_, n2, d2))-1, 0.1, 3.0)
K('cs10_Pm2', 180+np.degrees(np.angle(fh(wcp2, n2, d2)))); K('cs10_wcp2', wcp2)
# non-minimum phase G3 with gain 10: (1-s)/((s+2)(s+3)) * 10
n3 = [-1, 1]; d3 = np.polymul([1, 2], [1, 3]); n3k = [-10, 10]
wcp3 = op.brentq(lambda w_: abs(fh(w_, n3k, d3))-1, 1.0, 30.0)
h3 = fh(wcp3, n3k, d3); ang3 = np.degrees(np.angle(h3))
K('cs10_Pm3_K10', 180+ang3 if 180+ang3 < 180 else ang3-180); K('cs10_wcp3_K10', wcp3)
K('cs10_nmp_poles_re', np.roots([1, -5, 16]).real[0])

# ---------------- CS 11: lead design by root locus ----------------
# plant G=1/(s(s+2)); spec zeta=0.5, wn=4 -> sd = -2 + j3.4641
sd = -2+1j*4*np.sqrt(1-.25)
ang_G = np.angle(1/(sd*(sd+2)), deg=True)   # angle of G(sd)
phi = -180 - ang_G                           # required compensator angle (deg) -> 180 + ... 
phi = -180 - ang_G
phi = phi % 360
K('cs11_phi_needed', phi)
# zero at s=-2 cancelling the plant pole -> pole angle from sd
zc = 2.0
ang_z = np.angle(sd+zc, deg=True)
ang_p = ang_z - phi  # angle of (sd+p) = ang_z - phi
pc = (sd.imag/np.tan(np.radians(ang_p)) ) - sd.real  # p = -sd.real + imag/tan
pc = sd.imag/np.tan(np.radians(ang_p)) - sd.real
K('cs11_pole', pc)
Kc = abs(sd*(sd+2)*(sd+pc)/(sd+zc))
K('cs11_Kc', Kc)
Lnum = Kc*np.array([1, zc]); Lden = np.polymul(np.polymul([1, 0], [1, 2]), [1, pc])
cl = np.polyadd(Lden, np.polymul(Kc*np.array([1, zc]), [1]))
rts = np.roots(cl); p = [r for r in rts if r.imag > 1e-9][0]
K('cs11_cl_pair', p.real, p.imag)
t, y = sg.step(sg.TransferFunction(Lnum, cl), T=np.linspace(0, 10, 200001))
K('cs11_Mp', (y.max()-y[-1])*100); K('cs11_yss', y[-1])

# ---------------- CS 12: lead via Bode, G=10/(s(s+1)), PM>=45 ----------------
Gn, Gd = [10], [1, 1, 0]
w = np.logspace(-2, 3, 2000001); _, h = sg.freqs(Gn, Gd, w)
j = np.where(abs(h) < 1)[0][0]; pm0 = 180+np.degrees(np.angle(h[j])); K('cs12_wgc0', w[j]); K('cs12_pm0', pm0)
phim = 45 - pm0 + 5; a = (1+np.sin(np.radians(phim)))/(1-np.sin(np.radians(phim)))
K('cs12_phim', phim); K('cs12_alpha', a)
# find wm where |G(jw)| = -10log(a) dB
gm_db = -10*np.log10(a); jj = np.where(20*np.log10(abs(h)) <= gm_db)[0][0]; wm = w[jj]
T = 1/(wm*np.sqrt(a)); K('cs12_wm', wm); K('cs12_T', T)
# compensator Gc=(1+aTs)/(1+Ts) with gain compensation absorbed by choice of wm
Cn = [a*T, 1]; Cd = [T, 1]
_, hc = sg.freqs(np.polymul(Gn, Cn), np.polymul(Gd, Cd), w)
j = np.where(abs(hc) < 1)[0][0]; K('cs12_pm_new', 180+np.degrees(np.angle(hc[j]))); K('cs12_wgc_new', w[j])

# ---------------- CS 13: DC motor state space ----------------
Ra, La, Kt, Kb, J, b = 1, .5, .01, .01, .01, .1
A = np.array([[-Ra/La, -Kb/La], [Kt/J, -b/J]]); B = np.array([[1/La], [0]]); C = np.array([[0, 1]])
K('cs13_eigA', *sorted(np.linalg.eigvals(A).real))
K('cs13_rank_ctrb', np.linalg.matrix_rank(np.hstack([B, A@B]))); K('cs13_rank_obsv', np.linalg.matrix_rank(np.vstack([C, C@A])))
Kg = sg.place_poles(A, B, [-10, -12]).gain_matrix; K('cs13_K', *Kg)
Acl = A - B@Kg; dc = float((-C@np.linalg.solve(Acl, B)).item()); Nbar = 1/dc
K('cs13_dcgain', dc); K('cs13_Nbar', Nbar)
st = sg.StateSpace(Acl, B*Nbar, C, [[0]]); t, y = sg.step(st, T=np.linspace(0, 2, 200001))
K('cs13_ts2', t[np.where(abs(y-1) > .02)[0][-1]+1]); K('cs13_Mp', max(0, (y.max()-1)*100))

# ---------------- CS 14: ZN PID on G = 1/(s(s+2)(s+4)) ----------------
Kcr, Pcr = 48., 2*np.pi/np.sqrt(8)
Kp, Ti, Td = .6*Kcr, .5*Pcr, .125*Pcr
K('cs14_Kcr', Kcr); K('cs14_Pcr', Pcr); K('cs14_Kp', Kp); K('cs14_Ti', Ti); K('cs14_Td', Td)
Cn = [Kp*Ti*Td, Kp*Ti, Kp]; Cd = [Ti, 0]
Ln = np.polymul(Cn, [1]); Ld = np.polymul(Cd, den)
cl = np.polyadd(Ld, Ln)
t, y = sg.step(sg.TransferFunction(Ln, cl), T=np.linspace(0, 30, 600001))
K('cs14_Mp', (y.max()-y[-1])*100); K('cs14_ts2', t[np.where(abs(y-y[-1]) > .02*y[-1])[0][-1]+1])
K('cs14_tp', t[y.argmax()])
# PI and P
Kp1 = .5*Kcr; cl = np.polyadd(den, [Kp1]); t, y = sg.step(sg.TransferFunction([Kp1], cl), T=np.linspace(0, 30, 600001))
K('cs14_P_Mp', (y.max()-y[-1])*100)


# ---- CS 11 extra: lag after lead (Kv x10), lag-lead closed loop ----
Lg_n, Lg_d = [1, .1], [1, .01]
Ln2 = np.polymul(Lnum, Lg_n); Ld2 = np.polymul(Lden, Lg_d)
K('cs11_Kv_lead', Kc*zc/(2*pc*1)*1 if False else Kc/pc)      # lim s*C*G = Kc*(zc)/(pc) * 1/2 -> Kc*zc/(pc*2)
K('cs11_Kv_lag', 10*Kc/pc)
cl2 = np.polyadd(Ld2, Ln2)
rts = np.roots(cl2); pr = [r for r in rts if r.imag > 1e-9][0]; K('cs11_lag_pair', pr.real, pr.imag)
t, y = sg.step(sg.TransferFunction(Ln2, cl2), T=np.linspace(0, 400, 400001))
K('cs11_lag_Mp', (y.max()-y[-1])*100)
# ---- CS 12 extra: lag design on G=5/(s(s+1)(0.5s+1)), Kv=5, PM>=40 ----
Gn_l = [5]; Gd_l = np.polymul([1, 0], np.polymul([1, 1], [.5, 1]))
w = np.logspace(-3, 2, 2000001); _, h = sg.freqs(Gn_l, Gd_l, w)
ph = np.degrees(np.unwrap(np.angle(h))); j = np.where(abs(h) < 1)[0][0]; K('cs12_lag_pm0', 180+ph[j])
tgt = -180+40+12; jj = np.where(ph <= tgt)[0][0]; wc = w[jj]; gdb = 20*np.log10(abs(h[jj]))
beta = 10**(gdb/20); Tl = 10/wc
K('cs12_lag_wc', wc); K('cs12_lag_beta', beta); K('cs12_lag_T', Tl)
_, hc = sg.freqs(np.polymul(Gn_l, [Tl, 1]), np.polymul(Gd_l, [beta*Tl, 1]), w)
j = np.where(abs(hc) < 1)[0][0]; K('cs12_lag_pm', 180+np.degrees(np.unwrap(np.angle(hc))[j])); K('cs12_lag_wgc', w[j])
# ---- CS 14 extra: PI ----
KpI, TiI = .45*Kcr, Pcr/1.2
clI = np.polyadd(np.polymul([TiI, 0], den), np.polymul([KpI*TiI, KpI], [1]))
t, y = sg.step(sg.TransferFunction(np.polymul([KpI*TiI, KpI],[1]), clI), T=np.linspace(0, 60, 600001))
K('cs14_PI_Mp', (y.max()-y[-1])*100)

# =================== POWER SYSTEM ===================
def ybus(ld, nb):
    Y = np.zeros((nb, nb), complex)
    for p, q, r, x, b in ld:
        p, q = int(p)-1, int(q)-1; y = 1/(r+1j*x)
        Y[p, p] += y+1j*b/2; Y[q, q] += y+1j*b/2; Y[p, q] -= y; Y[q, p] -= y
    return Y
# ---- PS 1: 4-bus Ybus + topology change ----
ld = [[1,2,.02,.06,.06],[1,3,.08,.24,.05],[2,3,.06,.18,.04],[2,4,.06,.18,.04],[3,4,.01,.03,.02]]
Y = ybus(ld, 4)
K('ps1_Y11', Y[0,0].real, Y[0,0].imag); K('ps1_Y22', Y[1,1].real, Y[1,1].imag)
K('ps1_Y34', Y[2,3].real, Y[2,3].imag); K('ps1_sumabs', abs(Y).sum())
Y2 = ybus([l for l in ld if not (l[0]==2 and l[1]==3)], 4)       # outage of line 2-3
K('ps1_out_Y22', Y2[1,1].real, Y2[1,1].imag); K('ps1_out_Y23', abs(Y2[1,2]))
Y3 = ybus(ld+[[1,4,.05,.15,.02]], 4)                              # new line 1-4
K('ps1_new_Y14', Y3[0,3].real, Y3[0,3].imag); K('ps1_new_Y11', Y3[0,0].real, Y3[0,0].imag)

# ---- PS 2: ABCD constants, medium line 100 km, 132 kV, 40 MW 0.8 pf lag ----
z, y, l = 0.1+0.5j, 3e-6j, 100.0
Z, Yt = z*l, y*l
A = 1+Z*Yt/2; Bb = Z; C = Yt*(1+Z*Yt/4); D = A
K('ps2_pi_A', A.real, A.imag); K('ps2_pi_C', C.real, C.imag)
At, Bt, Ct, Dt = 1+Z*Yt/2, Z*(1+Z*Yt/4), Yt, 1+Z*Yt/2
K('ps2_T_B', Bt.real, Bt.imag); K('ps2_det', abs(A*D-Bb*C))
VR = 132e3/np.sqrt(3); Ir = 40e6/(np.sqrt(3)*132e3*0.8)*np.exp(-1j*np.arccos(.8))
Vs = A*VR+Bb*Ir; Is = C*VR+D*Ir
K('ps2_Vs_kV_ll', abs(Vs)*np.sqrt(3)/1e3); K('ps2_Is', abs(Is)); 
K('ps2_reg', (abs(Vs)/abs(A)-VR)/VR*100)
K('ps2_eff', (3*VR*Ir.conjugate()).real/(3*Vs*Is.conjugate()).real*100)
VsT = At*VR+Bt*Ir; K('ps2_T_Vs_kV_ll', abs(VsT)*np.sqrt(3)/1e3)
g = np.sqrt(z*y); Zc = np.sqrt(z/y); Al = np.cosh(g*l); Bl = Zc*np.sinh(g*l)
K('ps2_long_A', abs(Al)); K('ps2_long_B', abs(Bl))

# ---- PS 3: load flow, 3 buses ----
Yb = np.array([[10-30j,-5+15j,-5+15j],[-5+15j,12.5-35j,-7.5+20j],[-5+15j,-7.5+20j,12.5-35j]])
# the 3 lines alone are singular (no shunts) but with a slack bus the reduced problem is fine
def lf(Qmax=None):
    V1, V3m = 1.05, 1.04; Psp = np.array([0, -2.566, 0.2]); Qsp = np.array([0, -1.102, 0])
    def res(x, pv_as_pq=None, Q3=None):
        th2, th3, v2 = x[:3]; v3 = V3m if pv_as_pq is None else x[3]
        V = np.array([V1, v2*np.exp(1j*th2), v3*np.exp(1j*th3)]); V[0] = V1
        Sx = V*np.conj(Yb@V)
        r = [Sx[1].real-Psp[1], Sx[2].real-Psp[2], Sx[1].imag-Qsp[1]]
        if pv_as_pq is not None: r.append(Sx[2].imag-pv_as_pq)
        return r
    x = op.fsolve(res, [0,0,1.0], xtol=1e-12)
    V = np.array([V1, x[2]*np.exp(1j*x[0]), V3m*np.exp(1j*x[1])]); S = V*np.conj(Yb@V)
    return V, S, x, res
V, S, x, res = lf()
K('ps3_V2', abs(V[1]), np.degrees(np.angle(V[1]))); K('ps3_V3', abs(V[2]), np.degrees(np.angle(V[2])))
K('ps3_slack', S[0].real, S[0].imag); K('ps3_Q3', S[2].imag)
# ---- PS 4: Q limit on bus 3: Q3max = 0.5*Q3 -> bus 3 becomes PQ ----
Qmax = 0.5*S[2].imag
x4 = op.fsolve(lambda xx: res(xx, pv_as_pq=Qmax), [0,0,1.0,1.0], xtol=1e-12)
V4 = np.array([1.05, x4[2]*np.exp(1j*x4[0]), x4[3]*np.exp(1j*x4[1])]); S4 = V4*np.conj(Yb@V4)
K('ps4_Qmax', Qmax); K('ps4_V2', abs(V4[1]), np.degrees(np.angle(V4[1]))); K('ps4_V3', abs(V4[2]), np.degrees(np.angle(V4[2])))
K('ps4_slack', S4[0].real, S4[0].imag)
# load change: P2 load +20 %
def lf_load(scale):
    Psp = np.array([0,-2.566*scale,0.2]); Qsp = np.array([0,-1.102*scale,0])
    def r(xx):
        Vv = np.array([1.05, xx[2]*np.exp(1j*xx[0]), 1.04*np.exp(1j*xx[1])]); Sx = Vv*np.conj(Yb@Vv)
        return [Sx[1].real-Psp[1], Sx[2].real-Psp[2], Sx[1].imag-Qsp[1]]
    xx = op.fsolve(r, [0,0,1.0], xtol=1e-12); return xx
x5 = lf_load(1.2); K('ps3_load120_V2', x5[2], np.degrees(x5[0]))

# ---- PS 5: short circuit at bus 2 of a 3-bus network (reactances in pu) ----
def zb(xl, xg_buses):
    Yn = np.zeros((3,3), complex)
    for (p,q,x) in xl:
        yy = 1/(1j*x); Yn[p,p]+=yy; Yn[q,q]+=yy; Yn[p,q]-=yy; Yn[q,p]-=yy
    for (p,x) in xg_buses: Yn[p,p] += 1/(1j*x)
    return np.linalg.inv(Yn)
lines1 = [(0,1,.1),(0,2,.2),(1,2,.1)]
Z1 = zb(lines1, [(0,.15),(2,.2)]); Z2 = zb(lines1, [(0,.15),(2,.2)])
Z0 = zb([(p,q,3*x) for p,q,x in lines1], [(0,.05),(2,.05)])
a = np.exp(2j*np.pi/3); Aop = np.array([[1,1,1],[1,a*a,a],[1,a,a*a]])
f = 1
Isym = 1/Z1[1,1]; K('ps5_Z11_22', Z1[1,1].imag); K('ps5_Isym', abs(Isym))
I0 = 1/(Z0[1,1]+Z1[1,1]+Z2[1,1]); Ilg = 3*I0; K('ps5_LG', abs(Ilg))
Ill = abs(1j*np.sqrt(3)/(Z1[1,1]+Z2[1,1]))  # |Ib|
K('ps5_LL', Ill)
Ia1 = 1/(Z1[1,1]+ (Z2[1,1]*Z0[1,1])/(Z2[1,1]+Z0[1,1])); Ia2 = -Ia1*Z0[1,1]/(Z0[1,1]+Z2[1,1]); Ia0 = -Ia1*Z2[1,1]/(Z0[1,1]+Z2[1,1])
Iabc = Aop@np.array([Ia0,Ia1,Ia2]); K('ps5_LLG_Ib', abs(Iabc[1])); K('ps5_LLG_Ic', abs(Iabc[2])); K('ps5_LLG_In', abs(3*Ia0))
Vpost = 1 - Z1[:,1]*Isym; K('ps5_Vpost', *abs(Vpost))

# ---- PS 6: swing equation ----
H, f0, Pm = 5.0, 50.0, 0.8; P1, P2, P3 = 1.8, 0.4, 1.4
d0 = np.arcsin(Pm/P1); dmax = np.pi-np.arcsin(Pm/P3)
dcr = np.arccos((Pm*(dmax-d0)+P3*np.cos(dmax)-P2*np.cos(d0))/(P3-P2))
K('ps6_d0', np.degrees(d0)); K('ps6_dmax', np.degrees(dmax)); K('ps6_dcr', np.degrees(dcr))
k = np.pi*f0/H
def swing(tc, tend=3.0):
    fa = lambda t, x: [x[1], k*(Pm-P2*np.sin(x[0]))]; fb = lambda t, x: [x[1], k*(Pm-P3*np.sin(x[0]))]
    s1 = ig.solve_ivp(fa, [0, tc], [d0, 0], rtol=1e-10, atol=1e-12, dense_output=True)
    s2 = ig.solve_ivp(fb, [tc, tend], s1.y[:, -1], rtol=1e-10, atol=1e-12, max_step=0.005)
    return max(s1.y[0].max(), s2.y[0].max())
def stable(tc): return swing(tc) < np.pi
lo, hi = 0.0, 0.5
for _ in range(40):
    mid = (lo+hi)/2; (lo, hi) = (mid, hi) if stable(mid) else (lo, mid)
K('ps6_cct', lo); K('ps6_maxdelta_tc0.1', np.degrees(swing(0.1)))
K('ps6_maxdelta_tc0.2', np.degrees(swing(0.2)))

# ---- PS 7: AGC ----
Tg, Tt, Tp, Kp, R, B, Ki, T12 = .08, .3, 20., 120., 2.4, .425, .1, .0707
K('ps7_1area_dfss', -Kp*0.01/(1+Kp/R))
# two-area with integral ACE control, states: df1 dPm1 dPv1 I1 df2 dPm2 dPv2 I2 dPtie
Ar = np.zeros((9, 9))
Ar[0,0] = -1/Tp; Ar[0,1] = Kp/Tp; Ar[0,8] = -Kp/Tp
Ar[1,1] = -1/Tt; Ar[1,2] = 1/Tt
Ar[2,0] = -1/(R*Tg); Ar[2,2] = -1/Tg; Ar[2,3] = 1/Tg
Ar[3,0] = -Ki*B; Ar[3,8] = -Ki
Ar[4,4] = -1/Tp; Ar[4,5] = Kp/Tp; Ar[4,8] = Kp/Tp
Ar[5,5] = -1/Tt; Ar[5,6] = 1/Tt
Ar[6,4] = -1/(R*Tg); Ar[6,6] = -1/Tg; Ar[6,7] = 1/Tg
Ar[7,4] = -Ki*B; Ar[7,8] = Ki
Ar[8,0] = 2*np.pi*T12; Ar[8,4] = -2*np.pi*T12
Bd = np.zeros(9); Bd[0] = -Kp/Tp
ev = np.linalg.eigvals(Ar); K('ps7_maxreal_eig', ev.real.max())
tt = np.linspace(0, 60, 60001)
sol = ig.solve_ivp(lambda t, x: Ar@x+Bd*0.01, [0, 60], np.zeros(9), t_eval=tt, rtol=1e-10, atol=1e-12)
d1 = sol.y[0]; K('ps7_peak_df1', d1.min()); K('ps7_tpeak_df1', tt[d1.argmin()])
K('ps7_peak_df2', sol.y[4].min()); K('ps7_peak_ptie', sol.y[8].min())
K('ps7_final_df1', sol.y[0, -1]); K('ps7_final_ptie', sol.y[8, -1]); K('ps7_final_dPm1', sol.y[1, -1])

# ---- PS 8: AVR ----
Ka, Ta, Ke, Te, Kg, Tg8, Kr, Tr = 10, .1, 1, .4, 1, 1, 1, .05
Gn = [Ka*Ke*Kg]; Gd = np.polymul([Ta,1], np.polymul([Te,1],[Tg8,1])); Hn, Hd = [Kr], [Tr, 1]
cln = np.polymul(Gn, Hd); cld = np.polyadd(np.polymul(Gd, Hd), np.polymul(Gn, Hn))
K('ps8_dc', cln[-1]/cld[-1]); K('ps8_poles_re', *sorted(np.roots(cld).real))
t8, y8 = sg.step(sg.TransferFunction(cln, cld), T=np.linspace(0, 20, 400001))
K('ps8_Mp', (y8.max()-y8[-1])*100/y8[-1]); K('ps8_tp', t8[y8.argmax()])
K('ps8_ts2', t8[np.where(abs(y8-y8[-1]) > .02*y8[-1])[0][-1]+1])
K('ps8_tr', t8[np.argmax(y8 >= .9*y8[-1])]-t8[np.argmax(y8 >= .1*y8[-1])])
w = np.logspace(-2, 3, 2000001); _, h = sg.freqs(np.polymul(Gn, Hn), np.polymul(Gd, Hd), w)
ph = np.unwrap(np.angle(h)); i = np.argmax(ph <= -np.pi); K('ps8_Gm', 1/abs(h[i])); K('ps8_wcg', w[i])
j = np.where(abs(h) < 1)[0][0]; K('ps8_Pm', 180+np.degrees(ph[j])); K('ps8_wcp', w[j])

# ---- PS 9: Ferranti ----
z9, y9 = .05+.4j, 2.8e-6j
g9 = np.sqrt(z9*y9); Zc9 = np.sqrt(z9/y9); Vs9 = 220e3/np.sqrt(3)
K('ps9_Zc', abs(Zc9)); K('ps9_SIL', (220e3)**2/abs(Zc9)/1e6)
for L in (100, 200, 300):
    K('ps9_Vr_kV_%d' % L, abs(Vs9/np.cosh(g9*L))*np.sqrt(3)/1e3)
L = 300.; A9 = np.cosh(g9*L); B9 = Zc9*np.sinh(g9*L)
fcomp = lambda bsh: abs(A9+B9*(-1j*bsh))-1
bsh = op.brentq(fcomp, 1e-6, 5e-3); K('ps9_Bsh', bsh)
K('ps9_Xsh', 1/bsh); K('ps9_Qsh_Mvar', (220e3)**2*bsh/1e6)
K('ps9_Vr_comp_kV', abs(Vs9/(A9+B9*(-1j*bsh)))*np.sqrt(3)/1e3)

# ---- PS 10: PV module ----
q, kb, T, n, Iph, Io, Rs, Rsh, Ns = 1.6e-19, 1.38e-23, 298., 1.3, 5., 1e-9, .01, 100., 36
Vt = n*kb*T/q*Ns
def Iof(V):
    fn = lambda i: Iph-Io*(np.exp((V+i*Rs)/Vt)-1)-(V+i*Rs)/Rsh-i
    return op.brentq(fn, -50, 50)
Isc = Iof(0.); Voc = op.brentq(Iof, 0, 30)
K('ps10_Isc', Isc); K('ps10_Voc', Voc)
Pf = lambda V: -V*Iof(V)
r = op.minimize_scalar(Pf, bounds=(0, Voc), method='bounded', options={'xatol': 1e-10})
K('ps10_Vmpp', r.x); K('ps10_Impp', Iof(r.x)); K('ps10_Pmax', -r.fun); K('ps10_FF', -r.fun/(Voc*Isc))

# =================== SIMULINK ROUTE (same experiments, models in examples/simulink) ===================
# AVR (avr.mdl): same loop as PS 8, simulated to t = 5 s
t5 = np.linspace(0, 5, 500001); _, y5 = sg.step(sg.TransferFunction(cln, cld), T=t5)
K('sl_avr_peak', y5.max()); K('sl_avr_end', y5[-1])
# AGC1 (agc1.mdl): single area with integral control, 0.01 pu step at t = 1, stop 20
Tg, Tt, Tp, Kp, R, Ki = .08, .3, 20., 120., 2.4, .1
T1n = [-Kp*0.01]; T1d = None
Gpn, Gpd = [Kp], [Tp, 1]; GgGt_d = np.polymul([Tg, 1], [Tt, 1])
# open loop L = Gp*Gg*Gt*(1/R + Ki/s): closed loop df/dPL = -Gp/(1+L)
Ld_ = np.polymul(np.polymul(Gpd, GgGt_d), [1, 0])
Ln_ = np.polymul(Gpn, np.polyadd(np.polymul([1/R, 0], [1]), [Ki]))   # Kp*(s/R + Ki) over s*(Tp s+1)(Tg s+1)(Tt s+1)
cl_d = np.polyadd(Ld_, Ln_); cl_n = np.polymul(Gpn, np.polymul(GgGt_d, [1, 0]))
tt = np.linspace(0, 19, 190001); _, ya = sg.step(sg.TransferFunction(-0.01*np.array(cl_n), cl_d), T=tt)
K('sl_agc1_peak', ya.min()); K('sl_agc1_end', ya[-1])
# AGC2 (agc2.mdl): same model as PS 7 two-area
for nm, key in (('peak_df1', 'ps7_peak_df1'), ('peak_df2', 'ps7_peak_df2'), ('peak_ptie', 'ps7_peak_ptie'),
                ('final_df1', 'ps7_final_df1'), ('final_dPm1', 'ps7_final_dPm1')):
    K('sl_agc2_' + nm, *out[key])
# swing (swing.mdl): M=H/(pi f), D=0.05, Pm=0.8, Pmax=1.4, delta0=asin(0.8/1.8), stop 5
Mm, Dd = 5/(np.pi*50), 0.05
sol = ig.solve_ivp(lambda t, x: [x[1], (0.8-1.4*np.sin(x[0])-Dd*x[1])/Mm], [0, 5], [np.arcsin(.8/1.8), 0], rtol=1e-11, atol=1e-13, max_step=0.001)
K('sl_swing_max', np.degrees(sol.y[0].max())); K('sl_swing_end', np.degrees(sol.y[0][-1]))
# ZN PID on 1/(s(s+1)(s+5)): Kcr = 30
Gd5 = [1, 6, 5, 0]; Kcr5 = 30.0; Pcr5 = 2*np.pi/np.sqrt(5)
Kp5, Ti5, Td5 = .6*Kcr5, .5*Pcr5, .125*Pcr5; Ki5, Kd5 = Kp5/Ti5, Kp5*Td5
# C = Kp + Ki/s + Kd N s/(s+N), N = 100
Cd5 = np.polymul([1, 0], [1, 100])
Cn5 = np.polyadd(np.polyadd(np.polymul([Kp5], Cd5), np.polymul([Ki5], [1, 100])), np.polymul([Kd5*100], [1, 0, 0]))
cl5n = Cn5; cl5d = np.polyadd(np.polymul(Cd5, Gd5), Cn5)
_, y_ = sg.step(sg.TransferFunction(cl5n, cl5d), T=np.linspace(0, 10, 1000001))
K('sl_pid_Kcr', Kcr5); K('sl_pid_peak', y_.max()); K('sl_pid_end', y_[-1])
# state feedback with K = place(A,B,[-4 -5]): x(5) = expm((A-BK)5) x0
A_ = np.array([[0, 1], [-2, -3]]); B_ = np.array([[0], [1]])
Kf = sg.place_poles(A_, B_, [-4, -5]).gain_matrix; K('sl_statefb_K', *Kf)
xe = expm((A_-B_@Kf)*0.5)@np.array([1, 0]); K('sl_statefb_x05', *xe)

if __name__ == '__main__':
    import sys
    sel = sys.argv[1:]
    for k_, v in out.items():
        if not sel or any(k_.startswith(s_) for s_ in sel):
            print('KEY', k_, ' '.join('%.8g' % x for x in v))
