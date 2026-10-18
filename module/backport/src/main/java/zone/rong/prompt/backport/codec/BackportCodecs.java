/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.codec;

import java.util.UUID;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3i;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import zone.rong.prompt.backport.network.ByteBufCodecs;
import zone.rong.prompt.backport.network.StreamCodec;

/**
 * The codecs modern Minecraft hangs off its own types as {@code Type.CODEC} and
 * {@code Type.STREAM_CODEC}. 1.12.2's classes have no such fields, so they live here.
 *
 * <p>A ported {@code BlockPos.CODEC} becomes {@code BackportCodecs.BLOCK_POS}.
 */
public final class BackportCodecs {

    /**
     * 1.12.2's {@link ResourceLocation} accepts any string, validation only arrived in 1.13. This
     * codec applies the modern character rules anyway, so a typo fails here instead of becoming a
     * resource lookup that silently finds nothing.
     */
    public static final Codec<ResourceLocation> RESOURCE_LOCATION = Codec.STRING.comapFlatMap(
        value -> {
            try {
                ResourceLocation id = new ResourceLocation(value);
                return isValid(id)
                    ? DataResult.success(id)
                    : DataResult.error(() -> "Not a valid resource location: " + value);
            } catch (RuntimeException e) {
                return DataResult.error(() -> "Not a resource location: " + value);
            }
        },
        ResourceLocation::toString);

    public static final Codec<Vec3i> VEC3I = Codec.INT_STREAM.comapFlatMap(
        stream -> fixedSize(stream, 3).map(values -> new Vec3i(values[0], values[1], values[2])),
        vec -> IntStream.of(vec.getX(), vec.getY(), vec.getZ()));

    public static final Codec<BlockPos> BLOCK_POS = Codec.INT_STREAM.comapFlatMap(
        stream -> fixedSize(stream, 3).map(values -> new BlockPos(values[0], values[1], values[2])),
        pos -> IntStream.of(pos.getX(), pos.getY(), pos.getZ()));

    public static final Codec<EnumFacing> DIRECTION = Codec.STRING.comapFlatMap(
        name -> {
            EnumFacing facing = EnumFacing.byName(name);
            return facing == null
                ? DataResult.error(() -> "Not a direction: " + name)
                : DataResult.success(facing);
        },
        EnumFacing::getName);

    /** Four ints, the way modern Minecraft stores a UUID. */
    public static final Codec<UUID> UUID_CODEC = Codec.INT_STREAM.comapFlatMap(
        stream -> fixedSize(stream, 4).map(BackportCodecs::uuidFromInts),
        uuid -> IntStream.of(uuidToInts(uuid)));

    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION_STREAM =
        ByteBufCodecs.RESOURCE_LOCATION;

    /**
     * A packed long, which is how 1.12.2 already sends a position. Cheaper than three var ints and
     * exactly what {@link BlockPos#toLong()} is for.
     */
    public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS_STREAM =
        ByteBufCodecs.LONG.map(BlockPos::fromLong, BlockPos::toLong);

    public static final StreamCodec<ByteBuf, EnumFacing> DIRECTION_STREAM =
        ByteBufCodecs.idMapper(EnumFacing::byIndex, EnumFacing::getIndex);

    public static final StreamCodec<ByteBuf, UUID> UUID_STREAM = StreamCodec.of(
        (buffer, uuid) -> {
            buffer.writeLong(uuid.getMostSignificantBits());
            buffer.writeLong(uuid.getLeastSignificantBits());
        },
        buffer -> new UUID(buffer.readLong(), buffer.readLong()));

    private BackportCodecs() {}

    /**
     * Serializes a registry entry by name. The 1.12.2 counterpart of modern Minecraft's
     * registry-backed codecs, which key off a {@code ResourceKey<Registry<T>>} that does not exist
     * here.
     */
    public static <V extends IForgeRegistryEntry<V>> Codec<V> forRegistry(IForgeRegistry<V> registry) {
        return RESOURCE_LOCATION.comapFlatMap(
            name -> {
                V value = registry.getValue(name);
                return value == null
                    ? DataResult.error(() -> "Unknown " + registry.getRegistrySuperType().getSimpleName() + " " + name)
                    : DataResult.success(value);
            },
            IForgeRegistryEntry::getRegistryName);
    }

    /**
     * A non-negative int, which Create's components use for things like a backtank's air.
     */
    public static final Codec<Integer> NON_NEGATIVE_INT = rangedInt(0, Integer.MAX_VALUE);

    public static Codec<Integer> rangedInt(int min, int max) {
        return Codec.INT.validate(value -> value >= min && value <= max
            ? DataResult.success(value)
            : DataResult.error(() -> "Value " + value + " outside range [" + min + ", " + max + "]"));
    }

    /**
     * The modern character rules: lower case alphanumerics plus {@code _ . -} in a namespace, and
     * {@code /} as well in a path.
     */
    public static boolean isValid(ResourceLocation id) {
        return isValidPart(id.getNamespace(), false) && isValidPart(id.getPath(), true);
    }

    private static boolean isValidPart(String part, boolean path) {
        if (part.isEmpty()) {
            return false;
        }
        for (int i = 0; i < part.length(); i++) {
            char character = part.charAt(i);
            boolean allowed = character >= 'a' && character <= 'z'
                || character >= '0' && character <= '9'
                || character == '_' || character == '.' || character == '-'
                || path && character == '/';
            if (!allowed) {
                return false;
            }
        }
        return true;
    }

    private static DataResult<int[]> fixedSize(IntStream stream, int size) {
        int[] values = stream.limit(size + 1L).toArray();
        return values.length == size
            ? DataResult.success(values)
            : DataResult.error(() -> "Expected " + size + " ints, got " + values.length);
    }

    private static UUID uuidFromInts(int[] values) {
        return new UUID((long) values[0] << 32 | (values[1] & 0xFFFFFFFFL),
            (long) values[2] << 32 | (values[3] & 0xFFFFFFFFL));
    }

    private static int[] uuidToInts(UUID uuid) {
        long most = uuid.getMostSignificantBits();
        long least = uuid.getLeastSignificantBits();
        return new int[] { (int) (most >> 32), (int) most, (int) (least >> 32), (int) least };
    }
}
