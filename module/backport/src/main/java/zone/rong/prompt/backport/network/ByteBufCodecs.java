/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.network;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTSizeTracker;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import zone.rong.prompt.backport.codec.NbtOps;

/**
 * The primitive and collection {@link StreamCodec}s, as Minecraft's own {@code ByteBufCodecs} offers
 * them. Everything here reads and writes a plain netty {@link ByteBuf}, so a
 * {@code net.minecraft.network.PacketBuffer} works wherever one of these is expected.
 */
public final class ByteBufCodecs {

    /** Matches vanilla's cap for a network NBT payload. */
    private static final long MAX_NBT_SIZE = 2097152L;

    private static final int MAX_STRING_LENGTH = 32767;

    public static final StreamCodec<ByteBuf, Boolean> BOOL =
        StreamCodec.of((buffer, value) -> buffer.writeBoolean(value), ByteBuf::readBoolean);

    public static final StreamCodec<ByteBuf, Byte> BYTE =
        StreamCodec.of((buffer, value) -> buffer.writeByte(value), ByteBuf::readByte);

    public static final StreamCodec<ByteBuf, Short> SHORT =
        StreamCodec.of((buffer, value) -> buffer.writeShort(value), ByteBuf::readShort);

    public static final StreamCodec<ByteBuf, Integer> UNSIGNED_SHORT =
        StreamCodec.of((buffer, value) -> buffer.writeShort(value), ByteBuf::readUnsignedShort);

    public static final StreamCodec<ByteBuf, Integer> INT =
        StreamCodec.of((buffer, value) -> buffer.writeInt(value), ByteBuf::readInt);

    public static final StreamCodec<ByteBuf, Integer> VAR_INT =
        StreamCodec.of(ByteBufCodecs::writeVarInt, ByteBufCodecs::readVarInt);

    public static final StreamCodec<ByteBuf, Long> LONG =
        StreamCodec.of((buffer, value) -> buffer.writeLong(value), ByteBuf::readLong);

    public static final StreamCodec<ByteBuf, Long> VAR_LONG =
        StreamCodec.of(ByteBufCodecs::writeVarLong, ByteBufCodecs::readVarLong);

    public static final StreamCodec<ByteBuf, Float> FLOAT =
        StreamCodec.of((buffer, value) -> buffer.writeFloat(value), ByteBuf::readFloat);

    public static final StreamCodec<ByteBuf, Double> DOUBLE =
        StreamCodec.of((buffer, value) -> buffer.writeDouble(value), ByteBuf::readDouble);

    public static final StreamCodec<ByteBuf, byte[]> BYTE_ARRAY = byteArray(Integer.MAX_VALUE);

    public static final StreamCodec<ByteBuf, String> STRING_UTF = stringUtf(MAX_STRING_LENGTH);

    public static final StreamCodec<ByteBuf, NBTTagCompound> COMPOUND_TAG = StreamCodec.of(
        ByteBufCodecs::writeNbt,
        buffer -> readNbt(buffer, MAX_NBT_SIZE));

    /**
     * Any tag, not only a compound. 1.12.2's NBT stream format carries no type byte for a bare
     * value, so the tag travels wrapped in a single-entry compound.
     */
    public static final StreamCodec<ByteBuf, NBTBase> TAG = COMPOUND_TAG.map(
        compound -> compound.getTag("v"),
        tag -> {
            NBTTagCompound wrapper = new NBTTagCompound();
            wrapper.setTag("v", tag);
            return wrapper;
        });

    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION =
        STRING_UTF.map(ResourceLocation::new, ResourceLocation::toString);

    private ByteBufCodecs() {}

    public static StreamCodec<ByteBuf, byte[]> byteArray(int maxLength) {
        return StreamCodec.of((buffer, value) -> {
            if (value.length > maxLength) {
                throw new IllegalArgumentException("Byte array too long, " + value.length + " > " + maxLength);
            }
            writeVarInt(buffer, value.length);
            buffer.writeBytes(value);
        }, buffer -> {
            int length = readVarInt(buffer);
            if (length > maxLength) {
                throw new IllegalStateException("Byte array too long, " + length + " > " + maxLength);
            }
            byte[] bytes = new byte[length];
            buffer.readBytes(bytes);
            return bytes;
        });
    }

