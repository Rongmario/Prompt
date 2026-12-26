/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.transport;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.redstone.displayLink.DisplayLinkBlock;
import zone.rong.prompt.content.redstone.displayLink.source.AccumulatedItemCountDisplaySource;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlock;
import zone.rong.prompt.content.logistics.tunnel.BeltTunnelBlockEntity;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlock;
import zone.rong.prompt.content.logistics.tunnel.BrassTunnelBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * What a belt item does on reaching a tunnel. A brass tunnel takes the item away to distribute it,
 * an andesite junction peels off single items to its side outputs, and both flap as items pass.
 */
public final class BeltTunnelInteractionHandler {

    private BeltTunnelInteractionHandler() {}

    /**
     * Returns true when the item may not move any further this tick.
     */
    public static boolean flapTunnelsAndCheckIfStuck(BeltInventory inventory,
                                                     TransportedItemStack current,
                                                     float nextOffset) {
        int currentSegment = (int) current.beltPosition;
        int upcomingSegment = (int) nextOffset;
        EnumFacing movementFacing = inventory.belt.getMovementFacing();
        if (!inventory.beltMovementPositive && nextOffset == 0) {
            upcomingSegment = -1;
        }
        if (currentSegment == upcomingSegment) {
            return false;
        }
        if (stuckAtTunnel(inventory, upcomingSegment, current.stack, movementFacing)) {
            current.beltPosition =
                currentSegment + (inventory.beltMovementPositive ? 0.99F : 0.01F);
            return true;
        }

        World world = inventory.belt.getWorld();
        boolean onServer = !world.isRemote;
        boolean removed = false;
        int arriving = current.stack.getCount();
        BeltTunnelBlockEntity nextTunnel = getTunnelOnSegment(inventory, upcomingSegment);

        if (nextTunnel instanceof BrassTunnelBlockEntity brassTunnel) {
            if (brassTunnel.hasDistributionBehaviour()) {
                if (!brassTunnel.canTakeItems()) {
                    return true;
                }
                if (onServer) {
                    brassTunnel.setStackToDistribute(current.stack, movementFacing.getOpposite());
                    current.stack = ItemStack.EMPTY;
                    inventory.belt.markDirty();
                    inventory.belt.sendData();
                }
                removed = true;
            }
        } else if (nextTunnel != null) {
            IBlockState state = nextTunnel.getBlockState();
            if (current.stack.getCount() > 1
                && state.getBlock() == AllBlocks.ANDESITE_TUNNEL.get()
                && BeltTunnelBlock.isJunction(state)
                && movementFacing.getAxis()
                    == state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS)) {
                if (peelOffToSides(world, nextTunnel, state, inventory, current,
                    upcomingSegment, onServer)) {
                    return true;
                }
            }
        }

        if (onServer) {
            flapTunnel(inventory, currentSegment, movementFacing, false);
            flapTunnel(inventory, upcomingSegment, movementFacing.getOpposite(), true);
            if (nextTunnel != null) {
                int amount = removed ? arriving : current.stack.getCount();
                DisplayLinkBlock.sendToGatherers(world, nextTunnel.getPos(),
                    AccumulatedItemCountDisplaySource.class,
                    (source, context) -> source.itemReceived(context, amount));
            }
        }
        return removed;
    }

    private static boolean peelOffToSides(World world, BeltTunnelBlockEntity tunnel,
                                          IBlockState state, BeltInventory inventory,
                                          TransportedItemStack current, int upcomingSegment,
                                          boolean onServer) {
        for (EnumFacing direction : EnumFacing.Plane.HORIZONTAL) {
            if (direction.getAxis() == state.getValue(BeltTunnelBlock.HORIZONTAL_AXIS)
                || !tunnel.flaps.containsKey(direction)) {
                continue;
            }
            BlockPos outPos = tunnel.getPos().down().offset(direction);
            DirectBeltInputBehaviour behaviour =
                BlockEntityBehaviour.get(world, outPos, DirectBeltInputBehaviour.TYPE);
            if (behaviour == null || !behaviour.canInsertFromSide(direction)) {
                continue;
            }
            ItemStack single = current.stack.copy();
            single.setCount(1);
            if (!behaviour.handleInsertion(single, direction, false).isEmpty()) {
                return true;
            }
            if (onServer) {
                flapTunnel(inventory, upcomingSegment, direction, false);
            }
            current.stack.shrink(1);
            inventory.belt.markDirty();
            inventory.belt.sendData();
            if (current.stack.getCount() <= 1) {
                break;
            }
        }
        return false;
    }

    private static boolean stuckAtTunnel(BeltInventory inventory, int offset, ItemStack stack,
                                         EnumFacing movementDirection) {
        BeltBlockEntity belt = inventory.belt;
        BlockPos pos = BeltHelper.getPositionForOffset(belt, offset).up();
        if (!(belt.getWorld().getBlockState(pos).getBlock() instanceof BrassTunnelBlock)) {
            return false;
        }
        TileEntity blockEntity = belt.getWorld().getTileEntity(pos);
        return blockEntity instanceof BrassTunnelBlockEntity tunnel
            && !tunnel.canInsert(movementDirection.getOpposite(), stack);
    }

    private static void flapTunnel(BeltInventory inventory, int offset, EnumFacing side,
                                   boolean inward) {
        BeltTunnelBlockEntity tunnel = getTunnelOnSegment(inventory, offset);
        if (tunnel != null) {
            tunnel.flap(side, inward);
        }
    }

    @Nullable
    private static BeltTunnelBlockEntity getTunnelOnSegment(BeltInventory inventory, int offset) {
        BeltBlockEntity belt = inventory.belt;
        if (BeltBlock.getSlope(belt.getBlockState()) != BeltSlope.HORIZONTAL) {
            return null;
        }
        return getTunnelOnPosition(belt.getWorld(),
            BeltHelper.getPositionForOffset(belt, offset));
    }

    @Nullable
    public static BeltTunnelBlockEntity getTunnelOnPosition(World world, BlockPos pos) {
        pos = pos.up();
        if (!(world.getBlockState(pos).getBlock() instanceof BeltTunnelBlock)) {
            return null;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof BeltTunnelBlockEntity tunnel ? tunnel : null;
    }
}
