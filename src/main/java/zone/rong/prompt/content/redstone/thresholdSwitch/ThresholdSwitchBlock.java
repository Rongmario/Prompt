/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.thresholdSwitch;

import java.util.Random;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The threshold switch. It watches how full what it faces is and powers while that is above its
 * upper threshold, until it falls back under the lower one.
 */
public class ThresholdSwitchBlock extends DirectedDirectionalBlock {

    public static final PropertyInteger LEVEL = PropertyInteger.create("level", 0, 5);

    public ThresholdSwitchBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(TARGET, Target.WALL)
            .withProperty(LEVEL, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TARGET, LEVEL);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(LEVEL,
            world.getTileEntity(pos) instanceof ThresholdSwitchBlockEntity switchEntity
                ? switchEntity.getDisplayLevel() : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ThresholdSwitchBlockEntity();
    }

    @Override
    protected boolean canDetect(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity != null
            && (blockEntity instanceof ThresholdSwitchObservable
            || blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
            || blockEntity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null));
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof ThresholdSwitchBlockEntity switchEntity) {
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
        return world.getTileEntity(pos) instanceof ThresholdSwitchBlockEntity switchEntity
            && switchEntity.isPowered() ? 15 : 0;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != null && side.getOpposite() != getTargetDirection(state);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.getTileEntity(pos) instanceof ThresholdSwitchBlockEntity switchEntity) {
            switchEntity.updatePowerAfterDelay();
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.isSneaking()
            || player.getHeldItem(hand).getItem() == AllItems.WRENCH.get()) {
            return false;
        }
        if (world.isRemote) {
            ThresholdSwitchScreens.open(player, pos);
        }
        return true;
    }
}
