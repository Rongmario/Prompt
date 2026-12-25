/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.api.behaviour.MovingInteractionBehaviour;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;

/**
 * An interaction that only swaps the clicked block's state, which covers everything with a lever to
 * flip or a hinge to swing.
 */
public abstract class SimpleBlockMovingInteraction extends MovingInteractionBehaviour {

    @Override
    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                          AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        if (contraption == null) {
            return false;
        }
        StructureBlockInfo info = contraption.getBlocks().get(localPos);
        if (info == null) {
            return false;
        }

        IBlockState newState = this.handle(player, contraption, localPos, info.state());
        if (info.state() == newState) {
            return false;
        }

        this.setContraptionBlockData(contraptionEntity, localPos,
            new StructureBlockInfo(info.pos(), newState, info.nbt()));
        return true;
    }

    protected void playSound(EntityPlayer player, @Nullable SoundEvent sound, float pitch) {
        if (sound != null) {
            player.world.playSound(player, player.getPosition(), sound, SoundCategory.BLOCKS, 0.3F,
                pitch);
        }
    }

    /** The state the block should become, or the one it was given to leave it alone. */
    protected abstract IBlockState handle(EntityPlayer player, Contraption contraption, BlockPos pos,
                                          IBlockState currentState);
}
