package com.labscript.engine;

/** Cancel works on a script loop, an empty while loop and ode45, and the session stays usable. Run: tools/check_cancel.sh */
public class CancelCheck {
    public static void main(String[] a) throws Exception {
        Session s = new Session(true, new java.io.File(System.getProperty("java.io.tmpdir")));
        String[] codes = {"while true\nx=1;\nend", "while true, end", "k=0;\nfor i=1:1e6\nk=k+1;\nfor j=1:1e6\nk=k+1;\nend\nend", "[t,y]=ode45(@(t,y) -y,[0 1e9],1);"};
        int fail = 0;
        for (String code : codes) {
            final String[] out = new String[1];
            Thread th = new Thread(() -> out[0] = s.run(code).out.trim());
            th.start(); Thread.sleep(300); Session.cancel(); th.join(3000);
            boolean ok = !th.isAlive() && "??? Operation terminated by user".equals(out[0]);
            if (!ok) fail++;
            System.out.println((ok ? "ok   " : "FAIL ") + code.replace('\n', ' ') + " -> " + out[0]);
        }
        String after = s.run("a=2+2;disp(a)").out.trim();
        boolean ok = after.equals("4"); if (!ok) fail++;
        System.out.println((ok ? "ok   " : "FAIL ") + "session usable after cancel -> " + after);
        System.out.println(fail == 0 ? "cancel checks pass" : fail + " cancel checks FAILED");
        if (fail != 0) System.exit(1);
    }
}
