/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlock;
import zone.rong.prompt.content.kinetics.crusher.CrushingWheelControllerBlockEntity;

/**
 * Feeds a pair of crushing wheels from a belt running into the gap between them.
 */
public final class BeltCrusherInteractionHandler {

    private BeltCrusherInteractionHandler() {}

    /**
     * Returns true when the item is at the wheels and should go no further this tick.
     */
    public static boolean checkForCrushers(BeltInventory inventory, TransportedItemStack item,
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
            BlockPos crusherPos = BeltHelper.getPositionForOffset(inventory.belt, segment).up();
            IBlockState crusher = world.getBlockState(crusherPos);
            if (!(crusher.getBlock() instanceof CrushingWheelControllerBlock)
                || crusher.getValue(CrushingWheelControllerBlock.FACING) != movementFacing) {
                continue;
            }

            float entry = segment + 0.5F + 0.399F * -step;
            float past = entry + 0.799F * step;
            boolean crossed = positive ? nextOffset > entry && nextOffset < past
                : nextOffset < entry && nextOffset > past;
            if (!crossed) {
                return false;
            }
            item.beltPosition = entry;

            if (world.getTileEntity(crusherPos) instanceof CrushingWheelControllerBlockEntity wheels) {
                ItemStack remainder =
                    ItemHandlerHelper.insertItemStacked(wheels.inventory, item.stack.copy(), false);
                if (remainder.getCount() != item.stack.getCount()) {
                    item.stack = remainder;
                    inventory.belt.notifyUpdate();
                }
            }
            return true;
        }
        return false;
    }
}
