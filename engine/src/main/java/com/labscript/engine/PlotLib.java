package com.labscript.engine;

import static com.labscript.engine.Glue.*;

import com.labscript.engine.Values.Mat;
import com.labscript.engine.Values.Value;
import com.labscript.engine.plot.Plotter.PlotArg;
import java.util.ArrayList;
import java.util.List;

/** Plot-command builtins (port of the command wrappers in plotting.py). Registered into Builtins by install(). */
final class PlotLib {
    private final Interp in; private final Builtins b;
    PlotLib(Interp in, Builtins b) { this.in = in; this.b = b; }

    private static PlotArg arg(Value v) {
        if (isChar(v)) return PlotArg.str(str(v));
        Mat m = mat(v, "plot");
        if (m.im == null) return PlotArg.num(rows(m, "plot"));
        double[][] im = new double[m.r][m.c];
        for (int i = 0; i < m.r; i++) for (int j = 0; j < m.c; j++) im[i][j] = m.im[j * m.r + i];
        return PlotArg.num(rows(m, "plot"), im);
    }
    private void plotCmd(String name, String xs, String ys) {
        b.put(name, (a, n) -> guard(() -> {
            List<PlotArg> args = new ArrayList<>(); for (Value v : a) args.add(arg(v)); in.plot.plot(args, xs, ys); return new Value[0];
        }));
    }
    private interface Cmd { void run(Value[] a, int n); }
    private void cmd(String name, Cmd c) { b.put(name, (a, n) -> guard(() -> { c.run(a, n); return new Value[0]; })); }

    void install() {
        plotCmd("plot", "linear", "linear"); plotCmd("semilogx", "log", "linear"); plotCmd("semilogy", "linear", "log"); plotCmd("loglog", "log", "log");
        b.put("figure", (a, n) -> {
            com.labscript.engine.plot.Plotter.Fig f = in.plot.newFig(a.length > 0 ? Integer.valueOf(intOf(a[0], "figure")) : null);
            return n > 0 ? new Value[]{num(f.id)} : new Value[0];
        });
        b.put("gcf", (a, n) -> new Value[]{num(in.plot.fig().id)});
        cmd("close", (a, n) -> {
            if (a.length > 0 && isChar(a[0]) && str(a[0]).equals("all")) in.plot.close("all");
            else if (a.length > 0 && !isChar(a[0])) in.plot.close(intOf(a[0], "close"));
            else in.plot.close((String) null);
        });
        cmd("clf", (a, n) -> in.plot.clf());
        cmd("hold", (a, n) -> in.plot.hold(a.length > 0 ? str(a[0]) : null));
        cmd("subplot", (a, n) -> {
            if (a.length == 1) { String s = Integer.toString(intOf(a[0], "subplot")); in.plot.subplot(s.charAt(0) - '0', s.charAt(1) - '0', s.charAt(2) - '0'); }
            else { need(a, 3, "subplot"); in.plot.subplot(intOf(a[0], "subplot"), intOf(a[1], "subplot"), intOf(a[2], "subplot")); }
        });
        cmd("title", (a, n) -> { need(a, 1, "title"); in.plot.title(str(a[0])); });
        cmd("xlabel", (a, n) -> { need(a, 1, "xlabel"); in.plot.xlabel(str(a[0])); });
        cmd("ylabel", (a, n) -> { need(a, 1, "ylabel"); in.plot.ylabel(str(a[0])); });
        cmd("legend", (a, n) -> { List<String> names = new ArrayList<>(); for (Value v : a) if (isChar(v)) names.add(str(v)); in.plot.legend(names); });
        cmd("grid", (a, n) -> in.plot.grid(a.length > 0 ? str(a[0]) : null));
        cmd("axis", (a, n) -> {
            if (a.length > 0 && numeric(a[0]) && a[0].size() >= 4) in.plot.axis(vec(a[0], "axis"));
            else if (a.length > 0 && isChar(a[0])) in.plot.axis(str(a[0]));
            else in.plot.axis("");
        });
        cmd("xlim", (a, n) -> { need(a, 1, "xlim"); double[] v = vec(a[0], "xlim"); in.plot.xlim(v[0], v[1]); });
        cmd("ylim", (a, n) -> { need(a, 1, "ylim"); double[] v = vec(a[0], "ylim"); in.plot.ylim(v[0], v[1]); });
        cmd("text", (a, n) -> { need(a, 3, "text"); in.plot.text(scalar(a[0], "text"), scalar(a[1], "text"), str(a[2])); });
        cmd("gtext", (a, n) -> {
            need(a, 1, "gtext"); in.plot.fig(); double[][] pts = in.host == null ? null : in.host.ginput(in.plot.cur, 1);
            in.plot.gtext(str(a[0]), pts != null && pts.length > 0 ? pts[0] : null);
        });
        cmd("sgrid", (a, n) -> in.plot.sgrid(a.length > 0 ? vec(a[0], "sgrid") : null, a.length > 1 ? vec(a[1], "sgrid") : null));
    }
}
