#!/usr/bin/env python3
"""Builds lab_capture.m from cases.txt (+ the availability list below).  Run: python3 tools/lab_capture/build_kit.py
Every case is evaluated inside the function lc_run (its own workspace), so a `clear`, a `format` or a variable in one case cannot leak into the next."""
import os, re, sys
here = os.path.dirname(os.path.abspath(__file__))

# Functions whose existence in R2010a decides "defined or undefined" in strict mode (spec 12.1, plus the parked and the not-in-R2010a ones).
AVAIL = """tf zpk ss series parallel feedback step impulse lsim initial bode nyquist nichols margin allmargin rlocus rlocfind
sgrid zgrid ngrid pole zero pzmap dcgain damp evalfr freqresp ctrb obsv place acker canon ss2tf tf2ss tf2zp zp2tf tfdata
ssdata zpkdata residue minreal pade ord2 printsys cloop append connect stepinfo lsiminfo bandwidth isstable getPeakGain
mag2db db2mag pid pidstd pidtune pidTuner sisotool ltiview lqr c2d d2c ode45 ode23 odeset fzero fminsearch fminbnd
interp1 interp2 trapz cumtrapz polyfit inline bsxfun cell2mat magic quad quadl integral strsplit strjoin contains
strlength yyaxis yline table legend gtext mesh surf plotyy gca set get print saveas sortrows evalc isrow iscolumn sim
open_system set_param get_param new_system add_block add_line fsolve regexp regexpi strtrim fliplr flipud circshift
unique ismember repmat num2str mat2str int2str datestr containers.Map cellfun arrayfun struct2cell nnz histc hist
stairs stem bar polar pie fprintf sprintf evalin assignin onCleanup validateattributes inputParser""".split()

def q(s): return s.replace("'", "''")

cases = []; name = None
for line in open(os.path.join(here, "cases.txt"), encoding="utf-8").read().splitlines():
    if line.startswith("#") and not line.startswith("##"): continue
    if line.startswith("## "): name = line[3:].strip(); continue
    if name and line.strip():
        cases.append((name, line.strip())); name = None
names = [c[0] for c in cases]
assert len(names) == len(set(names)), "duplicate case names: " + str([n for n in names if names.count(n) > 1])

out = []
HEAD = r"""% lab_capture.m -- ground-truth capture for the MATLAB R2010a lab PC (generated from cases.txt by build_kit.py; do not edit by hand).
% Run it from the folder that holds lab_capture.m AND lc_run.m:        >> lab_capture
% It writes everything to capture.txt in the current folder (diary). Copy that ONE file back. About 1 to 3 minutes. Nothing is changed on the PC.
% Only R2010a syntax is used (no strsplit, no tilde outputs, no containers).
if exist('capture.txt','file'), delete('capture.txt'); end
diary('capture.txt');
format short; format loose; warning('on','all');
fprintf('@@KIT 1 cases=@NCASES@\n');
fprintf('@@HEADER\n');
disp(version); disp(computer);
try, lc_v = ver; for lc_i = 1:numel(lc_v), fprintf('@@VER %s | %s | %s\n', lc_v(lc_i).Name, lc_v(lc_i).Version, lc_v(lc_i).Release); end, catch, disp('ver failed'); end
try, fprintf('@@DATE %s\n', date); catch, end
fprintf('@@AVAIL_BEGIN\n');
lc_names = {@NAMES@};
for lc_i = 1:numel(lc_names)
    fprintf('@@AVAIL %s %d\n', lc_names{lc_i}, exist(lc_names{lc_i}));
end
fprintf('@@AVAIL_END\n');
lc_cases = cell(@NCASES@,2);"""
out.append(HEAD.replace("@NCASES@", str(len(cases))).replace("@NAMES@", ", ".join("'%s'" % n for n in AVAIL)))
for i, (n, code) in enumerate(cases, 1):
    out.append("lc_cases(%d,:) = {'%s', '%s'};" % (i, q(n), q(code)))
out.append("""for lc_k = 1:size(lc_cases,1)
    fprintf('@@CASE %s\\n@@CODE\\n%s\\n@@OUT\\n', lc_cases{lc_k,1}, lc_cases{lc_k,2});
    lc_run(lc_cases{lc_k,2});
    fprintf('@@END\\n');
end
fprintf('@@DONE\\n');
diary off
disp('Done. Copy capture.txt (in the current folder) back.')
""")
open(os.path.join(here, "lab_capture.m"), "w", encoding="utf-8", newline="\n").write("\n".join(out))

open(os.path.join(here, "lc_run.m"), "w", encoding="utf-8", newline="\n").write("""function lc_run(lc_code)
% Runs one capture case in this function's own workspace. Errors print as the Command Window shows them: '??? ' + message + blank line.
format short; format loose; warning('on','all');
eval(lc_code, 'fprintf(''??? %s\\n\\n'', lasterr)');
""")
print("wrote lab_capture.m with %d cases and lc_run.m" % len(cases))
