/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.chassis;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Drags the blocks in a line along its axis, as far as its range reaches. Both ends can be made
 * sticky, which is what lets it pull as well as push.
 */
public class LinearChassisBlock extends AbstractChassisBlock {

    public static final PropertyBool STICKY_TOP = PropertyBool.create("sticky_top");
    public static final PropertyBool STICKY_BOTTOM = PropertyBool.create("sticky_bottom");

    public LinearChassisBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState()
            .withProperty(STICKY_TOP, false)
            .withProperty(STICKY_BOTTOM, false));
    }

    public static boolean isChassis(IBlockState state) {
        return state.getBlock() instanceof LinearChassisBlock;
    }

    public static boolean sameKind(IBlockState first, IBlockState second) {
        return first.getBlock() == second.getBlock();
    }

    /**
     * A chassis placed against another of its kind lines up with it, so a column grows from one
     * placement direction. Sneaking falls back to the clicked face.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (placer == null || !placer.isSneaking()) {
            IBlockState placedOn = world.getBlockState(pos.offset(facing.getOpposite()));
            if (isChassis(placedOn)) {
                return this.getDefaultState().withProperty(AXIS, placedOn.getValue(AXIS));
            }
        }
        return super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand);
    }

    @Override
    public @Nullable PropertyBool getGlueableSide(IBlockState state, EnumFacing face) {
        if (face.getAxis() != state.getValue(AXIS)) {
            return null;
        }
        return face.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE ? STICKY_TOP
            : STICKY_BOTTOM;
    }

    /**
     * Glue between two chassis of the same kind and axis would do nothing, since they already drag
     * each other.
     */
    @Override
    protected boolean glueAllowedOnSide(IBlockAccess world, BlockPos pos, IBlockState state,
                                        EnumFacing side) {
        IBlockState other = world.getBlockState(pos.offset(side));
        return !sameKind(other, state) || state.getValue(AXIS) != other.getValue(AXIS);
    }

    @Override
    protected IProperty<?>[] stateProperties() {
        return new IProperty<?>[] { AXIS, STICKY_TOP, STICKY_BOTTOM };
    }
}
