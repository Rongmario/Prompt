/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.smartObserver;

import java.util.Random;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.fluids.FluidTransportBehaviour;
import zone.rong.prompt.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.content.redstone.DirectedDirectionalBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The content observer. It watches what it faces and pulses while that holds what its filter
 * asks for.
 */
public class SmartObserverBlock extends DirectedDirectionalBlock {

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public SmartObserverBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(TARGET, Target.WALL)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TARGET, POWERED);
    }

    /** Twelve orientations leave no bit for POWERED, so the block entity keeps it. */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(POWERED, isPowered(world, pos));
    }

    private static boolean isPowered(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SmartObserverBlockEntity observer
            && observer.isPowered();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SmartObserverBlockEntity();
    }

    @Override
    protected boolean canDetect(World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity == null) {
            return false;
        }
        return BlockEntityBehaviour.get(blockEntity, TransportedItemStackHandlerBehaviour.TYPE) != null
            || BlockEntityBehaviour.get(blockEntity, FluidTransportBehaviour.TYPE) != null
            || blockEntity instanceof FunnelBlockEntity
            || blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null)
            || blockEntity.hasCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return side != getTargetDirection(state).getOpposite() && isPowered(world, pos) ? 15 : 0;
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != getTargetDirection(state).getOpposite();
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (world.getTileEntity(pos) instanceof SmartObserverBlockEntity observer) {
            observer.setPowered(false);
        }
    }
}
