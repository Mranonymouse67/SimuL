# The 16 lab experiments, end to end

Scope: Control Systems Lab experiments 9 to 14 (`SYLLABUS_CS.md`) and Power System Lab experiments 1 to 10 (`SYLLABUS_PS.md`).
Each experiment is a lab-manual-style script in `examples/experiments/` (comments, `fprintf` of results, `figure`/`plot`/`subplot`/`grid`/`xlabel`/`title`),
written for this review from the syllabus text, not taken from the college manual. Every script runs in **strict** (R2010a) mode: no local functions,
no post-2010a syntax. The Simulink route is in `examples/simulink/` and `examples/experiments/sl_models.m`.

## How it is checked
- Each script prints `KEY name value...` lines for its key numbers.
- `examples/experiments/verify_numpy.py` computes the same numbers **independently** with NumPy/SciPy (`scipy.signal`, `scipy.optimize`, `scipy.integrate`, root finding to full precision, nothing from the engine).
- `tools/check_experiments.sh` (needs python3 + numpy + scipy) runs all scripts through `LabProbe` in one session and compares them. Tolerance: 2e-6 relative for exact quantities; 3e-3 for values read off a sampled time or frequency grid (peak time, rise time, settling time, grid-based margins), with the grid step stated in the script; the table's last column is the worst relative error.
- Current result: **17 scripts, 154 keys, 0 mismatches** (the 16 experiments plus the Simulink route).
- A student's own run prints the same numbers; the `KEY` lines can be ignored.
- Regression copies of the most important numbers are in `engine/src/test/resources/extras_S4.txt` (8 cases, expected text taken from NumPy, not from the engine) and `simulink.txt` (4 new cases).

Run one script: `java tools/CompileRun.java com.labscript.engine.LabProbe examples/experiments/cs09_second_order.m v` (add `strict` as a third argument for R2010a mode).

