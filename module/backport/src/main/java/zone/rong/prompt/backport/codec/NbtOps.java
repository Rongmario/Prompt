/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.codec;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.ListBuilder;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagByteArray;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagEnd;
import net.minecraft.nbt.NBTTagFloat;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.nbt.NBTTagShort;
import net.minecraft.nbt.NBTTagString;

/**
 * {@link DynamicOps} over Minecraft 1.12.2's NBT, so {@code Codec} can read and write
 * {@link NBTBase} the way it does on modern versions.
 */
public final class NbtOps implements DynamicOps<NBTBase> {

    public static final NbtOps INSTANCE = new NbtOps();

    private static final NBTTagEnd EMPTY = new NBTTagEnd();

    private static final byte TAG_END = 0;
    private static final byte TAG_BYTE = 1;
    private static final byte TAG_SHORT = 2;
    private static final byte TAG_INT = 3;
    private static final byte TAG_LONG = 4;
    private static final byte TAG_FLOAT = 5;
    private static final byte TAG_DOUBLE = 6;
    private static final byte TAG_BYTE_ARRAY = 7;
    private static final byte TAG_STRING = 8;
    private static final byte TAG_LIST = 9;
    private static final byte TAG_COMPOUND = 10;
    private static final byte TAG_INT_ARRAY = 11;
    private static final byte TAG_LONG_ARRAY = 12;

    private NbtOps() {}

    @Override
    public NBTBase empty() {
        return EMPTY;
    }

    @Override
    public <U> U convertTo(DynamicOps<U> outOps, NBTBase input) {
        return switch (input.getId()) {
            case TAG_END -> outOps.empty();
            case TAG_BYTE -> outOps.createByte(((NBTPrimitive) input).getByte());
            case TAG_SHORT -> outOps.createShort(((NBTPrimitive) input).getShort());
            case TAG_INT -> outOps.createInt(((NBTPrimitive) input).getInt());
            case TAG_LONG -> outOps.createLong(((NBTPrimitive) input).getLong());
            case TAG_FLOAT -> outOps.createFloat(((NBTPrimitive) input).getFloat());
            case TAG_DOUBLE -> outOps.createDouble(((NBTPrimitive) input).getDouble());
            case TAG_BYTE_ARRAY -> outOps.createByteList(ByteBuffer.wrap(((NBTTagByteArray) input).getByteArray()));
            case TAG_STRING -> outOps.createString(((NBTTagString) input).getString());
            case TAG_LIST -> convertList(outOps, input);
            case TAG_COMPOUND -> convertMap(outOps, input);
            case TAG_INT_ARRAY -> outOps.createIntList(IntStream.of(((NBTTagIntArray) input).getIntArray()));
            case TAG_LONG_ARRAY -> outOps.createLongList(LongStream.of(((NBTTagLongArray) input).getLongArray()));
            default -> throw new IllegalStateException("Unknown NBT type " + input.getId());
        };
    }

    @Override
    public DataResult<Number> getNumberValue(NBTBase input) {
        return input instanceof NBTPrimitive primitive
            ? DataResult.success(primitive.getDouble())
            : DataResult.error(() -> "Not a number: " + input);
    }

    @Override
    public NBTBase createNumeric(Number value) {
        return new NBTTagDouble(value.doubleValue());
    }

    @Override
    public NBTBase createByte(byte value) {
        return new NBTTagByte(value);
    }

    @Override
    public NBTBase createShort(short value) {
        return new NBTTagShort(value);
    }

    @Override
    public NBTBase createInt(int value) {
        return new NBTTagInt(value);
    }

    @Override
    public NBTBase createLong(long value) {
        return new NBTTagLong(value);
    }

    @Override
    public NBTBase createFloat(float value) {
        return new NBTTagFloat(value);
    }

    @Override
    public NBTBase createDouble(double value) {
        return new NBTTagDouble(value);
    }

    @Override
    public NBTBase createBoolean(boolean value) {
        return new NBTTagByte((byte) (value ? 1 : 0));
    }

    @Override
    public DataResult<Boolean> getBooleanValue(NBTBase input) {
        return input instanceof NBTPrimitive primitive
            ? DataResult.success(primitive.getByte() != 0)
            : DataResult.error(() -> "Not a byte: " + input);
    }

    @Override
    public DataResult<String> getStringValue(NBTBase input) {
        return input instanceof NBTTagString string
            ? DataResult.success(string.getString())
            : DataResult.error(() -> "Not a string: " + input);
    }

    @Override
    public NBTBase createString(String value) {
        return new NBTTagString(value);
    }

    @Override
    public DataResult<NBTBase> mergeToList(NBTBase list, NBTBase value) {
        return asList(list).flatMap(tags -> {
            tags.add(value);
            return createListChecked(tags);
        });
    }

    @Override
    public DataResult<NBTBase> mergeToList(NBTBase list, List<NBTBase> values) {
        return asList(list).flatMap(tags -> {
            tags.addAll(values);
            return createListChecked(tags);
        });
    }

