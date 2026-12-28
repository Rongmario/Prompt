/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.belt.item.BeltConnectorItem;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;

/**
 * Shortens, splits, lengthens and joins built belts. A run is taken apart, its blocks are changed,
 * and it is walked again with its items put back where they were.
 */
public final class BeltSlicer {

    /** Set while blocks of a run change, so that breaking one does not take the run with it. */
    private static boolean slicing;

    private BeltSlicer() {}

    static boolean isSlicing() {
        return slicing;
    }

    /** {@code hit} is where on the block the click landed. PASS leaves the click to the wrench. */
    public static EnumActionResult useWrench(IBlockState state, World world, BlockPos pos,
                                             EntityPlayer player, EnumFacing side, Vec3d hit) {
        BeltBlockEntity controller = BeltHelper.getControllerBE(world, pos);
        BeltBlockEntity segment = BeltHelper.getSegmentBE(world, pos);
        if (controller == null || segment == null) {
            return EnumActionResult.PASS;
        }
        BeltPart part = state.getValue(BeltBlock.PART);
        // The side of a cased belt is the casing's, which the wrench takes off.
        if (segment.casing != BeltBlockEntity.CasingType.NONE && side != EnumFacing.UP) {
            return EnumActionResult.PASS;
        }
        if (part == BeltPart.PULLEY && !side.getAxis().isVertical()) {
            return EnumActionResult.PASS;
        }
        int length = controller.beltLength;
        if (length == 2) {
            return EnumActionResult.FAIL;
        }

        BlockPos step = step(state);
        BlockPos start = controller.getPos();
        if (hoveringEnd(state, hit)) {
            if (world.isRemote) {
                return EnumActionResult.SUCCESS;
            }
            boolean atEnd = part == BeltPart.END;
            BlockPos next = atEnd ? pos.subtract(step) : pos.add(step);
            if (atEnd) {
                new ArrayList<>(controller.getInventory().getTransportedItems()).stream()
                    .filter(item -> item.beltPosition > length - 1)
                    .forEach(item -> {
                        controller.getInventory().eject(item);
                        controller.getInventory().getTransportedItems().remove(item);
                    });
            }
            List<TransportedItemStack> items = dismantle(world, start);
            boolean shaftBack = world.getBlockState(next).getValue(BeltBlock.PART) == BeltPart.PULLEY;
            change(world, next, state);
            change(world, pos, Blocks.AIR.getDefaultState());
            world.playEvent(2001, pos, net.minecraft.block.Block.getStateId(state));
            if (shaftBack && !player.isCreative()) {
                ItemHandlerHelper.giveItemToPlayer(player, AllBlocks.SHAFT.asStack());
            }
            if (atEnd) {
                restore(world, start, items, 0);
            } else {
                items.removeIf(item -> {
                    if (item.beltPosition > 1) {
                        return false;
                    }
                    EntityItem dropped = new EntityItem(world, pos.getX() + 0.5,
                        pos.getY() + 11 / 16.0, pos.getZ() + 0.5, item.stack);
                    dropped.setDefaultPickupDelay();
                    world.spawnEntity(dropped);
                    return true;
                });
                restore(world, next, items, -1);
            }
            return EnumActionResult.SUCCESS;
        }

        // Split at the clicked half of a middle segment.
        Vec3d fromCentre = hit.subtract(0.5, 0.5, 0.5);
        boolean positive = fromCentre.dotProduct(new Vec3d(step)) > 0;
        int index = segment.index;
        if (index == 0 || index == 1 && !positive
            || index == length - 1 || index == length - 2 && positive) {
            return EnumActionResult.FAIL;
        }
        BlockPos next = positive ? pos.add(step) : pos.subtract(step);

        if (!player.isCreative()) {
            int shafts = (segment.hasPulley() ? 0 : 1)
                + (world.getBlockState(next).getValue(BeltBlock.PART) == BeltPart.MIDDLE ? 1 : 0);
            Item shaft = Item.getItemFromBlock(AllBlocks.SHAFT.get());
            Item connector = AllItems.BELT_CONNECTOR.get();
            if (player.inventory.clearMatchingItems(shaft, -1, 0, null) < shafts
                || player.inventory.clearMatchingItems(connector, -1, 0, null) < 1) {
                return EnumActionResult.FAIL;
            }
            if (!world.isRemote) {
                if (shafts > 0) {
                    player.inventory.clearMatchingItems(shaft, -1, shafts, null);
                }
                player.inventory.clearMatchingItems(connector, -1, 1, null);
            }
        }
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }

