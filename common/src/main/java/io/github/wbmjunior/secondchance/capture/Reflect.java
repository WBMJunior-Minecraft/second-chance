package io.github.wbmjunior.secondchance.capture;

import io.github.wbmjunior.secondchance.SecondChance;

import java.lang.reflect.Method;

/** Small helpers for calling other mods' public APIs without a compile-time dependency. */
final class Reflect {
    private Reflect() {}

    static Class<?> type(String name) {
        try {
            return Class.forName(name, false, Reflect.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    static Method method(Class<?> owner, String name, Class<?>... params) {
        if (owner == null) return null;
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException | LinkageError e) {
            return null;
        }
    }

    static Object call(Method m, Object target, Object... args) {
        try {
            return m.invoke(target, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            SecondChance.LOG.warn("Call to {} failed", m, e);
            return null;
        }
    }
}
