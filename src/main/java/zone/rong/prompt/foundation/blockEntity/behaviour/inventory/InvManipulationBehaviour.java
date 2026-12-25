/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BehaviourType;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.item.ExtractionCountMode;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.foundation.utility.BlockFace;

/**
 * Reaches into whatever inventory sits against one face of a machine. The funnel extracts through
 * one of these, and the same object does the inserting in the other direction.
 */
public class InvManipulationBehaviour extends BlockEntityBehaviour {

    public static final BehaviourType<InvManipulationBehaviour> TYPE = new BehaviourType<>();

    public static final BehaviourType<InvManipulationBehaviour> EXTRACT = new BehaviourType<>();

    public static final BehaviourType<InvManipulationBehaviour> INSERT = new BehaviourType<>();

    private final BehaviourType<InvManipulationBehaviour> behaviourType;

    private final InterfaceProvider target;

    private IItemHandler targetCapability;

    private boolean simulateNext;

    private boolean findNewNextTick = true;

    public InvManipulationBehaviour(SmartBlockEntity blockEntity, InterfaceProvider target) {
        this(TYPE, blockEntity, target);
    }

    private InvManipulationBehaviour(BehaviourType<InvManipulationBehaviour> behaviourType,
                                     SmartBlockEntity blockEntity, InterfaceProvider target) {
        super(blockEntity);
        this.behaviourType = behaviourType;
        this.target = target;
        this.setLazyTickRate(5);
    }

    public static InvManipulationBehaviour forExtraction(SmartBlockEntity blockEntity,
                                                         InterfaceProvider target) {
        return new InvManipulationBehaviour(EXTRACT, blockEntity, target);
    }

    public static InvManipulationBehaviour forInsertion(SmartBlockEntity blockEntity,
                                                        InterfaceProvider target) {
        return new InvManipulationBehaviour(INSERT, blockEntity, target);
    }

    public InvManipulationBehaviour simulate() {
        this.simulateNext = true;
        return this;
    }

    public boolean hasInventory() {
        return this.targetCapability != null;
    }

    @Nullable
    public IItemHandler getInventory() {
        return this.targetCapability;
    }

    public BlockFace getTarget() {
        return this.target.getTarget(this.getWorld(), this.getPos(),
            this.blockEntity.getBlockState());
    }

    public ItemStack extract(ExtractionCountMode mode, int amount) {
        return this.extract(mode, amount, stack -> true);
    }

    public ItemStack extract(ExtractionCountMode mode, int amount, Predicate<ItemStack> filter) {
        boolean simulate = this.simulateNext;
        this.simulateNext = false;
        if (this.getWorld().isRemote || this.targetCapability == null) {
            return ItemStack.EMPTY;
        }
        return ItemHelper.extract(this.targetCapability, this.filterTest(filter), mode, amount,
            simulate);
    }

    public ItemStack insert(ItemStack stack) {
        boolean simulate = this.simulateNext;
        this.simulateNext = false;
        return this.targetCapability == null ? stack
            : ItemHandlerHelper.insertItemStacked(this.targetCapability, stack, simulate);
    }

    private Predicate<ItemStack> filterTest(Predicate<ItemStack> custom) {
        FilteringBehaviour filtering = this.blockEntity.getBehaviour(FilteringBehaviour.TYPE);
        return filtering == null ? custom : custom.and(filtering::test);
    }

    @Override
    public void initialize() {
        super.initialize();
        this.findNewNextTick = true;
    }

    @Override
    public void onNeighborChanged(BlockPos neighborPos) {
        if (this.getTarget().connectedPos().equals(neighborPos)) {
            this.targetCapability = null;
            this.findNewNextTick = true;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.findNewNextTick || this.getWorld().getTotalWorldTime() % 64 == 0) {
            this.findNewNextTick = false;
            this.findNewCapability();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.targetCapability == null) {
            this.findNewCapability();
        }
    }

    private void findNewCapability() {
        BlockFace targetFace = this.getTarget();
        BlockPos pos = targetFace.connectedPos();
        EnumFacing side = targetFace.face().getOpposite();
        this.targetCapability = null;
        if (!this.getWorld().isBlockLoaded(pos)) {
            return;
        }
        TileEntity blockEntity = this.getWorld().getTileEntity(pos);
        if (blockEntity != null
            && blockEntity.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side)) {
            this.targetCapability =
                blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
        }
    }

    @Override
    public BehaviourType<?> getType() {
        return this.behaviourType;
    }

    /**
     * Which face of the machine acts as the opening, given its state.
     */
    @FunctionalInterface
    public interface InterfaceProvider {

        BlockFace getTarget(net.minecraft.world.World world, BlockPos pos,
                            net.minecraft.block.state.IBlockState state);
    }
}
