/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.placement;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.AllPlacementHelpers;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.extendoGrip.ExtendoGripItem;
import zone.rong.prompt.infrastructure.config.EquipmentConfig;

import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Runs the placement helpers on a right click, ahead of the clicked block and the held item. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class PlacementHelpers {

    private PlacementHelpers() {}

    /** The offset the first fitting helper gives, or null if the click is an ordinary one. */
    public static @Nullable PlacementOffset find(EntityPlayer player, World world, ItemStack stack,
                                                 BlockPos pos, EnumFacing face, Vec3d hit) {
        if (player.isSneaking() || player.isSpectator() || !(stack.getItem() instanceof ItemBlock item)) {
            return null;
        }
        Block held = item.getBlock();
        List<PlacementHelper> helpers = AllPlacementHelpers.ALL;
        IBlockState state = null;
        for (PlacementHelper helper : helpers) {
            if (!helper.held().test(held)) {
                continue;
            }
            if (state == null) {
                state = world.getBlockState(pos);
            }
            if (!helper.target().test(state)) {
                continue;
            }
            PlacementOffset offset = helper.finder()
                .find(new PlacementHelper.Click(player, world, state, pos, face, hit), held);
            if (offset != null && player.canPlayerEdit(offset.pos(), face, stack)) {
                return offset;
            }
        }
        return null;
    }

    /** How far down a run a helper looks for the free block at its end. */
    public static int range(EntityPlayer player) {
        return EquipmentConfig.PLACEMENT_ASSIST_RANGE + (ExtendoGripItem.isHolding(player) ? 4 : 0);
    }

    /** Extends the run of blocks along one axis that the clicked block is part of. */
    public static PlacementHelper.Finder pole(Predicate<IBlockState> member,
                                              Function<IBlockState, EnumFacing.Axis> axisOf,
                                              IProperty<?>... copied) {
        return (click, held) -> {
            EnumFacing.Axis axis = axisOf.apply(click.state());
            for (EnumFacing side : click.sides(side -> side.getAxis() == axis)) {
                BlockPos end = click.pos().offset(side);
                int length = 0;
                IBlockState found = click.world().getBlockState(end);
                while (member.test(found) && axisOf.apply(found) == axis) {
                    length++;
                    end = end.offset(side);
                    found = click.world().getBlockState(end);
                }
                if (length < range(click.player()) && click.isFree(end)) {
                    return new PlacementOffset(end, copy(click.state(), held.getDefaultState(), copied));
                }
            }
            return null;
        };
    }

    /** Puts the block beside the clicked one, across the axis it faces along. */
    public static PlacementHelper.Finder beside(Function<IBlockState, EnumFacing.Axis> normal,
                                                IProperty<?>... copied) {
        return (click, held) -> {
            EnumFacing.Axis axis = normal.apply(click.state());
            for (EnumFacing side : click.sides(side -> side.getAxis() != axis)) {
                BlockPos target = click.pos().offset(side);
                if (click.isFree(target)) {
                    return new PlacementOffset(target, copy(click.state(), held.getDefaultState(), copied));
                }
            }
            return null;
        };
    }

    private static IBlockState copy(IBlockState from, IBlockState to, IProperty<?>[] properties) {
        for (IProperty<?> property : properties) {
            to = copy(from, to, property);
        }
        return to;
    }

    private static <T extends Comparable<T>> IBlockState copy(IBlockState from, IBlockState to,
                                                              IProperty<T> property) {
        return to.withProperty(property, from.getValue(property));
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        World world = event.getWorld();
        Vec3d hit = event.getHitVec();
        if (hit == null || event.getFace() == null || event.getUseItem() == Event.Result.DENY) {
            return;
        }
        ItemStack stack = event.getItemStack();
        PlacementOffset offset = find(player, world, stack, event.getPos(), event.getFace(), hit);
        if (offset == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!world.isRemote) {
            place(player, event.getHand(), world, stack, event.getFace(), offset);
        }
    }

    private static void place(EntityPlayer player, EnumHand hand, World world, ItemStack stack,
                              EnumFacing face, PlacementOffset offset) {
        BlockPos pos = offset.pos();
        if (!world.isBlockModifiable(player, pos)) {
            return;
        }
        ItemBlock item = (ItemBlock) stack.getItem();
        BlockSnapshot before = BlockSnapshot.getBlockSnapshot(world, pos);
        if (!item.placeBlockAt(stack, player, world, pos, face, 0.5F, 0.5F, 0.5F, offset.state())) {
            return;
        }
        if (ForgeEventFactory.onPlayerBlockPlace(player, before, face, hand).isCanceled()) {
            before.restore(true, false);
            return;
        }
        offset.after().accept(world);
        IBlockState placed = world.getBlockState(pos);
        SoundType sound = placed.getBlock().getSoundType(placed, world, pos, player);
        world.playSound(null, pos, sound.getPlaceSound(), SoundCategory.BLOCKS,
            (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        player.addStat(StatList.getObjectUseStats(item));
        if (!player.isCreative()) {
            stack.shrink(1);
        }
    }
}
