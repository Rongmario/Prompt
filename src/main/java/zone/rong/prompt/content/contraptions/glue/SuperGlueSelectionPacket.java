/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import zone.rong.prompt.infrastructure.network.PromptPacket;

/** The two corners of a selection to glue. */
public class SuperGlueSelectionPacket extends PromptPacket {

    private BlockPos from;
    private BlockPos to;

    public SuperGlueSelectionPacket() {}

    public SuperGlueSelectionPacket(BlockPos from, BlockPos to) {
        this.from = from;
        this.to = to;
    }

    @Override
    public void write(PacketBuffer buffer) {
        buffer.writeBlockPos(this.from);
        buffer.writeBlockPos(this.to);
    }

    @Override
    public void read(PacketBuffer buffer) {
        this.from = buffer.readBlockPos();
        this.to = buffer.readBlockPos();
    }

    @Override
    public void handle(@Nullable EntityPlayer sender) {
        if (sender != null) {
            apply(sender, this.from, this.to);
        }
    }

    public static void apply(EntityPlayer player, BlockPos from, BlockPos to) {
        World world = player.world;
        double reach = player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue() + 2;
        if (!player.capabilities.allowEdit || player.getDistanceSqToCenter(to) > reach * reach
            || from.distanceSq(to) >= 25 * 25 || !world.isBlockLoaded(from)) {
            return;
        }
        Set<BlockPos> group = SuperGlueSelectionHelper.searchGlueGroup(world, from, to, false);
        if (group == null || !group.contains(to)
            || !SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, true)) {
            return;
        }
        SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, false);
        SuperGlueEntity glue = new SuperGlueEntity(world, SuperGlueEntity.span(from, to));
        world.spawnEntity(glue);
        AllAdvancements.SUPER_GLUE.awardTo(player);
        glue.spawnParticles();
    }
}
