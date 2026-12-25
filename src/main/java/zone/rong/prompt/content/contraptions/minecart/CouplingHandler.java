/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.minecart;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;
import zone.rong.prompt.infrastructure.config.KineticsConfig;

/**
 * Making and validating couplings between carts.
 *
 * <p>A coupling is refused rather than repaired where it would be ambiguous: three carts on one
 * cart, a chain that closes into a loop, or a cart whose other end is not loaded and so cannot be
 * checked.
 */
@Mod.EventBusSubscriber(modid = Prompt.ID)
public final class CouplingHandler {

    private static final int CHAIN_SAFETY_LIMIT = 1000;

    private CouplingHandler() {}

    /** A cart already carrying half a structure has no room for a rider. */
    @SubscribeEvent
    public static void preventMountingOccupiedCart(EntityMountEvent event) {
        Entity mounted = event.getEntityBeingMounted();
        if (event.getEntityMounting() instanceof AbstractContraptionEntity) {
            return;
        }
        MinecartController controller = CapabilityMinecartController.controllerOf(mounted);
        if (controller != null && controller.isCoupledThroughContraption()) {
            event.setCanceled(true);
        }
    }

    /** Every coupling in the world, once each, visited from the cart that leads it. */
    public static List<MinecartController[]> loadedCouplings(World world) {
        List<MinecartController[]> couplings = new ArrayList<>();
        for (UUID id : new HashSet<>(CapabilityMinecartController.cartsWithCoupling(world))) {
            MinecartController controller = CapabilityMinecartController.getIfPresent(world, id);
            if (controller == null || !controller.isLeadingCoupling()) {
                continue;
            }
            MinecartController coupled = CapabilityMinecartController.getIfPresent(world,
                controller.getCoupledCart(true));
            if (coupled != null) {
                couplings.add(new MinecartController[] { controller, coupled });
            }
        }
        return couplings;
    }

    /**
     * @param player null for a coupling a contraption makes for itself, which costs no item and
     *               keeps the two carts at their real distance rather than a minimum of two
     * @return false when the pair cannot be coupled, with the reason already sent to the player
     */
    public static boolean tryToCoupleCarts(@Nullable EntityPlayer player, World world, int cartId1,
                                           int cartId2) {
        Entity entity1 = world.getEntityByID(cartId1);
        Entity entity2 = world.getEntityByID(cartId2);
        if (!(entity1 instanceof EntityMinecart cart1) || !(entity2 instanceof EntityMinecart cart2)) {
            return false;
        }

        boolean contraptionCoupling = player == null;
        int distance = (int) cart1.getDistance(cart2);
        if (distance < 2) {
            if (contraptionCoupling) {
                return false;
            }
            distance = 2;
        }
        if (distance > KineticsConfig.MAX_CART_COUPLING_LENGTH) {
            status(player, "too_far");
            return false;
        }

        UUID mainId = cart1.getUniqueID();
        UUID connectedId = cart2.getUniqueID();
        MinecartController main = CapabilityMinecartController.getIfPresent(world, mainId);
        MinecartController connected = CapabilityMinecartController.getIfPresent(world, connectedId);

        if (main == null || connected == null) {
            status(player, "unloaded");
            return false;
        }
        if (main.isFullyCoupled() || connected.isFullyCoupled()) {
            status(player, "two_couplings_max");
            return false;
        }
        if (connectedId.equals(main.getCoupledCart(true))
            || mainId.equals(connected.getCoupledCart(true))) {
            return false;
        }
        if (!chainIsOpen(world, main, connected, player)
            || !chainIsOpen(world, connected, connected, player)) {
            return false;
        }

        if (!contraptionCoupling && !player.capabilities.isCreativeMode) {
            for (EnumHand hand : EnumHand.values()) {
                ItemStack held = player.getHeldItem(hand);
                if (held.getItem() == AllItems.MINECART_COUPLING.get()) {
                    held.shrink(1);
                    break;
                }
            }
        }

        main.prepareForCoupling(true);
        connected.prepareForCoupling(false);
        main.coupleWith(true, connectedId, distance, contraptionCoupling);
        connected.coupleWith(false, mainId, distance, contraptionCoupling);
        return true;
    }

    /**
     * Walks the chain one cart is already in, looking for the other. Reaching it would close a
     * loop, and a gap in the chain means one of its carts is not loaded to be checked.
     */
    private static boolean chainIsOpen(World world, MinecartController from,
                                            MinecartController looking,
                                            @Nullable EntityPlayer player) {
        MinecartController current = from;
        boolean forward = current.isLeadingCoupling();

        for (int safety = CHAIN_SAFETY_LIMIT; ; safety--) {
            if (safety <= 0) {
                Prompt.LOGGER.warn("Infinite loop while walking a coupling chain");
                return false;
            }
            if (current.getCoupledCart(forward) == null) {
                return true;
            }
            current = getNextInCouplingChain(world, current, forward);
            if (current == null) {
                status(player, "unloaded");
                return false;
            }
            if (current == looking) {
                status(player, "no_loops");
                return false;
            }
        }
    }

    /** Null at the end of the chain, or where the next cart is not loaded. */
    public static @Nullable MinecartController getNextInCouplingChain(World world,
                                                                     MinecartController controller,
                                                                     boolean forward) {
        UUID coupled = controller.getCoupledCart(forward);
        return coupled == null ? null
            : CapabilityMinecartController.getIfPresent(world, coupled);
    }

    public static void status(@Nullable EntityPlayer player, String key) {
        if (player != null) {
            player.sendStatusMessage(
                new TextComponentTranslation("prompt.minecart_coupling." + key), true);
        }
    }
}
