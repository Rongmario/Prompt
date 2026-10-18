/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.backport.network.ByteBufCodecs;
import zone.rong.prompt.backport.network.StreamCodec;

public final class StreamCodecSelfCheck {

    private StreamCodecSelfCheck() {}

    private record Setting(String name, int speed, boolean inverted) {

        static final StreamCodec<ByteBuf, Setting> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF, Setting::name,
            ByteBufCodecs.VAR_INT, Setting::speed,
            ByteBufCodecs.BOOL, Setting::inverted,
            Setting::new);
    }

    static void run() {
        primitives();
        varInts();
        composite();
        collections();
        nbt();
        unitAndMap();
        dispatch();
        codecBridge();
        fullyConsumed();
    }

    private static void primitives() {
        assert roundTrip(ByteBufCodecs.BOOL, true);
        assert roundTrip(ByteBufCodecs.INT, Integer.MIN_VALUE) == Integer.MIN_VALUE;
        assert roundTrip(ByteBufCodecs.LONG, Long.MAX_VALUE) == Long.MAX_VALUE;
        assert roundTrip(ByteBufCodecs.FLOAT, 1.5F) == 1.5F;
        assert roundTrip(ByteBufCodecs.DOUBLE, -0.25D) == -0.25D;
        assert "a string".equals(roundTrip(ByteBufCodecs.STRING_UTF, "a string"));
        // Multi-byte UTF-8, because the length prefix counts bytes and the bound counts chars.
        assert "ポンプ".equals(roundTrip(ByteBufCodecs.STRING_UTF, "ポンプ"));
        assert new ResourceLocation("create:cogwheel")
            .equals(roundTrip(ByteBufCodecs.RESOURCE_LOCATION, new ResourceLocation("create:cogwheel")));
    }

    private static void varInts() {
        for (int value : new int[] { 0, 1, 127, 128, 16383, 16384, Integer.MAX_VALUE, -1, Integer.MIN_VALUE }) {
            assert roundTrip(ByteBufCodecs.VAR_INT, value) == value : "var int " + value;
        }
        for (long value : new long[] { 0L, 127L, 128L, Long.MAX_VALUE, -1L, Long.MIN_VALUE }) {
            assert roundTrip(ByteBufCodecs.VAR_LONG, value) == value : "var long " + value;
        }
        // A small positive var int has to be shorter than a fixed int, else the encoding is wrong.
        ByteBuf buffer = Unpooled.buffer();
        ByteBufCodecs.VAR_INT.encode(buffer, 5);
        assert buffer.readableBytes() == 1 : "var int 5 took " + buffer.readableBytes() + " bytes";
    }

    private static void composite() {
        Setting setting = new Setting("mixer", 64, true);
        assert setting.equals(roundTrip(Setting.CODEC, setting));
    }

    private static void collections() {
        StreamCodec<ByteBuf, List<String>> list = ByteBufCodecs.list(ByteBufCodecs.STRING_UTF);
        assert List.of("a", "b").equals(roundTrip(list, List.of("a", "b")));
        assert List.<String>of().equals(roundTrip(list, List.of()));

        StreamCodec<ByteBuf, Map<String, Integer>> map =
            ByteBufCodecs.map(ByteBufCodecs.STRING_UTF, ByteBufCodecs.VAR_INT);
        assert Map.of("a", 1, "b", 2).equals(roundTrip(map, Map.of("a", 1, "b", 2)));

        StreamCodec<ByteBuf, Optional<String>> optional = ByteBufCodecs.optional(ByteBufCodecs.STRING_UTF);
        assert Optional.of("x").equals(roundTrip(optional, Optional.of("x")));
        assert roundTrip(optional, Optional.empty()).isEmpty();

        byte[] bytes = { 1, 2, 3 };
        assert java.util.Arrays.equals(bytes, roundTrip(ByteBufCodecs.BYTE_ARRAY, bytes));
    }

    private static void nbt() {
        NBTTagCompound compound = new NBTTagCompound();
        compound.setString("name", "cogwheel");
        compound.setInteger("teeth", 8);
        assert compound.equals(roundTrip(ByteBufCodecs.COMPOUND_TAG, compound));
        // TAG carries a bare value, which 1.12.2's stream format cannot hold unwrapped.
        assert roundTrip(ByteBufCodecs.TAG, compound.getTag("name")).equals(compound.getTag("name"));
    }

    private static void unitAndMap() {
        StreamCodec<ByteBuf, String> unit = StreamCodec.unit("only");
        ByteBuf buffer = Unpooled.buffer();
        unit.encode(buffer, "only");
        assert buffer.readableBytes() == 0 : "unit must write nothing";
        assert "only".equals(unit.decode(buffer));

        boolean threw = false;
        try {
            unit.encode(Unpooled.buffer(), "other");
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "unit must reject a value it cannot represent";

        StreamCodec<ByteBuf, Integer> lengths = ByteBufCodecs.STRING_UTF.map(String::length, "x"::repeat);
        assert roundTrip(lengths, 4) == 4;
    }

    private static void dispatch() {
        StreamCodec<ByteBuf, Shape> codec = ByteBufCodecs.STRING_UTF.dispatch(Shape::kind, kind -> switch (kind) {
            case "box" -> Box.CODEC;
            case "ball" -> Ball.CODEC;
            default -> throw new IllegalStateException("Unknown kind " + kind);
        });
        assert new Box(2).equals(roundTrip(codec, new Box(2)));
        assert new Ball(3.5F).equals(roundTrip(codec, new Ball(3.5F)));
    }

    private static void codecBridge() {
        StreamCodec<ByteBuf, List<Integer>> bridged = ByteBufCodecs.fromCodec(Codec.INT.listOf());
        assert List.of(1, 2, 3).equals(roundTrip(bridged, List.of(1, 2, 3)));
    }

    /** A codec that leaves bytes behind, or reads past its own, is a desync waiting to happen. */
    private static void fullyConsumed() {
        ByteBuf buffer = Unpooled.buffer();
        Setting.CODEC.encode(buffer, new Setting("saw", 1, false));
        ByteBufCodecs.VAR_INT.encode(buffer, 99);
        Setting.CODEC.decode(buffer);
        assert ByteBufCodecs.VAR_INT.decode(buffer) == 99 : "composite read the wrong number of bytes";
        assert buffer.readableBytes() == 0 : buffer.readableBytes() + " bytes left over";
    }

    private static <V> V roundTrip(StreamCodec<ByteBuf, V> codec, V value) {
        ByteBuf buffer = Unpooled.buffer();
        codec.encode(buffer, value);
        V decoded = codec.decode(buffer);
        assert buffer.readableBytes() == 0 : "codec left " + buffer.readableBytes() + " bytes unread";
        return decoded;
    }

    private sealed interface Shape {

        String kind();

    }

    private record Box(int size) implements Shape {

        static final StreamCodec<ByteBuf, Box> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Box::size, Box::new);

        @Override
        public String kind() {
            return "box";
        }
    }

    private record Ball(float radius) implements Shape {

        static final StreamCodec<ByteBuf, Ball> CODEC =
            StreamCodec.composite(ByteBufCodecs.FLOAT, Ball::radius, Ball::new);

        @Override
        public String kind() {
            return "ball";
        }
    }
}
