/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.backport.component;

import java.util.function.UnaryOperator;

import com.mojang.serialization.DataResult;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.backport.codec.NbtOps;

/**
 * Reads and writes {@link DataComponentType} values on an {@link ItemStack}.
 *
 * <p>Modern Minecraft puts these methods on {@code ItemStack} itself. 1.12.2 cannot, so a ported
 * {@code stack.get(TYPE)} becomes {@code DataComponents.get(stack, TYPE)}.
 *
 * <p>Values live in the stack's own NBT, under a single {@code create:components} compound keyed by
 * component name. That means 1.12.2 syncs them to the client for free, as part of the stack, and it
 * means two stacks with the same components are equal and stack together.
 */
public final class DataComponents {

    /** Namespaced so it cannot collide with another mod's stack NBT. */
    public static final String ROOT_KEY = "create:components";

    private static final Logger LOGGER = LogManager.getLogger("Prompt/DataComponents");

    private DataComponents() {}

    public static <T> boolean has(ItemStack stack, DataComponentType<T> type) {
        NBTTagCompound root = root(stack);
        return root != null && root.hasKey(key(type));
    }

    /**
     * @return the value, or null when the stack does not carry this component
     */
    public static <T> T get(ItemStack stack, DataComponentType<T> type) {
        NBTTagCompound root = root(stack);
        if (root == null) {
            return null;
        }
        String key = key(type);
        if (!root.hasKey(key)) {
            return null;
        }
        return decode(type, root.getTag(key));
    }

    public static <T> T getOrDefault(ItemStack stack, DataComponentType<T> type, T fallback) {
        T value = get(stack, type);
        return value == null ? fallback : value;
    }

    /**
     * @return the value this call replaced, or null when there was none
     */
    public static <T> T set(ItemStack stack, DataComponentType<T> type, T value) {
        if (value == null) {
            return remove(stack, type);
        }
        requireCodec(type);
        NBTBase encoded = type.codec()
            .encodeStart(NbtOps.INSTANCE, value)
            .getOrThrow(message -> new IllegalArgumentException("Cannot encode " + type + ": " + message));

        T previous = get(stack, type);
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        NBTTagCompound root = tag.getCompoundTag(ROOT_KEY);
        root.setTag(key(type), encoded);
        // getCompoundTag hands back a detached compound when the key is absent, so put it back.
        tag.setTag(ROOT_KEY, root);
        return previous;
    }

    /**
     * @return the value that was removed, or null when there was none
     */
    public static <T> T remove(ItemStack stack, DataComponentType<T> type) {
        NBTTagCompound tag = stack.getTagCompound();
        NBTTagCompound root = root(stack);
        if (root == null || !root.hasKey(key(type))) {
            return null;
        }
        T previous = decode(type, root.getTag(key(type)));
        root.removeTag(key(type));
        // An empty leftover compound would make two otherwise identical stacks unequal, which
        // breaks stacking and recipe matching. Prune it, and the stack's tag with it.
        if (root.getSize() == 0) {
            tag.removeTag(ROOT_KEY);
            if (tag.getSize() == 0) {
                stack.setTagCompound(null);
            }
        }
        return previous;
    }

    /**
     * Applies {@code operator} to the current value, or to {@code fallback} when there is none.
     *
     * @return the value this call replaced, or null when there was none
     */
    public static <T> T update(ItemStack stack, DataComponentType<T> type, T fallback, UnaryOperator<T> operator) {
        return set(stack, type, operator.apply(getOrDefault(stack, type, fallback)));
    }

    /**
     * Copies every component from one stack to another, leaving the target's other NBT alone.
     */
    public static void copy(ItemStack from, ItemStack to) {
        NBTTagCompound root = root(from);
        if (root == null || root.getSize() == 0) {
            return;
        }
        NBTTagCompound tag = to.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            to.setTagCompound(tag);
        }
        tag.setTag(ROOT_KEY, root.copy());
    }

    private static NBTTagCompound root(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag != null && tag.hasKey(ROOT_KEY, 10) ? tag.getCompoundTag(ROOT_KEY) : null;
    }

    private static String key(DataComponentType<?> type) {
        ResourceLocation id = type.id();
        if (id == null) {
            throw new IllegalStateException("Data component was never registered, see DataComponentRegistry");
        }
        return id.toString();
    }

    private static <T> T requireCodec(DataComponentType<T> type) {
        if (!type.isPersistent()) {
            throw new IllegalStateException(type + " is transient and cannot be stored on a stack");
        }
        return null;
    }

    /**
     * A value that fails to decode is dropped rather than thrown, because the usual cause is a
     * stack saved by an older version, and crashing on load would be worse than losing the setting.
     */
    private static <T> T decode(DataComponentType<T> type, NBTBase encoded) {
        requireCodec(type);
        DataResult<T> result = type.codec().parse(NbtOps.INSTANCE, encoded);
        if (result.isError()) {
            LOGGER.warn("Dropping unreadable {} on an item stack: {}", type,
                result.error().map(error -> error.message()).orElse("unknown"));
            return null;
        }
        return result.result().orElse(null);
    }
}
