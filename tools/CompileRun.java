import javax.tools.*;
import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

/** Compile engine + tests with the JRE's built-in compiler (no JDK/Gradle needed) and run a main class.
 *  Usage: java tools/CompileRun.java <mainClass> [args...]   (run from the repo root) */
public class CompileRun {
    public static void main(String[] a) throws Exception {
        List<File> src = new ArrayList<>();
        for (String d : new String[]{"engine/src/main/java", "engine/src/test/java"})
            try (Stream<Path> s = Files.walk(Paths.get(d))) {
                s.filter(p -> p.toString().endsWith(".java") && !p.toString().endsWith("Test.java")).forEach(p -> src.add(p.toFile())); // *Test.java need JUnit (Gradle only)
            }
        Path out = Files.createTempDirectory("labscript-classes");
        JavaCompiler jc = ToolProvider.getSystemJavaCompiler();
        StandardJavaFileManager fm = jc.getStandardFileManager(null, null, null);
        boolean ok = jc.getTask(null, fm, null, List.of("-d", out.toString(), "-Xlint:all,-options", "-source", "17", "-target", "17"), null, fm.getJavaFileObjectsFromFiles(src)).call();
        if (!ok) System.exit(2);
        try (URLClassLoader cl = new URLClassLoader(new URL[]{out.toUri().toURL()})) {
            cl.loadClass(a[0]).getMethod("main", String[].class).invoke(null, (Object) Arrays.copyOfRange(a, 1, a.length));
        } catch (java.lang.reflect.InvocationTargetException e) { throw (Exception) e.getCause(); }
    }
}
