/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.belt.behaviour;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * Lets a belt hand an item straight to whatever sits at the end of the run, rather than dropping
 * it. Without one the belt ejects onto the floor.
 */
public class DirectBeltInputBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<DirectBeltInputBehaviour> TYPE = new BehaviourType<>();

    private InsertionCallback tryInsert = this::defaultInsertionCallback;
    private AvailabilityPredicate canInsert = side -> true;
    private OccupiedPredicate isOccupied = side -> false;
    private boolean supportsBeltFunnels;

    public DirectBeltInputBehaviour(SmartBlockEntity blockEntity) {
        super(blockEntity);
    }

    public DirectBeltInputBehaviour allowingBeltFunnels() {
        this.supportsBeltFunnels = true;
        return this;
    }

    public DirectBeltInputBehaviour onlyInsertWhen(AvailabilityPredicate predicate) {
        this.canInsert = predicate;
        return this;
    }

    public DirectBeltInputBehaviour considerOccupiedWhen(OccupiedPredicate predicate) {
        this.isOccupied = predicate;
        return this;
    }

    public DirectBeltInputBehaviour setInsertionHandler(InsertionCallback callback) {
        this.tryInsert = callback;
        return this;
    }

    /** Whether a funnel standing on this block takes its belt shape. */
    public boolean canSupportBeltFunnels() {
        return this.supportsBeltFunnels;
    }

    public boolean canInsertFromSide(EnumFacing side) {
        return this.canInsert.test(side);
    }

    public boolean isOccupied(EnumFacing side) {
        return this.isOccupied.test(side);
    }

    /**
     * Hands a stack to a pulling belt funnel standing on this block, and returns what stayed. Null
     * when no such funnel stands there.
     */
    public @Nullable ItemStack tryExportingToBeltFunnel(ItemStack stack, @Nullable EnumFacing side,
                                                        boolean simulate) {
        World world = this.getWorld();
        BlockPos pos = this.getPos().up();
        IBlockState state = world.getBlockState(pos);
        if (!(state.getBlock() instanceof BeltFunnelBlock)
            || state.getValue(BeltFunnelBlock.SHAPE) != BeltFunnelBlock.Shape.PULLING
            || side != null && AbstractFunnelBlock.getFunnelFacing(state) != side) {
            return null;
        }
        if (world.isBlockPowered(pos)) {
            return stack;
        }
        return AbstractFunnelBlock.tryInsert(world, pos, stack, simulate);
    }

    public ItemStack handleInsertion(ItemStack stack, EnumFacing side, boolean simulate) {
        return this.handleInsertion(new TransportedItemStack(stack), side, simulate);
    }

    public ItemStack handleInsertion(TransportedItemStack stack, EnumFacing side, boolean simulate) {
        return this.tryInsert.apply(stack, side, simulate);
    }

    @Override
    public BehaviourType<?> getType() {
        return TYPE;
    }

    private ItemStack defaultInsertionCallback(TransportedItemStack inserted, EnumFacing side, boolean simulate) {
        if (!this.blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)) {
            return inserted.stack;
        }
        IItemHandler handler =
            this.blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
        if (handler == null) {
            return inserted.stack;
        }
        return ItemHandlerHelper.insertItemStacked(handler, inserted.stack.copy(), simulate);
    }

    @FunctionalInterface
    public interface InsertionCallback {
        ItemStack apply(TransportedItemStack stack, EnumFacing side, boolean simulate);
    }

    @FunctionalInterface
    public interface OccupiedPredicate {
        boolean test(EnumFacing side);
    }

    @FunctionalInterface
    public interface AvailabilityPredicate {
        boolean test(EnumFacing side);
    }
}
