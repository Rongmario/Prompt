/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.compat.baubles;

import java.util.ArrayList;
import java.util.List;

import baubles.api.BaublesApi;
import baubles.api.cap.IBaublesItemHandler;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.equipment.armor.BacktankItem;
import zone.rong.prompt.content.equipment.goggles.GogglesItem;

/**
 * Lets goggles go in the head slot of Baubles and backtanks in the body slot. Create does the same
 * with Curios.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class BaublesCompat {

    private BaublesCompat() {}

    /** What the entity wears in Baubles slots, which is nothing without the mod. */
    public static List<ItemStack> worn(EntityLivingBase entity) {
        if (!(entity instanceof EntityPlayer player) || !Loader.isModLoaded("baubles")) {
            return List.of();
        }
        IBaublesItemHandler slots = BaublesApi.getBaublesHandler(player);
        List<ItemStack> worn = new ArrayList<>(slots.getSlots());
        for (int slot = 0; slot < slots.getSlots(); slot++) {
            worn.add(slots.getStackInSlot(slot));
        }
        return worn;
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<ItemStack> event) {
        Item item = event.getObject().getItem();
        if ((item instanceof GogglesItem || item instanceof BacktankItem)
            && Loader.isModLoaded("baubles")) {
            event.addCapability(new ResourceLocation(Prompt.ID, "bauble"),
                new WornBauble(item instanceof GogglesItem));
        }
    }
}