        List<TransportedItemStack> items = dismantle(world, start);
        change(world, pos, state.withProperty(BeltBlock.PART, positive ? BeltPart.END : BeltPart.START));
        change(world, next, world.getBlockState(next)
            .withProperty(BeltBlock.PART, positive ? BeltPart.START : BeltPart.END));
        world.playSound(null, pos, SoundEvents.BLOCK_CLOTH_HIT, SoundCategory.PLAYERS, 0.5F, 2.3F);

        int cut = index + (positive ? 1 : 0);
        List<TransportedItemStack> beyond = new ArrayList<>(items);
        beyond.removeIf(item -> item.beltPosition <= cut);
        items.removeAll(beyond);
        restore(world, start, items, 0);
        restore(world, positive ? next : pos, beyond, -cut);
        return EnumActionResult.SUCCESS;
    }

    /** At the end of a run, adds a segment or joins the run that carries on from there. */
    public static EnumActionResult useConnector(IBlockState state, World world, BlockPos pos,
                                                EntityPlayer player, Vec3d hit) {
        BeltBlockEntity controller = BeltHelper.getControllerBE(world, pos);
        if (controller == null || !hoveringEnd(state, hit)) {
            return EnumActionResult.PASS;
        }
        int length = controller.beltLength;
        if (length >= BeltConnectorItem.maxLength()) {
            return EnumActionResult.FAIL;
        }

        BlockPos step = step(state);
        BlockPos start = controller.getPos();
        boolean atEnd = state.getValue(BeltBlock.PART) == BeltPart.END;
        BlockPos next = atEnd ? pos.add(step) : pos.subtract(step);
        IBlockState nextState = world.getBlockState(next);

        BeltBlockEntity other = null;
        if (!nextState.getBlock().isReplaceable(world, next)) {
            if (!BeltBlock.isBelt(nextState) || !compatible(state, nextState)) {
                return EnumActionResult.FAIL;
            }
            other = BeltHelper.getControllerBE(world, next);
            if (other == null || other == controller
                || other.beltLength + length > BeltConnectorItem.maxLength()) {
                return EnumActionResult.FAIL;
            }
        }
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }

        if (other == null) {
            List<TransportedItemStack> items = dismantle(world, start);
            change(world, pos, state.withProperty(BeltBlock.PART, BeltPart.MIDDLE));
            change(world, next, state);
            world.playSound(null, pos, SoundEvents.BLOCK_CLOTH_PLACE, SoundCategory.PLAYERS, 0.5F, 1);
            restore(world, atEnd ? start : next, items, atEnd ? 0 : 1);
            return EnumActionResult.SUCCESS;
        }

        int otherLength = other.beltLength;
        BlockPos otherStart = other.getPos();
        boolean flip = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING)
            != nextState.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        List<BlockPos> otherChain = BeltBlock.getBeltChain(world, otherStart);
        List<TransportedItemStack> items = dismantle(world, start);
        List<TransportedItemStack> otherItems = dismantle(world, otherStart);
        if (flip) {
            for (BlockPos segment : otherChain) {
                change(world, segment, flipped(world.getBlockState(segment)));
            }
            otherItems.forEach(item -> {
                item.beltPosition = otherLength - item.beltPosition;
                item.prevBeltPosition = item.beltPosition;
            });
        }
        change(world, pos, state.withProperty(BeltBlock.PART, BeltPart.MIDDLE));
        change(world, next, state.withProperty(BeltBlock.PART, BeltPart.MIDDLE));
        world.playSound(null, pos, SoundEvents.BLOCK_CLOTH_HIT, SoundCategory.PLAYERS, 0.5F, 1.3F);
        if (!player.isCreative()) {
            ItemHandlerHelper.giveItemToPlayer(player, AllBlocks.SHAFT.asStack(2));
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(AllItems.BELT_CONNECTOR.get()));
        }

        // The joined run starts where the front one did, which a flip moves to its far end.
        BlockPos joinedStart = atEnd ? start : flip ? otherChain.get(otherChain.size() - 1) : otherStart;
        restore(world, joinedStart, items, atEnd ? 0 : otherLength);
        restore(world, joinedStart, otherItems, atEnd ? length : 0);
        return EnumActionResult.SUCCESS;
    }

    private static BlockPos step(IBlockState state) {
        Vec3d vector = BeltHelper.getBeltVector(state);
        return new BlockPos((int) vector.x, (int) vector.y, (int) vector.z);
    }

    private static boolean hoveringEnd(IBlockState state, Vec3d hit) {
        BeltPart part = state.getValue(BeltBlock.PART);
        if (part == BeltPart.MIDDLE || part == BeltPart.PULLEY) {
            return false;
        }
        boolean ahead = hit.subtract(0.5, 0.5, 0.5).dotProduct(BeltHelper.getBeltVector(state)) > 0;
        return ahead == (part == BeltPart.END);
    }

    private static boolean compatible(IBlockState state, IBlockState next) {
        EnumFacing facing = state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        EnumFacing nextFacing = next.getValue(HorizontalKineticBlock.HORIZONTAL_FACING);
        BeltSlope slope = BeltBlock.getSlope(state);
        BeltSlope nextSlope = BeltBlock.getSlope(next);
        if (slope.isDiagonal()) {
            return nextSlope.isDiagonal()
                && (nextSlope == slope ? facing == nextFacing : facing == nextFacing.getOpposite());
        }
        return slope == nextSlope && facing.getAxis() == nextFacing.getAxis();
    }

    /** The same segment as seen from the other end of its run. */
    private static IBlockState flipped(IBlockState state) {
        BeltSlope slope = BeltBlock.getSlope(state);
        BeltPart part = state.getValue(BeltBlock.PART);
        if (slope.isDiagonal()) {
            state = BeltBlock.withSlope(state,
                slope == BeltSlope.UPWARD ? BeltSlope.DOWNWARD : BeltSlope.UPWARD);
        }
        if (part == BeltPart.START || part == BeltPart.END) {
            state = state.withProperty(BeltBlock.PART,
                part == BeltPart.START ? BeltPart.END : BeltPart.START);
        }
        return state.withProperty(HorizontalKineticBlock.HORIZONTAL_FACING,
            state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING).getOpposite());
    }

    /** Lifts the items off a run and leaves its segments without one. */
    private static List<TransportedItemStack> dismantle(World world, BlockPos start) {
        BeltBlockEntity controller = BeltHelper.getSegmentBE(world, start);
        controller.getInventory().write();
        List<TransportedItemStack> items =
            new ArrayList<>(controller.getInventory().getTransportedItems());
        for (BlockPos pos : BeltBlock.getBeltChain(world, start)) {
            BeltBlockEntity belt = BeltHelper.getSegmentBE(world, pos);
            if (belt != null) {
                belt.detachKinetics();
                belt.dismantle();
            }
        }
        return items;
    }

    private static void change(World world, BlockPos pos, IBlockState state) {
        slicing = true;
        try {
            KineticBlockEntity.switchToBlockState(world, pos, state);
        } finally {
            slicing = false;
        }
    }

    private static void restore(World world, BlockPos start, List<TransportedItemStack> items,
                                int shift) {
        BeltBlock.initBelt(world, start);
        BeltBlockEntity controller = BeltHelper.getControllerBE(world, start);
        if (controller == null) {
            return;
        }
        for (TransportedItemStack item : items) {
            item.beltPosition += shift;
            item.prevBeltPosition = item.beltPosition;
            item.insertedAt = (int) item.beltPosition;
            controller.getInventory().addItem(item);
        }
        controller.markDirty();
        controller.sendData();
    }
}