    public static StreamCodec<ByteBuf, String> stringUtf(int maxLength) {
        return StreamCodec.of((buffer, value) -> {
            if (value.length() > maxLength) {
                throw new IllegalArgumentException("String too long, " + value.length() + " > " + maxLength);
            }
            byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
            writeVarInt(buffer, bytes.length);
            buffer.writeBytes(bytes);
        }, buffer -> {
            int length = readVarInt(buffer);
            // A UTF-8 code point is at most 3 bytes in the BMP, which is the bound vanilla uses.
            if (length > maxLength * 3) {
                throw new IllegalStateException("String too long, " + length + " bytes");
            }
            String value = buffer.toString(buffer.readerIndex(), length, StandardCharsets.UTF_8);
            buffer.readerIndex(buffer.readerIndex() + length);
            if (value.length() > maxLength) {
                throw new IllegalStateException("String too long, " + value.length() + " > " + maxLength);
            }
            return value;
        });
    }

    public static <B, V, C extends java.util.Collection<V>> StreamCodec<B, C> collection(
        IntFunction<C> factory, StreamCodec<? super B, V> element) {
        return collection(factory, element, Integer.MAX_VALUE);
    }

    public static <B, V, C extends java.util.Collection<V>> StreamCodec<B, C> collection(
        IntFunction<C> factory, StreamCodec<? super B, V> element, int maxSize) {
        return StreamCodec.of((buffer, value) -> {
            if (value.size() > maxSize) {
                throw new IllegalArgumentException("Collection too large, " + value.size() + " > " + maxSize);
            }
            writeVarInt(asByteBuf(buffer), value.size());
            for (V entry : value) {
                element.encode(buffer, entry);
            }
        }, buffer -> {
            int size = readVarInt(asByteBuf(buffer));
            if (size > maxSize) {
                throw new IllegalStateException("Collection too large, " + size + " > " + maxSize);
            }
            C result = factory.apply(size);
            for (int i = 0; i < size; i++) {
                result.add(element.decode(buffer));
            }
            return result;
        });
    }

    public static <B, V> StreamCodec<B, List<V>> list(StreamCodec<? super B, V> element) {
        return collection(ArrayList::new, element);
    }

    public static <B, V> StreamCodec<B, List<V>> list(StreamCodec<? super B, V> element, int maxSize) {
        return collection(ArrayList::new, element, maxSize);
    }

    public static <B, K, V> StreamCodec<B, Map<K, V>> map(IntFunction<? extends Map<K, V>> factory,
                                                          StreamCodec<? super B, K> key,
                                                          StreamCodec<? super B, V> value) {
        return map(factory, key, value, Integer.MAX_VALUE);
    }

    public static <B, K, V> StreamCodec<B, Map<K, V>> map(IntFunction<? extends Map<K, V>> factory,
                                                          StreamCodec<? super B, K> key,
                                                          StreamCodec<? super B, V> value,
                                                          int maxSize) {
        return StreamCodec.of((buffer, entries) -> {
            if (entries.size() > maxSize) {
                throw new IllegalArgumentException("Map too large, " + entries.size() + " > " + maxSize);
            }
            writeVarInt(asByteBuf(buffer), entries.size());
            entries.forEach((k, v) -> {
                key.encode(buffer, k);
                value.encode(buffer, v);
            });
        }, buffer -> {
            int size = readVarInt(asByteBuf(buffer));
            if (size > maxSize) {
                throw new IllegalStateException("Map too large, " + size + " > " + maxSize);
            }
            Map<K, V> entries = factory.apply(size);
            for (int i = 0; i < size; i++) {
                entries.put(key.decode(buffer), value.decode(buffer));
            }
            return entries;
        });
    }

    public static <B, K, V> StreamCodec<B, Map<K, V>> map(StreamCodec<? super B, K> key,
                                                          StreamCodec<? super B, V> value) {
        return map(Object2ObjectLinkedOpenHashMap::new, key, value);
    }

    public static <B, V> StreamCodec<B, Optional<V>> optional(StreamCodec<? super B, V> present) {
        return StreamCodec.of((buffer, value) -> {
            ByteBuf raw = asByteBuf(buffer);
            raw.writeBoolean(value.isPresent());
            value.ifPresent(inner -> present.encode(buffer, inner));
        }, buffer -> asByteBuf(buffer).readBoolean()
            ? Optional.of(present.decode(buffer))
            : Optional.empty());
    }

