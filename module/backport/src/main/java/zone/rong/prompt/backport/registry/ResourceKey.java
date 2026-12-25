/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registry;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.util.ResourceLocation;

/**
 * A name plus the registry it names something in, as modern Minecraft's {@code ResourceKey} is.
 *
 * <p>Keys are interned, so two keys for the same registry and name are the same object and
 * {@code ==} works, which is what modern code assumes.
 *
 * <p>Modern Minecraft types the registry as {@code ResourceKey<? extends Registry<T>>}. 1.12.2 has
 * no registry-of-registries, so the registry is named directly.
 */
public final class ResourceKey<T> {

    private static final Map<String, ResourceKey<?>> INTERNED = new ConcurrentHashMap<>();

    private final ResourceLocation registry;
    private final ResourceLocation location;

    private ResourceKey(ResourceLocation registry, ResourceLocation location) {
        this.registry = registry;
        this.location = location;
    }

    @SuppressWarnings("unchecked")
    public static <T> ResourceKey<T> create(ResourceLocation registry, ResourceLocation location) {
        return (ResourceKey<T>) INTERNED.computeIfAbsent(
            registry + "/" + location,
            ignored -> new ResourceKey<>(registry, location));
    }

    public static <T> ResourceKey<T> create(String registry, String location) {
        return create(new ResourceLocation(registry), new ResourceLocation(location));
    }

    public ResourceLocation registry() {
        return this.registry;
    }

    public ResourceLocation location() {
        return this.location;
    }

    public boolean isFor(ResourceLocation registry) {
        return this.registry.equals(registry);
    }

    @Override
    public String toString() {
        return "ResourceKey[" + this.registry + " / " + this.location + "]";
    }
}
