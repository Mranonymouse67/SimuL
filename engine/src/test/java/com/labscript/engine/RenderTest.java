package com.labscript.engine;

import static org.junit.Assert.assertEquals;
import java.io.File;
import org.junit.Test;

public class RenderTest {
    @Test public void renderer() throws Exception { assertEquals("render checks failing (run tools/check_render.sh)", 0, RenderCheck.runAll(new File("src/test/resources/kernels.txt"))); }
}
