/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.placement;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * Clicking a block with another that belongs with it places the second one where it fits, instead
 * of against the clicked face.
 *
 * @param held   the blocks in hand the helper answers to
 * @param target the blocks it can be clicked on
 */
public record PlacementHelper(Predicate<Block> held, Predicate<IBlockState> target, Finder finder) {

    @FunctionalInterface
    public interface Finder {

        @Nullable
        PlacementOffset find(Click click, Block held);
    }

    /** A click on a block. The hit is in world coordinates. */
    public record Click(EntityPlayer player, World world, IBlockState state, BlockPos pos, EnumFacing face,
                        Vec3d hit) {

        /** The sides that pass, the one nearest the clicked point first. */
        public List<EnumFacing> sides(Predicate<EnumFacing> include) {
            Vec3d fromCentre = this.hit.subtract(this.pos.getX() + 0.5, this.pos.getY() + 0.5,
                this.pos.getZ() + 0.5);
            List<EnumFacing> sides = new ArrayList<>();
            for (EnumFacing side : EnumFacing.VALUES) {
                if (include.test(side)) {
                    sides.add(side);
                }
            }
            sides.sort(Comparator.comparingDouble(
                side -> -fromCentre.dotProduct(new Vec3d(side.getDirectionVec()))));
            return sides;
        }

        public boolean isFree(BlockPos at) {
            return !this.world.isOutsideBuildHeight(at)
                && this.world.getBlockState(at).getBlock().isReplaceable(this.world, at);
        }
    }
}
