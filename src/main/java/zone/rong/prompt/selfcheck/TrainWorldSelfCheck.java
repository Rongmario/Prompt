/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck;

import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.Block;
import net.minecraft.block.BlockPortal;
import zone.rong.prompt.content.trains.track.TrackPortalBlockEntity;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packagePort.PackagePortTarget;
import zone.rong.prompt.content.logistics.packagePort.postbox.PostboxBlockEntity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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
import zone.rong.prompt.content.trains.entity.Navigation;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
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
import zone.rong.prompt.content.trains.track.TrackSwitchBlock;
import net.minecraft.util.EnumHand;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.trains.entity.TrainRelocationPacket;
import zone.rong.prompt.content.trains.entity.TrainRelocator;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.tileentity.TileEntityChest;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * Drives the train content against a running world, which is the only place it works at all.
 * Enable with {@code -Dprompt.traincheck=true}, or {@code ./gradlew runClient -Ptraincheck}.
 *
 * <p>Three sites, each its own network, built one after another in one flat world:
 *
 * <ol>
 *   <li>A two way run with three stations, a signal pair and an observer, where one train runs a
 *       two stop schedule to the far end and back.</li>
 *   <li>One line cut into four blocks by three signals, with two trains on it. The near one is
 *       sent to a station the far one is still standing in, so it has to wait for the block.</li>
 *   <li>A diagonal wye, which is the only track here that forks, since an ortho end sits at the
 *       middle of a block face and a diagonal end on a corner.</li>
 * </ol>
 *
 * <p>Each line runs along positive Z at {@code y = 5}, with the stations and signals in the
 * columns beside it so each one finds its own track.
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

    private static final BlockPos POSTBOX_BETA = new BlockPos(3, Y, 36);

    private static final BlockPos POSTBOX_GAMMA = new BlockPos(-3, Y, 8);

    /** Both bogeys of the one carriage, as offsets along the track from the station's own piece. */
    private static final int FIRST_BOGEY = 1;

    private static final int SECOND_BOGEY = 4;

    /** The second site: two trains on one line, which only signals keep apart. */
    private static final int MEET_X = 64;

    private static final BlockPos MEET_DELTA = new BlockPos(MEET_X + 1, Y, 0);

    private static final BlockPos MEET_ECHO = new BlockPos(MEET_X + 1, Y, 8);

    private static final BlockPos MEET_GOLF = new BlockPos(MEET_X + 1, Y, 14);

    private static final BlockPos MEET_FOXTROT = new BlockPos(MEET_X + 1, Y, 36);

    /** Three signals cut the line into four blocks, with a train standing in each of the first two. */
    private static final int[] MEET_SIGNAL_Z = { 6, 20, 30 };

    /** The third site: a diagonal wye, which is the only shape here that forks. */
    private static final int WYE_X = 128;

    /** The fourth site: a switch, where one train has to take both roads out of the same fork. */
    private static final int SWITCH_X = 192;

    private static final BlockPos SWITCH_BLOCK = new BlockPos(SWITCH_X, Y, 11);

    private static final BlockPos SWITCH_HOTEL = new BlockPos(SWITCH_X + 1, Y, 0);

    private static final BlockPos SWITCH_INDIA = new BlockPos(SWITCH_X + 1, Y, 22);

    private static final BlockPos SWITCH_JULIET = new BlockPos(SWITCH_X + 5, Y, 10);

    private static final int PORTAL_X = 256;

    private static final BlockPos PORTAL_LIMA = new BlockPos(PORTAL_X + 1, Y, 0);

    private static final BlockPos PORTAL_MIKE = new BlockPos(PORTAL_X - 1, Y, 8);

    /** The last block of the run, against the portal at the next one. */
    private static final BlockPos PORTAL_MOUTH = new BlockPos(PORTAL_X, Y, 20);

    private static final double CAMERA_X = -8.5D;

    private static final double CAMERA_Y = 8.0D;

    private static final double CAMERA_Z = 8.5D;

    private enum Phase { MENU, LOADING, MOVING, BUILDING, SETTLING, NAMING, SHOOTING_ASSEMBLY, ASSEMBLING,
        SCHEDULING, RUNNING, READING, SHOOTING, RELOCATING,
        MEET_BUILDING, MEET_FIRST, MEET_SECOND, MEET_SCHEDULING, MEET_RUNNING, MEET_READING,
        WYE_BUILDING, WYE_READING,
        SWITCH_BUILDING, SWITCH_ASSEMBLING, SWITCH_RUNNING, SWITCH_READING,
        PORTAL_BUILDING, PORTAL_ASSEMBLING, PORTAL_RUNNING, PORTAL_READING,
        FINISHING, DONE }

    private static Phase phase = Phase.MENU;

    private static int ticksInPhase;

    private static final List<String> FAILURES = new ArrayList<>();

    /** What the run has seen so far, sampled every tick while the train is moving. */
    private static double topSpeed;

    private static boolean signalWentGreen;

    private static boolean signalWentRed;

    private static boolean observerFired;

    /** Whether the observer reported the train while filtering for something it did not carry. */
    private static boolean observerFiredUnmatched;

    /** Put in the way of the moving train. */
    private static @Nullable EntityPig pig;

    /** Whether the client has seen a wheel turn under a moving carriage. */
    private static boolean wheelsRolled;

    private static boolean reachedFarStation;

    private static boolean cameBack;

    /** Where the server parked the carriage, which the client has to end up agreeing on. */
    private static double parkedZ;

    private static volatile int moveTo;

    /** The two trains of the second site, which share one line. */
    private static @Nullable UUID firstTrain;

    private static @Nullable UUID secondTrain;

    private static boolean firstWaitedForSignal;

    private static boolean waitedForTheOtherTrain;

    private static boolean sharedASignalBlock;

    private static boolean firstArrived;

    private static boolean secondArrived;

    private static boolean meetShotTaken;

    /** The train of the fourth site, which is sent down one road out of the fork and then the other. */
    private static @Nullable UUID switchTrain;

    private static boolean tookTheBranch;

    private static boolean tookTheStraight;

    private static boolean switchShotTaken;

    private static @Nullable UUID portalTrain;

    private static @Nullable BlockPos netherStation;

    private static boolean reachedNether;

    private static boolean riderCrossed;

    private static boolean returned;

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
            case SHOOTING_ASSEMBLY -> shootingAssembly(mc);
            case ASSEMBLING -> assembling(mc);
            case SCHEDULING -> scheduling(mc);
            case RUNNING -> running(mc);
            case READING -> reading(mc);
            case SHOOTING -> shooting(mc);
            case RELOCATING -> relocating(mc);
            case MEET_BUILDING -> meetBuilding(mc);
            case MEET_FIRST -> meetFirst(mc);
            case MEET_SECOND -> meetSecond(mc);
            case MEET_SCHEDULING -> meetScheduling(mc);
            case MEET_RUNNING -> meetRunning(mc);
            case MEET_READING -> meetReading(mc);
            case WYE_BUILDING -> wyeBuilding(mc);
            case WYE_READING -> wyeReading(mc);
            case SWITCH_BUILDING -> switchBuilding(mc);
            case SWITCH_ASSEMBLING -> switchAssembling(mc);
            case SWITCH_RUNNING -> switchRunning(mc);
            case SWITCH_READING -> switchReading(mc);
            case PORTAL_BUILDING -> portalBuilding(mc);
            case PORTAL_ASSEMBLING -> portalAssembling(mc);
            case PORTAL_RUNNING -> portalRunning(mc);
            case PORTAL_READING -> portalReading(mc);
            case FINISHING -> finishing(mc);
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

            placeCarriage(world, 0, FIRST_BOGEY, SECOND_BOGEY);
            // Somewhere aboard for the mail to travel.
            BlockPos chest = new BlockPos(0, Y + 2, FIRST_BOGEY + 1);
            world.setBlockState(chest, Blocks.CHEST.getDefaultState(), 3);
            if (world.getTileEntity(chest) instanceof TileEntityChest cargo) {
                cargo.setInventorySlotContents(0, new ItemStack(Items.COAL, 4));
            }
            IBlockState postbox =
                AllBlocks.postbox(EnumDyeColor.WHITE).getDefaultState();
            world.setBlockState(POSTBOX_BETA, postbox, 3);
            world.setBlockState(POSTBOX_GAMMA, postbox, 3);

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
        advance(Phase.SHOOTING_ASSEMBLY);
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
            aim(world, POSTBOX_BETA, STATION_B, "Beta mail");
            aim(world, POSTBOX_GAMMA, STATION_C, "Gamma mail");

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

    /** The station's assembly overlay is only drawn, so it takes a picture to see it. */
    private static void shootingAssembly(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        if (ticksInPhase == 20) {
            server.addScheduledTask(() -> {
                StationBlockEntity station = stationAt(server.getWorld(0), STATION_A);
                if (station == null || !station.enterAssemblyMode(null)) {
                    FAILURES.add("the station would not show its assembly overlay");
                    return;
                }
                station.refreshAssemblyInfo();
                StringBuilder offsets = new StringBuilder();
                for (int i = 0; i < 7; i++) {
                    offsets.append(station.hasBogeyAt(i) ? 'B'
                        : station.isValidBogeyOffset(i) ? 'o' : '.');
                }
                // A bogey keeps two blocks either side of it clear.
                if (!offsets.toString().equals("B..B..o")) {
                    FAILURES.add("the assembly track offers " + offsets + ", expected B..B..o");
                }
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setPositionAndUpdate(CAMERA_X, CAMERA_Y, CAMERA_Z);
                }
            });
        }
        if (ticksInPhase > 20) {
            aim(mc);
        }
        if (ticksInPhase < 60) {
            return;
        }
        shoot(mc, "prompt-traincheck-assembly.png");
        advance(Phase.ASSEMBLING);
        server.addScheduledTask(() -> {
            StationBlockEntity station = stationAt(server.getWorld(0), STATION_A);
            if (station != null) {
                station.exitAssemblyMode();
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

            checkCarriageDoor(server.getWorld(0), train);

            if (server.getWorld(0).getTileEntity(POSTBOX_BETA)
                instanceof PostboxBlockEntity postbox) {
                ItemStack parcel =
                    PackageItem.containing(List.of(new ItemStack(Items.DIAMOND)));
                PackageItem.addAddress(parcel, "Gamma mail");
                postbox.inventory.setStackInSlot(0, parcel);
            }

            Schedule schedule = new Schedule();
            schedule.entries.add(stop("Beta"));
            schedule.entries.add(stop("Gamma"));
            train.runtime.setSchedule(schedule);
            observerFilter(server.getWorld(0), new ItemStack(Items.APPLE));
            LOGGER.info("handed the train a two-stop schedule, paused {}", train.runtime.paused);
        });
    }

    /** A door on a train standing at a station opens. */
    private static void checkCarriageDoor(World world, Train train) {
        CarriageContraptionEntity entity = train.carriages.get(0).getEntity();
        if (entity == null) {
            FAILURES.add("the train standing at its station has no carriage entity");
            return;
        }
        Contraption contraption = entity.getContraption();
        BlockPos local = new BlockPos(0, 40, 0);
        StructureBlockInfo door = new StructureBlockInfo(local,
            Block.getBlockFromName("prompt:train_door").getDefaultState(), null);
        contraption.getBlocks().put(local, door);
        MovementContext context = new MovementContext(world, door, contraption);
        context.position = new Vec3d(STATION_A).add(0, 0, 8);
        context.firstMovement = false;
        MovementBehaviour.get(door.state()).tick(context);
        if (!contraption.getBlocks().get(local).state().getValue(BlockDoor.OPEN)) {
            FAILURES.add("a train door stayed shut at a station");
        }
        contraption.getBlocks().remove(local);
    }

    private static ScheduleEntry stop(String station) {
        ScheduleEntry entry = new ScheduleEntry(new DestinationInstruction(station));
        entry.add(new ScheduledDelay(20));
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
        if (mc.world != null) {
            for (CarriageContraptionEntity carriage
                : mc.world.getEntities(CarriageContraptionEntity.class, entity -> true)) {
                wheelsRolled |= carriage.getWheelAngle(true, 1) != 0;
            }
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
                if (reachedFarStation) {
                    observerFired = true;
                } else {
                    observerFiredUnmatched = true;
                }
            }

            GlobalStation far = stationPoint(world, STATION_B);
            if (far != null && far.getPresentTrain() == train && !reachedFarStation) {
                reachedFarStation = true;
                // It passes the observer again on the way back.
                observerFilter(world, new ItemStack(Items.COAL));
            }

            double front = train.carriages.get(0).getLeadingPoint().getPosition().z;
            if (pig == null && Math.abs(train.speed) > 0.4D && front > 8 && front < 26) {
                pig = new EntityPig(world);
                pig.setPosition(0.5D, Y + 0.25D, front + 10);
                world.spawnEntity(pig);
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
            if (!wheelsRolled) {
                FAILURES.add("the client never saw the carriage's wheels turn");
            }
            if (!signalWentGreen) {
                FAILURES.add("the signal never showed green, so it never resolved its block");
            }
            if (!signalWentRed) {
                FAILURES.add("the signal never showed red while the train was in its block");
            }
            if (!observerFired) {
                FAILURES.add("the observer never saw the train pass with what it filters for");
            }
            if (observerFiredUnmatched) {
                FAILURES.add("the observer reported a train without what it filters for");
            }
            if (pig == null) {
                FAILURES.add("the train never got fast enough to run anything over");
            } else if (pig.isEntityAlive() && pig.getHealth() >= pig.getMaxHealth()) {
                FAILURES.add("the train passed a pig on the track without hurting it");
            }
            if (train != null) {
                int[] coal = { 0 };
                train.carriages.get(0).withCargo(items -> {
                    for (int slot = 0; slot < items.getSlots(); slot++) {
                        if (items.getStackInSlot(slot).getItem() == Items.COAL) {
                            coal[0] += items.getStackInSlot(slot).getCount();
                        }
                    }
                });
                if (train.fuelTicks <= 0 || coal[0] >= 4) {
                    FAILURES.add("the train burnt no coal, " + coal[0] + " aboard and "
                        + train.fuelTicks + " ticks of fuel");
                }
            }
            if (!reachedFarStation) {
                FAILURES.add("the train never arrived at the far station");
            }
            if (!cameBack) {
                FAILURES.add("the train never came back to the station at the near end");
            }

            if (!(world.getTileEntity(POSTBOX_BETA) instanceof PostboxBlockEntity from)
                || !(world.getTileEntity(POSTBOX_GAMMA) instanceof PostboxBlockEntity to)) {
                FAILURES.add("a postbox is gone");
            } else if (!from.inventory.isEmpty()) {
                FAILURES.add("the train never collected the mail posted at the far station");
            } else if (!"Gamma mail".equals(
                PackageItem.getAddress(to.inventory.getStackInSlot(0)))) {
                FAILURES.add("the train never delivered the mail to the last station");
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

        shoot(mc, "prompt-traincheck.png");
        advance(Phase.RELOCATING);
    }

    /**
     * Picks the parked train up with a wrench, looks at track further along to see where it would
     * stand, and puts it down there.
     */
    private static void relocating(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        if (ticksInPhase == 1) {
            server.addScheduledTask(() -> {
                Train train = train();
                if (train == null) {
                    FAILURES.add("no train to move");
                    return;
                }
                train.runtime.discardSchedule();
                train.navigation.cancelNavigation();
                train.speed = 0;
                double at = train.carriages.get(0).positionAnchor.z;
                // Behind the parked train where there is room, ahead of it otherwise.
                moveTo = (int) at + (at > 20 ? -10 : 10);
            });
        }
        if (ticksInPhase < 10) {
            return;
        }
        int z = moveTo;
        BlockPos target = new BlockPos(0, Y, z);
        if (ticksInPhase == 10) {
            server.addScheduledTask(() -> {
                for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                    player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(AllItems.WRENCH.get()));
                    player.setPositionAndUpdate(-1.0D, Y + 2.0D, z - 1.0D);
                    TrainRelocator.start(player, train());
                }
            });
        }
        // Looking down the line, south east, which is the way the train then faces.
        aim(mc, -1.0D, Y + 2.0D, z - 1.0D, 315.0F, 59.0F);
        if (ticksInPhase == 50) {
            shoot(mc, "prompt-traincheck-relocate.png");
            PromptNetwork.sendToServer(new TrainRelocationPacket(target, null, true));
        }
        if (ticksInPhase < 70) {
            return;
        }
        advance(Phase.MEET_BUILDING);
        server.addScheduledTask(() -> {
            Train train = train();
            Vec3d anchor = train == null ? null : train.carriages.get(0).positionAnchor;
            if (anchor == null || Math.abs(anchor.z - z) > 6.0D) {
                FAILURES.add("the moved train stands at " + anchor + ", not by " + target);
            }
            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
            }
        });
    }

    private static void observerFilter(World world, ItemStack filter) {
        if (world.getTileEntity(OBSERVER) instanceof TrackObserverBlockEntity observer) {
            observer.getBehaviour(FilteringBehaviour.TYPE).setFilter(filter);
        }
    }

    private static void shoot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight,
            mc.getFramebuffer());
        LOGGER.info("saved screenshots/{}", name);
    }

    /**
     * The second site, far enough away to be its own network: one line, three signals and two
     * trains, the near one bound for a station the far one is still standing in.
     */
    private static void meetBuilding(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.MEET_FIRST);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            IBlockState track = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.ZO);
            for (int z = 0; z < TRACK_LENGTH; z++) {
                world.setBlockState(new BlockPos(MEET_X, Y, z), track, 3);
            }
            TrackPropagator.onRailAdded(world, new BlockPos(MEET_X, Y, 0), track);

            world.setBlockState(MEET_DELTA, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(MEET_ECHO, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(MEET_GOLF, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(MEET_FOXTROT, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            // A signal block only lets trains through the side it stands on, so each spot gets
            // one on either side of the track and the far one is turned round.
            for (int z : MEET_SIGNAL_Z) {
                world.setBlockState(new BlockPos(MEET_X + 1, Y, z),
                    AllBlocks.TRACK_SIGNAL.getDefaultState(), 3);
                world.setBlockState(new BlockPos(MEET_X - 1, Y, z),
                    AllBlocks.TRACK_SIGNAL.getDefaultState(), 3);
            }
            placeCarriage(world, MEET_X, 1, 4);

            // Both trains run the same way down the line, so only the stations they arrive at are
            // turned round. One sided signals are enough for one way running.
            flip(world, MEET_GOLF);
            flip(world, MEET_FOXTROT);
            for (int z : MEET_SIGNAL_Z) {
                flip(world, new BlockPos(MEET_X - 1, Y, z));
            }

            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.setPositionAndUpdate(MEET_X - 10.5D, 9.0D, 8.5D);
            }
            LOGGER.info("built the second site: one line, four stations and three signals");
        });
    }

    private static void meetFirst(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 80) {
            return;
        }
        advance(Phase.MEET_SECOND);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            name(world, MEET_DELTA, "Delta");
            name(world, MEET_ECHO, "Echo");
            name(world, MEET_GOLF, "Golf");
            name(world, MEET_FOXTROT, "Foxtrot");

            Train train = assembleAt(world, MEET_DELTA);
            if (train != null) {
                firstTrain = train.id;
            }
            // The second train is laid only now, or the first station would count its bogeys too.
            placeCarriage(world, MEET_X, 9, 12);
        });
    }

    private static void meetSecond(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 60) {
            return;
        }
        advance(Phase.MEET_SCHEDULING);
        server.addScheduledTask(() -> {
            Train train = assembleAt(server.getWorld(0), MEET_ECHO);
            if (train != null) {
                secondTrain = train.id;
            }
        });
    }

    private static void meetScheduling(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 20) {
            return;
        }
        advance(Phase.MEET_RUNNING);
        server.addScheduledTask(() -> {
            Train first = trainById(firstTrain);
            Train second = trainById(secondTrain);
            if (first == null || second == null) {
                FAILURES.add("the second site did not end up with two trains");
                return;
            }
            Schedule toGolf = new Schedule();
            toGolf.entries.add(stop("Golf"));
            first.runtime.setSchedule(toGolf);

            Schedule toFoxtrot = new Schedule();
            toFoxtrot.entries.add(stop("Foxtrot"));
            second.runtime.setSchedule(toFoxtrot);
            LOGGER.info("sent the near train to Golf, which the far train is still standing in");
        });
    }

    private static void meetRunning(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        aim(mc, MEET_X - 10.5D, 9.0D, 8.5D, 270.0F, 10.0F);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            Train first = trainById(firstTrain);
            Train second = trainById(secondTrain);
            if (first == null || second == null) {
                return;
            }

            Navigation.SignalWait wait = first.navigation.waitingForSignal;
            firstWaitedForSignal |= wait != null && first.navigation.ticksWaitingForSignal > 0;
            if (wait != null && first.graph != null) {
                // The wait only proves the interlocking if the block it wants is the one the
                // other train is standing in.
                SignalBoundary ahead = first.graph.getPoint(EdgePointType.SIGNAL, wait.id);
                UUID group = ahead == null ? null : ahead.getGroup(wait.primary);
                waitedForTheOtherTrain |=
                    group != null && second.occupiedSignalBlocks.containsKey(group);
            }
            for (UUID group : first.occupiedSignalBlocks.keySet()) {
                sharedASignalBlock |= second.occupiedSignalBlocks.containsKey(group);
            }

            GlobalStation golf = stationPoint(world, MEET_GOLF);
            GlobalStation foxtrot = stationPoint(world, MEET_FOXTROT);
            firstArrived |= golf != null && golf.getPresentTrain() == first;
            secondArrived |= foxtrot != null && foxtrot.getPresentTrain() == second;
            if (first.derailed || second.derailed) {
                FAILURES.add("a train derailed on the shared line");
            }
        });

        if (firstWaitedForSignal && !meetShotTaken && ticksInPhase > 20) {
            meetShotTaken = true;
            shoot(mc, "prompt-traincheck-meet.png");
        }
        if ((firstArrived && secondArrived) || ticksInPhase >= 1800) {
            advance(Phase.MEET_READING);
        }
    }

    private static void meetReading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.WYE_BUILDING);
        server.addScheduledTask(() -> {
            LOGGER.info("the near train waited at a signal {}, waited on the far train's block"
                + " {}, the two shared a block {}, both arrived {} and {}", firstWaitedForSignal,
                waitedForTheOtherTrain, sharedASignalBlock, firstArrived, secondArrived);
            if (!firstWaitedForSignal) {
                FAILURES.add("the near train never had to wait for the line ahead to clear");
            }
            if (!waitedForTheOtherTrain) {
                FAILURES.add("the near train never waited on a block the far train was holding");
            }
            if (sharedASignalBlock) {
                FAILURES.add("both trains were inside the same signal block at once");
            }
            if (!firstArrived) {
                FAILURES.add("the near train never reached Golf");
            }
            if (!secondArrived) {
                FAILURES.add("the far train never reached Foxtrot");
            }
        });
    }

    /**
     * The third site. A fork needs two edges meeting at one node, which only diagonals do here:
     * an ortho end sits at the middle of a block face and a diagonal end sits on a block corner,
     * so the two never meet.
     */
    private static void wyeBuilding(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.WYE_READING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            IBlockState rising = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.PD);
            IBlockState falling = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.ND);

            // The approach runs up to the corner at (WYE_X + 3, 3) and one branch carries on
            // through it, while the other leaves it the other way.
            for (int i = 0; i < 5; i++) {
                world.setBlockState(new BlockPos(WYE_X + i, Y, i), rising, 3);
            }
            world.setBlockState(new BlockPos(WYE_X + 3, Y, 2), falling, 3);
            world.setBlockState(new BlockPos(WYE_X + 4, Y, 1), falling, 3);
            TrackPropagator.onRailAdded(world, new BlockPos(WYE_X, Y, 0), rising);

            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.setPositionAndUpdate(WYE_X + 3.5D, 13.0D, -7.5D);
            }
            LOGGER.info("built the third site: a diagonal wye");
        });
    }

    private static void wyeReading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 40) {
            return;
        }
        aim(mc, WYE_X + 3.5D, 13.0D, -7.5D, 0.0F, 40.0F);
        if (ticksInPhase < 80) {
            return;
        }
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            TrackNodeLocation fork = new TrackNodeLocation(WYE_X + 3, Y, 3).in(world);
            TrackGraph graph = GlobalRailwayManager.get().getGraph(fork);
            if (graph == null) {
                FAILURES.add("the wye never made it onto the network");
                return;
            }
            TrackNode node = graph.locateNode(fork);
            if (node == null) {
                FAILURES.add("the corner the two branches leave from is not a node");
                return;
            }
            int edges = graph.getConnectionsFrom(node).size();
            LOGGER.info("the wye graph holds {} node(s), and the fork has {} edge(s)",
                graph.getNodes().size(), edges);
            if (edges != 3) {
                FAILURES.add("the fork has " + edges + " edges, expected 3");
            }
            if (GlobalRailwayManager.get().getGraph(
                new TrackNodeLocation(WYE_X + 5, Y, 5).in(world)) != graph
                || GlobalRailwayManager.get().getGraph(
                    new TrackNodeLocation(WYE_X + 5, Y, 1).in(world)) != graph) {
                FAILURES.add("the two branches of the wye are not on the same network");
            }
        });
        shoot(mc, "prompt-traincheck-wye.png");
        advance(Phase.SWITCH_BUILDING);
    }

    private static void finishing(Minecraft mc) {
        if (ticksInPhase < 20) {
            return;
        }
        advance(Phase.DONE);
        if (FAILURES.isEmpty()) {
            LOGGER.info("train world self-check passed");
        } else {
            FAILURES.forEach(failure -> LOGGER.error("train world self-check FAILED: {}", failure));
        }
        mc.shutdown();
    }

    /**
     * The fourth site. A switch carries the straight on and drops a branch off to one side, so one
     * train can be sent to a station on each road and has to pick the right one at the fork.
     */
    private static void switchBuilding(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.SWITCH_ASSEMBLING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            IBlockState alongZ = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.ZO);
            IBlockState alongX = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.XO);

            for (int z = 0; z < 24; z++) {
                if (z != SWITCH_BLOCK.getZ()) {
                    world.setBlockState(new BlockPos(SWITCH_X, Y, z), alongZ, 3);
                }
            }
            // Facing south, branching left, so the branch leaves towards positive X.
            world.setBlockState(SWITCH_BLOCK, AllBlocks.TRACK_SWITCH.getDefaultState()
                .withProperty(TrackSwitchBlock.FACING, EnumFacing.SOUTH)
                .withProperty(TrackSwitchBlock.RIGHT, false), 3);
            for (int x = 1; x <= 10; x++) {
                world.setBlockState(new BlockPos(SWITCH_X + x, Y, 11), alongX, 3);
            }
            TrackPropagator.onRailAdded(world, new BlockPos(SWITCH_X, Y, 0), alongZ);

            world.setBlockState(SWITCH_HOTEL, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(SWITCH_INDIA, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(SWITCH_JULIET, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            placeCarriage(world, SWITCH_X, 1, 4);
            flip(world, SWITCH_INDIA);
            flip(world, SWITCH_JULIET);

            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.setPositionAndUpdate(SWITCH_X - 5.5D, 9.5D, 7.5D);
            }
            LOGGER.info("built the fourth site: a switch with a station on each road");
        });
    }

    private static void switchAssembling(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 80) {
            return;
        }
        advance(Phase.SWITCH_RUNNING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            name(world, SWITCH_HOTEL, "Hotel");
            name(world, SWITCH_INDIA, "India");
            name(world, SWITCH_JULIET, "Juliet");

            Train train = assembleAt(world, SWITCH_HOTEL);
            if (train == null) {
                return;
            }
            switchTrain = train.id;

            Schedule schedule = new Schedule();
            schedule.entries.add(stop("Juliet"));
            // Back to where it started in between, because a train leaving the branch is pointed
            // the way it came and only a station turns it round.
            schedule.entries.add(stop("Hotel"));
            schedule.entries.add(stop("India"));
            train.runtime.setSchedule(schedule);
            LOGGER.info("sent the train down the branch, home, then up the straight");
        });
    }

    private static void switchRunning(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        aim(mc, SWITCH_X - 5.5D, 9.5D, 7.5D, 300.0F, 18.0F);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            Train train = trainById(switchTrain);
            if (train == null) {
                return;
            }
            GlobalStation branch = stationPoint(world, SWITCH_JULIET);
            GlobalStation straight = stationPoint(world, SWITCH_INDIA);
            tookTheBranch |= branch != null && branch.getPresentTrain() == train;
            tookTheStraight |= tookTheBranch && straight != null
                && straight.getPresentTrain() == train;
            if (train.derailed) {
                FAILURES.add("the train derailed at the switch");
            }
        });

        // Shot early, while the switch itself is still clear of the train.
        if (ticksInPhase >= 12 && !switchShotTaken) {
            switchShotTaken = true;
            shoot(mc, "prompt-traincheck-switch.png");
        }
        if (tookTheStraight || ticksInPhase >= 1800) {
            advance(Phase.SWITCH_READING);
        }
    }

    private static void switchReading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        advance(Phase.PORTAL_BUILDING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            LOGGER.info("the train took the branch {} and then the straight {}", tookTheBranch,
                tookTheStraight);
            if (!tookTheBranch) {
                FAILURES.add("the train never reached the station on the branch");
            }
            if (!tookTheStraight) {
                FAILURES.add("the train never reached the station on the straight");
            }

            TrackNodeLocation fork = new TrackNodeLocation(SWITCH_X + 0.5D, Y,
                SWITCH_BLOCK.getZ()).in(world);
            TrackGraph graph = GlobalRailwayManager.get().getGraph(fork);
            TrackNode node = graph == null ? null : graph.locateNode(fork);
            if (node == null) {
                FAILURES.add("the switch never put a node where its two roads part");
                return;
            }
            int edges = graph.getConnectionsFrom(node).size();
            LOGGER.info("the fork in front of the switch has {} edge(s)", edges);
            if (edges != 3) {
                FAILURES.add("the fork in front of the switch has " + edges
                    + " edges, expected 3");
            }
        });
    }

    /**
     * The fifth site. A run ends against a nether portal, so one train is sent to a station on
     * the far side and then home again, with the player aboard.
     */
    private static void portalBuilding(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 20) {
            return;
        }
        advance(Phase.PORTAL_ASSEMBLING);
        server.addScheduledTask(() -> {
            WorldServer world = server.getWorld(0);
            for (int x = -1; x <= 2; x++) {
                for (int y = -1; y <= 3; y++) {
                    boolean frame = x == -1 || x == 2 || y == -1 || y == 3;
                    world.setBlockState(new BlockPos(PORTAL_X + x, Y + y, 21), frame
                        ? Blocks.OBSIDIAN.getDefaultState()
                        : Blocks.PORTAL.getDefaultState()
                            .withProperty(BlockPortal.AXIS, EnumFacing.Axis.X), 2);
                }
            }
            IBlockState alongZ = AllBlocks.TRACK.getDefaultState()
                .withProperty(TrackBlock.SHAPE, TrackShape.ZO);
            for (int z = 0; z <= PORTAL_MOUTH.getZ(); z++) {
                world.setBlockState(new BlockPos(PORTAL_X, Y, z), alongZ, 3);
            }
            TrackPropagator.onRailAdded(world, new BlockPos(PORTAL_X, Y, 0), alongZ);

            world.setBlockState(PORTAL_LIMA, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            world.setBlockState(PORTAL_MIKE, AllBlocks.TRACK_STATION.getDefaultState(), 3);
            placeCarriage(world, PORTAL_X, 1, 4);
            world.setBlockState(new BlockPos(PORTAL_X, Y + 2, 2),
                AllBlocks.seat(EnumDyeColor.RED).getDefaultState(), 3);

            for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
                player.setPositionAndUpdate(PORTAL_X - 5.5D, 9.5D, 7.5D);
            }
            LOGGER.info("built the fifth site: a run ending against a nether portal");
        });
    }

    private static void portalAssembling(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        // The far side is laid first, and its station needs some ticks before it takes a name.
        if (ticksInPhase == 80) {
            server.addScheduledTask(() -> layFarSide(server));
        }
        // The player comes home, and the chunks at the near end with them.
        if (ticksInPhase == 160) {
            server.addScheduledTask(() -> {
                if (netherStation != null) {
                    name(server.getWorld(-1), netherStation, "Kilo");
                }
                travel(server, 0, new BlockPos(PORTAL_X - 6, 9, 7));
            });
        }
        if (ticksInPhase != 240) {
            return;
        }
        advance(Phase.PORTAL_RUNNING);
        server.addScheduledTask(() -> {
            if (netherStation == null) {
                return;
            }
            WorldServer world = server.getWorld(0);
            name(world, PORTAL_LIMA, "Lima");
            name(world, PORTAL_MIKE, "Mike");

            Train train = assembleAt(world, PORTAL_LIMA);
            if (train == null) {
                return;
            }
            portalTrain = train.id;

            Schedule schedule = new Schedule();
            schedule.entries.add(portalStop("Kilo"));
            schedule.entries.add(portalStop("Mike"));
            train.runtime.setSchedule(schedule);
            LOGGER.info("sent the train to the nether and back");
        });
    }

    private static void layFarSide(MinecraftServer server) {
        WorldServer world = server.getWorld(0);
        if (!(world.getTileEntity(PORTAL_MOUTH) instanceof TrackPortalBlockEntity mouth)
            || mouth.getPartner() == null) {
            FAILURES.add("the run against the portal never became portal track: "
                + world.getBlockState(PORTAL_MOUTH));
            return;
        }

        WorldServer nether = server.getWorld(-1);
        EnumFacing away = mouth.getPartnerFacing().getOpposite();
        BlockPos exit = mouth.getPartner();
        EnumFacing side = away.rotateY();
        IBlockState along = AllBlocks.TRACK.getDefaultState().withProperty(TrackBlock.SHAPE,
            away.getAxis() == EnumFacing.Axis.X ? TrackShape.XO : TrackShape.ZO);
        for (int out = 1; out <= 20; out++) {
            for (int across = -2; across <= 2; across++) {
                for (int up = 0; up <= 3; up++) {
                    nether.setBlockToAir(exit.offset(away, out).offset(side, across).up(up));
                }
            }
            nether.setBlockState(exit.offset(away, out), along, 3);
        }
        TrackPropagator.onRailAdded(nether, exit.offset(away), along);

        // A world with nobody in it does not keep its block entities ticking.
        travel(server, -1, exit.offset(away, 10).up(2));
        netherStation = exit.offset(away, 14).offset(side);
        nether.setBlockState(netherStation, AllBlocks.TRACK_STATION.getDefaultState(), 3);
        if (away.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE) {
            flip(nether, netherStation);
        }
    }

    private static void travel(MinecraftServer server, int dimension, BlockPos to) {
        EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
        player.capabilities.isFlying = true;
        player.changeDimension(dimension, (world, entity, yaw) ->
            entity.setLocationAndAngles(to.getX(), to.getY(), to.getZ(), yaw, 0));
    }

    /** Long enough that the rider is seen over there before the train leaves. */
    private static ScheduleEntry portalStop(String station) {
        ScheduleEntry entry = new ScheduleEntry(new DestinationInstruction(station));
        entry.add(new ScheduledDelay(200));
        return entry;
    }

    private static void portalRunning(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null) {
            return;
        }
        // The player sits down once the carriage is in front of them.
        boolean board = ticksInPhase == 40;
        server.addScheduledTask(() -> {
            Train train = trainById(portalTrain);
            if (train == null || netherStation == null) {
                return;
            }
            EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);
            CarriageContraptionEntity entity = train.carriages.get(0).getEntity();
            if (board) {
                if (entity == null) {
                    FAILURES.add("the train to the nether has no carriage entity");
                } else {
                    entity.addSittingPassenger(player, 0);
                }
            }

            GlobalStation far = stationPoint(server.getWorld(-1), netherStation);
            if (far != null && far.getPresentTrain() == train) {
                reachedNether = true;
            }
            riderCrossed |= player.dimension == -1
                && player.getRidingEntity() instanceof CarriageContraptionEntity;
            GlobalStation near = stationPoint(server.getWorld(0),
                PORTAL_MIKE);
            returned |= reachedNether && near != null && near.getPresentTrain() == train;
            if (train.derailed) {
                FAILURES.add("the train derailed at the portal");
            }
        });

        if (returned || ticksInPhase >= 2400) {
            advance(Phase.PORTAL_READING);
        }
    }

    private static void portalReading(Minecraft mc) {
        MinecraftServer server = server(mc);
        if (server == null || ticksInPhase < 40) {
            return;
        }
        advance(Phase.FINISHING);
        server.addScheduledTask(() -> {
            Train train = trainById(portalTrain);
            LOGGER.info("the train reached the nether {}, carried its rider {} and came back {}",
                reachedNether, riderCrossed, returned);
            if (!reachedNether) {
                FAILURES.add("the train never reached the station in the nether, at speed "
                    + (train == null ? "none" : train.speed));
            }
            if (!riderCrossed) {
                FAILURES.add("the rider was not seated on the train in the nether");
            }
            if (!returned) {
                FAILURES.add("the train never came back through the portal");
            }

            // Breaking one side takes the other with it.
            WorldServer world = server.getWorld(0);
            if (world.getTileEntity(PORTAL_MOUTH) instanceof TrackPortalBlockEntity mouth
                && mouth.getPartner() != null) {
                BlockPos exit = mouth.getPartner();
                world.destroyBlock(PORTAL_MOUTH, false);
                if (!server.getWorld(-1).isAirBlock(exit)) {
                    FAILURES.add("breaking portal track left its other side standing");
                }
            }
        });
    }

    /** One carriage: two bogeys with a body between them that sticks to both. */
    private static void placeCarriage(WorldServer world, int x, int firstBogey, int secondBogey) {
        IBlockState bogey = AllBlocks.SMALL_BOGEY.getDefaultState()
            .withProperty(AbstractBogeyBlock.AXIS, EnumFacing.Axis.Z);
        world.setBlockState(new BlockPos(x, Y + 1, firstBogey), bogey, 3);
        world.setBlockState(new BlockPos(x, Y + 1, secondBogey), bogey, 3);
        // The body sits at the bogeys' own level, because a bogey holds what is in front of and
        // behind it along the track, and plain stone sticks to nothing.
        for (int z = firstBogey + 1; z < secondBogey; z++) {
            world.setBlockState(new BlockPos(x, Y + 1, z), Blocks.SLIME_BLOCK.getDefaultState(), 3);
        }
        // Controls facing each way, with a blaze burner behind each to drive.
        IBlockState controls = AllBlocks.CONTROLS.getDefaultState();
        IBlockState burner = AllBlocks.BLAZE_BURNER.getDefaultState()
            .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING);
        world.setBlockState(new BlockPos(x + 1, Y + 1, firstBogey + 1),
            controls.withProperty(ControlsBlock.FACING, EnumFacing.SOUTH), 3);
        world.setBlockState(new BlockPos(x + 1, Y + 1, firstBogey + 2), burner, 3);
        world.setBlockState(new BlockPos(x - 1, Y + 1, firstBogey + 1), burner, 3);
        world.setBlockState(new BlockPos(x - 1, Y + 1, firstBogey + 2),
            controls.withProperty(ControlsBlock.FACING, EnumFacing.NORTH), 3);
    }

    private static void aim(WorldServer world, BlockPos port, BlockPos station, String address) {
        if (world.getTileEntity(port) instanceof PostboxBlockEntity postbox) {
            postbox.setAddressFilter(address);
            postbox.setTarget(new PackagePortTarget.Station(station.subtract(port)));
        }
    }

    /** Sneaking on a station or a signal with an empty hand does this in game. */
    private static void flip(WorldServer world, BlockPos pos) {
        if (world.getTileEntity(pos) instanceof StationBlockEntity station) {
            station.edgePoint.flipDirection();
        } else if (world.getTileEntity(pos) instanceof SignalBlockEntity signal) {
            signal.edgePoint.flipDirection();
        }
    }

    private static void name(WorldServer world, BlockPos pos, String name) {
        StationBlockEntity station = stationAt(world, pos);
        if (station != null && !station.updateName(name)) {
            FAILURES.add("the station at " + pos + " refused the name " + name);
        }
    }

    /** Assembles whatever stands in front of the station and hands back the train it made. */
    private static @Nullable Train assembleAt(WorldServer world, BlockPos pos) {
        StationBlockEntity station = stationAt(world, pos);
        if (station == null) {
            return null;
        }
        Set<UUID> before = new HashSet<>();
        GlobalRailwayManager.get().getTrains().forEach(train -> before.add(train.id));

        if (!station.enterAssemblyMode(null)) {
            FAILURES.add("the station at " + pos + " refused to enter assembly mode");
            return null;
        }
        station.refreshAssemblyInfo();
        if (station.getBogeyCount() != 2) {
            FAILURES.add("the station at " + pos + " sees " + station.getBogeyCount()
                + " bogeys, expected 2");
            return null;
        }
        station.assemble(null);
        if (station.getLastException() != null) {
            FAILURES.add("assembly at " + pos + " refused: " + station.getLastException());
            return null;
        }
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (!before.contains(train.id)) {
                LOGGER.info("assembled a train at {} with {} carriage(s)", pos,
                    train.carriages.size());
                return train;
            }
        }
        FAILURES.add("assembling at " + pos + " produced no train");
        return null;
    }

    private static @Nullable Train trainById(@Nullable UUID id) {
        return id == null ? null : GlobalRailwayManager.get().getTrain(id);
    }

    /** Yaw 270 looks east, which is across the track from the camera's side. */
    private static void aim(Minecraft mc) {
        aim(mc, CAMERA_X, CAMERA_Y, CAMERA_Z, 270.0F, 15.0F);
    }

    private static void aim(Minecraft mc, double x, double y, double z, float yaw, float pitch) {
        mc.player.setPositionAndRotation(x, y, z, yaw, pitch);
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
