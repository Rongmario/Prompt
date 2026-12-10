/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.bucket;

import javax.annotation.Nullable;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStackSimple;

/**
 * A bucket of one of Create's fluids. It pours and fills like a water bucket through Forge's own
 * fluid handler, which is what the spout, the drain and the pipes read.
 */
public class FluidBucketItem extends Item {

    private final Fluid fluid;

    public FluidBucketItem(Fluid fluid) {
        this.fluid = fluid;
        this.setMaxStackSize(1);
        this.setContainerItem(Items.BUCKET);
    }

    public FluidStack getFluid() {
        return new FluidStack(this.fluid, Fluid.BUCKET_VOLUME);
    }

    @Override
    public @Nullable ICapabilityProvider initCapabilities(ItemStack stack,
                                                          @Nullable NBTTagCompound tag) {
        return new FluidHandlerItemStackSimple.SwapEmpty(stack,
            new ItemStack(Items.BUCKET), Fluid.BUCKET_VOLUME) {

            @Override
            public FluidStack getFluid() {
                return FluidBucketItem.this.getFluid();
            }

            @Override
            public boolean canFillFluidType(FluidStack resource) {
                return false;
            }
        };
    }
}
