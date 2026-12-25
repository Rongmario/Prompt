/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.VersionedInventoryTrackerBehaviour;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.inventory.InvManipulationBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;

/**
 * Hands items off a belt into the funnels sitting on it. A funnel facing back against the belt's
 * movement also blocks the item, which is what makes a full chest back a belt up.
 */
public final class BeltFunnelInteractionHandler {

    private BeltFunnelInteractionHandler() {}

    /**
     * Returns true when the item should stop here this tick.
     */
    public static boolean checkForFunnels(BeltInventory inventory, TransportedItemStack item,
                                          float nextOffset) {
        boolean positive = inventory.beltMovementPositive;
        int step = positive ? 1 : -1;
        int firstSegment = MathHelper.clamp((int) Math.floor(item.beltPosition), 0,
            inventory.belt.beltLength - 1);
        World world = inventory.belt.getWorld();
        EnumFacing movementFacing = inventory.belt.getMovementFacing();

        for (int segment = firstSegment;
             positive ? segment <= nextOffset : segment + 1 >= nextOffset;
             segment += step) {
            BlockPos funnelPos =
                BeltHelper.getPositionForOffset(inventory.belt, segment).up();
            IBlockState funnelState = world.getBlockState(funnelPos);
            if (!(funnelState.getBlock() instanceof BeltFunnelBlock)) {
                continue;
            }

            EnumFacing funnelFacing = funnelState.getValue(BeltFunnelBlock.HORIZONTAL_FACING);
            if (funnelFacing == movementFacing
                || funnelState.getValue(BeltFunnelBlock.SHAPE) == BeltFunnelBlock.Shape.PUSHING) {
                continue;
            }
            boolean blocking = funnelFacing == movementFacing.getOpposite();

            float funnelEntry = segment + 0.5F;
            if (funnelState.getValue(BeltFunnelBlock.SHAPE) == BeltFunnelBlock.Shape.EXTENDED) {
                funnelEntry += 0.499F * (positive ? -1 : 1);
            }
            boolean hasCrossed = positive ? nextOffset > funnelEntry : nextOffset < funnelEntry;
            if (!hasCrossed) {
                return false;
            }
            if (blocking) {
                item.beltPosition = funnelEntry;
            }
            if (world.isRemote || world.isBlockPowered(funnelPos)) {
                if (blocking) {
                    return true;
                }
                continue;
            }

            TileEntity blockEntity = world.getTileEntity(funnelPos);
            if (!(blockEntity instanceof FunnelBlockEntity funnel)) {
                return true;
            }
            int accepted = insertIntoFunnel(inventory.belt.versions, funnel, item.stack);
            if (accepted == 0) {
                if (blocking) {
                    return true;
                }
                continue;
            }
            item.stack = ItemHandlerHelper.copyStackWithSize(item.stack,
                item.stack.getCount() - accepted);
            inventory.belt.notifyUpdate();
            if (blocking) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hands the funnel what its filter's amount asks for, and returns how many items it took. A
     * funnel set to an exact amount takes that many or none.
     */
    private static int insertIntoFunnel(VersionedInventoryTrackerBehaviour versions,
                                        FunnelBlockEntity funnel, ItemStack stack) {
        InvManipulationBehaviour inserter = funnel.getBehaviour(InvManipulationBehaviour.TYPE);
        FilteringBehaviour filtering = funnel.getBehaviour(FilteringBehaviour.TYPE);
        if (!filtering.test(stack) || versions.stillWaiting(inserter.getInventory())) {
            return 0;
        }
        ItemStack toInsert = stack.copy();
        if (funnel.getModeToExtract() == ExtractionCountMode.EXACTLY) {
            int amount = funnel.getAmountToExtract();
            if (amount > stack.getCount()) {
                return 0;
            }
            toInsert.setCount(amount);
            if (!inserter.simulate().insert(toInsert).isEmpty()) {
                return 0;
            }
        }
        int accepted = toInsert.getCount() - inserter.insert(toInsert).getCount();
        if (accepted == 0) {
            versions.awaitNewVersion(inserter.getInventory());
        } else {
            funnel.flap(true);
            funnel.onTransfer(toInsert);
        }
        return accepted;
    }
}
