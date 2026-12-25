/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import net.minecraft.block.BlockLever;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.Contraption;

/**
 * A lever on a contraption flips, and nothing else happens. It powers nothing, because the
 * structure has no redstone of its own, which is also true upstream.
 */
public class LeverMovingInteraction extends SimpleBlockMovingInteraction {

    @Override
    protected IBlockState handle(EntityPlayer player, Contraption contraption, BlockPos pos,
                                 IBlockState currentState) {
        boolean powered = currentState.getValue(BlockLever.POWERED);
        this.playSound(player, SoundEvents.BLOCK_LEVER_CLICK, powered ? 0.5F : 0.6F);
        return currentState.withProperty(BlockLever.POWERED, !powered);
    }
}
