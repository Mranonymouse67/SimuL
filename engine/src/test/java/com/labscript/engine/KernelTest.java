package com.labscript.engine;

import static org.junit.Assert.assertEquals;
import java.io.File;
import org.junit.Test;

public class KernelTest {
    @Test public void kernels() throws Exception {
        File f = new File("src/test/resources/kernels.txt");
        assertEquals("kernel cases failing (run tools/check_kernels.sh for details)", 0, KernelCheck.runAll(f, true));
    }
}
