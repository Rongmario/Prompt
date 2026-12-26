/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/** The rules and the price of stringing a chain between two wheels. */
public final class ChainConveyorConnections {

    private ChainConveyorConnections() {}

    public static boolean isChain(ItemStack stack) {
        return stack.getItem() == AllItems.CHAIN.get();
    }

    /** How many chain items a connection takes. */
    public static int cost(BlockPos offset) {
        return (int) Math.max(Math.round(ChainConveyorBlockEntity.length(offset) / 2.5D), 1);
    }

    public static boolean hasChains(EntityPlayer player, int count) {
        int found = 0;
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            if (isChain(stack)) {
                found += stack.getCount();
            }
        }
        return found >= count;
    }

    public static void takeChains(EntityPlayer player, int count) {
        player.inventory.clearMatchingItems(AllItems.CHAIN.get(), -1, count, null);
    }

    /**
     * Create's own rules: not too far, not too close, not straight up, and not too steep.
     *
     * @return the lang key of the rule that is broken
     */
    public static @Nullable String validate(BlockPos from, BlockPos to) {
        double length = ChainConveyorBlockEntity.length(to.subtract(from));
        if (length > KineticsConfig.MAX_CHAIN_CONVEYOR_LENGTH) {
            return "chain_conveyor.too_far";
        }
        if (length < ChainConveyorBlockEntity.MIN_LENGTH) {
            return "chain_conveyor.too_close";
        }

        double horizontal = Math.sqrt(Math.pow(to.getX() - from.getX(), 2)
            + Math.pow(to.getZ() - from.getZ(), 2)) - 1.5D;
        if (horizontal <= 0) {
            return "chain_conveyor.cannot_connect_vertically";
        }
        if (Math.abs(to.getY() - from.getY()) / horizontal > 1) {
            return "chain_conveyor.too_steep";
        }
        return null;
    }
}
