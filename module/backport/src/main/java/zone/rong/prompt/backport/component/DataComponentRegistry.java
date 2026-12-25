/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.component;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.util.ResourceLocation;

/**
 * Names every {@link DataComponentType}. The name is what the value is stored under in NBT, so a
 * type has to be registered before it can be read or written.
 */
public final class DataComponentRegistry {

    private static final Map<ResourceLocation, DataComponentType<?>> TYPES = new Object2ObjectLinkedOpenHashMap<>();

    private DataComponentRegistry() {}

    public static <T, C extends DataComponentType<T>> C register(ResourceLocation id, C type) {
        DataComponentType<?> existing = TYPES.putIfAbsent(id, type);
        if (existing != null) {
            throw new IllegalArgumentException("Duplicate data component " + id);
        }
        type.bind(id);
        return type;
    }

    public static DataComponentType<?> get(ResourceLocation id) {
        return TYPES.get(id);
    }

    public static Collection<ResourceLocation> ids() {
        return Collections.unmodifiableCollection(TYPES.keySet());
    }
}
