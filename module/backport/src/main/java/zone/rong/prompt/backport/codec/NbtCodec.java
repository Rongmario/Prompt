/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.codec;

import java.util.function.Function;

import net.minecraft.nbt.NBTBase;

/**
 * Turns a value into an NBT tag and back.
 *
 * <p>Prompt carries this until it moves to Cleanroom 0.8.0, where Strata and Marshal replace it.
 */
public interface NbtCodec<T> {

    NBTBase write(T value);

    /**
     * @return the value, or null when the tag does not hold one
     */
    T read(NBTBase tag);

    static <T> NbtCodec<T> of(Function<T, NBTBase> writer, Function<NBTBase, T> reader) {
        return new NbtCodec<>() {

            @Override
            public NBTBase write(T value) {
                return writer.apply(value);
            }

            @Override
            public T read(NBTBase tag) {
                return reader.apply(tag);
            }
        };
    }
}
