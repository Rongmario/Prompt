/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.drill;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.base.BlockBreakingKineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.chute.ChuteBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Over a cobblestone generator with something to take the result, the drill hands it straight over
 * and drops no item.
 */
public class DrillBlockEntity extends BlockBreakingKineticBlockEntity {

    @Override
    protected BlockPos getBreakingPos() {
        return this.pos.offset(this.getBlockState().getValue(DrillBlock.FACING));
    }

    @Override
    public void onBlockBroken(IBlockState stateToBreak) {
        if (!this.handOverGenerated(stateToBreak)) {
            super.onBlockBroken(stateToBreak);
        }
    }

    /** What the taker has no room for is lost, or a full line would bury the generator in items. */
    private boolean handOverGenerated(IBlockState state) {
        if (!this.isGenerated(state)) {
            return false;
        }
        BlockPos below = this.breakingPos.down();
        DirectBeltInputBehaviour belt =
            BlockEntityBehaviour.get(this.world, below, DirectBeltInputBehaviour.TYPE);
        TileEntity taker = this.world.getTileEntity(below);
        EnumFacing side = EnumFacing.UP;
        if (belt == null && !(taker instanceof TileEntityHopper)) {
            taker = this.world.getTileEntity(this.breakingPos.up());
            side = EnumFacing.DOWN;
            if (!(taker instanceof ChuteBlockEntity chute && chute.getItemMotion() > 0)) {
                return false;
            }
        }

        NonNullList<ItemStack> drops = NonNullList.create();
        state.getBlock().getDrops(drops, this.world, this.breakingPos, state, 0);
        IItemHandler handler = belt != null ? null
            : taker.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
        for (ItemStack drop : drops) {
            if (belt != null) {
                belt.handleInsertion(drop, EnumFacing.UP, false);
            } else if (handler != null) {
                ItemHandlerHelper.insertItemStacked(handler, drop, false);
            }
        }
        this.world.playEvent(2001, this.breakingPos, Block.getStateId(state));
        this.world.setBlockToAir(this.breakingPos);
        return true;
    }

    /** Stone or rock with both water and lava against it. */
    private boolean isGenerated(IBlockState state) {
        Block block = state.getBlock();
        if (block != Blocks.COBBLESTONE && block != Blocks.STONE && block != Blocks.OBSIDIAN) {
            return false;
        }
        boolean water = false;
        boolean lava = false;
        for (EnumFacing side : EnumFacing.VALUES) {
            Material material = this.world.getBlockState(this.breakingPos.offset(side)).getMaterial();
            water |= material == Material.WATER;
            lava |= material == Material.LAVA;
        }
        return water && lava;
    }
}
