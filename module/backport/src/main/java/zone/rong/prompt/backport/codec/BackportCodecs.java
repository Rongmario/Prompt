/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.codec;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.network.ByteBufCodecs;
import zone.rong.prompt.backport.network.StreamCodec;

/**
 * The codecs modern Minecraft hangs off its own types as {@code Type.CODEC} and
 * {@code Type.STREAM_CODEC}. 1.12.2's classes have no such fields, so they live here.
 *
 * <p>A ported {@code BlockPos.CODEC} becomes {@code BackportCodecs.BLOCK_POS}.
 */
public final class BackportCodecs {

    public static final NbtCodec<BlockPos> BLOCK_POS = NbtCodec.of(
        pos -> new NBTTagIntArray(new int[] { pos.getX(), pos.getY(), pos.getZ() }),
        tag -> tag instanceof NBTTagIntArray array && array.getIntArray().length == 3
            ? new BlockPos(array.getIntArray()[0], array.getIntArray()[1], array.getIntArray()[2])
            : null);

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
}
