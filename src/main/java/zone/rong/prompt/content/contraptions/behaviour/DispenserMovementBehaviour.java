/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import net.minecraft.block.BlockDispenser;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.item.ItemStack;

/**
 * A dispenser uses the item the way a standing one would, through vanilla's own registry, so other
 * mods' dispenser behaviours work from a contraption too.
 */
public class DispenserMovementBehaviour extends DropperMovementBehaviour {

    @Override
    protected IBehaviorDispenseItem behaviourFor(ItemStack stack) {
        return BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(stack.getItem());
    }
}
