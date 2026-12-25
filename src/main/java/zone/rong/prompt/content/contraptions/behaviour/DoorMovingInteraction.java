/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import net.minecraft.block.material.Material;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;

/**
 * A door on a contraption swings. Both halves are swapped, since only the clicked one is handed
 * here and a door with one half open renders as a hole.
 */
public class DoorMovingInteraction extends SimpleBlockMovingInteraction {

    @Override
    protected IBlockState handle(EntityPlayer player, Contraption contraption, BlockPos pos,
                                 IBlockState currentState) {
        if (!(currentState.getBlock() instanceof BlockDoor)) {
            return currentState;
        }

        boolean open = currentState.getValue(BlockDoor.OPEN);
        BlockPos otherPos = currentState.getValue(BlockDoor.HALF) == BlockDoor.EnumDoorHalf.LOWER
            ? pos.up() : pos.down();
        StructureBlockInfo other = contraption.getBlocks().get(otherPos);

        if (other != null && other.state().getBlock() instanceof BlockDoor
            && contraption.entity != null) {
            this.setContraptionBlockData(contraption.entity, otherPos,
                new StructureBlockInfo(other.pos(),
                    other.state().withProperty(BlockDoor.OPEN, !open), other.nbt()));
        }

        float pitch = player.world.rand.nextFloat() * 0.1F + 0.9F;
        boolean iron = currentState.getMaterial() == Material.IRON;
        this.playSound(player, open
            ? iron ? SoundEvents.BLOCK_IRON_DOOR_CLOSE : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE
            : iron ? SoundEvents.BLOCK_IRON_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_OPEN, pitch);

        return currentState.withProperty(BlockDoor.OPEN, !open);
    }
}
