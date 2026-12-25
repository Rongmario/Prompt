/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.UUID;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.codec.BackportCodecs;
import zone.rong.prompt.backport.network.StreamCodec;

public final class BackportCodecsSelfCheck {

    private BackportCodecsSelfCheck() {}

    static void run() {
        Bootstrap.register();
        resourceLocations();
        positions();
        directions();
        uuids();
    }

    private static void resourceLocations() {
        ResourceLocation id = new ResourceLocation("prompt", "cogwheel");
        assert id.equals(roundTripStream(BackportCodecs.RESOURCE_LOCATION_STREAM, id));
    }

    private static void positions() {
        for (BlockPos pos : new BlockPos[] {
            BlockPos.ORIGIN,
            new BlockPos(1, 2, 3),
            new BlockPos(-30000000, -2048, 30000000)
        }) {
            assert pos.equals(BackportCodecs.BLOCK_POS.read(BackportCodecs.BLOCK_POS.write(pos))) : "codec " + pos;
            assert pos.equals(roundTripStream(BackportCodecs.BLOCK_POS_STREAM, pos)) : "stream " + pos;
        }
        // Three ints in an int array, nothing else.
        assert BackportCodecs.BLOCK_POS.read(new NBTTagIntArray(new int[] { 1, 2 })) == null;
        assert BackportCodecs.BLOCK_POS.read(new NBTTagString("1, 2, 3")) == null;
    }

    private static void directions() {
        for (EnumFacing facing : EnumFacing.values()) {
            assert facing == roundTripStream(BackportCodecs.DIRECTION_STREAM, facing);
        }
    }

    private static void uuids() {
        for (int i = 0; i < 8; i++) {
            UUID uuid = UUID.randomUUID();
            assert uuid.equals(roundTripStream(BackportCodecs.UUID_STREAM, uuid)) : "stream " + uuid;
        }
    }

    private static <V> V roundTripStream(StreamCodec<ByteBuf, V> codec, V value) {
        ByteBuf buffer = Unpooled.buffer();
        codec.encode(buffer, value);
        V decoded = codec.decode(buffer);
        assert buffer.readableBytes() == 0 : "codec left " + buffer.readableBytes() + " bytes unread";
        return decoded;
    }
}
