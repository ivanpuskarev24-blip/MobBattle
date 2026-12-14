package org.junit.jupiter.api;

import java.util.Objects;
import java.util.function.Supplier;
import org.junit.jupiter.api.function.Executable;

/** Minimal, behaviour-faithful subset of JUnit 5 Assertions used by the project's tests. */
public final class Assertions {
    private Assertions() {}

    private static String msg(String m) { return m == null ? "" : m + " ==> "; }
    private static String msg(Supplier<String> s) { return s == null ? "" : s.get() + " ==> "; }
    private static AssertionError fail(String m) { return new AssertionError(m); }

    // ---- assertTrue / assertFalse
    public static void assertTrue(boolean c) { if (!c) throw fail("expected: <true> but was: <false>"); }
    public static void assertTrue(boolean c, String m) { if (!c) throw fail(msg(m) + "expected: <true> but was: <false>"); }
    public static void assertTrue(boolean c, Supplier<String> m) { if (!c) throw fail(msg(m) + "expected: <true> but was: <false>"); }
    public static void assertFalse(boolean c) { if (c) throw fail("expected: <false> but was: <true>"); }
    public static void assertFalse(boolean c, String m) { if (c) throw fail(msg(m) + "expected: <false> but was: <true>"); }
    public static void assertFalse(boolean c, Supplier<String> m) { if (c) throw fail(msg(m) + "expected: <false> but was: <true>"); }

    // ---- null checks
    public static void assertNull(Object o) { if (o != null) throw fail("expected: <null> but was: <" + o + ">"); }
    public static void assertNull(Object o, String m) { if (o != null) throw fail(msg(m) + "expected: <null> but was: <" + o + ">"); }
    public static void assertNotNull(Object o) { if (o == null) throw fail("expected: not <null>"); }
    public static void assertNotNull(Object o, String m) { if (o == null) throw fail(msg(m) + "expected: not <null>"); }

    // ---- assertEquals primitives (same overload set as JUnit 5 so overload resolution matches)
    public static void assertEquals(byte e, byte a) { eqP(e, a, null); }
    public static void assertEquals(short e, short a) { eqP(e, a, null); }
    public static void assertEquals(char e, char a) { eqP(e, a, null); }
    public static void assertEquals(int e, int a) { eqP(e, a, null); }
    public static void assertEquals(long e, long a) { eqP(e, a, null); }
    public static void assertEquals(int e, int a, String m) { eqP(e, a, m); }
    public static void assertEquals(long e, long a, String m) { eqP(e, a, m); }
    public static void assertEquals(float e, float a) { if (Float.floatToIntBits(e) != Float.floatToIntBits(a)) throw fail("expected: <" + e + "> but was: <" + a + ">"); }
    public static void assertEquals(float e, float a, float d) { if (!(Float.floatToIntBits(e) == Float.floatToIntBits(a) || Math.abs(e - a) <= d)) throw fail("expected: <" + e + "> but was: <" + a + ">"); }
    public static void assertEquals(double e, double a) { if (Double.doubleToLongBits(e) != Double.doubleToLongBits(a)) throw fail("expected: <" + e + "> but was: <" + a + ">"); }
    public static void assertEquals(double e, double a, double d) { if (!(Double.doubleToLongBits(e) == Double.doubleToLongBits(a) || Math.abs(e - a) <= d)) throw fail("expected: <" + e + "> but was: <" + a + ">"); }
    private static void eqP(long e, long a, String m) { if (e != a) throw fail(msg(m) + "expected: <" + e + "> but was: <" + a + ">"); }


    // ---- boxed overloads (JUnit 5.4+ has the same set)
    public static void assertEquals(byte e, Byte a) { eqO(e, a, null); }
    public static void assertEquals(Byte e, byte a) { eqO(e, a, null); }
    public static void assertEquals(Byte e, Byte a) { eqO(e, a, null); }
    public static void assertEquals(short e, Short a) { eqO(e, a, null); }
    public static void assertEquals(Short e, short a) { eqO(e, a, null); }
    public static void assertEquals(Short e, Short a) { eqO(e, a, null); }
    public static void assertEquals(char e, Character a) { eqO(e, a, null); }
    public static void assertEquals(Character e, char a) { eqO(e, a, null); }
    public static void assertEquals(Character e, Character a) { eqO(e, a, null); }
    public static void assertEquals(int e, Integer a) { eqO(e, a, null); }
    public static void assertEquals(Integer e, int a) { eqO(e, a, null); }
    public static void assertEquals(Integer e, Integer a) { eqO(e, a, null); }
    public static void assertEquals(long e, Long a) { eqO(e, a, null); }
    public static void assertEquals(Long e, long a) { eqO(e, a, null); }
    public static void assertEquals(Long e, Long a) { eqO(e, a, null); }
    public static void assertEquals(float e, Float a) { eqO(e, a, null); }
    public static void assertEquals(Float e, float a) { eqO(e, a, null); }
    public static void assertEquals(Float e, Float a) { eqO(e, a, null); }
    public static void assertEquals(double e, Double a) { eqO(e, a, null); }
    public static void assertEquals(Double e, double a) { eqO(e, a, null); }
    public static void assertEquals(Double e, Double a) { eqO(e, a, null); }

    // ---- assertEquals objects
    public static void assertEquals(Object e, Object a) { eqO(e, a, null); }
    public static void assertEquals(Object e, Object a, String m) { eqO(e, a, m); }
    public static void assertEquals(Object e, Object a, Supplier<String> m) { eqO(e, a, m == null ? null : m.get()); }
    private static void eqO(Object e, Object a, String m) {
        if (!Objects.equals(e, a)) throw fail(msg(m) + "expected: <" + e + "> but was: <" + a + ">");
    }
    public static void assertNotEquals(Object u, Object a) { if (Objects.equals(u, a)) throw fail("expected: not equal but was: <" + a + ">"); }
    public static void assertSame(Object e, Object a) { if (e != a) throw fail("expected same: <" + e + "> was not: <" + a + ">"); }
    public static void assertNotSame(Object u, Object a) { if (u == a) throw fail("expected not same: <" + a + ">"); }

    public static void fail(String m, Object ignored) { throw fail(m); }
    public static void fail() { throw fail("fail"); }

    // ---- assertThrows (exact JUnit semantics: assignable-from check, returns the throwable)
    public static <T extends Throwable> T assertThrows(Class<T> type, Executable ex) { return assertThrows(type, ex, (String) null); }
    public static <T extends Throwable> T assertThrows(Class<T> type, Executable ex, String m) {
        try { ex.execute(); }
        catch (Throwable t) {
            if (type.isInstance(t)) return type.cast(t);
            throw fail(msg(m) + "Unexpected exception type thrown, expected: <" + type.getName() + "> but was: <" + t.getClass().getName() + ">");
        }
        throw fail(msg(m) + "Expected " + type.getName() + " to be thrown, but nothing was thrown.");
    }
    public static void assertDoesNotThrow(Executable ex) {
        try { ex.execute(); } catch (Throwable t) { throw fail("Unexpected exception thrown: " + t); }
    }
}
