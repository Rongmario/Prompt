/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.foundation.blockEntity.behaviour;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.client.ValueSettingsClient;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;

/** Takes a right click that lands on a value box, so neither the block nor the item sees it. */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class ValueSettingsInputHandler {

    private ValueSettingsInputHandler() {}

    public static boolean canInteract(EntityPlayer player) {
        return player != null && !player.isSpectator() && !player.isSneaking()
            && player.isAllowEdit();
    }

    @SubscribeEvent
    public static void onBlockActivated(PlayerInteractEvent.RightClickBlock event) {
        EntityPlayer player = event.getEntityPlayer();
        Vec3d hit = event.getHitVec();
        if (!canInteract(player) || hit == null || event.getFace() == null) {
            return;
        }
        TileEntity tile = event.getWorld().getTileEntity(event.getPos());
        if (!(tile instanceof SmartBlockEntity blockEntity)) {
            return;
        }
        ItemStack held = player.getHeldItem(event.getHand());
        for (BlockEntityBehaviour behaviour : blockEntity.getAllBehaviours()) {
            if (!(behaviour instanceof ValueSettingsBehaviour settings)
                || settings.getSlotPositioning() == null || !settings.isActive()
                || !settings.mayInteract(player)
                || settings.bypassesInput(player.getHeldItemMainhand())
                || settings.onlyVisibleWithWrench() && held.getItem() != AllItems.WRENCH.get()
                || !settings.testHit(behaviour, hit, event.getFace())) {
                continue;
            }
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
            if (event.getWorld().isRemote) {
                ValueSettingsClient.press(event.getPos(), settings.netId(), event.getHand(),
                    event.getFace());
            }
            return;
        }
    }
}
