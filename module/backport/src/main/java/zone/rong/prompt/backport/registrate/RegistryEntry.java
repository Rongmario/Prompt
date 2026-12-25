/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registrate;

import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;

/**
 * A handle to something registered, as Registrate's {@code RegistryEntry} is: a supplier that also
 * knows its own name.
 *
 * <p>Unlike Registrate's, the value exists from the moment the entry does. 1.12.2 lets a block or
 * item be constructed long before the registry event it is handed to, so there is no reason to
 * defer and plenty of Create code that reads an entry during class initialisation.
 */
public class RegistryEntry<T> implements Supplier<T> {

    private final ResourceLocation id;
    private final T value;

    RegistryEntry(ResourceLocation id, T value) {
        this.id = id;
        this.value = value;
    }

    @Override
    public T get() {
        return this.value;
    }

    public ResourceLocation getId() {
        return this.id;
    }

    public String getName() {
        return this.id.getPath();
    }

    /**
     * Always true here, and kept so ported code that checks it still reads the same.
     */
    public boolean isPresent() {
        return true;
    }

    public boolean is(Object other) {
        return this.value == other;
    }

    @Override
    public String toString() {
        return this.getClass().getSimpleName() + "[" + this.id + "]";
    }
}