    /**
     * Sends a value as its numeric id, for anything with a dense id space.
     */
    public static <B, V> StreamCodec<B, V> idMapper(IntFunction<V> byId, ToIntFunction<V> toId) {
        return StreamCodec.of(
            (buffer, value) -> writeVarInt(asByteBuf(buffer), toId.applyAsInt(value)),
            buffer -> {
                int id = readVarInt(asByteBuf(buffer));
                V value = byId.apply(id);
                if (value == null) {
                    throw new IllegalStateException("Unknown id " + id);
                }
                return value;
            });
    }

    /**
     * Sends a registry entry by name. Diverges from Minecraft's own signature, which takes a
     * {@code ResourceKey<Registry<T>>}, because on 1.12.2 the registry object itself is the handle.
     * <p>Names rather than numeric ids: {@link IForgeRegistry} exposes no int id without casting to
     * Forge's implementation class, and a name cannot desync. The traffic difference does not
     * matter at the handful of call sites that need this.
     */
    public static <B, V extends IForgeRegistryEntry<V>> StreamCodec<B, V> registry(IForgeRegistry<V> registry) {
        return StreamCodec.of(
            (buffer, value) -> RESOURCE_LOCATION.encode(asByteBuf(buffer), value.getRegistryName()),
            buffer -> {
                ResourceLocation name = RESOURCE_LOCATION.decode(asByteBuf(buffer));
                V value = registry.getValue(name);
                if (value == null) {
                    throw new IllegalStateException("Unknown registry entry " + name);
                }
                return value;
            });
    }

    /**
     * Bridges a Mojang {@code Codec} onto the network, encoding through NBT.
     */
    public static <B, V> StreamCodec<B, V> fromCodec(Codec<V> codec) {
        return StreamCodec.of((buffer, value) -> {
            NBTBase encoded = codec.encodeStart(NbtOps.INSTANCE, value)
                .getOrThrow(message -> new IllegalArgumentException("Failed to encode: " + message));
            TAG.encode(asByteBuf(buffer), encoded);
        }, buffer -> codec.parse(NbtOps.INSTANCE, TAG.decode(asByteBuf(buffer)))
            .getOrThrow(message -> new IllegalStateException("Failed to decode: " + message)));
    }

    public static void writeVarInt(ByteBuf buffer, int value) {
        while ((value & -128) != 0) {
            buffer.writeByte(value & 127 | 128);
            value >>>= 7;
        }
        buffer.writeByte(value);
    }

    public static int readVarInt(ByteBuf buffer) {
        int value = 0;
        int shift = 0;
        byte read;
        do {
            read = buffer.readByte();
            value |= (read & 127) << shift++ * 7;
            if (shift > 5) {
                throw new IllegalStateException("VarInt too big");
            }
        } while ((read & 128) == 128);
        return value;
    }

    public static void writeVarLong(ByteBuf buffer, long value) {
        while ((value & -128L) != 0L) {
            buffer.writeByte((int) (value & 127L) | 128);
            value >>>= 7;
        }
        buffer.writeByte((int) value);
    }

    public static long readVarLong(ByteBuf buffer) {
        long value = 0L;
        int shift = 0;
        byte read;
        do {
            read = buffer.readByte();
            value |= (long) (read & 127) << shift++ * 7;
            if (shift > 10) {
                throw new IllegalStateException("VarLong too big");
            }
        } while ((read & 128) == 128);
        return value;
    }

    private static void writeNbt(ByteBuf buffer, NBTTagCompound compound) {
        try (DataOutputStream stream = new DataOutputStream(new ByteBufOutputStream(buffer))) {
            CompressedStreamTools.write(compound, stream);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write NBT to a buffer", e);
        }
    }

    private static NBTTagCompound readNbt(ByteBuf buffer, long maxSize) {
        try (DataInputStream stream = new DataInputStream(new ByteBufInputStream(buffer))) {
            return CompressedStreamTools.read(stream, new NBTSizeTracker(maxSize));
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read NBT from a buffer", e);
        }
    }

    /**
     * The collection and map codecs take a generic buffer so they compose with codecs that need a
     * richer one, but their own framing is a varint, which only needs a {@link ByteBuf}.
     */
    private static ByteBuf asByteBuf(Object buffer) {
        if (buffer instanceof ByteBuf raw) {
            return raw;
        }
        throw new IllegalArgumentException("Expected a ByteBuf, got " + buffer.getClass().getName());
    }
}
