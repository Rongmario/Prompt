/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Places track, and turns track already in the way into a crossing.
 *
 * <p>Create lays a whole curve or run from one click with its own placement pass. Without curves
 * there is nothing to fit, so the item places one block and only has to handle the case where it
 * meets track running the other way. See {@code docs/divergences.md}.
 */
public class TrackBlockItem extends ItemBlock {

    public TrackBlockItem(TrackBlock block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        IBlockState existing = world.getBlockState(pos);
        if (!TrackBlock.isTrack(existing)) {
            return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        }

        ItemStack stack = player.getHeldItem(hand);
        TrackShape placed = this.shapeFor(player);
        TrackShape crossing = TrackShape.combine(existing.getValue(TrackBlock.SHAPE), placed);
        if (crossing == null) {
            return EnumActionResult.FAIL;
        }

        if (!world.isRemote) {
            world.setBlockState(pos, existing.withProperty(TrackBlock.SHAPE, crossing));
            TrackPropagator.onRailAdded(world, pos, world.getBlockState(pos));
        }
        world.playSound(player, pos, this.block.getSoundType().getPlaceSound(),
            SoundCategory.BLOCKS, 1.0F, 1.0F);

        if (!player.capabilities.isCreativeMode) {
            stack.shrink(1);
        }
        return EnumActionResult.SUCCESS;
    }

    /** The shape the player's own facing would have placed, which is what crosses the existing one. */
    private TrackShape shapeFor(EntityPlayer player) {
        IBlockState state = ((TrackBlock) this.block).getStateForPlacement(player.world,
            BlockPos.ORIGIN, EnumFacing.UP, 0, 0, 0, 0, player);
        return state.getValue(TrackBlock.SHAPE);
    }
}
