/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * A contraption that slides rather than turns: the piston and the pulley.
 *
 * <p>All it adds is the set of blocks that can actually hit something. A block with another solid
 * block of the same structure directly in front of it never touches the world, so only the leading
 * faces are worth testing. The set depends on which way the structure is going, so it is cached
 * against that direction.
 */
public abstract class TranslatingContraption extends Contraption {

    private @Nullable Set<BlockPos> cachedColliders;
    private @Nullable EnumFacing cachedColliderDirection;

    public Set<BlockPos> getOrCreateColliders(World world, EnumFacing movementDirection) {
        if (this.blocks.isEmpty()) {
            return Collections.emptySet();
        }
        if (this.cachedColliders == null || this.cachedColliderDirection != movementDirection) {
            this.cachedColliderDirection = movementDirection;
            this.cachedColliders = this.createColliders(world, movementDirection);
        }
        return this.cachedColliders;
    }

    public Set<BlockPos> createColliders(World world, EnumFacing movementDirection) {
        Set<BlockPos> colliders = new HashSet<>();
        for (StructureBlockInfo info : this.blocks.values()) {
            BlockPos ahead = info.pos().offset(movementDirection);
            if (!hasCollision(world, info.state(), ahead)) {
                continue;
            }
            StructureBlockInfo next = this.blocks.get(ahead);
            if (next != null && hasCollision(world, next.state(), ahead)) {
                continue;
            }
            colliders.add(info.pos());
        }
        return colliders;
    }

    @Override
    public void removeBlocksFromWorld(World world, BlockPos offset) {
        int before = this.blocks.size();
        super.removeBlocksFromWorld(world, offset);
        if (before != this.blocks.size()) {
            this.cachedColliders = null;
        }
    }

    private static boolean hasCollision(World world, IBlockState state, BlockPos pos) {
        return state.getCollisionBoundingBox(world, pos) != null;
    }
}
