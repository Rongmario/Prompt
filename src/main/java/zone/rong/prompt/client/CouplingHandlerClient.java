/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.client;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.content.contraptions.sync.CouplingCreationPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/**
 * Which cart the player picked first, and the particles that say so.
 *
 * <p>Client only, because the pick is a UI state rather than world state. The server hears about
 * it once, as a pair of entity ids, and checks them itself.
 */
@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(value = Side.CLIENT, modid = Prompt.ID)
public final class CouplingHandlerClient {

    private static @Nullable EntityMinecart selectedCart;

    private CouplingHandlerClient() {}

    @SubscribeEvent
    public static void onInteractWithMinecart(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityMinecart cart) || !event.getWorld().isRemote) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (player == null || player.isSneaking()
            || player.getHeldItem(event.getHand()).getItem() != AllItems.MINECART_COUPLING.get()) {
            return;
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(cart);
        if (controller == null || !controller.isPresent() || controller.isFullyCoupled()) {
            return;
        }
        onCartClicked(player, cart);
    }

    /** Dropping the coupling clears the pick, so it cannot be left half made. */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || selectedCart == null) {
            return;
        }
        spawnSelectionParticles(selectedCart.getEntityBoundingBox(), false);

        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null || !holdingCoupling(player)) {
            selectedCart = null;
        }
    }

    private static void onCartClicked(EntityPlayer player, EntityMinecart cart) {
        if (Minecraft.getMinecraft().player != player) {
            return;
        }
        if (selectedCart == null || selectedCart == cart) {
            selectedCart = cart;
            spawnSelectionParticles(cart.getEntityBoundingBox(), true);
            return;
        }
        spawnSelectionParticles(cart.getEntityBoundingBox(), true);
        PromptNetwork.sendToServer(
            new CouplingCreationPacket(selectedCart.getEntityId(), cart.getEntityId()));
        selectedCart = null;
    }

    private static boolean holdingCoupling(EntityPlayer player) {
        return player.getHeldItemMainhand().getItem() == AllItems.MINECART_COUPLING.get()
            || player.getHeldItemOffhand().getItem() == AllItems.MINECART_COUPLING.get();
    }

    private static void spawnSelectionParticles(AxisAlignedBB box, boolean highlight) {
        World world = Minecraft.getMinecraft().world;
        if (world == null) {
            return;
        }
        Vec3d center = box.getCenter();
        EnumParticleTypes particle =
            highlight ? EnumParticleTypes.END_ROD : EnumParticleTypes.REDSTONE;

        // Redstone dust reads its speed as a colour, and all ones is white.
        int speed = highlight ? 0 : 1;

        for (int i = 0; i < (highlight ? 100 : 2); i++) {
            double angle = world.rand.nextDouble() * Math.PI * 2;
            double height = (world.rand.nextDouble() - 0.5D) / 4;
            world.spawnParticle(particle, center.x + Math.cos(angle), center.y + height,
                center.z + Math.sin(angle), speed, speed, speed);
        }
    }
}
