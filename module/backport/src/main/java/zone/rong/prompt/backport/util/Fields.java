/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.util;

import java.lang.reflect.Field;

import zone.rong.imaginebreaker.Index;

/**
 * Finds a field that 1.12.2 keeps to itself.
 *
 * <p>Two names are needed for every lookup. Mod bytecode is remapped from MCP to SRG, and a field
 * name written as a string is not, so the deobf name is what resolves in a development run and the
 * SRG name is what resolves in a shipped one.
 *
 * <p>Goes through ImagineBreaker rather than {@code setAccessible}, so the JDK's reflection filters
 * do not get a say.
 */
public final class Fields {

    private Fields() {}

    /**
     * @param deobf the development name, for example {@code blockHardness}
     * @param srg   the shipped name, for example {@code field_149782_v}
     * @throws IllegalStateException when neither name resolves, because that means a mapping moved
     *                               and silently reading the wrong value would be worse
     */
    public static Field find(Class<?> owner, String deobf, String srg) {
        Field field = Index.get().declaredField(owner, deobf);
        if (field == null) {
            field = Index.get().declaredField(owner, srg);
        }
        if (field == null) {
            throw new IllegalStateException(
                "Neither " + deobf + " nor " + srg + " exists on " + owner.getName());
        }
        return field;
    }

    public static float getFloat(Object instance, Field field) {
        return Index.get().getFloat(instance, field);
    }

    public static boolean getBoolean(Object instance, Field field) {
        return Index.get().getBoolean(instance, field);
    }

    public static Object get(Object instance, Field field) {
        return Index.get().get(instance, field);
    }
}
