/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlockEntity;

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
            ItemStack remainder = funnel.tryInsert(item.stack.copy(), false);
            if (ItemStack.areItemStacksEqual(remainder, item.stack)) {
                if (blocking) {
                    return true;
                }
                continue;
            }
            item.stack = remainder;
            inventory.belt.notifyUpdate();
            if (blocking) {
                return true;
            }
        }
        return false;
    }
}
