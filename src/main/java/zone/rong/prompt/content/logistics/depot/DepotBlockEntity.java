/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.content.kinetics.belt.transport.TransportedItemStack;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

public class DepotBlockEntity extends SmartBlockEntity {

    private DepotBehaviour depotBehaviour;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        behaviours.add(this.depotBehaviour = new DepotBehaviour(this));
        this.depotBehaviour.addSubBehaviours(behaviours);
    }

    public ItemStack getHeldItem() {
        return this.depotBehaviour.getHeldItemStack();
    }

    public void setHeldItem(ItemStack item) {
        TransportedItemStack transported = new TransportedItemStack(item);
        if (this.depotBehaviour.getHeldItem() != null) {
            transported.angle = this.depotBehaviour.getHeldItem().angle;
        }
        this.depotBehaviour.setHeldItem(transported);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            ? (T) this.depotBehaviour.itemHandler : super.getCapability(capability, side);
    }
}
