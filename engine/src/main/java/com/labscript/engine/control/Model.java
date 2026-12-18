package com.labscript.engine.control;

/** A single-input single-output LTI model (transfer function or state space). Ts = 0 means continuous time. */
public abstract class Model {
    public double ts; public String name = "";
    /** True when the model was built with zpk() (or derived from one): only changes how a transfer function is displayed and named. */
    public boolean zpk;
    /** Text shown by the Command Window when the model is displayed (starts with a blank line, as R2010a). */
    public abstract String display();
}
