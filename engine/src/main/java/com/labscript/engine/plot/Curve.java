package com.labscript.engine.plot;

import java.util.LinkedHashMap;
import java.util.Map;

/** One curve handed to the plotter by a control/ode function: data, legend name, optional line spec ("r--") and metadata for tips. */
public final class Curve {
    public double[] x, y; public String name, style; public final Map<String, Object> meta = new LinkedHashMap<>();
    public Curve(double[] x, double[] y, String name, String style) { this.x = x; this.y = y; this.name = name; this.style = style; }
    public Curve meta(String k, Object v) { meta.put(k, v); return this; }
}