    @Override
    public DataResult<NBTBase> mergeToMap(NBTBase map, NBTBase key, NBTBase value) {
        if (!(map instanceof NBTTagCompound) && !(map instanceof NBTTagEnd)) {
            return DataResult.error(() -> "Not a compound: " + map, map);
        }
        if (!(key instanceof NBTTagString string)) {
            return DataResult.error(() -> "Key is not a string: " + key, map);
        }
        NBTTagCompound merged = map instanceof NBTTagCompound compound ? compound.copy() : new NBTTagCompound();
        merged.setTag(string.getString(), value);
        return DataResult.success(merged);
    }

    @Override
    public DataResult<NBTBase> mergeToMap(NBTBase map, MapLike<NBTBase> values) {
        if (!(map instanceof NBTTagCompound) && !(map instanceof NBTTagEnd)) {
            return DataResult.error(() -> "Not a compound: " + map, map);
        }
        NBTTagCompound merged = map instanceof NBTTagCompound compound ? compound.copy() : new NBTTagCompound();
        List<NBTBase> badKeys = new ArrayList<>();
        values.entries().forEach(entry -> {
            if (entry.getFirst() instanceof NBTTagString string) {
                merged.setTag(string.getString(), entry.getSecond());
            } else {
                badKeys.add(entry.getFirst());
            }
        });
        return badKeys.isEmpty()
            ? DataResult.success(merged)
            : DataResult.error(() -> "Keys are not strings: " + badKeys, merged);
    }

    @Override
    public DataResult<Stream<Pair<NBTBase, NBTBase>>> getMapValues(NBTBase input) {
        return input instanceof NBTTagCompound compound
            ? DataResult.success(compound.getKeySet()
                .stream()
                .map(key -> Pair.of(createString(key), compound.getTag(key))))
            : DataResult.error(() -> "Not a compound: " + input);
    }

    @Override
    public NBTBase createMap(Stream<Pair<NBTBase, NBTBase>> entries) {
        NBTTagCompound compound = new NBTTagCompound();
        entries.forEach(entry -> compound.setTag(((NBTTagString) entry.getFirst()).getString(), entry.getSecond()));
        return compound;
    }

    @Override
    public DataResult<Stream<NBTBase>> getStream(NBTBase input) {
        return asList(input).map(List::stream);
    }

    @Override
    public NBTBase createList(Stream<NBTBase> input) {
        List<NBTBase> tags = input.toList();
        // 1.12.2's NBTTagList is homogeneous and silently drops a mismatched element, so a
        // heterogeneous list has no NBT representation at all. Fail loudly rather than lose data.
        return createListChecked(tags).result().orElseThrow(
            () -> new IllegalArgumentException("Heterogeneous list cannot be represented in 1.12.2 NBT: " + tags));
    }

    @Override
    public DataResult<ByteBuffer> getByteBuffer(NBTBase input) {
        return input instanceof NBTTagByteArray array
            ? DataResult.success(ByteBuffer.wrap(array.getByteArray()))
            : DynamicOps.super.getByteBuffer(input);
    }

    @Override
    public NBTBase createByteList(ByteBuffer input) {
        ByteBuffer copy = input.duplicate().asReadOnlyBuffer();
        byte[] bytes = new byte[copy.remaining()];
        copy.get(bytes);
        return new NBTTagByteArray(bytes);
    }

    @Override
    public DataResult<IntStream> getIntStream(NBTBase input) {
        return input instanceof NBTTagIntArray array
            ? DataResult.success(IntStream.of(array.getIntArray()))
            : DynamicOps.super.getIntStream(input);
    }

    @Override
    public NBTBase createIntList(IntStream input) {
        return new NBTTagIntArray(input.toArray());
    }

    @Override
    public DataResult<LongStream> getLongStream(NBTBase input) {
        return input instanceof NBTTagLongArray array
            ? DataResult.success(LongStream.of(array.getLongArray()))
            : DynamicOps.super.getLongStream(input);
    }

    @Override
    public NBTBase createLongList(LongStream input) {
        return new NBTTagLongArray(input.toArray());
    }

    @Override
    public NBTBase remove(NBTBase input, String key) {
        if (!(input instanceof NBTTagCompound compound)) {
            return input;
        }
        NBTTagCompound without = new NBTTagCompound();
        compound.getKeySet().stream()
            .filter(present -> !present.equals(key))
            .forEach(present -> without.setTag(present, compound.getTag(present)));
        return without;
    }

    @Override
    public RecordBuilder<NBTBase> mapBuilder() {
        return new CompoundBuilder();
    }

    @Override
    public ListBuilder<NBTBase> listBuilder() {
        return new TagListBuilder();
    }

    @Override
    public String toString() {
        return "NBT";
    }

