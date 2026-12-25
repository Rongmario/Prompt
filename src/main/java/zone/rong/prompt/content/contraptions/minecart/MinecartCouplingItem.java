/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart;

import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.item.ItemProperties;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;

/**
 * The item that couples two carts. Clicking one cart selects it and clicking a second joins them.
 *
 * <p>Selection is the client's and lives in {@code CouplingHandlerClient}, because only the client
 * knows which cart the player clicked first. The server is told once both ends are picked, and
 * checks the pair again before it couples anything.
 *
 * <p>Create's wrench takes a coupling off again. Prompt's wrench does not answer carts, so sneaking
 * with the coupling in hand does it instead.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public class MinecartCouplingItem extends BaseItem {

    public MinecartCouplingItem(ItemProperties properties) {
        super(properties.stacksTo(16));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteractWithMinecart(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityMinecart cart)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (player == null) {
            return;
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(cart);
        if (controller == null || !controller.isPresent()) {
            return;
        }

        ItemStack held = player.getHeldItem(event.getHand());
        boolean wrench = held.getItem() == AllItems.WRENCH.get()
            && (controller.isConnectedToCoupling() || controller.isLeadingCoupling());
        if (!wrench && held.getItem() != AllItems.MINECART_COUPLING.get()) {
            return;
        }

        if (wrench || player.isSneaking()) {
            decouple(event.getWorld(), player, controller);
        } else if (controller.isFullyCoupled() && !event.getWorld().isRemote) {
            CouplingHandler.status(player, "two_couplings_max");
        }

        event.setCanceled(true);
    }

    private static void decouple(World world, EntityPlayer player, MinecartController controller) {
        int couplings = (controller.isConnectedToCoupling() ? 1 : 0)
            + (controller.isLeadingCoupling() ? 1 : 0);
        if (couplings == 0 || world.isRemote) {
            return;
        }

        // A contraption's own coupling was never an item, so it is not given back as one.
        for (boolean forward : new boolean[] { true, false }) {
            if (controller.hasContraptionCoupling(forward)) {
                couplings--;
            }
        }

        CouplingHandler.status(player, "removed");
        controller.decouple();
        if (!player.capabilities.isCreativeMode && couplings > 0) {
            ItemStack returned = new ItemStack(AllItems.MINECART_COUPLING.get(), couplings);
            if (!player.inventory.addItemStackToInventory(returned)) {
                player.dropItem(returned, false);
            }
        }
    }
}
