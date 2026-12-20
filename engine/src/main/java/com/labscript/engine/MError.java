package com.labscript.engine;

import java.util.ArrayList;
import java.util.List;

/** A MATLAB-level error. text() is exactly what the Command Window shows. */
@SuppressWarnings("serial")
class MError extends RuntimeException {
    final String msg, fn, id;
    final List<String> trace = new ArrayList<>();
    int line;
    MError(String msg) { this(msg, null, ""); }
    MError(String msg, String fn) { this(msg, fn, ""); }
    MError(String msg, String fn, String id) { super(msg, null, false, false); this.msg = msg; this.fn = fn; this.id = id; }
    /** What lasterr returns. [V] R2010a keeps the "Error using ==> fn" line in lasterr (the capture kit checks it: cases err_*). */
    String lastText() { return fn != null ? "Error using ==> " + fn + "\n" + msg : msg; }
    String text() {
        StringBuilder t = new StringBuilder("??? ");
        if (fn != null) t.append("Error using ==> ").append(fn).append('\n');
        t.append(msg);
        for (String s : trace) t.append('\n').append(s);
        return t.toString();
    }
    @SuppressWarnings("serial")
    static final class Syntax extends MError {
        private final String src; private final int col;
        Syntax(String msg, String src, int col) { super(msg); this.src = src; this.col = col; }
        @Override String text() {
            StringBuilder b = new StringBuilder("??? ").append(src).append('\n');
            for (int i = 0; i < col + 4; i++) b.append(' ');
            return b.append("|\nError: ").append(msg).toString();
        }
    }
}
