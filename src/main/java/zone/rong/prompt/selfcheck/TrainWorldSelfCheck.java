/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.selfcheck;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.observer.TrackObserver;
import zone.rong.prompt.content.trains.observer.TrackObserverBlockEntity;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity.SignalState;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackPropagator;
import zone.rong.prompt.content.trains.track.TrackShape;

/**
 * Builds a two-station run with a signal and an observer on it, assembles a train and lets a
 * schedule drive it from one end to the other.
 *
 * <p>Everything stage 8 added runs against a world and a server tick, so none of it is reachable
 * from the headless checks. Enable with {@code -Dprompt.traincheck=true}, or
 * {@code ./gradlew runClient -Ptraincheck}.
 *
 * <p>The track runs along positive Z at {@code y = 5}, with the stations, the signal and the
 * observer in the column beside it so each one finds its own track.
 */
@SideOnly(Side.CLIENT)
public final class TrainWorldSelfCheck {

    public static final String PROPERTY = "prompt.traincheck";

    private static final Logger LOGGER = LogManager.getLogger("PromptTrainCheck");

    private static final String WORLD = "prompt-traincheck";

    private static final int Y = 5;

    private static final int TRACK_LENGTH = 40;

    private static final BlockPos STATION_A = new BlockPos(1, Y, 0);

    private static final BlockPos STATION_B = new BlockPos(1, Y, 36);

    /** A station only lets a train in from one side, so coming back needs one facing the other way. */
    private static final BlockPos STATION_C = new BlockPos(-1, Y, 8);

    /** Two signal blocks on one spot, one per side, which is what makes the stretch two way. */
    private static final BlockPos SIGNAL = new BlockPos(1, Y, 16);

    private static final BlockPos SIGNAL_BACK = new BlockPos(-1, Y, 16);

    private static final BlockPos OBSERVER = new BlockPos(1, Y, 24);

    /** Both bogeys of the one carriage, as offsets along the track from the station's own piece. */
    private static final int FIRST_BOGEY = 1;

    private static final int SECOND_BOGEY = 4;

    private static final double CAMERA_X = -8.5D;

    private static final double CAMERA_Y = 8.0D;

    private static final double CAMERA_Z = 8.5D;

    private enum Phase { MENU, LOADING, MOVING, BUILDING, SETTLING, NAMING, ASSEMBLING, SCHEDULING,
        RUNNING, READING, SHOOTING, DONE }

    private static Phase phase = Phase.MENU;

    private static int ticksInPhase;

    private static final List<String> FAILURES = new ArrayList<>();

    /** What the run has seen so far, sampled every tick while the train is moving. */
    private static double topSpeed;

    private static boolean signalWentGreen;

    private static boolean signalWentRed;

    private static boolean observerFired;

    private static boolean reachedFarStation;

    private static boolean cameBack;

    /** Where the server parked the carriage, which the client has to end up agreeing on. */
    private static double parkedZ;

    private TrainWorldSelfCheck() {}

    public static boolean enabled() {
        return Boolean.getBoolean(PROPERTY);
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ticksInPhase++;
        Minecraft mc = Minecraft.getMinecraft();
        mc.gameSettings.pauseOnLostFocus = false;
        switch (phase) {
            case MENU -> menu(mc);
            case LOADING -> loading(mc);
            case MOVING -> moving(mc);
            case BUILDING -> building(mc);
            case SETTLING -> settling();
            case NAMING -> naming(mc);
            case ASSEMBLING -> assembling(mc);
            case SCHEDULING -> scheduling(mc);
            case RUNNING -> running(mc);
            case READING -> reading(mc);
            case SHOOTING -> shooting(mc);
            case DONE -> { }
        }
    }

    private static void advance(Phase next) {
        phase = next;
        ticksInPhase = 0;
    }