## Experiments
| Expt | Script | Key numbers (engine = NumPy/SciPy) | Verified how | Engine bugs found |
|---|---|---|---|---|
| CS 9 second-order response | `cs09_second_order.m` | zeta 0.5, wn 2: Mp 16.303 %, tp 1.8138 s, ts(2 %) 4.04 s, Mr 1.1547, wr 1.4142, BW 2.544 rad/s; damping family 0.2 to 2 in one plot | `scipy.signal.step` on a 2e6-point grid; closed forms for Mp, tp, Mr, wr | `bandwidth(G)` is 7e-4 low (2.54237 vs 2.54404), see `S4_REQUESTS.md` |
| CS 10 root locus, Bode, Nyquist, Nichols | `cs10_root_locus_freq.m` | G = 1/(s(s+2)(s+4)): Kcr 48 at 2.8284 rad/s; K = 8.296 for zeta 0.5 (pair -0.6667 +- j1.1547, Mp 15.54 %); G2 = 10/((s+1)(s+2)(s+3)): Gm 6 (15.56 dB) at 3.3166, PM 90 deg at 1 rad/s; NMP loop PM -54.09 deg, unstable poles at 2.5 | Routh criterion by hand, `brentq` on the zeta condition, exact crossover root finding | none |
| CS 11 lead/lag by root locus | `cs11_compensator_rootlocus.m` | G = 1/(s(s+2)), sd = -2 + j3.4641: needed angle 30 deg, lead pole at -4, Kc 16, closed-loop -2 +- j3.4641, Mp 16.3 %; Kv 4 -> 40 with the lag; lag-lead pair -1.954 +- j3.438, Mp 19.3 % | angle/magnitude conditions recomputed in NumPy, `np.roots` of the closed loop, `scipy.signal.step` | none |
| CS 12 lead/lag by frequency response | `cs12_compensator_freq.m` | G = 10/(s(s+1)): PM 17.96 deg -> phi_m 32.04, alpha 3.259, wm 4.19, T 0.1322, PM 45.46 deg; lag design for 5/(s(s+1)(0.5s+1)): beta 9.506, T 21.52, PM 46.77 deg | `scipy.signal.freqs` on a 2e6-point grid | none |
| CS 13 state space, pole placement | `cs13_state_space.m` | DC motor: eig(A) -9.9975, -2.0025; ctrb/obsv rank 2; place K = [5 -0.01], Nbar 60, ts 0.537 s, no overshoot; `acker` agrees with `place` | `scipy.signal.place_poles`, `np.linalg`, `scipy.signal.step` | none |
| CS 14 PID, Ziegler-Nichols | `cs14_pid_zn.m` | G = 1/(s(s+2)(s+4)): Kcr 48, Pcr 2.2214 s; PID Kp 28.8, Ti 1.1107, Td 0.2777: Mp 59.49 %, tp 1.341 s, ts 6.46 s; P 56.5 %, PI 96.5 % | `scipy.signal.step` of the closed loop | none |
| PS 1 Ybus | `ps01_ybus.m` | 4-bus data: Y11 = 6.25 - j18.695, Y22 = 8.333 - j24.93, Y34 = -10 + j30; outage of line 2-3 gives Y22 = 6.667 - j19.95, Y23 = 0; new line 1-4 gives Y14 = -2 + j6 | NumPy build from the same line data | none |
| PS 2 ABCD constants | `ps02_abcd.m` | 100 km, 132 kV, 40 MW 0.8 pf: pi model A = 0.9925 + j0.0015, AD - BC = 1, Vs 145.99 kV, regulation 11.43 %, efficiency 96.74 %; T model Vs 145.92 kV; long line |A| 0.99251, |B| 50.86 ohm | NumPy complex arithmetic | none |
| PS 3 load flow (GS, NR, FDLF) | `ps03_loadflow.m` | V2 = 0.99134 at -4.6623 deg, V3 = 1.04 at -2.8125 deg, slack 2.4571 + j0.4618, Q3 0.9049; GS, NR and FDLF agree; load x1.2 gives V2 = 0.97951 at -5.739 deg | `scipy.optimize.fsolve` on the power-flow equations | none |
| PS 4 load flow with Q limits | `ps04_loadflow_limits.m` | Qmax = 0.4525 (half the unlimited Q3): bus 3 becomes PQ, V3 = 1.0234 at -2.523 deg, V2 = 0.98124, slack Q 0.9208 | `fsolve` with bus 3 held at Qmax | none |
| PS 5 short circuit | `ps05_short_circuit.m` | fault at bus 2: Z22 = j0.1361; three-phase 7.347 pu, LG 6.708, LL 6.363, LLG Ib = Ic 7.071, In 6.171; post-fault voltages 0.388, 0, 0.347 | NumPy Zbus and symmetrical components | none |
| PS 6 transient stability | `ps06_transient_stability.m` | d0 26.39 deg, dmax 145.15, critical clearing angle 81.32 deg, critical clearing time 0.3273 s; max swing 54.25 deg (tc 0.1), 76.40 deg (tc 0.2) | equal-area closed form; `solve_ivp` with a 40-step bisection for the CCT | none |
| PS 7 AGC | `ps07_agc.m`, `examples/simulink/agc1.mdl`, `agc2.mdl` | single area droop-only df = -0.023529 Hz; two area (9 states, integral ACE): max Re(eig) -0.1041, peak df1 -0.023154 Hz at 0.62 s, peak df2 -0.016721, peak tie -0.005843, after 60 s df1 -2.2e-5, dPm1 0.009990 | `solve_ivp` on the same state matrices; `eig` | none (the old probe was wrong, see below) |
| PS 8 AVR | `ps08_avr.m`, `avr.mdl` | dc gain 0.9091, poles -16.55 (x2 in real part), -0.2021; Mp 83.97 %, tp 0.772 s, ts 19.2 s, Gm 1.2157 at 4.81 rad/s, PM 7.04 deg at 4.35 | `scipy.signal.step`, `freqs` | none |
| PS 9 Ferranti | `ps09_ferranti.m` | 220 kV: Zc 379.43 ohm, SIL 127.56 MW; no-load Vr 221.24 / 225.02 / 231.57 kV at 100 / 200 / 300 km; shunt reactor X = 2361 ohm (20.50 MVAr) restores 220 kV | closed forms, `brentq` for the reactor | none |
| PS 10 PV module | `ps10_pv_module.m` | Isc 4.9995 A, Voc 26.797 V, MPP 23.089 V, 4.5435 A, 104.90 W, fill factor 0.7830 | `brentq` on the diode equation, `minimize_scalar` | none; no `plotyy`, so two subplots are used |

