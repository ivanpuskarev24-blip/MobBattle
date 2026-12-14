package audit;

import java.lang.reflect.*;
import java.util.*;
import org.junit.jupiter.api.Test;

/**
 * Tiny JUnit-like runner: for every class name given on argv, instantiates it (even if package-private)
 * and runs each @Test method on a fresh instance. Prints PASS/FAIL/ERROR per test and a summary.
 */
public final class MiniRunner {
    public static void main(String[] args) throws Exception {
        int pass = 0, fail = 0;
        List<String> failures = new ArrayList<>();
        for (String arg : args) {
            String cn = arg.contains("#") ? arg.substring(0, arg.indexOf('#')) : arg;
            String only = arg.contains("#") ? arg.substring(arg.indexOf('#') + 1) : null;
            Class<?> c = Class.forName(cn);
            List<Method> ms = new ArrayList<>();
            for (Method m : c.getDeclaredMethods())
                if (m.isAnnotationPresent(Test.class) && (only == null || m.getName().equals(only))) ms.add(m);
            ms.sort(Comparator.comparing(Method::getName));
            for (Method m : ms) {
                String id = c.getSimpleName() + "." + m.getName();
                try {
                    Constructor<?> k = c.getDeclaredConstructor();
                    k.setAccessible(true);
                    Object inst = k.newInstance();
                    m.setAccessible(true);
                    m.invoke(inst);
                    pass++;
                    System.out.println("PASS  " + id);
                } catch (InvocationTargetException ite) {
                    fail++;
                    Throwable t = ite.getCause();
                    failures.add(id + " -> " + t);
                    System.out.println("FAIL  " + id + "  :: " + t);
                    StackTraceElement[] st = t.getStackTrace();
                    for (int i = 0; i < Math.min(4, st.length); i++) System.out.println("        at " + st[i]);
                } catch (Throwable t) {
                    fail++;
                    failures.add(id + " -> RUNNER " + t);
                    System.out.println("ERROR " + id + "  :: " + t);
                }
            }
        }
        System.out.println("---- SUMMARY: passed=" + pass + " failed=" + fail + " total=" + (pass + fail));
        if (fail > 0) { failures.forEach(f -> System.out.println("  * " + f)); System.exit(1); }
    }
}
