/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.World;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.entity.TravellingPoint;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.station.GlobalStation;

/** {@code /create trains} and {@code /create train}. */
final class TrainCommands {

    private static final int LISTED = 5;

    private TrainCommands() {}

    static Group train() {
        return new Group("train", 2,
            new Leaf("remove", 2, "/create train remove <id>", 1, TrainCommands::remove),
            new Leaf("tp", 2, "/create train tp <id>", 1, TrainCommands::teleport));
    }

    static void report(ICommandSender sender) {
        GlobalRailwayManager railways = GlobalRailwayManager.get();
        World world = sender.getEntityWorld();
        Vec3d at = sender.getPositionVector();
        List<TrackGraph> graphs = railways.getTrackNetworks().stream()
            .sorted(Comparator.comparingDouble(graph -> graph.distanceToLocationSqr(world, at)))
            .toList();
        List<Train> trains = railways.getTrains().stream()
            .sorted(Comparator.comparingDouble(train -> distance(train, world, at)))
            .toList();

        line(sender, TextFormatting.WHITE, "-+------<< Train Summary: >>------+-");
        line(sender, TextFormatting.AQUA, "Track Networks: " + graphs.size());
        line(sender, TextFormatting.AQUA, "Signal Groups: " + railways.getSignalEdgeGroups().size());
        line(sender, TextFormatting.AQUA, "Trains: " + trains.size());
        if (!graphs.isEmpty()) {
            line(sender, TextFormatting.GOLD, "Nearest Graphs: ");
            for (TrackGraph graph : graphs.subList(0, Math.min(LISTED, graphs.size()))) {
                line(sender, TextFormatting.WHITE,
                    brief(graph.id) + " with " + graph.getNodes().size() + " Nodes");
                int signals = graph.getPoints(EdgePointType.SIGNAL).size();
                if (signals > 0) {
                    line(sender, TextFormatting.AQUA, " -> " + signals + " Signals");
                }
                int stations = graph.getPoints(EdgePointType.STATION).size();
                if (stations > 0) {
                    line(sender, TextFormatting.AQUA, " -> " + stations + " Stations");
                }
            }
            if (graphs.size() > LISTED) {
                line(sender, TextFormatting.WHITE, "[...]");
            }
        }
        if (!trains.isEmpty()) {
            line(sender, TextFormatting.GOLD, "Nearest Trains: ");
            for (Train train : trains.subList(0, Math.min(LISTED, trains.size()))) {
                describe(sender, world, train);
            }
            if (trains.size() > LISTED) {
                line(sender, TextFormatting.WHITE, "[...]");
            }
        }
        line(sender, TextFormatting.WHITE, "-+--------------------------------+-");
    }

    private static void describe(ICommandSender sender, World world, Train train) {
        line(sender, TextFormatting.WHITE,
            "\u252c" + brief(train.id) + ": " + train.name + ", " + train.carriages.size() + " Wagons");
        if (train.derailed) {
            line(sender, TextFormatting.GOLD, "\u251c\u2500Derailed");
        } else if (train.graph != null) {
            line(sender, TextFormatting.AQUA, "\u251c\u2500On Track: " + brief(train.graph.id));
        }
        EntityPlayer owner = train.getOwner(world);
        if (owner != null) {
            line(sender, TextFormatting.AQUA, "\u251c\u2500Owned by " + owner.getName());
        }
        GlobalStation station = train.getCurrentStation();
        if (station != null) {
            line(sender, TextFormatting.AQUA, "\u251c\u2500Waiting at: " + station.name);
        } else if (train.navigation.destination != null) {
            line(sender, TextFormatting.DARK_AQUA, "\u251c\u2500Travelling to " + train.navigation.destination.name
                + " (" + MathHelper.floor(train.navigation.distanceToDestination) + "m away)");
        }
        if (train.runtime.getSchedule() == null) {
            line(sender, TextFormatting.DARK_AQUA, "\u251c\u2500Idle, No Schedule");
        } else {
            line(sender, train.runtime.paused ? TextFormatting.DARK_AQUA : TextFormatting.AQUA,
                "\u251c\u2500Schedule, Entry " + train.runtime.currentEntry + ", "
                    + (train.runtime.paused ? "Paused" : train.runtime.state.name().replace('_', ' ')));
        }
        TravellingPoint point = whereabouts(train);
        if (point != null) {
            BlockPos pos = new BlockPos(point.getPosition());
            line(sender, TextFormatting.BLUE, "\u251c\u2500In dimension " + point.node1.getLocation().getDimension()
                + " near [" + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + "]");
        }
        button(sender, "\u251c\u2500", "Teleport", "/create train tp " + train.id, "Click to teleport to " + train.name);
        button(sender, "\u2514\u2500", "Remove", "/create train remove " + train.id, "Click to remove " + train.name);
    }

    private static void line(ICommandSender sender, TextFormatting color, String text) {
        ITextComponent line = new TextComponentString(text);
        line.getStyle().setColor(color);
        sender.sendMessage(line);
    }

    private static void button(ICommandSender sender, String branch, String label, String command, String hint) {
        ITextComponent button = new TextComponentString("[" + label + "]");
        button.getStyle().setColor(TextFormatting.GOLD)
            .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
            .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentString(hint)));
        sender.sendMessage(new TextComponentString(branch).appendSibling(button));
    }

    private static String brief(UUID id) {
        return id.toString().substring(0, 5);
    }

    /** The first point of the train that is on a track, or null. */
    private static @Nullable TravellingPoint whereabouts(Train train) {
        for (Carriage carriage : train.carriages) {
            TravellingPoint point = carriage.getLeadingPoint();
            if (point.edge != null) {
                return point;
            }
        }
        return null;
    }

    private static double distance(Train train, World world, Vec3d at) {
        TravellingPoint point = whereabouts(train);
        return point == null || point.node1.getLocation().getDimension() != world.provider.getDimension()
            ? Double.MAX_VALUE : point.getPosition().squareDistanceTo(at);
    }

    private static Train find(String argument) throws CommandException {
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (train.id.toString().equals(argument)) {
                return train;
            }
        }
        throw new CommandException("No Train with id " + argument + " was found");
    }

    private static void remove(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        Train train = find(args[0]);
        train.invalid = true;
        sender.sendMessage(new TextComponentString("Train '" + train.name + "' removed successfully"));
    }

    private static void teleport(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        EntityPlayerMP player = CommandBase.getCommandSenderAsPlayer(sender);
        if (!player.isCreative() && !player.isSpectator()) {
            throw new CommandException("Can only teleport to train when in Creative or Spectator Mode!");
        }
        Train train = find(args[0]);
        TravellingPoint point = whereabouts(train);
        if (point == null) {
            throw new CommandException("Unable to teleport to Train. No valid location found");
        }
        int dimension = point.node1.getLocation().getDimension();
        Vec3d to = point.getPosition().add(0, 5, 0);
        if (player.dimension != dimension) {
            player.changeDimension(dimension, (world, entity, yaw) -> {});
        }
        player.connection.setPlayerLocation(to.x, to.y, to.z, player.rotationYaw, player.rotationPitch);
        sender.sendMessage(new TextComponentString("Teleported to Train '" + train.name + "' successfully"));
    }
}
