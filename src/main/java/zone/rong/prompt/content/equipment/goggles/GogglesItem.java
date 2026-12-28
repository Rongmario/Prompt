/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import zone.rong.prompt.compat.baubles.BaublesCompat;
import javax.annotation.Nullable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;

/**
 * Worn on the head, where it makes a machine report itself. Create renders a model on the
 * player's face, which Prompt leaves out, so the item is only visible in the slot.
 */
public class GogglesItem extends Item {

    public GogglesItem() {
        this.setMaxStackSize(1);
    }

    public static boolean isWearingGoggles(@Nullable EntityPlayer player) {
        return player != null
            && (player.getItemStackFromSlot(EntityEquipmentSlot.HEAD).getItem() == AllItems.GOGGLES.get()
            || BaublesCompat.worn(player).stream()
                .anyMatch(stack -> stack.getItem() == AllItems.GOGGLES.get()));
    }

    @Override
    public EntityEquipmentSlot getEquipmentSlot(ItemStack stack) {
        return EntityEquipmentSlot.HEAD;
    }

    @Override
    public boolean isValidArmor(ItemStack stack, EntityEquipmentSlot slot, Entity entity) {
        return slot == EntityEquipmentSlot.HEAD;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        ItemStack worn = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (!worn.isEmpty() && !(worn.getItem() instanceof GogglesItem)) {
            return new ActionResult<>(EnumActionResult.FAIL, held);
        }

        player.setItemStackToSlot(EntityEquipmentSlot.HEAD, held.copy());
        player.setHeldItem(hand, worn);
        return new ActionResult<>(EnumActionResult.SUCCESS, held);
    }
}
