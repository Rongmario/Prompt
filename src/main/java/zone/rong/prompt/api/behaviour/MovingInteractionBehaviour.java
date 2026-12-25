/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.behaviour;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;

/**
 * What a block on a moving contraption does when a player clicks it or an entity walks into it.
 * A door on a moving platform still opens, because its block is swapped inside the structure
 * rather than in the world.
 */
public abstract class MovingInteractionBehaviour {

    public static final Map<Block, MovingInteractionBehaviour> REGISTRY = new HashMap<>();

    public static void register(Block block, MovingInteractionBehaviour behaviour) {
        if (REGISTRY.putIfAbsent(block, behaviour) != null) {
            throw new IllegalStateException("Duplicate interaction behaviour for " + block);
        }
    }

    public static @Nullable MovingInteractionBehaviour get(IBlockState state) {
        return REGISTRY.get(state.getBlock());
    }

    public boolean handlePlayerInteraction(EntityPlayer player, EnumHand hand, BlockPos localPos,
                                          AbstractContraptionEntity contraptionEntity) {
        return true;
    }

    public void handleEntityCollision(Entity entity, BlockPos localPos,
                                      AbstractContraptionEntity contraptionEntity) {}

    protected void setContraptionBlockData(AbstractContraptionEntity contraptionEntity, BlockPos pos,
                                           StructureBlockInfo info) {
        if (contraptionEntity.world.isRemote) {
            return;
        }
        contraptionEntity.setBlock(pos, info);
    }
}