## The two broken probes
- `power_lab.m` `P3b`: the hand-built 3x3 Jacobian was wrong and diverged to NaN. It is now a full four-block Jacobian (J1 J2; J3 J4) and converges in 5 iterations to V2 = 0.99134027 at -4.6623033 deg.
- `power_lab.m` `P7c` (and `P7b`): the script indexed state 7 of a 4-state vector. Both now use the 9-state two-area model with integral ACE control, by `step` on a state-space model and by `ode45`; peak df1 = -0.023154 Hz.
- Still failing in the probe files, as expected and not engine bugs: `P6d` and `C14e` (model files are not in that probe session; use `%@mdlfile PATH`, new), `P10b` (`plotyy` parked), `C14c`, `C14f` (`pid`, `pidtune` did not exist in R2010a).

## Simulink route (`sl_models.m`)
Each model in `examples/simulink/` is run with `sim` and compared with NumPy/SciPy. `LabProbe` can now register a model file with a line `%@mdlfile PATH`.
| Model | Check | Result |
|---|---|---|
| `avr.mdl` | peak 1.6618, final 1.2295 at 5 s (same loop as PS 8) | agree to 5e-7 |
| `agc1.mdl` | step at t = 1 s, peak -0.029693, df(20) -1.86e-4 | agree to 3e-7 / 2e-4 |
| `agc2.mdl` (new, two area, 29 blocks) | peak df1 -0.0231531 (grid 0.01 s), finals 6001 points | agree with the 9-state model to 1e-6 |
| `swing.mdl` | max angle 40.610 deg, end 34.883 deg | agree to 3e-7 |
| `pid_zn.mdl` | plant 1/(s(s+1)(s+5)): Kcr 30, peak 1.6233, final 1.01832 | agree to 4e-5 |
| `statefb.mdl` | K = [18 6], x(0.5) = [0.3483 -1.0650] | agree to 7e-9 |

`agc2.mdl` is written by `examples/simulink/make_agc2.py` in the R2010a text layout (Position, Points, Branch). A To Workspace block keeps only the last 1000 points unless `MaxDataPoints` is `inf` (R2010a default); `sl_models.m` shows the effect.

### `.mdl` importer hardening (all four from the S4 brief's R2010a layout list were already handled; these were added)
- A UTF-8 byte order mark at the start of the file.
- Library-linked blocks: `BlockType Reference` (or a SubSystem) with `SourceBlock "simulink/Continuous/PID Controller"` are read as the library block, with the mask values as parameters. This is how a PID block in a lab model most likely appears [V].
- Unquoted values are one word, so a section can be closed on the same line (`Block { BlockType Gain Name "K" Gain "2" }`).
- Checked, no change needed: `#` comments, nested `System`, `Position`/`Points` lists, `Branch` lines with their own `Points`, quoted values continued over lines, tabs, `Array { Simulink.ConfigSet }` layouts, `BlockDefaults` and `BlockParameterDefaults` sections (not read as blocks; their default values are *not* applied [V]).

## Not done / parked
Discrete blocks, Transport Delay, SimPowerSystems line models, PV Array block, a diagram viewer, `plotyy`. The syllabus text does not need them (PS 9 and PS 10 use the script route).

