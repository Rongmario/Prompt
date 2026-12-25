/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.chainDrive;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A chain drive that reads redstone and scales its chain by it.
 */
public class ChainGearshiftBlock extends ChainDriveBlock {

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private static final int POWERED_BIT = 1 << 2;

    public ChainGearshiftBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.getDefaultState().withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, PART, CONNECTED_ALONG_FIRST_COORDINATE, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, AxisHelper.AXES[meta % AxisHelper.AXES.length])
            .withProperty(POWERED, (meta & POWERED_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal() | (state.getValue(POWERED) ? POWERED_BIT : 0);
    }

    @Override
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState)
            && oldState.getValue(POWERED) == newState.getValue(POWERED);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        return super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand)
            .withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isRemote) {
            return;
        }
        if (getDrive(world, pos) instanceof ChainGearshiftBlockEntity gearshift) {
            gearshift.neighbourChanged();
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }

        if (getDrive(world, pos) instanceof ChainGearshiftBlockEntity gearshift) {
            gearshift.neighbourChanged();
        }

        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        }
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ChainGearshiftBlockEntity();
    }
}
