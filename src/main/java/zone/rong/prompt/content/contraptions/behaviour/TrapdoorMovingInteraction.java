/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import net.minecraft.block.material.Material;
import net.minecraft.block.BlockFenceGate;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import zone.rong.level.block.PropertyLookup;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * A trapdoor or fence gate on a contraption swings, which is one behaviour upstream too.
 *
 * <p>The open flag is looked up by name rather than named outright, because 1.12.2 gives the
 * trapdoor and the fence gate their own property objects.
 */
public class TrapdoorMovingInteraction extends SimpleBlockMovingInteraction {

    @Override
    protected IBlockState handle(EntityPlayer player, Contraption contraption, BlockPos pos,
                                 IBlockState currentState) {
        PropertyBool openProperty = PropertyLookup.bool(currentState, "open");
        if (openProperty == null) {
            return currentState;
        }

        boolean open = currentState.getValue(openProperty);
        boolean gate = currentState.getBlock() instanceof BlockFenceGate;
        boolean iron = currentState.getMaterial() == Material.IRON;
        float pitch = player.world.rand.nextFloat() * 0.1F + 0.9F;

        this.playSound(player, open
            ? gate ? SoundEvents.BLOCK_FENCE_GATE_CLOSE
                : iron ? SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE : SoundEvents.BLOCK_WOODEN_TRAPDOOR_CLOSE
            : gate ? SoundEvents.BLOCK_FENCE_GATE_OPEN
                : iron ? SoundEvents.BLOCK_IRON_TRAPDOOR_OPEN : SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN,
            pitch);

        return currentState.withProperty(openProperty, !open);
    }
}
