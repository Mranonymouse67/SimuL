package com.labscript.engine.control;

/** Error raised by a control kernel. {@code fn} is the MATLAB function name for the "??? Error using ==> fn" header (may be null). */
public final class ControlException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public final String fn;
    public ControlException(String msg, String fn) { super(msg); this.fn = fn; }
}
