package com.labscript.engine;

import com.labscript.engine.Values.Value;
import com.labscript.engine.control.Model;
import com.labscript.engine.control.Tf;

/** A transfer function or state-space model as an interpreter value (class 'tf' or 'ss'). */
final class LtiValue extends Value {
    final Model m;
    LtiValue(Model m) { this.m = m; r = 1; c = 1; }
    @Override String cls() { return m instanceof Tf ? (m.zpk ? "zpk" : "tf") : "ss"; }
}