## Appendix: all 154 compared keys
| key | NumPy/SciPy | engine | worst rel. err | |
|---|---|---|---|---|
| cs9_Mp | 16.3034 | 16.3034 | 9.1e-08 | ok |
| cs9_tp | 1.8138 | 1.814 | 1.1e-04 | ok |
| cs9_tr | 0.81879 | 0.818 | 9.6e-04 | ok |
| cs9_td | 0.64702 | 0.648 | 1.5e-03 | ok |
| cs9_ts2 | 4.03818 | 4.039 | 2.0e-04 | ok |
| cs9_Mr | 1.1547 | 1.1547 | 3.3e-08 | ok |
| cs9_wr | 1.41421 | 1.41416 | 3.5e-05 | ok |
| cs9_BW | 2.54408 | 2.54449 | 1.6e-04 | ok |
| cs10_Kcr | 48 | 48 | 0.0e+00 | ok |
| cs10_wcg | 2.82843 | 2.82843 | 8.7e-09 | ok |
| cs10_K_z05 | 8.2963 | 8.2963 | 4.5e-10 | ok |
| cs10_pair | -0.666667 1.1547 | -0.666667 1.1547 | 3.3e-08 | ok |
| cs10_Mp_z05 | 15.5373 | 15.5373 | 1.6e-08 | ok |
| cs10_Gm2 | 6 | 6 | 3.2e-13 | ok |
| cs10_wcg2 | 3.31662 | 3.31662 | 2.9e-09 | ok |
| cs10_Pm2 | 90 | 90 | 0.0e+00 | ok |
| cs10_wcp2 | 1 | 1 | 0.0e+00 | ok |
| cs10_Pm3_K10 | -54.0927 | -54.0927 | 6.4e-09 | ok |
| cs10_wcp3_K10 | 9.3664 | 9.3664 | 2.9e-09 | ok |
| cs10_nmp_poles_re | 2.5 | 2.5 | 0.0e+00 | ok |
| cs11_phi_needed | 30 | 30 | 0.0e+00 | ok |
| cs11_pole | 4 | 4 | 0.0e+00 | ok |
| cs11_Kc | 16 | 16 | 0.0e+00 | ok |
| cs11_cl_pair | -2 3.4641 | -2 3.4641 | 4.4e-09 | ok |
| cs11_Mp | 16.3034 | 16.3034 | 7.8e-08 | ok |
| cs11_yss | 1 | 1 | 2.2e-09 | ok |
| cs12_wgc0 | 3.08424 | 3.08496 | 2.4e-04 | ok |
| cs12_pm0 | 17.9642 | 17.9603 | 2.2e-04 | ok |
| cs12_phim | 32.0358 | 32.0397 | 1.2e-04 | ok |
| cs12_alpha | 3.25939 | 3.25992 | 1.6e-04 | ok |
| cs12_wm | 4.19056 | 4.19276 | 5.2e-04 | ok |
| cs12_T | 0.132178 | 0.132098 | 6.1e-04 | ok |
| cs12_pm_new | 45.4573 | 45.4632 | 1.3e-04 | ok |
| cs12_wgc_new | 4.19056 | 4.18996 | 1.4e-04 | ok |
| cs13_eigA | -9.9975 -2.0025 | -9.9975 -2.0025 | 9.1e-09 | ok |
| cs13_rank_ctrb | 2 | 2 | 0.0e+00 | ok |
| cs13_rank_obsv | 2 | 2 | 0.0e+00 | ok |
| cs13_K | 5 -0.01 | 5 -0.01 | 0.0e+00 | ok |
| cs13_dcgain | 0.0166667 | 0.0166667 | 2.0e-08 | ok |
| cs13_Nbar | 60 | 60 | 0.0e+00 | ok |
| cs13_ts2 | 0.53687 | 0.537 | 2.4e-04 | ok |
| cs13_Mp | 0 | 0 | 0.0e+00 | ok |
| cs14_Kcr | 48 | 48 | 0.0e+00 | ok |
| cs14_Pcr | 2.22144 | 2.22144 | 1.4e-08 | ok |
| cs14_Kp | 28.8 | 28.8 | 1.2e-16 | ok |
| cs14_Ti | 1.11072 | 1.11072 | 3.1e-08 | ok |
| cs14_Td | 0.27768 | 0.27768 | 1.3e-08 | ok |
| cs14_Mp | 59.4926 | 59.4925 | 7.8e-07 | ok |
| cs14_ts2 | 6.45895 | 6.46 | 1.6e-04 | ok |
| cs14_tp | 1.3414 | 1.342 | 4.5e-04 | ok |
| cs14_P_Mp | 56.4679 | 56.4679 | 8.1e-07 | ok |
| cs11_Kv_lead | 4 | 4 | 0.0e+00 | ok |
| cs11_Kv_lag | 40 | 40 | 0.0e+00 | ok |
| cs11_lag_pair | -1.95385 3.43842 | -1.95385 3.43842 | 3.2e-09 | ok |
| cs11_lag_Mp | 19.3209 | 19.32 | 5.1e-05 | ok |
| cs12_lag_pm0 | -12.9974 | -13.0211 | 1.8e-03 | ok |
| cs12_lag_wc | 0.464636 | 0.464783 | 3.2e-04 | ok |
| cs12_lag_beta | 9.50597 | 9.50228 | 3.9e-04 | ok |
| cs12_lag_T | 21.5222 | 21.5154 | 3.2e-04 | ok |
| cs12_lag_pm | 46.7748 | 46.7641 | 2.3e-04 | ok |
| cs12_lag_wgc | 0.466485 | 0.466631 | 3.1e-04 | ok |
| cs14_PI_Mp | 96.548 | 96.548 | 9.0e-08 | ok |
| ps1_Y11 | 6.25 -18.695 | 6.25 -18.695 | 1.4e-16 | ok |
| ps1_Y22 | 8.33333 -24.93 | 8.33333 -24.93 | 4.0e-09 | ok |
| ps1_Y34 | -10 30 | -10 30 | 1.8e-16 | ok |
| ps1_sumabs | 247.513 | 247.513 | 6.2e-09 | ok |
| ps1_out_Y22 | 6.66667 -19.95 | 6.66667 -19.95 | 5.0e-09 | ok |
| ps1_out_Y23 | 0 | 0 | 0.0e+00 | ok |
| ps1_new_Y14 | -2 6 | -2 6 | 2.2e-16 | ok |
| ps1_new_Y11 | 8.25 -24.685 | 8.25 -24.685 | 2.2e-16 | ok |
| ps2_pi_A | 0.9925 0.0015 | 0.9925 0.0015 | 0.0e+00 | ok |
| ps2_pi_C | -2.25e-07 0.000298875 | -2.25e-07 0.000298875 | 1.8e-16 | ok |
| ps2_T_B | 9.925 49.82 | 9.925 49.82 | 0.0e+00 | ok |
| ps2_det | 1 | 1 | 0.0e+00 | ok |
| ps2_Vs_kV_ll | 145.991 | 145.991 | 3.0e-09 | ok |
| ps2_Is | 204.216 | 204.216 | 1.8e-09 | ok |
| ps2_reg | 11.4347 | 11.4347 | 9.0e-09 | ok |
| ps2_eff | 96.7382 | 96.7382 | 3.0e-10 | ok |
| ps2_T_Vs_kV_ll | 145.924 | 145.924 | 3.0e-08 | ok |
| ps2_long_A | 0.99251 | 0.99251 | 3.7e-09 | ok |
| ps2_long_B | 50.8628 | 50.8628 | 4.5e-09 | ok |
| ps3_V2 | 0.99134 -4.6623 | 0.99134 -4.6623 | 3.7e-09 | ok |
| ps3_V3 | 1.04 -2.81254 | 1.04 -2.81254 | 4.2e-09 | ok |
| ps3_slack | 2.45712 0.461834 | 2.45712 0.461834 | 4.4e-09 | ok |
| ps3_Q3 | 0.904916 | 0.904916 | 6.9e-10 | ok |
| ps4_Qmax | 0.452458 | 0.452458 | 1.0e-08 | ok |
| ps4_V2 | 0.981238 -4.55479 | 0.981238 -4.55479 | 3.3e-09 | ok |
| ps4_V3 | 1.0234 -2.52298 | 1.0234 -2.52298 | 3.1e-08 | ok |
| ps4_slack | 2.45894 0.920753 | 2.45894 0.920752 | 1.7e-08 | ok |
| ps3_load120_V2 | 0.979511 -5.73894 | 0.979511 -5.73894 | 4.5e-09 | ok |
| ps5_Z11_22 | 0.136111 | 0.136111 | 8.2e-09 | ok |
| ps5_Isym | 7.34694 | 7.34694 | 3.3e-09 | ok |
| ps5_LG | 6.70807 | 6.70807 | 5.1e-09 | ok |
| ps5_LL | 6.36264 | 6.36264 | 3.1e-09 | ok |
| ps5_LLG_Ib | 7.0714 | 7.0714 | 2.5e-09 | ok |
| ps5_LLG_Ic | 7.0714 | 7.0714 | 2.5e-09 | ok |
| ps5_LLG_In | 6.17143 | 6.17143 | 4.6e-09 | ok |
| ps5_Vpost | 0.387755 0 0.346939 | 0.387755 1.11022e-16 0.346939 | 1.3e-08 | ok |
| ps6_d0 | 26.3878 | 26.3878 | 1.5e-09 | ok |
| ps6_dmax | 145.15 | 145.15 | 3.2e-08 | ok |
| ps6_dcr | 81.3152 | 81.3152 | 3.5e-10 | ok |
| ps6_cct | 0.327288 | 0.327288 | 1.5e-09 | ok |
| ps6_maxdelta_tc0.1 | 54.2526 | 54.2529 | 4.9e-06 | ok |
| ps6_maxdelta_tc0.2 | 76.3979 | 76.3983 | 5.3e-06 | ok |
| ps7_1area_dfss | -0.0235294 | -0.0235294 | 1.0e-08 | ok |
| ps7_maxreal_eig | -0.104086 | -0.104086 | 3.8e-08 | ok |
| ps7_peak_df1 | -0.0231541 | -0.0231531 | 4.1e-05 | ok |
| ps7_tpeak_df1 | 0.624 | 0.62 | 6.4e-03 | ok |
| ps7_peak_df2 | -0.0167215 | -0.0167214 | 4.1e-06 | ok |
| ps7_peak_ptie | -0.00584269 | -0.00584268 | 6.1e-07 | ok |
| ps7_final_df1 | -2.24262e-05 | -2.24262e-05 | 8.9e-09 | ok |
| ps7_final_ptie | -1.06391e-05 | -1.06391e-05 | 3.4e-08 | ok |
| ps7_final_dPm1 | 0.00998956 | 0.00998956 | 3.5e-09 | ok |
| ps8_dc | 0.909091 | 0.909091 | 1.0e-09 | ok |
| ps8_poles_re | -16.5479 -16.5479 -0.20214 -0.20214 | -16.5479 -16.5479 -0.20214 -0.20214 | 2.6e-08 | ok |
| ps8_Mp | 83.9744 | 83.9743 | 1.2e-06 | ok |
| ps8_tp | 0.77165 | 0.772 | 4.5e-04 | ok |
| ps8_ts2 | 19.2183 | 19.219 | 3.9e-05 | ok |
| ps8_tr | 0.2523 | 0.253 | 2.8e-03 | ok |
| ps8_Gm | 1.21573 | 1.21572 | 7.1e-06 | ok |
| ps8_wcg | 4.80983 | 4.80982 | 3.6e-06 | ok |
| ps8_Pm | 7.04145 | 7.04175 | 4.3e-05 | ok |
| ps8_wcp | 4.35073 | 4.35072 | 4.3e-06 | ok |
| ps9_Zc | 379.432 | 379.432 | 1.0e-08 | ok |
| ps9_SIL | 127.559 | 127.559 | 4.3e-09 | ok |
| ps9_Vr_kV_100 | 221.238 | 221.238 | 3.7e-09 | ok |
| ps9_Vr_kV_200 | 225.021 | 225.021 | 1.5e-08 | ok |
| ps9_Vr_kV_300 | 231.57 | 231.57 | 1.1e-08 | ok |
| ps9_Bsh | 0.000423508 | 0.000423508 | 9.4e-09 | ok |
| ps9_Xsh | 2361.23 | 2361.23 | 1.2e-08 | ok |
| ps9_Qsh_Mvar | 20.4978 | 20.4978 | 4.4e-09 | ok |
| ps9_Vr_comp_kV | 220 | 220 | 2.0e-14 | ok |
| ps10_Isc | 4.9995 | 4.9995 | 1.0e-08 | ok |
| ps10_Voc | 26.7972 | 26.7972 | 9.7e-09 | ok |
| ps10_Vmpp | 23.0886 | 23.0886 | 5.9e-07 | ok |
| ps10_Impp | 4.54351 | 4.54352 | 5.9e-07 | ok |
| ps10_Pmax | 104.903 | 104.903 | 2.1e-08 | ok |
| ps10_FF | 0.78302 | 0.78302 | 6.0e-09 | ok |
| sl_avr_peak | 1.66179 | 1.66179 | 5.4e-07 | ok |
| sl_avr_end | 1.22949 | 1.22949 | 3.3e-08 | ok |
| sl_agc1_peak | -0.0296931 | -0.0296931 | 2.8e-07 | ok |
| sl_agc1_end | -0.000186096 | -0.000186056 | 2.2e-04 | ok |
| sl_agc2_peak_df1 | -0.0231541 | -0.0231531 | 4.1e-05 | ok |
| sl_agc2_peak_df2 | -0.0167215 | -0.0167214 | 4.1e-06 | ok |
| sl_agc2_peak_ptie | -0.00584269 | -0.00584268 | 6.1e-07 | ok |
| sl_agc2_final_df1 | -2.24262e-05 | -2.24262e-05 | 8.9e-09 | ok |
| sl_agc2_final_dPm1 | 0.00998956 | 0.00998956 | 3.5e-09 | ok |
| sl_swing_max | 40.6098 | 40.6098 | 2.6e-07 | ok |
| sl_swing_end | 34.8829 | 34.8829 | 1.2e-08 | ok |
| sl_pid_Kcr | 30 | 30 | 0.0e+00 | ok |
| sl_pid_peak | 1.62339 | 1.62333 | 3.9e-05 | ok |
| sl_pid_end | 1.01832 | 1.01832 | 4.4e-08 | ok |
| sl_statefb_K | 18 6 | 18 6 | 0.0e+00 | ok |
| sl_statefb_x05 | 0.348336 -1.06501 | 0.348336 -1.06501 | 7.3e-09 | ok |
