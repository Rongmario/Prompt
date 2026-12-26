/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import zone.rong.prompt.client.TrackPlacementClient;

/**
 * One click on a piece of track picks where to start from, and the next lays track from there to
 * wherever it lands, curving as needed. Sneaking forgets the start.
 */
public class TrackBlockItem extends ItemBlock {

    private static final String EXTEND = "ExtendedCurve";

    public TrackBlockItem(TrackBlock block) {
        super(block);
    }

    /** Set by the client just before a click made with the sprint key held. */
    public static void extendNextCurve(ItemStack stack) {
        stack.getOrCreateSubCompound("Placement").setBoolean(EXTEND, true);
    }

    @Override
    public boolean hasEffect(ItemStack stack) {
        return TrackPlacement.ConnectingFrom.of(stack) != null;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player,
                                                    EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player.isSneaking() && this.hasEffect(stack)) {
            this.clearSelection(world, player, stack);
            return new ActionResult<>(EnumActionResult.SUCCESS, stack);
        }
        return super.onItemRightClick(world, player, hand);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (hand == EnumHand.OFF_HAND) {
            return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
        }
        ItemStack stack = player.getHeldItem(hand);
        IBlockState state = world.getBlockState(pos);

        if (!this.hasEffect(stack)) {
            if (!TrackBlock.isTrack(state)) {
                return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
            }
            if (state.getValue(TrackBlock.SHAPE).isJunction()) {
                this.tell(world, player, "prompt.track.junction_start");
                return EnumActionResult.SUCCESS;
            }
            this.select(world, pos, state, player, stack);
            world.playSound(player, pos, SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,
                SoundCategory.BLOCKS, 0.75F, 1.0F);
            return EnumActionResult.SUCCESS;
        }
        if (player.isSneaking()) {
            this.clearSelection(world, player, stack);
            return EnumActionResult.SUCCESS;
        }

        boolean extend = stack.getSubCompound("Placement") != null
            || world.isRemote && TrackPlacementClient.wantsLongCurve();
        stack.removeSubCompound("Placement");

        if (!TrackBlock.isTrack(state)) {
            if (!state.getBlock().isReplaceable(world, pos)) {
                pos = pos.offset(facing);
            }
            if (!player.canPlayerEdit(pos, facing, stack)
                || !world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                return EnumActionResult.FAIL;
            }
            state = ((TrackBlock) this.block).getStateForPlacement(world, pos, facing, hitX, hitY,
                hitZ, 0, player);
        }

        TrackPlacement.Info info = TrackPlacement.tryConnect(world, player, pos, state, stack,
            extend, !world.isRemote);
        if (info.message != null) {
            this.tell(world, player, info.message);
        }
        if (!info.valid) {
            return EnumActionResult.FAIL;
        }
        if (!world.isRemote) {
            TrackPlacement.ConnectingFrom.clear(stack);
            if (!player.capabilities.isCreativeMode) {
                TrackPlacement.consumeTracks(player, stack, info.requiredTracks);
            }
        }
        world.playSound(player, pos, this.block.getSoundType().getPlaceSound(),
            SoundCategory.BLOCKS, 1.0F, 0.8F);
        return EnumActionResult.SUCCESS;
    }

    /** Remembers the end of the track at {@code pos} that faces away from the player. */
    public void select(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                       ItemStack stack) {
        TrackBlock track = (TrackBlock) state.getBlock();
        Vec3d axis =
            TrackPlacement.nearestAxis(state, player.getLookVec()).scale(-1);
        new TrackPlacement.ConnectingFrom(pos, axis,
            track.getUpNormal(world, pos, state).normalize(),
            track.getCurveStart(pos, state, axis)).write(stack);
    }

    private void clearSelection(World world, EntityPlayer player, ItemStack stack) {
        TrackPlacement.ConnectingFrom.clear(stack);
        this.tell(world, player, "prompt.track.selection_cleared");
        world.playSound(player, player.getPosition(), SoundEvents.ENTITY_ITEMFRAME_REMOVE_ITEM,
            SoundCategory.BLOCKS, 0.75F, 1.0F);
    }

    private void tell(World world, EntityPlayer player, String key) {
        if (!world.isRemote) {
            player.sendStatusMessage(new TextComponentTranslation(key), true);
        }
    }
}
