/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import javax.annotation.Nullable;

import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.EmptyFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;

import zone.rong.prompt.content.contraptions.Contraption;

public class PortableFluidInterfaceBlockEntity extends PortableStorageInterfaceBlockEntity {

    private IFluidHandler fluids = new InterfaceFluidHandler(this, EmptyFluidHandler.INSTANCE);

    @Override
    protected void connect(Contraption contraption) {
        this.fluids = new InterfaceFluidHandler(this, contraption.getStorage().getFluids());
    }

    @Override
    protected void disconnect() {
        this.fluids = new InterfaceFluidHandler(this, EmptyFluidHandler.INSTANCE);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
            || capability != CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            && super.hasCapability(capability, side);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return (T) this.fluids;
        }
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY ? null
            : super.getCapability(capability, side);
    }
}
