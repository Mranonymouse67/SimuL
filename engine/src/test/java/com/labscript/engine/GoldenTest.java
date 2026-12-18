package com.labscript.engine;

import static org.junit.Assert.assertEquals;
import java.io.File;
import org.junit.Test;

public class GoldenTest {
    @Test public void goldens() throws Exception {
        File f = new File("src/test/resources/goldens.txt");
        assertEquals("golden cases failing (run tools/check_engine.sh for details)", 0, GoldenRunner.runAll(f, true));
    }
}
