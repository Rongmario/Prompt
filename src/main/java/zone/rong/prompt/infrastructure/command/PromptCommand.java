/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.infrastructure.command;

import java.util.Arrays;
import java.util.List;

import net.minecraft.block.state.IBlockState;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandClone;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityCommandBlock;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraftforge.server.command.CommandTreeBase;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.contraptions.AbstractContraptionEntity;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import zone.rong.prompt.content.contraptions.glue.SuperGlueEntity;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.infrastructure.network.PromptNetwork;

/** {@code /create}, with Create's subcommands. */
public final class PromptCommand extends CommandTreeBase {

    /** As many blocks as vanilla's own clone takes at once. */
    private static final int MAX_AREA = 32768;

    public PromptCommand() {
        this.addSubcommand(new Leaf("trains", 2, "/create trains", 0,
            (server, sender, args) -> TrainCommands.report(sender)));
        this.addSubcommand(TrainCommands.train());
        this.addSubcommand(new Leaf("debuginfo", 0, "/create debuginfo", 0, PromptCommand::debugInfo));
        this.addSubcommand(new Leaf("highlight", 0, "/create highlight [<x> <y> <z>] [players]", 0,
            PromptCommand::highlight).completingPositions(1));
        this.addSubcommand(new Leaf("passenger", 2, "/create passenger <rider> <vehicle> [seat]", 2,
            PromptCommand::passenger).completingPlayers());
        this.addSubcommand(CouplingCommands.coupling());
        this.addSubcommand(new Leaf("clone", 2, "/create clone <begin> <end> <destination> [skipBlocks]", 9,
            PromptCommand::cloneArea).completingPositions(3));
        this.addSubcommand(new Leaf("glue", 2, "/create glue <from> <to>", 6, PromptCommand::glue)
            .completingPositions(2));
        this.addSubcommand(new Leaf("overlay", 0, "/create overlay [reset]", 0, (server, sender, args) -> send(
            sender, new ClientCommandPacket(args.length > 0 && args[0].equals("reset")
                ? ClientCommandPacket.Action.OVERLAY_RESET : ClientCommandPacket.Action.OVERLAY_SCREEN))));
        this.addSubcommand(new Group("util", 0,
            new Leaf("replaceInCommandBlocks", 2,
                "/create util replaceInCommandBlocks <begin> <end> <toReplace> <replaceWith>", 8,
                PromptCommand::replaceInCommandBlocks).completingPositions(2),
            new Leaf("clearRenderBuffers", 0, "/create util clearRenderBuffers", 0, (server, sender, args) -> send(
                sender, new ClientCommandPacket(ClientCommandPacket.Action.CLEAR_BUFFERS)))));
    }

    @Override
    public String getName() {
        return "create";
    }

