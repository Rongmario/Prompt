/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.registry;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

/**
 * A reference to a registered value, as modern Minecraft's {@code Holder} is. Either a value with
 * no registry behind it ({@link #direct}), or a name that resolves through a registry
 * ({@link #reference}).
 *
 * <p>A reference resolves lazily, so one can be created during mod construction and used later,
 * which is the whole reason modern code passes holders around rather than values.
 */
public interface Holder<T> extends Supplier<T> {

    static <T> Holder<T> direct(T value) {
        return new Direct<>(value);
    }

    /**
     * @param registryId one of {@link Registries}. {@code IForgeRegistry} does not know its own
     *                   name on 1.12.2, and {@link #unwrapKey()} needs it
     */
    static <T extends IForgeRegistryEntry<T>> Holder<T> reference(ResourceLocation registryId,
                                                                  IForgeRegistry<T> registry,
                                                                  ResourceLocation name) {
        return new Reference<>(registryId, registry, name);
    }

    /**
     * @throws IllegalStateException when the name does not resolve
     */
    T value();

    /**
     * Whether {@link #value()} would succeed. A direct holder is always bound.
     */
    boolean isBound();

    /**
     * The key this holder resolves through, or empty for a direct holder.
     */
    Optional<ResourceKey<T>> unwrapKey();

    default String getRegisteredName() {
        return this.unwrapKey().map(key -> key.location().toString()).orElse("[unregistered]");
    }

    @Override
    default T get() {
        return this.value();
    }

    final class Direct<T> implements Holder<T> {

        private final T value;

        private Direct(T value) {
            if (value == null) {
                throw new IllegalArgumentException("A direct holder needs a value");
            }
            this.value = value;
        }

        @Override
        public T value() {
            return this.value;
        }

        @Override
        public boolean isBound() {
            return true;
        }

        @Override
        public Optional<ResourceKey<T>> unwrapKey() {
            return Optional.empty();
        }

        @Override
        public String toString() {
            return "Holder.Direct[" + this.value + "]";
        }
    }

    final class Reference<T extends IForgeRegistryEntry<T>> implements Holder<T> {

        private final ResourceLocation registryId;
        private final IForgeRegistry<T> registry;
        private final ResourceLocation name;
        private T resolved;

        private Reference(ResourceLocation registryId, IForgeRegistry<T> registry, ResourceLocation name) {
            this.registryId = registryId;
            this.registry = registry;
            this.name = name;
        }

        @Override
        public T value() {
            T value = this.resolve();
            if (value == null) {
                throw new IllegalStateException("Unbound holder for " + this.name);
            }
            return value;
        }

        @Override
        public boolean isBound() {
            return this.resolve() != null;
        }

        @Override
        public Optional<ResourceKey<T>> unwrapKey() {
            return Optional.of(ResourceKey.create(this.registryId, this.name));
        }

        @Override
        public String getRegisteredName() {
            return this.name.toString();
        }

        @Override
        public String toString() {
            return "Holder.Reference[" + this.name + "]";
        }

        /**
         * Cached once resolved. Registries are frozen before anything calls this in anger, so a
         * null result means the entry is genuinely absent rather than not registered yet.
         */
        private T resolve() {
            if (this.resolved == null) {
                this.resolved = this.registry.getValue(this.name);
            }
            return this.resolved;
        }
    }
}
