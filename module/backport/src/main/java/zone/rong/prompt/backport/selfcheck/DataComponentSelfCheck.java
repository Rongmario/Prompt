/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.backport.selfcheck;

import java.util.Collections;
import java.util.List;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.util.ResourceLocation;
import zone.rong.prompt.backport.codec.NbtCodec;
import zone.rong.prompt.backport.component.DataComponentRegistry;
import zone.rong.prompt.backport.component.DataComponentType;
import zone.rong.prompt.backport.component.DataComponents;
import zone.rong.prompt.backport.network.ByteBufCodecs;
import zone.rong.prompt.backport.util.Unit;

public final class DataComponentSelfCheck {

    private static final NbtCodec<Integer> INT = NbtCodec.of(NBTTagInt::new,
        tag -> tag instanceof NBTTagInt number ? number.getInt() : null);

    // The checks only need a second value type, so this list codec keeps the size and "a" entries.
    private static final NbtCodec<List<String>> NAME_LIST = NbtCodec.of(
        names -> new NBTTagByte((byte) names.size()),
        tag -> tag instanceof NBTTagByte count ? Collections.nCopies(count.getByte(), "a") : null);

    private static final DataComponentType<Integer> AIR = DataComponentRegistry.register(
        new ResourceLocation("prompt:selfcheck_air"),
        DataComponentType.<Integer>builder()
            .persistent(INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .build());

    private static final DataComponentType<List<String>> NAMES = DataComponentRegistry.register(
        new ResourceLocation("prompt:selfcheck_names"),
        DataComponentType.<List<String>>builder()
            .persistent(NAME_LIST)
            .cacheEncoding()
            .build());

    private static final DataComponentType<Unit> MARKER = DataComponentRegistry.register(
        new ResourceLocation("prompt:selfcheck_marker"),
        DataComponentType.<Unit>builder().persistent(Unit.CODEC).build());

    private static final DataComponentType<String> TRANSIENT = DataComponentRegistry.register(
        new ResourceLocation("prompt:selfcheck_transient"),
        DataComponentType.<String>builder().build());

    private DataComponentSelfCheck() {}

    static void run() {
        // ItemStack's empty check reads Items.AIR, so the registries have to exist first.
        Bootstrap.register();
        readWrite();
        tagIsPrunedOnRemove();
        marker();
        transientIsRejected();
        unregisteredIsRejected();
        unreadableIsDropped();
        copyBetweenStacks();
    }

    private static void readWrite() {
        ItemStack stack = stack();
        assert !DataComponents.has(stack, AIR);
        assert DataComponents.get(stack, AIR) == null;
        assert DataComponents.getOrDefault(stack, AIR, 7) == 7;

        assert DataComponents.set(stack, AIR, 150) == null : "set returns the previous value";
        assert DataComponents.has(stack, AIR);
        assert DataComponents.get(stack, AIR) == 150;
        assert DataComponents.set(stack, AIR, 200) == 150;
        assert DataComponents.get(stack, AIR) == 200;

        assert DataComponents.update(stack, AIR, 0, air -> air - 50) == 200;
        assert DataComponents.get(stack, AIR) == 150;
        // update also seeds from the fallback when the component is absent.
        assert DataComponents.update(stack, NAMES, List.of(), names -> List.of("a")) == null;
        assert List.of("a").equals(DataComponents.get(stack, NAMES));

        // Two components coexist under one root compound.
        assert DataComponents.get(stack, AIR) == 150;
    }

    private static void tagIsPrunedOnRemove() {
        ItemStack stack = stack();
        DataComponents.set(stack, AIR, 1);
        DataComponents.set(stack, NAMES, List.of("a"));

        assert DataComponents.remove(stack, AIR) == 1 : "remove returns the old value";
        assert !DataComponents.has(stack, AIR);
        assert DataComponents.has(stack, NAMES) : "removing one component must not drop the others";
        assert stack.getTagCompound() != null;

        assert List.of("a").equals(DataComponents.remove(stack, NAMES));
        // An empty leftover compound would make two identical stacks unequal and stop them stacking.
        assert stack.getTagCompound() == null : "the stack tag has to go when the last component does";
        assert DataComponents.remove(stack, AIR) == null : "removing an absent component is a no-op";
    }

    private static void marker() {
        ItemStack stack = stack();
        DataComponents.set(stack, MARKER, Unit.INSTANCE);
        assert DataComponents.has(stack, MARKER);
        assert DataComponents.get(stack, MARKER) == Unit.INSTANCE;
    }

    private static void transientIsRejected() {
        ItemStack stack = stack();
        boolean threw = false;
        try {
            DataComponents.set(stack, TRANSIENT, "x");
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "a component with no codec cannot be stored on a stack";
    }

    private static void unregisteredIsRejected() {
        DataComponentType<Integer> loose = DataComponentType.<Integer>builder().persistent(INT).build();
        boolean threw = false;
        try {
            DataComponents.set(stack(), loose, 1);
        } catch (IllegalStateException expected) {
            threw = true;
        }
        assert threw : "an unregistered component has no NBT key";
    }

    private static void unreadableIsDropped() {
        ItemStack stack = stack();
        DataComponents.set(stack, AIR, 1);
        // Overwrite the stored value with something the codec cannot read, as an older save would.
        stack.getTagCompound()
            .getCompoundTag(DataComponents.ROOT_KEY)
            .setString(AIR.id().toString(), "not a number");
        assert DataComponents.get(stack, AIR) == null : "unreadable values are dropped, not thrown";
        assert DataComponents.has(stack, AIR) : "has only reports the key, it does not decode";
    }

    private static void copyBetweenStacks() {
        ItemStack from = stack();
        DataComponents.set(from, AIR, 42);
        ItemStack to = stack();
        to.setTagCompound(new NBTTagCompound());
        to.getTagCompound().setString("unrelated", "kept");

        DataComponents.copy(from, to);
        assert DataComponents.get(to, AIR) == 42;
        assert "kept".equals(to.getTagCompound().getString("unrelated")) : "copy must leave other NBT alone";

        DataComponents.set(to, AIR, 1);
        assert DataComponents.get(from, AIR) == 42 : "copy has to deep copy, not alias";
    }

    private static ItemStack stack() {
        return new ItemStack(Items.STICK);
    }
}
