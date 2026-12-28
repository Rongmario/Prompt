/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.baubles;

import javax.annotation.Nullable;

import baubles.api.BaubleType;
import baubles.api.IBauble;
import baubles.api.cap.BaublesCapabilities;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;

/** Kept apart, so that nothing loads a Baubles interface without the mod. */
record WornBauble(boolean head) implements IBauble, ICapabilityProvider {

    @Override
    public BaubleType getBaubleType(ItemStack stack) {
        return this.head ? BaubleType.HEAD : BaubleType.BODY;
    }

    /** A backtank's air changes while it is worn. */
    @Override
    public boolean willAutoSync(ItemStack stack, EntityLivingBase player) {
        return true;
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == BaublesCapabilities.CAPABILITY_ITEM_BAUBLE;
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        return this.hasCapability(capability, facing)
            ? BaublesCapabilities.CAPABILITY_ITEM_BAUBLE.cast(this) : null;
    }
}
