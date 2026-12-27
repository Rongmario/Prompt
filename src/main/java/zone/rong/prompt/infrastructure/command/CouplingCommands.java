/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import zone.rong.prompt.content.contraptions.minecart.CouplingHandler;
import zone.rong.prompt.content.contraptions.minecart.capability.CapabilityMinecartController;
import zone.rong.prompt.content.contraptions.minecart.capability.MinecartController;

/** {@code /create coupling}. */
final class CouplingCommands {

    private CouplingCommands() {}

    static Group coupling() {
        return new Group("coupling", 2,
            new Leaf("add", 2, "/create coupling add <cart1> <cart2>", 1, CouplingCommands::add)
                .completingPlayers(),
            new Leaf("remove", 2, "/create coupling remove <cart1> <cart2>", 2, CouplingCommands::remove),
            new Leaf("removeAll", 2, "/create coupling removeAll <cart>", 1, CouplingCommands::removeAll));
    }

    private static EntityMinecart cart(Entity entity) throws CommandException {
        if (entity instanceof EntityMinecart cart) {
            return cart;
        }
        throw new CommandException("Only Minecarts can be coupled");
    }

    private static void add(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        List<Entity> entities = new ArrayList<>(CommandBase.getEntityList(server, sender, args[0]));
        if (args.length > 1) {
            entities.addAll(CommandBase.getEntityList(server, sender, args[1]));
        }
        if (entities.size() != 2) {
            throw new CommandException("Your selector targeted " + entities.size()
                + " entities. You can only couple 2 Minecarts at a time.");
        }
        EntityMinecart first = cart(entities.get(0));
        EntityMinecart second = cart(entities.get(1));
        if (first.world != second.world) {
            throw new CommandException("Minecarts have to be in the same Dimension");
        }
        CouplingHandler.tryToCoupleCarts(sender.getCommandSenderEntity() instanceof EntityPlayer player
            ? player : null, first.world, first.getEntityId(), second.getEntityId());
    }

    private static MinecartController controller(MinecraftServer server, ICommandSender sender, String selector)
        throws CommandException {
        EntityMinecart cart = cart(CommandBase.getEntity(server, sender, selector));
        MinecartController controller = CapabilityMinecartController.getIfPresent(cart.world, cart.getUniqueID());
        if (controller == null || couplings(controller) == 0) {
            throw new CommandException("Minecart has no Couplings Attached");
        }
        return controller;
    }

    private static int couplings(MinecartController controller) {
        return (controller.isConnectedToCoupling() ? 1 : 0) + (controller.isLeadingCoupling() ? 1 : 0);
    }

    private static void remove(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        MinecartController controller = controller(server, sender, args[0]);
        EntityMinecart second = cart(CommandBase.getEntity(server, sender, args[1]));
        for (boolean main : new boolean[] { true, false }) {
            if (!second.getUniqueID().equals(controller.getCoupledCart(main))) {
                continue;
            }
            MinecartController other =
                CapabilityMinecartController.getIfPresent(second.world, second.getUniqueID());
            if (other != null) {
                controller.removeConnection(main);
                other.removeConnection(!main);
            }
            return;
        }
        throw new CommandException("The specified Carts are not coupled");
    }

    private static void removeAll(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        MinecartController controller = controller(server, sender, args[0]);
        int couplings = couplings(controller);
        controller.decouple();
        sender.sendMessage(new TextComponentString("Removed " + couplings + " couplings from the Minecart"));
    }
}
