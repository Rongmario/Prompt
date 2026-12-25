/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import java.util.Random;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * The threshold switch. It watches how full the inventory it faces is and powers while that is
 * above its upper threshold, until it falls back under the lower one.
 *
 * <p>Create draws a bar in six steps and splits the direction into a facing and an attachment
 * face, which is 72 metadata values. One six-way facing and a bar that is either empty or full
 * fits in twelve. See {@code docs/divergences.md}.
 */
public class ThresholdSwitchBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 1);

    public ThresholdSwitchBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.DOWN)
            .withProperty(LEVEL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(LEVEL, (meta & 8) != 0 ? 1 : 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(LEVEL) != 0 ? 8 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ThresholdSwitchBlockEntity();
    }

    public static EnumFacing getTargetDirection(IBlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing target = placer != null && placer.isSneaking() ? facing : facing.getOpposite();
        return this.getDefaultState().withProperty(FACING, target);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof ThresholdSwitchBlockEntity switchEntity) {
            switchEntity.updateCurrentLevel();
        }
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        if (side == getTargetDirection(state).getOpposite()) {
            return 0;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof ThresholdSwitchBlockEntity switchEntity
            && switchEntity.isPowered() ? 15 : 0;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != null && side.getOpposite() != getTargetDirection(state);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        world.notifyNeighborsOfStateChange(pos, this, false);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof ThresholdSwitchBlockEntity switchEntity)) {
            return false;
        }
        // Sneaking steps through the threshold presets, since there is no screen to type one in.
        if (player.isSneaking() && player.getHeldItem(hand).isEmpty()) {
            if (!world.isRemote) {
                switchEntity.cycleThresholds(player);
            }
            return true;
        }
        return switchEntity.getFiltering().handleInteraction(player, hand);
    }
}
