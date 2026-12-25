/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.component;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.backport.codec.NbtCodec;
import zone.rong.prompt.backport.network.StreamCodec;

/**
 * A typed, named value an {@link net.minecraft.item.ItemStack} can carry, as modern Minecraft's
 * data components work. On 1.12.2 the value lives in the stack's own NBT, so
 * {@link DataComponents} is how you read and write it.
 *
 * <p>Build one with {@link #builder()} and register it with
 * {@link DataComponentRegistry#register(ResourceLocation, DataComponentType)}.
 *
 * @param <T> the value type, which has to be immutable and implement {@code equals}
 */
public final class DataComponentType<T> {

    private final NbtCodec<T> codec;
    private final StreamCodec<? super ByteBuf, T> streamCodec;
    private ResourceLocation id;

    private DataComponentType(NbtCodec<T> codec, StreamCodec<? super ByteBuf, T> streamCodec) {
        this.codec = codec;
        this.streamCodec = streamCodec;
    }

    public static <T> Builder<T> builder() {
        return new Builder<>();
    }

    /**
     * The codec the value persists through, or null for a component that only exists in memory.
     */
    public NbtCodec<T> codec() {
        return this.codec;
    }

    /**
     * The codec the value syncs through. Unused for item stacks, whose whole NBT tag 1.12.2 already
     * sends to the client, and present so a component can also be sent on its own.
     */
    public StreamCodec<? super ByteBuf, T> streamCodec() {
        return this.streamCodec;
    }

    /**
     * The registered name, or null until {@link DataComponentRegistry} has seen this type. It is
     * also the NBT key the value is stored under.
     */
    public ResourceLocation id() {
        return this.id;
    }

    public boolean isPersistent() {
        return this.codec != null;
    }

    @Override
    public String toString() {
        return this.id == null ? "DataComponentType[unregistered]" : this.id.toString();
    }

    void bind(ResourceLocation id) {
        if (this.id != null) {
            throw new IllegalStateException("Already registered as " + this.id);
        }
        this.id = id;
    }

    public static final class Builder<T> {

        private NbtCodec<T> codec;
        private StreamCodec<? super ByteBuf, T> streamCodec;

        private Builder() {}

        /**
         * Makes the component survive saving and loading. A component without this is transient.
         */
        public Builder<T> persistent(NbtCodec<T> codec) {
            this.codec = codec;
            return this;
        }

        public Builder<T> networkSynchronized(StreamCodec<? super ByteBuf, T> streamCodec) {
            this.streamCodec = streamCodec;
            return this;
        }

        /**
         * Accepted for source parity with modern Minecraft. 1.12.2 stores the value in the stack's
         * NBT and re-encodes nothing, so there is no encoding to cache.
         */
        public Builder<T> cacheEncoding() {
            return this;
        }

        public DataComponentType<T> build() {
            return new DataComponentType<>(this.codec, this.streamCodec);
        }
    }
}