    @Override
    public List<String> getAliases() {
        return List.of("c", Prompt.ID);
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/create <subcommand>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    private static void send(ICommandSender sender, ClientCommandPacket packet) throws CommandException {
        PromptNetwork.sendToClient(CommandBase.getCommandSenderAsPlayer(sender), packet);
    }

    private static void say(ICommandSender sender, String message) {
        sender.sendMessage(new TextComponentString(message));
    }

    private static void requireLoaded(World world, StructureBoundingBox area) throws CommandException {
        if (!world.isAreaLoaded(area)) {
            throw new CommandException("commands.clone.outOfWorld");
        }
    }

    private static void debugInfo(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        ClientCommandPacket packet = new ClientCommandPacket(ClientCommandPacket.Action.DEBUG_INFO);
        packet.text = DebugInfo.collect("Server");
        sender.sendMessage(new TextComponentTranslation(Prompt.ID + ".command.debuginfo.sending"));
        send(sender, packet);
    }

    private static void highlight(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        if (args.length == 0) {
            highlightAssemblyException(CommandBase.getCommandSenderAsPlayer(sender));
            return;
        }
        if (args.length < 3) {
            throw new WrongUsageException("/create highlight [<x> <y> <z>] [players]");
        }
        ClientCommandPacket packet = new ClientCommandPacket(ClientCommandPacket.Action.HIGHLIGHT);
        packet.pos = CommandBase.parseBlockPos(sender, args, 0, false);
        if (args.length == 3) {
            send(sender, packet);
            return;
        }
        for (EntityPlayerMP player : CommandBase.getPlayers(server, sender, args[3])) {
            PromptNetwork.sendToClient(player, packet);
        }
    }

    /** Points out the block that kept the mover the player looks at from assembling. */
    private static void highlightAssemblyException(EntityPlayerMP player) {
        Vec3d start = player.getPositionEyes(1);
        Vec3d end = start.add(player.getLook(1)
            .scale(player.getEntityAttribute(EntityPlayer.REACH_DISTANCE).getAttributeValue()));
        RayTraceResult hit = player.world.rayTraceBlocks(start, end);
        AssemblyException exception = hit != null
            && player.world.getTileEntity(hit.getBlockPos()) instanceof IDisplayAssemblyExceptions display
            ? display.getLastAssemblyException() : null;
        if (exception == null) {
            say(player, "Try looking at a Block that has failed to assemble a Contraption and try again.");
        } else if (exception.position == null) {
            say(player, "Can't highlight a specific position for this issue");
        } else {
            ClientCommandPacket packet = new ClientCommandPacket(ClientCommandPacket.Action.HIGHLIGHT);
            packet.pos = exception.position;
            PromptNetwork.sendToClient(player, packet);
        }
    }

    private static void passenger(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        Entity rider = CommandBase.getEntity(server, sender, args[0]);
        Entity vehicle = CommandBase.getEntity(server, sender, args[1]);
        int seat = args.length > 2 ? CommandBase.parseInt(args[2], 0) : 0;
        if (rider == vehicle || rider instanceof CarriageContraptionEntity
            || rider instanceof ControlledContraptionEntity) {
            return;
        }
        if (vehicle instanceof AbstractContraptionEntity contraption) {
            if (contraption.getContraption().getSeats().size() > seat) {
                contraption.addSittingPassenger(rider, seat);
            }
            return;
        }
        rider.startRiding(vehicle, true);
    }

    /** Vanilla's clone moves the blocks, and the super glue on them comes along. */
    private static void cloneArea(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        BlockPos begin = CommandBase.parseBlockPos(sender, args, 0, false);
        BlockPos end = CommandBase.parseBlockPos(sender, args, 3, false);
        BlockPos destination = CommandBase.parseBlockPos(sender, args, 6, false);
        StructureBoundingBox area = new StructureBoundingBox(begin, end);
        int volume = area.getXSize() * area.getYSize() * area.getZSize();
        if (volume > MAX_AREA) {
            throw new CommandException("commands.clone.tooManyBlocks", volume, MAX_AREA);
        }
        BlockPos offset = destination.subtract(new BlockPos(area.minX, area.minY, area.minZ));
        requireLoaded(sender.getEntityWorld(), area);
        requireLoaded(sender.getEntityWorld(), new StructureBoundingBox(destination, destination.add(area.getLength())));
        // Read before the blocks arrive, so that glue in an overlapping destination is not counted twice.
        List<SuperGlueEntity> glue = SuperGlueEntity.collectCropped(sender.getEntityWorld(), new AxisAlignedBB(
            area.minX, area.minY, area.minZ, area.maxX + 1, area.maxY + 1, area.maxZ + 1));
        if (args.length < 10 || !args[9].equals("skipBlocks")) {
            new CommandClone().execute(server, sender, Arrays.copyOf(args, 9));
        }
        for (SuperGlueEntity entity : glue) {
            sender.getEntityWorld().spawnEntity(new SuperGlueEntity(sender.getEntityWorld(),
                entity.getEntityBoundingBox().offset(offset)));
        }
        say(sender, "Successfully applied glue " + glue.size() + " times");
    }

    private static void glue(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        BlockPos from = CommandBase.parseBlockPos(sender, args, 0, false);
        BlockPos to = CommandBase.parseBlockPos(sender, args, 3, false);
        World world = sender.getEntityWorld();
        requireLoaded(world, new StructureBoundingBox(from, to));
        world.spawnEntity(new SuperGlueEntity(world, SuperGlueEntity.span(from, to)));
        AllSoundEvents.SLIME_ADDED.playOnServer(world, from, 0.5F, 0.75F);
    }

    private static void replaceInCommandBlocks(MinecraftServer server, ICommandSender sender, String[] args)
        throws CommandException {
        BlockPos from = CommandBase.parseBlockPos(sender, args, 0, false);
        BlockPos to = CommandBase.parseBlockPos(sender, args, 3, false);
        World world = sender.getEntityWorld();
        requireLoaded(world, new StructureBoundingBox(from, to));
        int blocks = 0;
        for (BlockPos pos : BlockPos.getAllInBox(from, to)) {
            if (world.getTileEntity(pos) instanceof TileEntityCommandBlock commandBlock) {
                String command = commandBlock.getCommandBlockLogic().getCommand();
                if (command.contains(args[6])) {
                    blocks++;
                    commandBlock.getCommandBlockLogic().setCommand(command.replace(args[6], args[7]));
                    commandBlock.markDirty();
                    IBlockState state = world.getBlockState(pos);
                    world.notifyBlockUpdate(pos, state, state, 2);
                }
            }
        }
        say(sender, blocks == 0 ? "Couldn't find \"" + args[6] + "\" anywhere."
            : "Replaced occurrences in " + blocks + " blocks.");
    }
}
