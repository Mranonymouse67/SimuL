package com.labscript.engine.simulink;

/** Error raised by the Simulink kernels. {@code fn} is the MATLAB function name for the "??? Error using ==> fn" header. */
public final class SlException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public final String fn;
    public SlException(String msg, String fn) { super(msg); this.fn = fn; }
    public SlException(String msg) { this(msg, "sim"); }
}
