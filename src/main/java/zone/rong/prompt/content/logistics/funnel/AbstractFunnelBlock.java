/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.client.particle.ParticleManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.client.DestroyEffects;
import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;

/**
 * What the two funnel shapes share. The mouth faces one way and the back sits against the
 * inventory the funnel works with.
 *
 * <p>Create keeps the redstone signal in a POWERED property. Six facings, two extraction states
 * and powered would need more than the sixteen metadata values 1.12 allows, so the block entity
 * reads the signal from the world instead.
 */
public abstract class AbstractFunnelBlock extends BaseBlock implements IWrenchable {

    protected AbstractFunnelBlock(BlockProperties properties) {
        super(properties);
    }

    protected abstract EnumFacing getFacing(IBlockState state);

    @Nullable
    public static EnumFacing getFunnelFacing(IBlockState state) {
        return state.getBlock() instanceof AbstractFunnelBlock funnel
            ? funnel.getFacing(state) : null;
    }

    public static boolean isFunnel(IBlockState state) {
        return state.getBlock() instanceof AbstractFunnelBlock;
    }

    /**
     * Hands an item to the inventory behind the funnel, and returns what would not fit.
     */
    public static ItemStack tryInsert(World world, BlockPos pos, ItemStack toInsert,
                                      boolean simulate) {
        FilteringBehaviour filtering =
            BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
        InvManipulationBehaviour inserter =
            BlockEntityBehaviour.get(world, pos, InvManipulationBehaviour.TYPE);
        if (inserter == null) {
            return toInsert;
        }
        if (filtering != null && !filtering.test(toInsert)) {
            return toInsert;
        }
        if (simulate) {
            inserter.simulate();
        }
        ItemStack remainder = inserter.insert(toInsert);
        if (!simulate && remainder.getCount() != toInsert.getCount()) {
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity instanceof FunnelBlockEntity funnel) {
                funnel.onTransfer(toInsert);
                if (funnel.hasFlap()) {
                    funnel.flap(true);
                }
            }
        }
        return remainder;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FunnelBlockEntity();
    }

    /**
     * Turning between the wall and belt shapes keeps the block entity, and with it the filter. The
     * new state is already in the world by now.
     */
    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!isFunnel(world.getBlockState(pos))) {
            super.breakBlock(world, pos, state);
        }
    }

    /** One funnel cannot hang off another. */
    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return super.canPlaceBlockOnSide(world, pos, side)
            && !isFunnel(world.getBlockState(pos.offset(side.getOpposite())));
    }

    @Override
    public boolean isPassable(net.minecraft.world.IBlockAccess world, BlockPos pos) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        return DestroyEffects.addDestroyParticles(world, pos, manager);
    }
}
