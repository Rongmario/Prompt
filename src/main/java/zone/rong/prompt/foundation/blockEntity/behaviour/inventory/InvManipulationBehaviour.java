/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour.inventory;

import net.minecraftforge.common.capabilities.Capability;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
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
public class InvManipulationBehaviour
    extends CapManipulationBehaviourBase<IItemHandler, InvManipulationBehaviour> {

    public static final BehaviourType<InvManipulationBehaviour> TYPE = new BehaviourType<>();

    public static final BehaviourType<InvManipulationBehaviour> EXTRACT = new BehaviourType<>();

    public static final BehaviourType<InvManipulationBehaviour> INSERT = new BehaviourType<>();

    private final BehaviourType<InvManipulationBehaviour> behaviourType;

    public InvManipulationBehaviour(SmartBlockEntity blockEntity, InterfaceProvider target) {
        this(TYPE, blockEntity, target);
    }

    private InvManipulationBehaviour(BehaviourType<InvManipulationBehaviour> behaviourType,
                                     SmartBlockEntity blockEntity, InterfaceProvider target) {
        super(blockEntity, target);
        this.behaviourType = behaviourType;
    }

    public static InvManipulationBehaviour forExtraction(SmartBlockEntity blockEntity,
                                                         InterfaceProvider target) {
        return new InvManipulationBehaviour(EXTRACT, blockEntity, target);
    }

    public static InvManipulationBehaviour forInsertion(SmartBlockEntity blockEntity,
                                                        InterfaceProvider target) {
        return new InvManipulationBehaviour(INSERT, blockEntity, target);
    }

    @Override
    protected Capability<IItemHandler> capability() {
        return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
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
    public BehaviourType<?> getType() {
        return this.behaviourType;
    }
}
