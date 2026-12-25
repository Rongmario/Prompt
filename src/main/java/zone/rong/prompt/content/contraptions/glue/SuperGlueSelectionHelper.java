/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.foundation.utility.VecHelper;

/** What a dragged selection holds together, and what it costs. */
public final class SuperGlueSelectionHelper {

    private SuperGlueSelectionHelper() {}

    /**
     * The blocks that would move with the first corner, or null when there is nothing to glue.
     *
     * @param includeOther whether glue and sticky faces already there carry the search further
     */
    public static @Nullable Set<BlockPos> searchGlueGroup(World world, @Nullable BlockPos start,
                                                          @Nullable BlockPos end, boolean includeOther) {
        if (start == null || end == null) {
            return null;
        }
        AxisAlignedBB box = SuperGlueEntity.span(start, end);
        Deque<BlockPos> frontier = new ArrayDeque<>();
        Set<BlockPos> visited = new HashSet<>();
        Set<SuperGlueEntity> glue = new HashSet<>();
        frontier.add(start);
        visited.add(start);

        while (!frontier.isEmpty()) {
            BlockPos current = frontier.poll();
            for (EnumFacing side : EnumFacing.VALUES) {
                BlockPos next = current.offset(side);
                boolean held = includeOther
                    && (SuperGlueEntity.isGlued(world, current, side, glue)
                    || SuperGlueEntity.isSideSticky(world, current, side))
                    || SuperGlueEntity.isSideSticky(world, next, side.getOpposite());
                if (!held && !box.contains(VecHelper.getCenterOf(next))) {
                    continue;
                }
                if (!BlockMovementChecks.isMovementNecessary(world.getBlockState(next), world, next)
                    || !SuperGlueEntity.isValidFace(world, current, side)
                    || !SuperGlueEntity.isValidFace(world, next, side.getOpposite())) {
                    continue;
                }
                if (visited.add(next)) {
                    frontier.add(next);
                }
            }
        }
        return visited.size() < 2 && visited.contains(end) ? null : visited;
    }

    /** Takes uses from the glue carried, the held stack first. Creative players carry enough. */
    public static boolean collectGlueFromInventory(EntityPlayer player, int required, boolean simulate) {
        if (player.capabilities.isCreativeMode) {
            return true;
        }
        for (int i = -1; i < player.inventory.mainInventory.size() && required > 0; i++) {
            ItemStack stack = player.inventory.mainInventory.get(i == -1 ? player.inventory.currentItem : i);
            if (!(stack.getItem() instanceof SuperGlueItem) || i == player.inventory.currentItem) {
                continue;
            }
            int uses = Math.min(required, stack.getMaxDamage() - stack.getItemDamage() + 1);
            required -= uses;
            if (!simulate) {
                stack.damageItem(uses, player);
            }
        }
        return required <= 0;
    }
}
