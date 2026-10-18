/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import zone.rong.prompt.backport.codec.NbtOps;

/**
 * Run with {@code ./gradlew selfCheck}. Asserts have to be on, which that task does.
 */
public final class NbtOpsSelfCheck {

    private NbtOpsSelfCheck() {}

    private record Widget(String name, int count, boolean enabled, List<Integer> sizes) {

        static final Codec<Widget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(Widget::name),
            Codec.INT.fieldOf("count").forGetter(Widget::count),
            Codec.BOOL.fieldOf("enabled").forGetter(Widget::enabled),
            Codec.INT.listOf().fieldOf("sizes").forGetter(Widget::sizes)
        ).apply(instance, Widget::new));
    }

    public static void main(String[] args) {
        records();
        primitives();
        lists();
        maps();
        heterogeneousListIsRejected();
        crossOps();
        System.out.println("NbtOps self-check passed");
    }

    private static void records() {
        Widget widget = new Widget("cogwheel", 7, true, List.of(1, 2, 3));
        NBTBase encoded = unwrap(Widget.CODEC.encodeStart(NbtOps.INSTANCE, widget));
        assert encoded instanceof NBTTagCompound : "record encodes to a compound, got " + encoded;

        NBTTagCompound compound = (NBTTagCompound) encoded;
        assert "cogwheel".equals(compound.getString("name")) : compound;
        assert compound.getInteger("count") == 7 : compound;
        // Codec.BOOL writes a byte, the way vanilla NBT does.
        assert compound.getTag("enabled") instanceof NBTTagByte : compound;

        Widget decoded = unwrap(Widget.CODEC.parse(NbtOps.INSTANCE, encoded));
        assert widget.equals(decoded) : decoded;
    }

    private static void primitives() {
        assert unwrap(Codec.STRING.encodeStart(NbtOps.INSTANCE, "x")) instanceof NBTTagString;
        assert unwrap(Codec.INT.encodeStart(NbtOps.INSTANCE, 5)) instanceof NBTTagInt;
        assert unwrap(Codec.LONG.parse(NbtOps.INSTANCE, NbtOps.INSTANCE.createLong(9L))) == 9L;
        // Numbers are widened, so an int tag still reads as a double.
        assert unwrap(Codec.DOUBLE.parse(NbtOps.INSTANCE, new NBTTagInt(3))) == 3.0D;
        assert Codec.STRING.parse(NbtOps.INSTANCE, new NBTTagInt(1)).isError() : "int is not a string";
    }

    private static void lists() {
        List<String> names = List.of("a", "b", "c");
        NBTBase encoded = unwrap(Codec.STRING.listOf().encodeStart(NbtOps.INSTANCE, names));
        assert encoded instanceof NBTTagList list && list.tagCount() == 3 : encoded;
        assert names.equals(unwrap(Codec.STRING.listOf().parse(NbtOps.INSTANCE, encoded)));

        // Int and long lists go through the array tags, and have to read back as lists.
        assert List.of(1, 2).equals(roundTrip(Codec.INT.listOf(), List.of(1, 2)));
        assert List.of(1L, 2L).equals(roundTrip(Codec.LONG.listOf(), List.of(1L, 2L)));
        assert List.<String>of().equals(roundTrip(Codec.STRING.listOf(), List.of()));
    }

    private static void maps() {
        Map<String, Integer> counts = Map.of("a", 1, "b", 2);
        Codec<Map<String, Integer>> codec = Codec.unboundedMap(Codec.STRING, Codec.INT);
        NBTBase encoded = unwrap(codec.encodeStart(NbtOps.INSTANCE, counts));
        assert encoded instanceof NBTTagCompound : encoded;
        assert counts.equals(unwrap(codec.parse(NbtOps.INSTANCE, encoded)));

        NBTTagCompound compound = (NBTTagCompound) encoded;
        NBTBase without = NbtOps.INSTANCE.remove(compound, "a");
        assert without instanceof NBTTagCompound stripped && !stripped.hasKey("a") && stripped.hasKey("b") : without;
        assert compound.hasKey("a") : "remove must not mutate its input";
    }

    private static void heterogeneousListIsRejected() {
        DataResult<NBTBase> merged = NbtOps.INSTANCE
            .mergeToList(new NBTTagList(), new NBTTagInt(1))
            .flatMap(list -> NbtOps.INSTANCE.mergeToList(list, new NBTTagString("x")));
        assert merged.isError() : "1.12.2 NBT lists are homogeneous, mixing types has to fail";
    }

    private static void crossOps() {
        Codec<Map<String, Integer>> codec = Codec.unboundedMap(Codec.STRING, Codec.INT);
        Map<String, Integer> counts = Map.of("teeth", 8, "speed", 16);
        NBTBase asNbt = unwrap(codec.encodeStart(NbtOps.INSTANCE, counts));
        var asJson = NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, asNbt);
        assert counts.equals(unwrap(codec.parse(JsonOps.INSTANCE, asJson))) : "conversion lost data";

        // Known limitation, and the same on modern versions: NBT has no boolean, so a byte
        // converts to a JSON number, which Codec.BOOL then refuses. Booleans do not survive a
        // round trip through another DynamicOps. Within NbtOps they are fine, see records().
        var boolAsJson = NbtOps.INSTANCE.convertTo(JsonOps.INSTANCE, NbtOps.INSTANCE.createBoolean(true));
        assert Codec.BOOL.parse(JsonOps.INSTANCE, boolAsJson).isError() : "expected the byte to read as a number";
    }

    private static <T> List<T> roundTrip(Codec<List<T>> codec, List<T> value) {
        return unwrap(codec.parse(NbtOps.INSTANCE, unwrap(codec.encodeStart(NbtOps.INSTANCE, value))));
    }

    private static <T> T unwrap(DataResult<T> result) {
        return result.getOrThrow(message -> new AssertionError(message));
    }
}
