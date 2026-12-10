/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.gearbox;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.base.IRotate;

/**
 * The same gearbox, placed on its side. Create sells it as a separate item so a player does not
 * have to wrench one into place.
 */
public class VerticalGearboxItem extends ItemBlock {

    public VerticalGearboxItem() {
        super(AllBlocks.GEARBOX.get());
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, net.minecraft.entity.player.EntityPlayer player,
                                World world, BlockPos pos, EnumFacing side, float hitX, float hitY,
                                float hitZ, IBlockState newState) {
        return super.placeBlockAt(stack, player, world, pos, side, hitX, hitY, hitZ,
            newState.withProperty(zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock.AXIS, this.axis(world, pos, player)));
    }

    /** Lines up with a neighbour's shaft where there is one, otherwise across the player's view. */
    private EnumFacing.Axis axis(World world, BlockPos pos, EntityLivingBase placer) {
        EnumFacing.Axis preferred = null;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            BlockPos neighbour = pos.offset(side);
            IBlockState state = world.getBlockState(neighbour);
            if (!(state.getBlock() instanceof IRotate rotate)
                || !rotate.hasShaftTowards(world, neighbour, state, side.getOpposite())) {
                continue;
            }
            if (preferred != null && preferred != side.getAxis()) {
                return placer.getHorizontalFacing().rotateY().getAxis();
            }
            preferred = side.getAxis();
        }
        return preferred != null ? preferred : placer.getHorizontalFacing().rotateY().getAxis();
    }
}
