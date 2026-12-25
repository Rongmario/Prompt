/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gearbox;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBlockSpecial;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * The same gearbox, placed on its side. Create sells it as a separate item so a player does not
 * have to wrench one into place.
 *
 * <p>Not an {@code ItemBlock}, because Forge would then take it for the gearbox's own item and
 * every upright gearbox would drop and pick as this one.
 */
public class VerticalGearboxItem extends ItemBlockSpecial {

    public VerticalGearboxItem() {
        super(AllBlocks.GEARBOX.get());
    }

    /** Meets a neighbour's shaft where there is one, otherwise lies across the player's view. */
    static EnumFacing.Axis getAxisForPlacement(World world, BlockPos pos, EntityLivingBase placer) {
        EnumFacing.Axis across = placer.getHorizontalFacing().rotateY().getAxis();
        EnumFacing.Axis connected = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            BlockPos neighbour = pos.offset(side);
            IBlockState state = world.getBlockState(neighbour);
            if (!(state.getBlock() instanceof IRotate rotate)
                || !rotate.hasShaftTowards(world, neighbour, state, side.getOpposite())) {
                continue;
            }
            if (connected != null && connected != side.getAxis()) {
                return across;
            }
            connected = side.getAxis();
        }
        if (connected == null) {
            return across;
        }

        // The faces on a gearbox's own axis are the two without a shaft.
        return connected == EnumFacing.Axis.X ? EnumFacing.Axis.Z : EnumFacing.Axis.X;
    }
}