    /**
     * Reads any of the list-shaped tags as a mutable {@link List}. The array tags are included
     * because {@code Codec} writes them through {@code createIntList} and friends and then expects
     * to read them back as a stream.
     */
    private DataResult<List<NBTBase>> asList(NBTBase input) {
        List<NBTBase> tags = new ArrayList<>();
        switch (input.getId()) {
            case TAG_END -> { }
            case TAG_LIST -> {
                NBTTagList list = (NBTTagList) input;
                for (int i = 0; i < list.tagCount(); i++) {
                    tags.add(list.get(i));
                }
            }
            case TAG_BYTE_ARRAY -> {
                for (byte value : ((NBTTagByteArray) input).getByteArray()) {
                    tags.add(new NBTTagByte(value));
                }
            }
            case TAG_INT_ARRAY -> {
                for (int value : ((NBTTagIntArray) input).getIntArray()) {
                    tags.add(new NBTTagInt(value));
                }
            }
            case TAG_LONG_ARRAY -> {
                for (long value : ((NBTTagLongArray) input).getLongArray()) {
                    tags.add(new NBTTagLong(value));
                }
            }
            default -> {
                return DataResult.error(() -> "Not a list: " + input);
            }
        }
        return DataResult.success(tags);
    }

    private DataResult<NBTBase> createListChecked(List<NBTBase> tags) {
        if (tags.isEmpty()) {
            return DataResult.success(new NBTTagList());
        }
        byte type = tags.get(0).getId();
        for (NBTBase tag : tags) {
            if (tag.getId() != type) {
                return DataResult.error(() -> "Mismatched list types, " + type + " and " + tag.getId());
            }
        }
        NBTTagList list = new NBTTagList();
        tags.forEach(list::appendTag);
        return DataResult.success(list);
    }

    private final class CompoundBuilder extends RecordBuilder.AbstractStringBuilder<NBTBase, NBTTagCompound> {

        private CompoundBuilder() {
            super(NbtOps.this);
        }

        @Override
        protected NBTTagCompound initBuilder() {
            return new NBTTagCompound();
        }

        @Override
        protected NBTTagCompound append(String key, NBTBase value, NBTTagCompound builder) {
            builder.setTag(key, value);
            return builder;
        }

        @Override
        protected DataResult<NBTBase> build(NBTTagCompound builder, NBTBase prefix) {
            if (prefix instanceof NBTTagEnd) {
                return DataResult.success(builder);
            }
            if (!(prefix instanceof NBTTagCompound compound)) {
                return DataResult.error(() -> "Not a compound: " + prefix, prefix);
            }
            NBTTagCompound merged = compound.copy();
            builder.getKeySet().forEach(key -> merged.setTag(key, builder.getTag(key)));
            return DataResult.success(merged);
        }
    }

    private final class TagListBuilder implements ListBuilder<NBTBase> {

        private DataResult<List<NBTBase>> tags = DataResult.success(new ArrayList<>());

        @Override
        public DynamicOps<NBTBase> ops() {
            return NbtOps.this;
        }

        @Override
        public DataResult<NBTBase> build(NBTBase prefix) {
            return this.tags.flatMap(built -> {
                if (prefix instanceof NBTTagEnd) {
                    return createListChecked(built);
                }
                return asList(prefix).flatMap(existing -> {
                    existing.addAll(built);
                    return createListChecked(existing);
                });
            });
        }

        @Override
        public ListBuilder<NBTBase> add(NBTBase value) {
            this.tags = this.tags.map(built -> {
                built.add(value);
                return built;
            });
            return this;
        }

        @Override
        public ListBuilder<NBTBase> add(DataResult<NBTBase> value) {
            this.tags = this.tags.apply2stable((built, added) -> {
                List<NBTBase> copy = new ArrayList<>(built);
                copy.add(added);
                return copy;
            }, value);
            return this;
        }

        @Override
        public ListBuilder<NBTBase> withErrorsFrom(DataResult<?> result) {
            this.tags = this.tags.flatMap(built -> result.map(ignored -> built));
            return this;
        }

        @Override
        public ListBuilder<NBTBase> mapError(java.util.function.UnaryOperator<String> onError) {
            this.tags = this.tags.mapError(onError);
            return this;
        }
    }

    @Override
    public DataResult<MapLike<NBTBase>> getMap(NBTBase input) {
        if (!(input instanceof NBTTagCompound compound)) {
            return DataResult.error(() -> "Not a compound: " + input);
        }
        return DataResult.success(new MapLike<>() {

            @Override
            public NBTBase get(NBTBase key) {
                return key instanceof NBTTagString string ? this.get(string.getString()) : null;
            }

            @Override
            public NBTBase get(String key) {
                return compound.getTag(key);
            }

            @Override
            public Stream<Pair<NBTBase, NBTBase>> entries() {
                return compound.getKeySet()
                    .stream()
                    .map(key -> Pair.of(createString(key), compound.getTag(key)));
            }

            @Override
            public String toString() {
                return "MapLike[" + compound + "]";
            }
        });
    }
}
