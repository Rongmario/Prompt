/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Drags whatever is attached to its four sticky sides, out to its range in every direction but
 * along its axis. What a rotating bearing is usually built from.
 */
public class RadialChassisBlock extends AbstractChassisBlock {

    public static final PropertyBool STICKY_NORTH = PropertyBool.create("sticky_north");
    public static final PropertyBool STICKY_SOUTH = PropertyBool.create("sticky_south");
    public static final PropertyBool STICKY_EAST = PropertyBool.create("sticky_east");
    public static final PropertyBool STICKY_WEST = PropertyBool.create("sticky_west");

    public RadialChassisBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState()
            .withProperty(STICKY_NORTH, false)
            .withProperty(STICKY_SOUTH, false)
            .withProperty(STICKY_EAST, false)
            .withProperty(STICKY_WEST, false));
    }

    /**
     * The four side properties are named for the Y-axis case and reused for the other two, so a
     * side's property depends on the axis as well as the face. This is what Create's models expect.
     */
    @Override
    public @Nullable PropertyBool getGlueableSide(IBlockState state, EnumFacing face) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        if (face.getAxis() == axis) {
            return null;
        }

        return switch (axis) {
            case X -> switch (face) {
                case NORTH -> STICKY_WEST;
                case SOUTH -> STICKY_EAST;
                case UP -> STICKY_NORTH;
                default -> STICKY_SOUTH;
            };
            case Y -> switch (face) {
                case NORTH -> STICKY_NORTH;
                case SOUTH -> STICKY_SOUTH;
                case EAST -> STICKY_EAST;
                default -> STICKY_WEST;
            };
            case Z -> switch (face) {
                case UP -> STICKY_NORTH;
                case DOWN -> STICKY_SOUTH;
                case EAST -> STICKY_EAST;
                default -> STICKY_WEST;
            };
        };
    }

    @Override
    protected IProperty<?>[] stateProperties() {
        return new IProperty<?>[] { AXIS, STICKY_NORTH, STICKY_SOUTH, STICKY_EAST, STICKY_WEST };
    }
}
