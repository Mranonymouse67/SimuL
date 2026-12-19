package com.labscript.engine;

import java.io.File;

/** Checks Session.workspace() against what the R2010a Workspace window showed in the lab photographs. Run with tools/check_workspace.sh. */
public final class WorkspaceCheck {
    private static int bad = 0, total = 0;

    private static void eq(String what, String want, String got) {
        total++;
        if (!want.equals(got)) { bad++; System.out.println("FAIL " + what + "\n  want: " + want + "\n  got : " + got); }
    }

    public static void main(String[] args) {
        Session s = new Session(true, new File("."));
        s.run("A=[2 5;6 7]; B=[3 6;7 8]; H=tf([1 3],[1 2 3]); a=0; x=0; y=10; d=[8 9 8 1 0 0]; n=[1 0 0]; num=[1 3]; den=1:14; z=zeros(13,1);");
        StringBuilder sb = new StringBuilder();
        for (String[] r : s.workspace()) sb.append(String.join("|", r)).append('\n');
        // names sorted as in the photos (capitals first), values as written there
        String want = "A|[2,5;6,7]|2|7|double\nB|[3,6;7,8]|3|8|double\nH|<1x1 tf>|||tf\na|0|0|0|double\nd|[8,9,8,1,0,0]|0|9|double\n"
                + "den|<1x14 double>|1|14|double\nn|[1,0,0]|0|1|double\nnum|[1,3]|1|3|double\nx|0|0|0|double\ny|10|10|10|double\nz|<13x1 double>|0|0|double\n";
        eq("photo workspace", want, sb.toString());

        Session t = new Session(true, new File("."));
        t.run("s='hello'; c=3+4i; e=[]; k={1,2}; w=struct('a',1); f=@(x) x.^2; b=true; p=pi; q=-2.5; big=1e10;");
        sb.setLength(0);
        for (String[] r : t.workspace()) sb.append(String.join("|", r)).append('\n');
        eq("other kinds", "b|1|1|1|logical\nbig|1e+10|1e+10|1e+10|double\nc|3+4i|||double\ne|[]|||double\nf|@(x) x.^2|||function_handle\n"
                + "k|<1x2 cell>|||cell\np|3.1416|3.1416|3.1416|double\nq|-2.5|-2.5|-2.5|double\ns|'hello'|||char\nw|<1x1 struct>|||struct\n", sb.toString());

        t.run("clear");
        eq("after clear", "0", Integer.toString(t.workspace().length));
        System.out.println(total - bad + "/" + total + " workspace checks pass");
        if (bad > 0) System.exit(1);
    }
}
