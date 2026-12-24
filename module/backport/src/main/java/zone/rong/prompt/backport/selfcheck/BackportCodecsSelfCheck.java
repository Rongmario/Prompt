/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.init.Bootstrap;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.backport.codec.BackportCodecs;
import zone.rong.prompt.backport.codec.NbtOps;
import zone.rong.prompt.backport.network.StreamCodec;

public final class BackportCodecsSelfCheck {

    private BackportCodecsSelfCheck() {}

    static void run() {
        Bootstrap.register();
        resourceLocations();
        positions();
        directions();
        uuids();
        rangedInts();
        // forRegistry is not covered here: ForgeRegistries needs a Forge run to populate, so the
        // first content registration is what exercises it.
    }

    private static void resourceLocations() {
        ResourceLocation id = new ResourceLocation("prompt", "cogwheel");
        assert id.equals(roundTrip(BackportCodecs.RESOURCE_LOCATION, id));
        assert id.equals(roundTripStream(BackportCodecs.RESOURCE_LOCATION_STREAM, id));
        // 1.12.2 itself accepts any string here, so the codec is the only thing that catches a typo.
        for (String invalid : new String[] { "Not Valid", "prompt: belt", "", "prompt:", "prompt:a b" }) {
            assert BackportCodecs.RESOURCE_LOCATION.parse(NbtOps.INSTANCE, NbtOps.INSTANCE.createString(invalid))
                .isError() : "expected a rejection for " + invalid;
        }
        // 1.12.2 lower cases both parts in the constructor, so case is normalised, not rejected.
        assert new ResourceLocation("prompt:cogwheel")
            .equals(roundTrip(BackportCodecs.RESOURCE_LOCATION, new ResourceLocation("prompt:Cogwheel")));
        assert new ResourceLocation("prompt:block/cogwheel")
            .equals(roundTrip(BackportCodecs.RESOURCE_LOCATION, new ResourceLocation("prompt:block/cogwheel")))
            : "a slash is valid in a path";
    }

    private static void positions() {
        for (BlockPos pos : new BlockPos[] {
            BlockPos.ORIGIN,
            new BlockPos(1, 2, 3),
            new BlockPos(-30000000, -2048, 30000000)
        }) {
            assert pos.equals(roundTrip(BackportCodecs.BLOCK_POS, pos)) : "codec " + pos;
            assert pos.equals(roundTripStream(BackportCodecs.BLOCK_POS_STREAM, pos)) : "stream " + pos;
        }
        // Three ints, not two, and not four.
        DataResult<BlockPos> short2 = BackportCodecs.BLOCK_POS.parse(NbtOps.INSTANCE,
            NbtOps.INSTANCE.createIntList(java.util.stream.IntStream.of(1, 2)));
        assert short2.isError() : "a two-int list is not a position";
    }

    private static void directions() {
        for (EnumFacing facing : EnumFacing.values()) {
            assert facing == roundTrip(BackportCodecs.DIRECTION, facing);
            assert facing == roundTripStream(BackportCodecs.DIRECTION_STREAM, facing);
        }
        assert BackportCodecs.DIRECTION.parse(NbtOps.INSTANCE, NbtOps.INSTANCE.createString("sideways")).isError();
    }

    private static void uuids() {
        for (int i = 0; i < 8; i++) {
            UUID uuid = UUID.randomUUID();
            assert uuid.equals(roundTrip(BackportCodecs.UUID_CODEC, uuid)) : "codec " + uuid;
            assert uuid.equals(roundTripStream(BackportCodecs.UUID_STREAM, uuid)) : "stream " + uuid;
        }
        UUID edge = new UUID(-1L, 0L);
        assert edge.equals(roundTrip(BackportCodecs.UUID_CODEC, edge)) : "sign extension in the int packing";
    }

    private static void rangedInts() {
        assert roundTrip(BackportCodecs.NON_NEGATIVE_INT, 0) == 0;
        assert roundTrip(BackportCodecs.NON_NEGATIVE_INT, 150) == 150;
        assert BackportCodecs.NON_NEGATIVE_INT.parse(NbtOps.INSTANCE, NbtOps.INSTANCE.createInt(-1)).isError();
        assert BackportCodecs.rangedInt(1, 4).parse(NbtOps.INSTANCE, NbtOps.INSTANCE.createInt(5)).isError();
    }

    private static <V> V roundTrip(Codec<V> codec, V value) {
        NBTBase encoded = codec.encodeStart(NbtOps.INSTANCE, value)
            .getOrThrow(message -> new AssertionError("encode: " + message));
        return codec.parse(NbtOps.INSTANCE, encoded)
            .getOrThrow(message -> new AssertionError("decode: " + message));
    }

    private static <V> V roundTripStream(StreamCodec<ByteBuf, V> codec, V value) {
        ByteBuf buffer = Unpooled.buffer();
        codec.encode(buffer, value);
        V decoded = codec.decode(buffer);
        assert buffer.readableBytes() == 0 : "codec left " + buffer.readableBytes() + " bytes unread";
        return decoded;
    }
}
