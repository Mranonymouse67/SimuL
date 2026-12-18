package com.labscript.engine.control;

/** A model together with the variable name it was passed under (legend text) and an optional line spec such as "r--". */
public final class Named {
    public final Model model; public final String name, style;
    public Named(Model model, String name, String style) { this.model = model; this.name = name == null || name.isEmpty() ? "sys" : name; this.style = style; }
}
