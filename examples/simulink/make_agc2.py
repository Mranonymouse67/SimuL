#!/usr/bin/env python3
"""Writes agc2.mdl: two-area AGC with integral ACE control (PS 7), in the R2010a .mdl text layout.
Block parameters Tg Tt Tp Kp R B Ki T12 are read from the base workspace (see agc2_lab.m).
Run: python3 make_agc2.py  -> agc2.mdl"""
from collections import OrderedDict
blocks = OrderedDict(); conns = []
def blk(name, typ, x, y, **kw): blocks[name] = (typ, x, y, kw)
def con(a, ap, b, bp): conns.append((a, ap, b, bp))
blk('dPd1', 'Step', 30, 40, Time='0', Before='0', After='0.01')
# area 1
blk('Sum1', 'Sum', 130, 40, Inputs='|+--'); blk('Gp1', 'TransferFcn', 230, 40, Numerator='Kp', Denominator='[Tp 1]')
blk('Droop1', 'Gain', 230, 120, Gain='-1/R'); blk('Gv1', 'Sum', 330, 120, Inputs='|++')
blk('Gg1', 'TransferFcn', 430, 120, Numerator='1', Denominator='[Tg 1]'); blk('Gt1', 'TransferFcn', 530, 120, Numerator='1', Denominator='[Tt 1]')
blk('B1', 'Gain', 230, 200, Gain='B'); blk('ACE1', 'Sum', 330, 200, Inputs='|++'); blk('Ki1', 'Gain', 430, 200, Gain='-Ki'); blk('Int1', 'Integrator', 530, 200)
# tie line
blk('TieDiff', 'Sum', 330, 300, Inputs='|+-'); blk('TieGain', 'Gain', 430, 300, Gain='2*pi*T12'); blk('Tie', 'Integrator', 530, 300)
# area 2
blk('Sum2', 'Sum', 130, 400, Inputs='|++'); blk('Gp2', 'TransferFcn', 230, 400, Numerator='Kp', Denominator='[Tp 1]')
blk('Droop2', 'Gain', 230, 480, Gain='-1/R'); blk('Gv2', 'Sum', 330, 480, Inputs='|++')
blk('Gg2', 'TransferFcn', 430, 480, Numerator='1', Denominator='[Tg 1]'); blk('Gt2', 'TransferFcn', 530, 480, Numerator='1', Denominator='[Tt 1]')
blk('B2', 'Gain', 230, 560, Gain='B'); blk('ACE2', 'Sum', 330, 560, Inputs='|+-'); blk('Ki2', 'Gain', 430, 560, Gain='-Ki'); blk('Int2', 'Integrator', 530, 560)
blk('Scope', 'Scope', 700, 300, NumInputPorts='3')
blk('Wdf1', 'ToWorkspace', 700, 40, VariableName='df1', SaveFormat='Array', MaxDataPoints='inf')
blk('Wdf2', 'ToWorkspace', 700, 100, VariableName='df2', SaveFormat='Array', MaxDataPoints='inf')
blk('Wtie', 'ToWorkspace', 700, 160, VariableName='dPtie', SaveFormat='Array', MaxDataPoints='inf')
blk('WPm1', 'ToWorkspace', 700, 220, VariableName='dPm1', SaveFormat='Array', MaxDataPoints='inf')
# area 1 wiring
con('dPd1', 1, 'Sum1', 2); con('Sum1', 1, 'Gp1', 1)
con('Gp1', 1, 'Droop1', 1); con('Droop1', 1, 'Gv1', 1); con('Int1', 1, 'Gv1', 2); con('Gv1', 1, 'Gg1', 1); con('Gg1', 1, 'Gt1', 1); con('Gt1', 1, 'Sum1', 1)
con('Gp1', 1, 'B1', 1); con('B1', 1, 'ACE1', 1); con('Tie', 1, 'ACE1', 2); con('ACE1', 1, 'Ki1', 1); con('Ki1', 1, 'Int1', 1)
con('Tie', 1, 'Sum1', 3)
# tie line
con('Gp1', 1, 'TieDiff', 1); con('Gp2', 1, 'TieDiff', 2); con('TieDiff', 1, 'TieGain', 1); con('TieGain', 1, 'Tie', 1)
# area 2 wiring
con('Gt2', 1, 'Sum2', 1); con('Tie', 1, 'Sum2', 2); con('Sum2', 1, 'Gp2', 1)
con('Gp2', 1, 'Droop2', 1); con('Droop2', 1, 'Gv2', 1); con('Int2', 1, 'Gv2', 2); con('Gv2', 1, 'Gg2', 1); con('Gg2', 1, 'Gt2', 1)
con('Gp2', 1, 'B2', 1); con('B2', 1, 'ACE2', 1); con('Tie', 1, 'ACE2', 2); con('ACE2', 1, 'Ki2', 1); con('Ki2', 1, 'Int2', 1)
# outputs
con('Gp1', 1, 'Wdf1', 1); con('Gp2', 1, 'Wdf2', 1); con('Tie', 1, 'Wtie', 1); con('Gt1', 1, 'WPm1', 1)
con('Gp1', 1, 'Scope', 1); con('Gp2', 1, 'Scope', 2); con('Tie', 1, 'Scope', 3)
o = []
o.append('Model {\n  Name "agc2"\n  Version 7.5\n  SavedCharacterEncoding "windows-1252"\n  Simulink.ConfigSet {\n    $ObjectID 1\n    Version "1.7.0"\n    Simulink.SolverCC {\n      $ObjectID 2\n      Version "1.7.0"\n      StartTime "0.0"\n      StopTime "60"\n      AbsTol "auto"\n      FixedStep "0.01"\n      MaxStep "auto"\n      RelTol "1e-6"\n      Solver "ode4"\n    }\n  }\n  System {\n    Name "agc2"\n    Location [100, 100, 900, 700]\n    Open on')
for n, (t, x, y, kw) in blocks.items():
    o.append('    Block {\n      BlockType %s\n      Name "%s"\n      Position [%d, %d, %d, %d]' % (t, n, x, y, x+60, y+40))
    for k, v in kw.items(): o.append('      %s "%s"' % (k, v))
    o.append('    }')
groups = OrderedDict()
for a, ap, b, bp in conns: groups.setdefault((a, ap), []).append((b, bp))
for (a, ap), dl in groups.items():
    o.append('    Line {\n      SrcBlock "%s"\n      SrcPort %d' % (a, ap))
    if len(dl) == 1: o.append('      DstBlock "%s"\n      DstPort %d' % dl[0])
    else:
        for b, bp in dl: o.append('      Branch {\n        Points [0, 20]\n        DstBlock "%s"\n        DstPort %d\n      }' % (b, bp))
    o.append('    }')
o.append('  }\n}')
open('agc2.mdl', 'w').write('\n'.join(o) + '\n')
print('agc2.mdl written:', len(blocks), 'blocks,', len(conns), 'connections')
