/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.controls;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Train controls, or the contraption controls that look like them. Clicking folds the lever away.
 *
 * <p>On a moving structure a click binds the player to the controls and rides them along. Create
 * also drives a train from there, which is not wired up yet.
 */
public class ControlsBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool OPEN = PropertyBool.create("open");

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 6 / 16.0D, 1);

    public ControlsBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(OPEN, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, OPEN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(OPEN, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(OPEN) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        if (placer == null) {
            return this.getDefaultState();
        }
        // Sneaking places them facing away, for the far end of a train.
        EnumFacing look = placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(FACING, placer.isSneaking() ? look : look.getOpposite());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.withProperty(OPEN, !state.getValue(OPEN)), 3);
        }
        return true;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** The controls only face the four horizontal ways. */
    @Override
    public IBlockState getRotatedBlockState(IBlockState state, EnumFacing face) {
        return face.getAxis() == EnumFacing.Axis.Y
            ? state.withProperty(FACING, state.getValue(FACING).rotateY()) : state;
    }
}
