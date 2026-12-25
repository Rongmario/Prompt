/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.level.block;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;

/**
 * Finds a block state's property by name.
 *
 * <p>Modern Minecraft keeps one shared instance of each common property in {@code
 * BlockStateProperties}, so code can ask whether a state has that exact object. 1.12.2 has no such
 * registry and every block declares its own, so two {@code facing} properties on two blocks are
 * different objects with the same name. Matching on the name is what works across both vanilla
 * blocks and Prompt's own.
 */
public final class PropertyLookup {

    private PropertyLookup() {}

    public static @Nullable IProperty<?> find(IBlockState state, String name) {
        for (IProperty<?> property : state.getProperties().keySet()) {
            if (property.getName().equals(name)) {
                return property;
            }
        }
        return null;
    }

    /**
     * A direction property, which may hold all six faces or only the four horizontal ones.
     */
    public static @Nullable PropertyDirection direction(IBlockState state, String name) {
        IProperty<?> property = find(state, name);
        return property instanceof PropertyDirection direction ? direction : null;
    }

    /**
     * An axis property. Checked against a value rather than its type parameter, because a
     * property's element type is erased.
     */
    @SuppressWarnings("unchecked")
    public static @Nullable PropertyEnum<EnumFacing.Axis> axis(IBlockState state, String name) {
        IProperty<?> property = find(state, name);
        if (!(property instanceof PropertyEnum<?> enumProperty)
            || enumProperty.getValueClass() != EnumFacing.Axis.class) {
            return null;
        }
        return (PropertyEnum<EnumFacing.Axis>) enumProperty;
    }

    public static @Nullable PropertyBool bool(IBlockState state, String name) {
        IProperty<?> property = find(state, name);
        return property instanceof PropertyBool flag ? flag : null;
    }

    public static boolean has(IBlockState state, String name) {
        return find(state, name) != null;
    }
}