    private static void menu(Minecraft mc) {
        if (!(mc.currentScreen instanceof GuiMainMenu) || ticksInPhase < 20) {
            return;
        }
        LOGGER.info("creating a fresh flat world");
        mc.getSaveLoader().deleteWorldDirectory(WORLD);
        WorldSettings settings =
            new WorldSettings(0L, GameType.CREATIVE, false, false, WorldType.FLAT).enableCommands();
        mc.launchIntegratedServer(WORLD, WORLD, settings);
        advance(Phase.LOADING);
    }

    private static void loading(Minecraft mc) {
        if (server(mc) == null || mc.world == null || mc.player == null) {
            abortIfStuck("world never loaded");
            return;
        }
        advance(Phase.MOVING);
    }

    private static void moving(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        if (ticksInPhase == 1) {
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.capabilities.isFlying = true;
                player.setPositionAndUpdate(CAMERA_X, CAMERA_Y, CAMERA_Z);
            }
            return;
        }
        if (ticksInPhase >= 60) {
            advance(Phase.BUILDING);
        }
    }

    private static void building(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.SETTLING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            world.setWorldTime(6000L);
            world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");

            IBlockState track = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.ZO);
            for (int z = 0; z < TRACK_LENGTH; z++) {
                world.setBlockState(new BlockPos(0, Y, z), track, 3);
            }
            // setBlockState does not run onBlockPlacedBy, which is what propagates the graph when
            // a player lays track, so the walk is kicked off here for the finished run.
            TrackPropagator.onRailAdded(world, new BlockPos(0, Y, 0), track);

            world.setBlockState(STATION_A, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(STATION_B, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(STATION_C, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(SIGNAL, AllBlocks.TRACK_SIGNAL.getDefaultState(), 3);
            world.setBlockState(SIGNAL_BACK, AllBlocks.TRACK_SIGNAL.getDefaultState(), 3);
            world.setBlockState(OBSERVER, AllBlocks.TRACK_OBSERVER.getDefaultState(), 3);

            // One carriage on two bogeys, with a plain stone body joining them so the contraption
            // has something to capture and finds its second bogey through it.
            IBlockState bogey = AllBlocks.SMALL_BOGEY.getDefaultState()
                .withProperty(AbstractBogeyBlock.AXIS, EnumFacing.Axis.Z);
            world.setBlockState(new BlockPos(0, Y + 1, FIRST_BOGEY), bogey, 3);
            world.setBlockState(new BlockPos(0, Y + 1, SECOND_BOGEY), bogey, 3);
            // The body sits between the bogeys at their own level, because a bogey holds what is
            // in front of and behind it along the track, and plain stone sticks to nothing.
            for (int z = FIRST_BOGEY + 1; z < SECOND_BOGEY; z++) {
                world.setBlockState(new BlockPos(0, Y + 1, z), Blocks.SLIME_BLOCK.getDefaultState(),
                    3);
            }

            // A station only takes trains arriving from the side it watches, so the far one is
            // turned round to face the train coming out of the near one. Sneaking on a station
            // with an empty hand does this in game.
            if (world.getTileEntity(STATION_B) instanceof StationBlockEntity station) {
                station.edgePoint.flipDirection();
            }
            if (world.getTileEntity(SIGNAL_BACK) instanceof SignalBlockEntity signal) {
                signal.edgePoint.flipDirection();
            }

            LOGGER.info("built {} blocks of track with three stations, two signals and an"
                + " observer", TRACK_LENGTH);
        });
    }

    private static void settling() {
        if (ticksInPhase >= 80) {
            advance(Phase.NAMING);
        }
    }

    /** The schedule asks for stations by name, so both ends get one that is easy to read. */
    private static void naming(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.ASSEMBLING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            Collection<TrackGraph> graphs = GlobalRailwayManager.get().getTrackNetworks();
            LOGGER.info("the railway manager holds {} graph(s)", graphs.size());
            if (graphs.size() != 1) {
                FAILURES.add("expected one track graph, the manager holds " + graphs.size());
            }

            StationBlockEntity first = stationAt(world, STATION_A);
            StationBlockEntity second = stationAt(world, STATION_B);
            StationBlockEntity back = stationAt(world, STATION_C);
            if (first == null || second == null || back == null) {
                return;
            }
            if (!first.updateName("Alpha") || !second.updateName("Beta")
                || !back.updateName("Gamma")) {
                FAILURES.add("a station refused to be renamed, so it is not on the network");
                return;
            }

            for (TrackGraph graph : graphs) {
                LOGGER.info("the graph holds {} station(s), {} signal(s) and {} observer(s)",
                    graph.getPoints(EdgePointType.STATION).size(),
                    graph.getPoints(EdgePointType.SIGNAL).size(),
                    graph.getPoints(EdgePointType.OBSERVER).size());
                if (graph.getPoints(EdgePointType.STATION).size() != 3) {
                    FAILURES.add("the graph holds "
                        + graph.getPoints(EdgePointType.STATION).size() + " stations, expected 3");
                }
                if (graph.getPoints(EdgePointType.SIGNAL).size() != 1) {
                    FAILURES.add("the graph holds "
                        + graph.getPoints(EdgePointType.SIGNAL).size() + " signals, expected 1");
                }
                if (graph.getPoints(EdgePointType.OBSERVER).size() != 1) {
                    FAILURES.add("the graph holds "
                        + graph.getPoints(EdgePointType.OBSERVER).size()
                        + " observers, expected 1");
                }
            }
        });
    }

    private static void assembling(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 20) {
            return;
        }
        advance(Phase.SCHEDULING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            StationBlockEntity station = stationAt(world, STATION_A);
            if (station == null) {
                return;
            }

            if (!station.enterAssemblyMode(null)) {
                FAILURES.add("the station refused to enter assembly mode");
                return;
            }
            station.refreshAssemblyInfo();
            LOGGER.info("the station faces {}, sees {} bogey(s) over {} blocks",
                station.getAssemblyDirection(), station.getBogeyCount(),
                station.getAssemblyLength());
            if (station.getBogeyCount() != 2) {
                FAILURES.add("the station sees " + station.getBogeyCount()
                    + " bogeys on the track, expected 2");
                return;
            }

            station.assemble(null);
            if (station.getLastException() != null) {
                FAILURES.add("assembly refused: " + station.getLastException());
                return;
            }

            Collection<Train> trains = GlobalRailwayManager.get().getTrains();
            LOGGER.info("the railway manager holds {} train(s)", trains.size());
            if (trains.size() != 1) {
                FAILURES.add("expected one train after assembling, found " + trains.size());
                return;
            }
            Train train = trains.iterator().next();
            LOGGER.info("the train has {} carriage(s), double ended {}, holds {} signal block(s)",
                train.carriages.size(), train.doubleEnded, train.occupiedSignalBlocks.size());
            if (train.carriages.size() != 1) {
                FAILURES.add("the train has " + train.carriages.size()
                    + " carriages, expected 1 on two bogeys");
            }
            if (train.getCurrentStation() == null) {
                FAILURES.add("the assembled train does not know it is standing at a station");
            }
            if (train.occupiedSignalBlocks.isEmpty()) {
                FAILURES.add("the assembled train claimed no signal block at all");
            }
        });
    }

    private static void scheduling(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 20) {
            return;
        }
        advance(Phase.RUNNING);
        server.addScheduledTask(() -> {
            Train train = train();
            if (train == null) {
                FAILURES.add("no train to give a schedule to");
                return;
            }

            Schedule schedule = new Schedule();
            schedule.entries.add(stop("Beta"));
            schedule.entries.add(stop("Gamma"));
            train.runtime.setSchedule(schedule);
            LOGGER.info("handed the train a two-stop schedule, paused {}", train.runtime.paused);
        });
    }

    private static ScheduleEntry stop(String station) {
        ScheduleEntry entry = new ScheduleEntry(new DestinationInstruction(station));
        entry.conditions.add(new ScheduledDelay(20));
        return entry;
    }

    /**
     * Samples the run every tick. A round trip is what proves the whole chain, since the train has
     * to find a path, pass the signal and the observer, stop at the far station and come back.
     */
    private static void running(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            Train train = train();
            if (train == null) {
                return;
            }
            topSpeed = Math.max(topSpeed, Math.abs(train.speed));

            SignalBlockEntity signal = signalAt(world);
            if (signal != null) {
                SignalState state = signal.getState();
                signalWentGreen |= state == SignalState.GREEN;
                signalWentRed |= state == SignalState.RED;
            }

            TrackObserver observer = observerAt(world);
            if (observer != null && observer.isActivated()) {
                observerFired = true;
            }

            GlobalStation far = stationPoint(world, STATION_B);
            if (far != null && far.getPresentTrain() == train) {
                reachedFarStation = true;
            }
            GlobalStation near = stationPoint(world, STATION_C);
            if (reachedFarStation && near != null && near.getPresentTrain() == train) {
                cameBack = true;
            }
            if (train.derailed) {
                FAILURES.add("the train derailed while running its schedule");
            }
        });

        if (cameBack || ticksInPhase >= 2400) {
            advance(Phase.READING);
        }
    }

    private static void reading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.SHOOTING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            Train train = train();
            LOGGER.info("top speed {}, signal went green {}, red {}, observer fired {},"
                + " reached the far station {}, came back {}", topSpeed, signalWentGreen,
                signalWentRed, observerFired, reachedFarStation, cameBack);

            if (topSpeed <= 0) {
                FAILURES.add("the train never moved");
            }
            if (!signalWentGreen) {
                FAILURES.add("the signal never showed green, so it never resolved its block");
            }
            if (!signalWentRed) {
                FAILURES.add("the signal never showed red while the train was in its block");
            }
            if (!observerFired) {
                FAILURES.add("the observer never saw the train pass");
            }
            if (!reachedFarStation) {
                FAILURES.add("the train never arrived at the far station");
            }
            if (!cameBack) {
                FAILURES.add("the train never came back to the station at the near end");
            }

            SignalBlockEntity signal = signalAt(world);
            SignalBoundary boundary = signal == null ? null : signal.edgePoint.getEdgePoint();
            if (boundary == null) {
                FAILURES.add("the signal block never resolved an edge point");
            } else {
                LOGGER.info("the signal's two sides are in groups {} and {}",
                    boundary.getGroup(true), boundary.getGroup(false));
                if (boundary.getGroup(true) == null || boundary.getGroup(false) == null) {
                    FAILURES.add("the signal has a side with no signal block behind it");
                } else if (boundary.getGroup(true).equals(boundary.getGroup(false))) {
                    FAILURES.add("both sides of the signal are in the same block");
                }
            }

            for (TrackGraph graph : GlobalRailwayManager.get().getTrackNetworks()) {
                LOGGER.info("graph {} holds {} node(s)", graph.id, graph.getNodes().size());
                // Two run ends plus the sixteen block grid Create anchors long runs to.
                if (graph.getNodes().size() != 4) {
                    FAILURES.add("the straight run collapsed to " + graph.getNodes().size()
                        + " nodes, expected 4");
                }
            }

            int groups = GlobalRailwayManager.get().getSignalEdgeGroups().size();
            LOGGER.info("the manager holds {} signal block(s)", groups);
            if (groups < 2) {
                FAILURES.add("the manager holds " + groups
                    + " signal blocks, expected the signal to have split the run");
            }

            for (CarriageContraptionEntity carriage
                : world.getEntities(CarriageContraptionEntity.class, entity -> true)) {
                LOGGER.info("the server's carriage sits at {} {} {}", carriage.posX,
                    carriage.posY, carriage.posZ);
                parkedZ = carriage.posZ;
            }
            if (train != null) {
                LOGGER.info("the train sits at {}, running entry {} of its schedule",
                    train.carriages.get(0).getLeadingPoint().getPosition(),
                    train.runtime.currentEntry);
            }
        });
    }

    private static void shooting(Minecraft mc) {
        if (ticksInPhase == 1) {
            MinecraftServer server = server(mc);
            if (server != null) {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(CAMERA_X, CAMERA_Y, CAMERA_Z);
                }
            }
            mc.gameSettings.hideGUI = true;
            mc.renderGlobal.loadRenderers();
        }
        aim(mc);
        if (ticksInPhase < 60) {
            return;
        }

        // The client walks the carriage through the positions the server sent, so the shot waits
        // until it has caught up with where the train actually stopped.
        List<CarriageContraptionEntity> carriages = mc.world == null ? Collections.emptyList()
            : mc.world.getEntities(CarriageContraptionEntity.class, entity -> true);
        if (carriages.isEmpty()) {
            if (ticksInPhase < 300) {
                return;
            }
            FAILURES.add("the client never got a carriage entity");
        }
        for (CarriageContraptionEntity carriage : carriages) {
            if (carriage.getContraption() == null) {
                FAILURES.add("the client's carriage carries no structure");
            }
            if (Math.abs(carriage.posZ - parkedZ) > 0.5D) {
                if (ticksInPhase < 300) {
                    return;
                }
                FAILURES.add("the client's carriage sits at " + carriage.posZ
                    + ", the server parked it at " + parkedZ);
            }
            LOGGER.info("the client's carriage sits at {} {} {}", carriage.posX, carriage.posY,
                carriage.posZ);
        }

        ScreenShotHelper.saveScreenshot(mc.gameDir, "prompt-traincheck.png", mc.displayWidth,
            mc.displayHeight, mc.getFramebuffer());
        LOGGER.info("saved screenshots/prompt-traincheck.png");
        advance(Phase.DONE);
        if (FAILURES.isEmpty()) {
            LOGGER.info("train world self-check passed");
        } else {
            FAILURES.forEach(failure -> LOGGER.error("train world self-check FAILED: {}", failure));
        }
        mc.shutdown();
    }

    /** Yaw 270 looks east, which is across the track from the camera's side. */
    private static void aim(Minecraft mc) {
        mc.player.setPositionAndRotation(CAMERA_X, CAMERA_Y, CAMERA_Z, 270.0F, 15.0F);
        mc.player.prevPosX = mc.player.lastTickPosX = mc.player.posX;
        mc.player.prevPosY = mc.player.lastTickPosY = mc.player.posY;
        mc.player.prevPosZ = mc.player.lastTickPosZ = mc.player.posZ;
        mc.player.prevRotationYaw = mc.player.rotationYaw;
        mc.player.prevRotationPitch = mc.player.rotationPitch;
        mc.player.rotationYawHead = mc.player.prevRotationYawHead = mc.player.rotationYaw;
    }

    private static @Nullable Train train() {
        Collection<Train> trains = GlobalRailwayManager.get().getTrains();
        return trains.isEmpty() ? null : trains.iterator().next();
    }

    private static @Nullable StationBlockEntity stationAt(WorldServer world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof StationBlockEntity station) {
            return station;
        }
        FAILURES.add("no station block entity at " + pos);
        return null;
    }

    private static @Nullable GlobalStation stationPoint(WorldServer world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity instanceof StationBlockEntity station ? station.getStation() : null;
    }

    private static @Nullable SignalBlockEntity signalAt(WorldServer world) {
        TileEntity blockEntity = world.getTileEntity(SIGNAL);
        return blockEntity instanceof SignalBlockEntity signal ? signal : null;
    }

    private static @Nullable TrackObserver observerAt(WorldServer world) {
        TileEntity blockEntity = world.getTileEntity(OBSERVER);
        return blockEntity instanceof TrackObserverBlockEntity observer
            ? observer.getObserver() : null;
    }

    private static @Nullable MinecraftServer server(Minecraft mc) {
        MinecraftServer server = mc.getIntegratedServer();
        return server != null && server.getWorld(0) != null ? server : null;
    }

    private static void abortIfStuck(String why) {
        if (ticksInPhase < 1200) {
            return;
        }
        LOGGER.error("train world self-check FAILED: {}", why);
        advance(Phase.DONE);
        Minecraft.getMinecraft().shutdown();
    }
}
