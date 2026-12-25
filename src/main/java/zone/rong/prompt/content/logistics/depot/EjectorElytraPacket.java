/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.depot;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemElytra;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;

/** Opens the elytra of a thrown player, which the server refuses to do on the way up. */
public class EjectorElytraPacket extends BlockEntityConfigurationPacket<EjectorBlockEntity> {

    public EjectorElytraPacket() {
        super(EjectorBlockEntity.class);
    }

    public EjectorElytraPacket(BlockPos pos) {
        super(EjectorBlockEntity.class, pos);
    }

    @Override
    protected void applySettings(EntityPlayer player, EjectorBlockEntity ejector) {
        ItemStack chest = player.getItemStackFromSlot(EntityEquipmentSlot.CHEST);
        if (player instanceof EntityPlayerMP serverPlayer && chest.getItem() instanceof ItemElytra
            && ItemElytra.isUsable(chest)) {
            serverPlayer.setElytraFlying();
        }
    }
}
