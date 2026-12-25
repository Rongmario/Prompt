/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.steamWhistle;

import zone.rong.prompt.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A steam whistle. Redstone makes it sound.
 *
 * <p>Create gives it three pitches, stacking extensions to lower the note, and sounds it from the
 * steam in the tank below. Prompt sounds one note on a redstone pulse.
 */
public class WhistleBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(4 / 16.0D, 0, 4 / 16.0D, 12 / 16.0D, 1, 12 / 16.0D);

    public WhistleBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POWERED, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(POWERED) ? 4 : 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING,
            placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite());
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

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        updateBoiler(world, pos, state);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        super.breakBlock(world, pos, state);
        updateBoiler(world, pos, state);
    }

    private static void updateBoiler(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote && world.getTileEntity(pos.offset(state.getValue(FACING).getOpposite()))
            instanceof FluidTankBlockEntity tank) {
            tank.updateBoilerState();
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        world.setBlockState(pos, state.withProperty(POWERED, powered), 3);
        if (powered) {
            AllSoundEvents.WHISTLE_MEDIUM.playOnServer(world, pos);
        }
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos,
                                  net.minecraft.entity.Entity entity) {
        return SoundType.METAL;
    }
}
