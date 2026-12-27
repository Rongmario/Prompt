/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.selfcheck.world;

import zone.rong.prompt.content.trains.station.StationMapPacket;
import zone.rong.prompt.content.trains.station.StationMapData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.item.ItemMap;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.common.MinecraftForge;
import zone.rong.prompt.content.trains.RailwaySyncPacket;
import zone.rong.prompt.content.trains.RailwaySync;
import net.minecraft.network.PacketBuffer;
import zone.rong.prompt.content.trains.schedule.condition.ScheduledDelay;
import zone.rong.prompt.content.trains.schedule.condition.ItemThresholdCondition;
import zone.rong.prompt.content.trains.schedule.condition.CargoThresholdCondition;
import zone.rong.prompt.content.trains.schedule.destination.ChangeTitleInstruction;
import zone.rong.prompt.content.trains.schedule.destination.ChangeThrottleInstruction;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.entity.passive.EntityVillager;
import zone.rong.prompt.content.processing.burner.HeatLevel;
import zone.rong.prompt.content.processing.burner.BlazeBurnerBlock;
import zone.rong.prompt.content.contraptions.actors.controls.ControlsBlock;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.init.Items;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import zone.rong.prompt.content.logistics.BigItemStack;
import zone.rong.prompt.content.logistics.stockTicker.PackageOrderWithCrafts;
import zone.rong.imaginebreaker.Index;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.sync.ContraptionInteractionPacket;
import zone.rong.prompt.content.equipment.potatoCannon.PotatoProjectileEntity;
import zone.rong.prompt.content.equipment.zapper.terrainzapper.WorldshaperItem;
import zone.rong.prompt.content.kinetics.base.BlockBreakingMovementBehaviour;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.drill.DrillMovementBehaviour;
import zone.rong.prompt.content.kinetics.fan.FanProcessingType;
import zone.rong.prompt.content.kinetics.saw.SawMovementBehaviour;
import zone.rong.prompt.content.logistics.depot.DepotBlockEntity;
import zone.rong.prompt.content.logistics.depot.EjectorTriggerPacket;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.CarriageBogey;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.entity.TravellingPoint;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleEntry;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;
import zone.rong.prompt.content.trains.schedule.ScheduleRuntime;
import zone.rong.prompt.content.trains.schedule.condition.StationPoweredCondition;
import zone.rong.prompt.content.trains.schedule.destination.DestinationInstruction;
import zone.rong.prompt.content.trains.signal.SignalBoundary;
import zone.rong.prompt.content.trains.signal.SignalType;
import zone.rong.prompt.content.trains.signal.TrackEdgePoint;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.content.trains.station.StationBlockEntity;
import zone.rong.prompt.content.trains.track.TrackBlock;
import zone.rong.prompt.content.trains.track.TrackPropagator;
import zone.rong.prompt.content.trains.track.TrackShape;
import zone.rong.prompt.foundation.damageTypes.PromptDamageSources;
import zone.rong.prompt.infrastructure.network.BlockEntityConfigurationPacket;
import zone.rong.prompt.infrastructure.network.LeftClickPacket;
import zone.rong.prompt.infrastructure.network.PromptNetwork;
import zone.rong.prompt.infrastructure.network.PromptPacket;
import zone.rong.prompt.infrastructure.network.RemoveBlockEntityPacket;
import zone.rong.prompt.selfcheck.WorldCheck;

/**
 * Trains, ticked by hand in {@link #read}. Some run on real track in the plot. The rest have no
 * blocks at all, only a graph above it, which gives them more room than the plot has.
 */
public final class TrainsCheck implements WorldCheck {

    private static final Logger LOGGER = LogManager.getLogger("PromptWorldCheck");

    private static final String NEAR = "Near";
    private static final String FAR = "Far";

    /** A depot, clear of the tracks, for the packets that name a block entity. */
    private static final BlockPos DEPOT = new BlockPos(20, 0, 12);

    @Override
    public void build(WorldServer world, BlockPos plot) {
        world.setBlockState(plot.add(DEPOT), AllBlocks.DEPOT.getDefaultState());
    }

    @Override
    public void read(WorldServer world, BlockPos plot, List<String> failures) {
        BlockPos track = plot.add(4, 1, 0);
        attempt(world, track, "track work under a parked train", failures,
            what -> checkParkedTrackWork(world, track, what, failures));
        attempt(world, track, "track work under a moving train", failures,
            what -> checkMovingTrackWork(world, track, what, failures));
        attempt(world, track, "a station marked on a map", failures,
            what -> checkMapMarker(world, track, what, failures));
        attempt(world, track, "a station on one piece of track", failures,
            what -> checkLonePiece(world, track, what, failures));
        attempt(world, track, "a carriage in a saved chunk", failures,
            what -> checkCarriageSave(world, track, what, failures));
        attempt(world, track, "driving from the controls", failures,
            what -> checkDriving(world, track, what, failures));
        attempt(world, track, "a drill on a train", failures,
            what -> checkStall(world, track, what, failures));
        attempt(world, track, "a reloaded train", failures,
            what -> checkReload(world, track, what, failures));
        attempt(world, track, "a scheduled train taken apart", failures,
            what -> checkScheduleDrop(world, track, what, failures));
        attempt(world, track, "a flipped station", failures,
            what -> checkFlip(world, track, what, failures));
        attempt(world, track, "a station shut on a train", failures,
            what -> checkShutStation(world, track, what, failures));
        attempt(world, track, "a schedule handed to a carriage", failures,
            what -> checkHandover(world, track, what, failures));
        attempt(world, track, "a packet", failures, what -> checkPackets(what, failures));
        attempt(world, track, "a settings packet", failures,
            what -> checkSettingsPacket(world, plot.add(DEPOT), what, failures));
        attempt(world, track, "a left click on the air", failures,
            what -> checkLeftClick(world, track, what, failures));
        attempt(world, track, "a dropped block entity", failures,
            what -> checkRemoval(plot.add(DEPOT), what, failures));
        attempt(world, track, "a death by", failures,
            what -> checkDeaths(world, what, failures));

        WorldServer nether = world.getMinecraftServer().getWorld(-1);
        BlockPos above = new BlockPos(track.getX(), 200, track.getZ());
        attempt(nether, above, "a train in the nether", failures,
            what -> checkNether(world, nether, above, what, failures));

        Vec3d origin = new Vec3d(plot.getX(), plot.getY() + 100, plot.getZ());
        attempt(world, track, "a split graph", failures,
            what -> checkSplit(origin, what, failures));
        attempt(world, track, "a long trip", failures,
            what -> checkTrip(world, origin, what, failures));
        attempt(world, track, "a wait at a signal", failures,
            what -> checkWait(world, origin, what, failures));
        attempt(world, track, "condition columns", failures,
            what -> checkColumns(world, origin.add(1200, 0, 0), what, failures));
        attempt(world, track, "relocating a wreck", failures,
            what -> checkRelocation(world, origin.add(2000, 0, 0), what, failures));
        attempt(world, track, "a client's copy", failures,
            what -> checkSync(origin.add(1600, 0, 0), what, failures));
        attempt(world, track, "a driverless train", failures,
            what -> checkDriver(world, origin.add(800, 0, 0), what, failures));
        attempt(world, track, "a crossing", failures,
            what -> checkCross(world, origin.add(400, 0, 0), what, failures));
        attempt(world, track, "a queue at a signal", failures,
            what -> checkQueue(world, origin, what, failures));
        attempt(world, track, "a train driven by hand", failures,
            what -> checkManual(world, origin, what, failures));
        attempt(world, track, "a wreck", failures,
            what -> checkWreck(world, origin, what, failures));
        attempt(world, track, "a gap between carriages", failures,
            what -> checkGap(world, origin, what, failures));
        attempt(world, track, "a stop's filter", failures,
            what -> checkFilter(world, origin, what, failures));
        attempt(world, track, "a train's owner", failures,
            what -> checkStatus(world, origin, what, failures));
    }

    /** Breaking and laying track rebuilds the nodes a parked train stands on, and its station. */
    private static void checkParkedTrackWork(WorldServer world, BlockPos track, String what,
                                             List<String> failures) {
        Line line = Line.build(world, track);
        world.setBlockToAir(track.south(7));
        line.tick(2);
        expect(line.present() == line.train, what + ", lost its station when the line was cut",
            failures);

        lay(world, track.south(7), 1);
        line.tick(2);
        expect(line.present() == line.train, what + ", lost its station when the line was mended",
            failures);
        expect(line.train.graph != null && line.train.graph == line.graph(),
            what + ", stayed on the old graph", failures);
        line.near().tick();
        expect(line.near().isTrainPresent(), what + ", reads as absent at the station", failures);

        line.send(FAR);
        expect(line.runUntil(1000, line::arrived), what + ", never reached the far station",
            failures);
    }

    private static void checkMovingTrackWork(WorldServer world, BlockPos track, String what,
                                             List<String> failures) {
        Line line = Line.build(world, track);
        line.send(FAR);
        line.tick(40);
        expect(line.train.speed != 0, what + ", never left", failures);

        world.setBlockToAir(track.south(18));
        lay(world, track.south(18), 1);
        lay(world, track.south(24), 1);
        line.tick(1);
        expect(line.train.graph == line.graph(), what + ", stayed on the old graph", failures);
        expect(line.runUntil(1000, line::arrived), what + ", never reached the far station",
            failures);
    }

    private static void checkMapMarker(WorldServer world, BlockPos track, String what,
                                       List<String> failures) {
        lay(world, track, 1);
        world.setBlockState(track.east(), AllBlocks.TRACK_STATION.getDefaultState());
        StationBlockEntity station = station(world, track.east());
        station.tick();
        station.updateName(NEAR);
        MinecraftServer server = world.getMinecraftServer();
        StationMapData marks = StationMapData.get(server);
        ItemStack map = ItemMap.setupNewMap(world, track.getX(), track.getZ(), (byte) 0, true, false);
        expect(marks.toggle(world, map, station), what + ", put no mark on it", failures);
        List<StationMapPacket.Entry> entries = marks.packet(server).entries;
        expect(entries.size() == 1 && NEAR.equals(entries.get(0).name()),
            what + ", sent " + entries + " to the clients", failures);

        StationMapData saved = new StationMapData();
        saved.readFromNBT(marks.writeToNBT(new NBTTagCompound()));
        expect(saved.packet(server).entries.equals(entries), what + ", lost its mark in the save", failures);

        world.setBlockToAir(track.east());
        marks.verify(server);
        expect(marks.packet(server).entries.isEmpty(), what + ", kept the mark of a broken station", failures);
    }

    /** A line this short loses its whole graph with its track. */
    private static void checkLonePiece(WorldServer world, BlockPos track, String what,
                                       List<String> failures) {
        lay(world, track, 1);
        world.setBlockState(track.east(), AllBlocks.TRACK_STATION.getDefaultState());
        StationBlockEntity station = station(world, track.east());
        station.tick();
        expect(station.updateName(NEAR), what + ", never joined the network", failures);

        world.setBlockToAir(track);
        station.tick();
        lay(world, track, 1);
        station.tick();

        TrackGraph graph = graphAt(world, track);
        GlobalStation point = station.getStation();
        expect(point != null && graph.getPoint(EdgePointType.STATION, point.getId()) == point,
            what + ", never joined the new track", failures);
        expect(point != null && NEAR.equals(point.name), what + ", lost its name", failures);
    }

    /** Puts the carriage through what a chunk does to it on the way out and back in. */
    private static void checkCarriageSave(WorldServer world, BlockPos track, String what,
                                          List<String> failures) {
        Line line = Line.build(world, track);
        CarriageContraptionEntity before = line.entity();
        EntityVillager rider = new EntityVillager(world);
        rider.setPosition(before.posX, before.posY + 2, before.posZ);
        world.spawnEntity(rider);
        before.addSittingPassenger(rider, 0);

        NBTTagCompound saved = new NBTTagCompound();
        boolean chunkKeepsIt = before.writeToNBTOptional(saved);
        expect(!chunkKeepsIt, what + ", is saved by the chunk as well", failures);

        world.removeEntityDangerously(before);
        if (chunkKeepsIt) {
            AnvilChunkLoader.readWorldEntity(saved, world, true);
        }
        line.tick(3);

        List<CarriageContraptionEntity> carriages = carriages(world, line.train);
        expect(carriages.size() == 1 && carriages.get(0) == line.entity(),
            what + ", came back as " + carriages.size() + " carriages, not the train's own one",
            failures);
        List<EntityVillager> riders = world.getEntities(EntityVillager.class,
            villager -> !villager.isDead && villager.getUniqueID().equals(rider.getUniqueID()));
        expect(riders.size() == 1 && riders.get(0).getRidingEntity() == line.entity(),
            what + ", came back with " + riders.size() + " of its passenger, not in its seat",
            failures);
        riders.forEach(Entity::setDead);

        // Older worlds have copies in their chunks already.
        NBTTagCompound stale = new NBTTagCompound();
        before.writeToNBT(stale);
        stale.setString("id", EntityList.getKey(before).toString());
        stale.setUniqueId("UUID", UUID.randomUUID());
        Entity copy = AnvilChunkLoader.readWorldEntity(stale, world, true);
        if (copy == null) {
            failures.add(what + ", could not be copied");
            return;
        }
        copy.onUpdate();
        expect(copy.isDead, what + ", leaves an old copy standing", failures);

        line.send(FAR);
        expect(line.runUntil(1000, line::arrived), what + ", never reached the far station",
            failures);
        expect(line.entity() != null
            && line.entity().getPositionVector().distanceTo(line.carriage().positionAnchor) < 0.01,
            what + ", left its entity behind", failures);
    }

    private static void checkStall(WorldServer world, BlockPos track, String what,
                                   List<String> failures) {
        world.setBlockState(track.add(0, 1, 5), AllBlocks.MECHANICAL_DRILL.getDefaultState()
            .withProperty(DirectionalKineticBlock.FACING, EnumFacing.SOUTH));
        Line line = Line.build(world, track);
        BlockPos stone = track.add(0, 1, 12);
        world.setBlockState(stone, Blocks.STONE.getDefaultState());

        boolean held = false;
        boolean droveThrough = false;
        line.send(FAR);
        for (int i = 0; i < 2000 && !line.arrived(); i++) {
            line.tick(1);
            if (world.isAirBlock(stone)) {
                continue;
            }
            held |= line.carriage().stalled && line.train.speed == 0;
            droveThrough |= line.carriage().trailingAnchor.z + 1 > stone.getZ() + 1.5;
        }
        expect(held, what + ", never held the train at the stone", failures);
        expect(!droveThrough, what + ", went through the stone", failures);
        expect(world.isAirBlock(stone), what + ", left the stone standing", failures);
        expect(line.arrived(), what + ", never reached the far station", failures);
    }

    private static void checkReload(WorldServer world, BlockPos track, String what,
                                    List<String> failures) {
        Line line = Line.build(world, track);
        UUID observer = UUID.randomUUID();
        line.train.occupiedObservers.add(observer);

        TrackGraph graph = TrackGraph.read(line.train.graph.write());
        Map<UUID, TrackGraph> graphs = new HashMap<>();
        graphs.put(graph.id, graph);
        Train train = Train.read(line.train.write(), graphs);

        GlobalStation station =
            graph.getPoint(EdgePointType.STATION, line.near().getStation().getId());
        expect(train != null && station != null && station.getPresentTrain() == train,
            what + ", reads as absent at its station", failures);
        expect(train != null && train.occupiedObservers.contains(observer),
            what + ", forgot the observer it stands on", failures);
    }

    private static void checkScheduleDrop(WorldServer world, BlockPos track, String what,
                                          List<String> failures) {
        Line line = Line.build(world, track);
        line.send(NEAR, FAR, NEAR);
        line.train.runtime.currentEntry = 2;
        expect(line.near().tryDisassembleTrain(null), what + ", would not come apart", failures);

        int found = 0;
        for (EntityItem item : world.getEntitiesWithinAABB(EntityItem.class, area(track))) {
            Schedule schedule = item.getItem().getItem() instanceof ScheduleItem
                ? ScheduleItem.getSchedule(item.getItem()) : null;
            if (schedule != null && schedule.entries.size() == 3 && schedule.savedProgress == 2) {
                found += item.getItem().getCount();
            }
        }
        expect(found == 1, what + ", gave back " + found + " schedules", failures);
    }

    private static void checkFlip(WorldServer world, BlockPos track, String what,
                                  List<String> failures) {
        lay(world, track, 24);
        BlockPos pos = track.add(1, 0, 12);
        world.setBlockState(pos, AllBlocks.TRACK_STATION.getDefaultState());
        StationBlockEntity station = station(world, pos);
        station.tick();
        station.updateName(NEAR);

        EnumFacing facing = station.getAssemblyDirection();
        TrackNodeLocation from = station.getStation().edgeLocation[0];
        sneakClick(world, pos);
        station.tick();
        expect(facing != null && station.getAssemblyDirection() == facing.getOpposite(),
            what + ", still builds trains towards " + station.getAssemblyDirection(), failures);
        GlobalStation point = station.getStation();
        expect(point != null && point.edgeLocation[1].equals(from),
            what + ", still takes trains from the old side", failures);
        expect(point != null && NEAR.equals(point.name), what + ", lost its name", failures);
        expect(point != null && graphAt(world, track).getPoints(EdgePointType.STATION).size() == 1,
            what + ", left its old point behind", failures);

        clear(world, track);
        Line line = Line.build(world, track);
        EnumFacing parked = line.near().getAssemblyDirection();
        sneakClick(world, track.east());
        line.tick(1);
        expect(line.near().getAssemblyDirection() == parked && line.present() == line.train,
            what + ", turned round under a parked train", failures);
    }

    private static void checkShutStation(WorldServer world, BlockPos track, String what,
                                         List<String> failures) {
        Line line = Line.build(world, track);
        line.send(FAR);
        line.tick(30);
        expect(line.train.navigation.isActive(), what + ", never set off", failures);

        expect(line.far().enterAssemblyMode(null), what + ", would not shut", failures);
        expect(!line.train.navigation.isActive(), what + ", keeps the train coming", failures);

        line.far().exitAssemblyMode();
        expect(line.runUntil(1000, line::arrived), what + ", never got the train after all",
            failures);
    }

    private static void checkNether(WorldServer overworld, WorldServer nether, BlockPos track,
                                    String what, List<String> failures) {
        Line line = Line.build(nether, track);
        expect(line.entity() != null && line.entity().world == nether,
            what + ", has its carriage in the wrong world", failures);
        expect(carriages(nether, line.train).size() == 1 && carriages(overworld, line.train).isEmpty(),
            what + ", has " + carriages(nether, line.train).size() + " carriages there and "
                + carriages(overworld, line.train).size() + " in the overworld", failures);

        StationPoweredCondition powered = new StationPoweredCondition();
        nether.setBlockState(track.east(2), Blocks.REDSTONE_BLOCK.getDefaultState());
        expect(powered.tickCompletion(overworld, line.train, new NBTTagCompound()),
            what + ", does not see its station powered", failures);

        line.send(FAR);
        expect(line.runUntil(1000, line::arrived), what + ", never reached the far station",
            failures);
        expect(carriages(nether, line.train).size() == 1,
            what + ", lost its carriage on the way", failures);

        for (EntityPlayer player : overworld.playerEntities) {
            Train owned = new Train(UUID.randomUUID(), player.getUniqueID(), null, new ArrayList<>(),
                new ArrayList<>(), true);
            expect(owned.getOwner(nether) == player,
                what + ", cannot reach an owner in another world", failures);
        }
    }

    /** Two halves with a train, a station and a signal each, pulled apart and joined again. */
    private static void checkSplit(Vec3d origin, String what, List<String> failures) {
        GlobalRailwayManager manager = GlobalRailwayManager.get();
        TrackGraph whole = new TrackGraph();
        manager.putGraph(whole);

        List<Half> halves = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            TrackNode from = node(whole, origin.add(i * 20, 0, 0));
            TrackNode to = node(whole, origin.add(i * 20, 0, 50));
            whole.connectNodes(discovered(from), discovered(to));
            GlobalStation station = stationOn(whole, FAR, from, to, 40);
            SignalBoundary signal = signalOn(whole, from, to, 30, origin);
            halves.add(new Half(from, station, signal, trainOn(UUID.randomUUID(), whole, from, to, 10)));
        }

        manager.updateSplitGraph(whole);
        for (Half half : halves) {
            TrackGraph owner = manager.getGraph(half.node.getLocation());
            expect(half.train.graph == owner, what + ", left a train behind", failures);
            expect(owner.getPoint(EdgePointType.STATION, half.station.getId()) == half.station,
                what + ", left a station behind", failures);
            expect(owner.getPoint(EdgePointType.SIGNAL, half.signal.getId()) == half.signal,
                what + ", left a signal behind", failures);
            expect(owner.getAllPoints().size() == 2,
                what + ", has " + owner.getAllPoints().size() + " points in one half", failures);
        }

        TrackGraph first = manager.getGraph(halves.get(0).node.getLocation());
        TrackGraph second = manager.getGraph(halves.get(1).node.getLocation());
        expect(first != second, what + ", stayed in one piece", failures);
        first.transferAll(second);
        expect(halves.get(0).train.graph == second, what + ", left a train on the graph it lost",
            failures);
    }

    /**
     * Five hundred blocks. Create asks for a route when it sets off and again as the distance left
     * passes 420, 320, 220 and 120.
     */
    private static void checkTrip(WorldServer world, Vec3d origin, String what,
                                  List<String> failures) {
        for (boolean blind : new boolean[] { false, true }) {
            Straight straight = Straight.of(origin, 520);
            GlobalStation station = straight.station(FAR, 510);
            Train train = straight.train(UUID.randomUUID(), 10);
            CountingStop stop = new CountingStop(FAR, blind);

            // A cost counts to the end of the edge, ten blocks past the station.
            DiscoveredPath path = train.navigation.findPathTo(station, Double.MAX_VALUE);
            expect(path != null && Math.abs(path.cost - 510) < 0.01,
                what + ", costs " + (path == null ? "nothing" : path.cost) + ", not 510",
                failures);

            send(train, stop);
            boolean arriving = false;
            for (int i = 0; i < 2000 && train.getCurrentStation() != station; i++) {
                railway(world);
                double left = train.navigation.distanceToDestination;
                if (left > 12 && left < 45) {
                    arriving |= train.getNavigationPenalty() == Train.Penalties.ARRIVING_TRAIN;
                }
            }
            expect(train.getCurrentStation() == station,
                what + (blind ? ", was called off when a new route was not found"
                    : ", never ended"), failures);
            if (!blind) {
                expect(stop.runs == 5, what + ", asked for " + stop.runs + " routes, not 5", failures);
                expect(arriving, what + ", never counted as arriving", failures);
            }
            clearRailway();
        }
    }

    /** The train stops with 103 blocks left, where a refresh every tick would forget the wait. */
    /**
     * Two lines cross behind cross signals. With the far side of one blocked its train waits short
     * of the crossing, and the other line stays open.
     */
    private static void checkCross(WorldServer world, Vec3d origin, String what,
                                   List<String> failures) {
        TrackGraph graph = new TrackGraph();
        GlobalRailwayManager.get().putGraph(graph);
        TrackNode junction = node(graph, origin.add(0, 0, 100));
        TrackNode start = node(graph, origin);
        TrackNode end = node(graph, origin.add(0, 0, 200));
        TrackNode side = node(graph, origin.add(-100, 0, 100));
        TrackNode otherSide = node(graph, origin.add(100, 0, 100));
        for (TrackNode[] leg : new TrackNode[][] { { start, junction }, { junction, end },
            { side, junction }, { junction, otherSide } }) {
            graph.connectNodes(discovered(leg[0]), discovered(leg[1]));
        }
        signalOn(graph, start, junction, 90, origin).setType(true, SignalType.CROSS_SIGNAL);
        signalOn(graph, side, junction, 90, origin).setType(true, SignalType.CROSS_SIGNAL);
        signalOn(graph, junction, end, 10, origin);
        signalOn(graph, junction, otherSide, 10, origin);
        for (SignalBoundary signal : new ArrayList<>(graph.getPoints(EdgePointType.SIGNAL))) {
            signal.setType(false, signal.getType(true));
        }
        stationOn(graph, FAR, junction, end, 60);
        GlobalStation across = stationOn(graph, "Across", junction, otherSide, 60);

        trainOn(UUID.randomUUID(), graph, junction, end, 30);
        Train held = trainOn(UUID.randomUUID(), graph, start, junction, 40);
        send(held, new CountingStop(FAR, false));
        for (int i = 0; i < 600; i++) {
            railway(world);
        }
        double left = held.navigation.distanceToDestination;
        expect(left > 65, what + ", ran into the crossing with " + left + " blocks left",
            failures);

        Train passing = trainOn(UUID.randomUUID(), graph, side, junction, 40);
        send(passing, new CountingStop("Across", false));
        for (int i = 0; i < 1500 && passing.getCurrentStation() != across; i++) {
            railway(world);
        }
        expect(passing.getCurrentStation() == across, what + ", shut the other line", failures);
    }

    /** A schedule waits for a driver facing the way it has to go. */
    private static void checkDriver(WorldServer world, Vec3d origin, String what,
                                    List<String> failures) {
        TrackGraph graph = new TrackGraph();
        GlobalRailwayManager.get().putGraph(graph);
        TrackNode start = node(graph, origin);
        TrackNode end = node(graph, origin.add(0, 0, 200));
        graph.connectNodes(discovered(start), discovered(end));
        GlobalStation far = stationOn(graph, FAR, start, end, 150);

        Train train = trainOn(UUID.randomUUID(), graph, start, end, 30);
        train.carriages.get(0).presentConductors = 0;
        send(train, new CountingStop(FAR, false));
        for (int i = 0; i < 100; i++) {
            railway(world);
        }
        expect(train.navigation.destination == null,
            what + ", set off with nobody driving", failures);

        train.carriages.get(0).presentConductors = CarriageContraption.FORWARD;
        for (int i = 0; i < 1500 && train.getCurrentStation() != far; i++) {
            railway(world);
        }
        expect(train.getCurrentStation() == far, what + ", did not leave once driven", failures);
    }

    /** Instant steps, either of two condition columns, and a condition on empty cargo. */
    private static void checkColumns(WorldServer world, Vec3d origin, String what,
                                     List<String> failures) {
        Straight straight = Straight.of(origin, 200);
        GlobalStation near = straight.station(NEAR, 50);
        GlobalStation far = straight.station(FAR, 150);
        Train train = straight.train(UUID.randomUUID(), 50);
        train.setCurrentStation(near);
        near.reserveFor(train);

        ScheduleEntry first = new ScheduleEntry(new DestinationInstruction(NEAR));
        first.columns.add(List.of(new StationPoweredCondition()));
        ItemThresholdCondition empty = new ItemThresholdCondition();
        empty.getData().setInteger("Operator", CargoThresholdCondition.LESS);
        empty.getData().setInteger("Threshold", 1);
        first.columns.add(List.of(new ScheduledDelay(20), empty));

        ChangeThrottleInstruction slow = new ChangeThrottleInstruction();
        slow.getData().setInteger("Value", 50);
        ChangeTitleInstruction title = new ChangeTitleInstruction();
        title.getData().setString("Text", "Express");

        Schedule schedule = new Schedule();
        schedule.cyclic = false;
        schedule.entries.add(first);
        schedule.entries.add(new ScheduleEntry(slow));
        schedule.entries.add(new ScheduleEntry(title));
        schedule.entries.add(new ScheduleEntry(new DestinationInstruction(FAR)));
        train.runtime.setSchedule(Schedule.fromTag(schedule.write()));

        for (int i = 0; i < 1500 && train.getCurrentStation() != far; i++) {
            railway(world);
        }
        expect(train.getCurrentStation() == far,
            what + ", held at entry " + train.runtime.currentEntry, failures);
        expect(train.throttle == 0.5D && train.runtime.currentTitle.equals("Express"),
            what + ", left the throttle at " + train.throttle + " and the title at '"
                + train.runtime.currentTitle + "'", failures);
    }

    /** What a client would rebuild from the sync packets matches the server's railway. */
    private static void checkSync(Vec3d origin, String what, List<String> failures) {
        Straight straight = Straight.of(origin, 100);
        straight.station(NEAR, 50);
        RailwaySync.snapshot().forEach((id, tag) -> {
            RailwaySyncPacket sent = new RailwaySyncPacket(id, tag);
            PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
            sent.write(buffer);
            RailwaySyncPacket received = new RailwaySyncPacket();
            received.read(buffer);
            received.handle(null);
        });
        TrackGraph copy = RailwaySync.clientGraphs().get(straight.graph.id);
        expect(copy != null
                && copy.getNodes().size() == straight.graph.getNodes().size()
                && copy.getPoints(EdgePointType.STATION).size() == 1,
            what + ", did not arrive whole", failures);
    }

    private static void checkWait(WorldServer world, Vec3d origin, String what,
                                  List<String> failures) {
        Straight straight = Straight.of(origin, 300);
        straight.signal(100, origin);
        GlobalStation station = straight.station(FAR, 203);
        Train train = straight.train(UUID.randomUUID(), 40);
        Train blocker = straight.train(UUID.randomUUID(), 150);

        send(train, new CountingStop(FAR, false));
        for (int i = 0; i < 600; i++) {
            railway(world);
        }
        double left = train.navigation.distanceToDestination;
        expect(Math.abs(left - 103) < 1, what + ", stopped with " + left + " blocks left", failures);
        expect(train.navigation.ticksWaitingForSignal > 200, what + ", counts only "
            + train.navigation.ticksWaitingForSignal + " ticks", failures);
        expect(train.getNavigationPenalty() > Train.Penalties.WAITING_TRAIN + 5,
            what + ", costs other trains only " + train.getNavigationPenalty(), failures);

        GlobalRailwayManager.get().removeTrain(blocker.id);
        for (int i = 0; i < 1000 && train.getCurrentStation() != station; i++) {
            railway(world);
        }
        expect(train.getCurrentStation() == station, what + ", never ended", failures);
    }

    /** Two legs into one block. The ids make a hash map hand out the late train first. */
    private static void checkQueue(WorldServer world, Vec3d origin, String what,
                                   List<String> failures) {
        TrackGraph graph = new TrackGraph();
        GlobalRailwayManager.get().putGraph(graph);
        TrackNode junction = node(graph, origin.add(0, 0, 100));
        TrackNode end = node(graph, origin.add(0, 0, 200));
        graph.connectNodes(discovered(junction), discovered(end));
        stationOn(graph, FAR, junction, end, 30);
        Train blocker = trainOn(UUID.randomUUID(), graph, junction, end, 60);

        TrackNode leftLeg = node(graph, origin.add(-10, 0, 0));
        TrackNode rightLeg = node(graph, origin.add(10, 0, 0));
        for (TrackNode leg : new TrackNode[] { leftLeg, rightLeg }) {
            graph.connectNodes(discovered(leg), discovered(junction));
            signalOn(graph, leg, junction, 90, origin);
        }
        Train late = trainOn(new UUID(0, 1), graph, rightLeg, junction, 20);
        Train early = trainOn(new UUID(0, 15), graph, leftLeg, junction, 80);

        for (Train train : new Train[] { late, early }) {
            send(train, new CountingStop(FAR, false));
        }
        for (int i = 0; i < 600; i++) {
            railway(world);
        }
        expect(late.navigation.ticksWaitingForSignal > 0
            && early.navigation.ticksWaitingForSignal > late.navigation.ticksWaitingForSignal,
            what + ", never formed", failures);

        GlobalRailwayManager.get().removeTrain(blocker.id);
        railway(world);
        railway(world);
        expect(early.navigation.waitingForSignal == null, what + ", held back the first train",
            failures);
        expect(late.navigation.waitingForSignal != null, what + ", let the last train go first",
            failures);
    }

    private static void checkManual(WorldServer world, Vec3d origin, String what,
                                    List<String> failures) {
        Straight straight = Straight.of(origin, 100);
        GlobalStation station = straight.station(NEAR, 50);
        Train train = straight.train(UUID.randomUUID(), 50);
        train.setCurrentStation(station);
        station.reserveFor(train);

        train.manualTick = true;
        train.targetSpeed = 1;
        train.approachTargetSpeed(1);
        expect(train.getCurrentStation() == null && station.getPresentTrain() == null,
            what + ", never leaves the station", failures);

        railway(world);
        expect(!train.manualTick, what + ", counts as driven with nobody driving", failures);
    }

    /** The controls at the back face the open track, so forward there runs the train backwards. */
    private static void checkDriving(WorldServer world, BlockPos track, String what,
                                     List<String> failures) {
        Line line = Line.build(world, track);
        CarriageContraptionEntity entity = line.entity();
        BlockPos controls = null;
        for (Map.Entry<BlockPos, StructureBlockInfo> block :
             entity.getContraption().getBlocks().entrySet()) {
            IBlockState state = block.getValue().state();
            if (state.getBlock() instanceof ControlsBlock
                && state.getValue(ControlsBlock.FACING) == EnumFacing.NORTH) {
                controls = block.getKey();
            }
        }
        entity.setControlsSeat(controls);
        EntityPlayer driver = FakePlayerFactory.getMinecraft(world);
        expect(controls != null && entity.startDriving(), what + ", could not be taken over",
            failures);

        for (int i = 0; i < 40; i++) {
            entity.drive(driver, 1, 0, false);
            line.tick(1);
        }
        double speed = line.train.speed;
        expect(speed < 0, what + ", holding forward left it at " + speed, failures);
        expect(line.train.getCurrentStation() == null, what + ", never left", failures);

        entity.drive(driver, -1, 0, false);
        line.tick(1);
        expect(line.train.speed > speed, what + ", does not brake", failures);
        for (int i = 0; i < 100; i++) {
            line.tick(1);
        }
        expect(line.train.speed == 0, what + ", rolls on with nobody driving", failures);
    }

    /** A wreck goes back on a free line, and nowhere it does not fit. */
    private static void checkRelocation(WorldServer world, Vec3d origin, String what,
                                        List<String> failures) {
        BlockPos track = new BlockPos(origin);
        lay(world, track, 24);
        BlockPos stub = track.add(8, 0, 0);
        lay(world, stub, 3);
        Line line = Line.build(world, track.add(4, 0, 0));
        line.train.crash();
        Vec3d south = new Vec3d(0, 0, 1);
        expect(!line.train.relocate(world, stub.add(0, 0, 1), south, false),
            what + ", fitted on a stub", failures);
        expect(line.train.derailed, what + ", a refusal still moved it", failures);
        expect(line.train.relocate(world, track.add(0, 0, 8), south, false),
            what + ", was refused on a free line", failures);
        expect(!line.train.derailed && line.train.graph != null,
            what + ", is still derailed", failures);
        line.tick(2);
        expect(!line.train.derailed && line.entity().posX < track.getX() + 1,
            what + ", did not arrive on the new line", failures);
    }

    private static void checkWreck(WorldServer world, Vec3d origin, String what,
                                   List<String> failures) {
        Straight straight = Straight.of(origin, 150);
        Train wreck = straight.train(UUID.randomUUID(), 60);
        wreck.crash();
        Train train = straight.train(UUID.randomUUID(), 40);
        train.speed = 1;
        for (int i = 0; i < 60; i++) {
            railway(world);
        }
        expect(train.derailed, what + ", let a train through", failures);
    }

    /** One line crosses another between two carriages that stand sixteen blocks apart. */
    private static void checkGap(WorldServer world, Vec3d origin, String what,
                                 List<String> failures) {
        Straight straight = Straight.of(origin, 100);
        straight.train(UUID.randomUUID(), 60, 42);

        TrackNode from = node(straight.graph, origin.add(-50, 0, 50));
        TrackNode to = node(straight.graph, origin.add(50, 0, 50));
        straight.graph.connectNodes(discovered(from), discovered(to));
        Train train = trainOn(UUID.randomUUID(), straight.graph, from, to, 30);
        train.speed = 1;
        for (int i = 0; i < 60; i++) {
            railway(world);
        }
        expect(train.derailed, what + ", let a train through", failures);
    }

    private static void checkFilter(WorldServer world, Vec3d origin, String what,
                                    List<String> failures) {
        Straight straight = Straight.of(origin, 100);
        straight.station("Depot North", 50);
        straight.station("Yard [1]", 80);
        Train train = straight.train(UUID.randomUUID(), 10);

        for (String filter : new String[] { "Depot North", "Depot*", "Dep?t North",
            "Depot {North,South}", "Yard [1]", "Yard \\[1\\]" }) {
            expect(new DestinationInstruction(filter).start(train.runtime, world) != null,
                what + ", does not take " + filter, failures);
        }
        for (String filter : new String[] { "Depot", "Dep?t", "Depot {South,West}", "Yard [2]" }) {
            expect(new DestinationInstruction(filter).start(train.runtime, world) == null,
                what + ", takes " + filter, failures);
        }
    }

    private static void checkHandover(WorldServer world, BlockPos track, String what,
                                      List<String> failures) {
        Line line = Line.build(world, track);
        ScheduleRuntime runtime = line.train.runtime;
        Listener player = new Listener(world);
        CarriageContraptionEntity entity = line.entity();
        player.setPosition(entity.posX, entity.posY + 3, entity.posZ);

        Schedule schedule = new Schedule();
        schedule.entries.add(new ScheduleEntry(new DestinationInstruction(FAR)));
        ItemStack item = new ItemStack(AllItems.SCHEDULE.get());
        ScheduleItem.setSchedule(item, schedule);
        player.setHeldItem(EnumHand.MAIN_HAND, item.copy());
        CarriageContraption contraption = (CarriageContraption) entity.getContraption();
        BlockPos burner = contraption.getBlocks().entrySet().stream()
            .filter(block -> block.getValue().state().getBlock() instanceof BlazeBurnerBlock)
            .map(Map.Entry::getKey)
            .findFirst()
            .orElseThrow();
        ContraptionInteractionPacket packet = new ContraptionInteractionPacket(entity,
            EnumHand.MAIN_HAND, burner, EnumFacing.UP);
        packet.handle(player);
        expect(runtime.getSchedule() != null && player.getHeldItemMainhand().isEmpty(),
            what + ", was not taken", failures);
        player.heard(what, List.of("Train is now following this Schedule"), failures);

        player.setHeldItem(EnumHand.MAIN_HAND, item.copy());
        packet.handle(player);
        expect(!player.getHeldItemMainhand().isEmpty(), what + ", was taken twice", failures);
        player.heard(what, List.of("Remove current Schedule with an Empty Hand"), failures);

        player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
        runtime.paused = false;
        packet.handle(player);
        expect(runtime.getSchedule() == null
            && player.inventory.hasItemStack(new ItemStack(AllItems.SCHEDULE.get())),
            what + ", was not given back", failures);
        player.heard(what, List.of("Schedule retrieved from Train"), failures);
        player.inventory.clear();

        // A seated mob takes it only where it has controls in front of it.
        EntityVillager villager = new EntityVillager(world);
        villager.setPosition(entity.posX, entity.posY + 2, entity.posZ);
        world.spawnEntity(villager);
        entity.addSittingPassenger(villager, 0);
        boolean conductor = contraption.getConductorSides(
            contraption.getSeatOf(villager.getUniqueID())) != 0;
        player.setHeldItem(EnumHand.MAIN_HAND, item.copy());
        MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(
            player, EnumHand.MAIN_HAND, villager));
        expect((runtime.getSchedule() != null) == conductor,
            what + ", a passenger " + (conductor ? "at" : "away from") + " the controls "
                + (conductor ? "refused it" : "took it"), failures);
        villager.setDead();

        // A schedule left at the station goes to the train standing there, and stays.
        runtime.discardSchedule();
        StationBlockEntity near = station(world, track.east());
        near.autoSchedule.insertItem(0, item.copy(), false);
        expect(runtime.getSchedule() != null && runtime.isAutoSchedule,
            what + ", the station gave no automatic one", failures);
        expect(!near.autoSchedule.getStackInSlot(0).isEmpty(),
            what + ", the station used its schedule up", failures);
        expect(runtime.returnSchedule() == null,
            what + ", an automatic one can be taken home", failures);
    }

    /** Fills every field a packet sends, so a field that is not sent comes back different. */
    private static void checkPackets(String what, List<String> failures) {
        for (Class<? extends PromptPacket> type : PromptNetwork.types()) {
            Constructor<? extends PromptPacket> blank = Index.get().declaredConstructor(type);
            PromptPacket sent = Index.get().newInstance(blank);
            PromptPacket received = Index.get().newInstance(blank);
            List<Field> fields = new ArrayList<>();
            for (Class<?> owner = type; owner != PromptPacket.class; owner = owner.getSuperclass()) {
                for (Field field : owner.getDeclaredFields()) {
                    if ((field.getModifiers() & (Modifier.STATIC | Modifier.FINAL)) == 0) {
                        fields.add(field);
                    }
                }
            }
            for (int i = 0; i < fields.size(); i++) {
                Index.get().set(sent, fields.get(i), sample(fields.get(i).getGenericType(), i + 2));
            }

            ByteBuf buffer = Unpooled.buffer();
            sent.toBytes(buffer);
            received.fromBytes(buffer);
            String name = what + ", " + type.getSimpleName();
            expect(!buffer.isReadable(), name + ", was not read to its end", failures);
            for (Field field : fields) {
                Object before = Index.get().get(sent, field);
                Object after = Index.get().get(received, field);
                expect(comparable(before).equals(comparable(after)), name + ", sent " + field.getName() + " as " + before
                    + " and got " + after, failures);
            }
        }
    }

    /** What a sent value is compared as, since stacks have no equality of their own. */
    private static Object comparable(Object value) {
        if (value instanceof ItemStack stack) {
            return stack.writeToNBT(new NBTTagCompound());
        }
        if (value instanceof BigItemStack big) {
            return big.write();
        }
        if (value instanceof PackageOrderWithCrafts order) {
            return order.write();
        }
        if (value instanceof byte[] bytes) {
            return Arrays.toString(bytes);
        }
        if (value instanceof List<?> list) {
            return list.stream().map(TrainsCheck::comparable).toList();
        }
        return value;
    }

    private static Object sample(Type type, int seed) {
        if (type instanceof ParameterizedType list && list.getRawType() == List.class) {
            Type element = list.getActualTypeArguments()[0];
            return List.of(sample(element, seed), sample(element, seed + 1));
        }
        if (type instanceof ParameterizedType map && map.getRawType() == Map.class) {
            Type[] pair = map.getActualTypeArguments();
            return Map.of(sample(pair[0], seed), sample(pair[1], seed));
        }
        if (type == UUID.class) {
            return new UUID(seed, seed + 1);
        }
        if (type == String.class) {
            return "s" + seed % 100;
        }
        if (type == int.class || type == Integer.class) {
            return seed;
        }
        if (type == float.class) {
            return seed + 0.25F;
        }
        if (type == double.class) {
            return seed + 0.25D;
        }
        if (type == boolean.class) {
            return true;
        }
        if (type == byte[].class) {
            return new byte[] { (byte) seed, 1 };
        }
        if (type == BlockPos.class) {
            return new BlockPos(seed, seed + 1, -seed);
        }
        if (type == Vec3d.class) {
            return new Vec3d(seed, seed + 0.5D, -seed);
        }
        if (type == IBlockState.class) {
            return Blocks.GOLD_BLOCK.getDefaultState();
        }
        if (type == NBTTagCompound.class) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Seed", seed);
            return tag;
        }
        if (type == ItemStack.class) {
            return new ItemStack(Items.GOLD_INGOT, seed % 64 + 1);
        }
        if (type == BigItemStack.class) {
            return new BigItemStack(new ItemStack(Items.GOLD_INGOT), seed);
        }
        if (type instanceof Class<?> constants && constants.isEnum()) {
            return constants.getEnumConstants()[1];
        }
        if (type instanceof Class<?> record && record.isRecord()) {
            RecordComponent[] components = record.getRecordComponents();
            Object[] values = new Object[components.length];
            Class<?>[] types = new Class<?>[components.length];
            for (int i = 0; i < components.length; i++) {
                types[i] = components[i].getType();
                values[i] = sample(components[i].getGenericType(), seed + i);
            }
            try {
                return record.getDeclaredConstructor(types).newInstance(values);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("no sample of " + type);
    }

    private static void checkSettingsPacket(WorldServer world, BlockPos pos, String what,
                                            List<String> failures) {
        Listener player = new Listener(world);
        player.setPosition(pos.getX() + 20.5, pos.getY(), pos.getZ() + 0.5);
        expect(CountingPacket.reaches(player, pos), what + ", did nothing twenty blocks away",
            failures);
        expect(!CountingPacket.reaches(player, pos.north()),
            what + ", took a block with nothing to set", failures);
        player.capabilities.allowEdit = false;
        expect(!CountingPacket.reaches(player, pos), what + ", worked in adventure mode", failures);
        player.capabilities.allowEdit = true;
        player.spectator = true;
        expect(!CountingPacket.reaches(player, pos), what + ", worked for a spectator", failures);
        player.spectator = false;
        player.setPosition(pos.getX() + 30.5, pos.getY(), pos.getZ() + 0.5);
        expect(!CountingPacket.reaches(player, pos), what + ", worked out of reach", failures);

        BlockPos unloaded = new BlockPos(100_000, 4, 100_000);
        player.setPosition(unloaded.getX(), unloaded.getY(), unloaded.getZ());
        new EjectorTriggerPacket(unloaded).handle(player);
        expect(!world.isBlockLoaded(unloaded), what + ", loaded a chunk", failures);
    }

    private static final class CountingPacket
        extends BlockEntityConfigurationPacket<DepotBlockEntity> {

        private boolean applied;

        private CountingPacket(BlockPos pos) {
            super(DepotBlockEntity.class, pos);
        }

        @Override
        protected void applySettings(EntityPlayer player, DepotBlockEntity depot) {
            this.applied = true;
        }

        private static boolean reaches(EntityPlayer player, BlockPos pos) {
            CountingPacket packet = new CountingPacket(pos);
            packet.handle(player);
            return packet.applied;
        }
    }

    private static void checkLeftClick(WorldServer world, BlockPos track, String what,
                                       List<String> failures) {
        world.setBlockState(track, Blocks.GOLD_BLOCK.getDefaultState());
        Listener player = new Listener(world);
        player.setPosition(track.getX() + 0.5, track.getY() + 60, track.getZ() + 0.5);
        player.rotationPitch = 90;
        ItemStack shaper = new ItemStack(AllItems.WORLDSHAPER.get());
        player.setHeldItem(EnumHand.MAIN_HAND, shaper);
        for (boolean sneaking : new boolean[] { true, false }) {
            player.setSneaking(sneaking);
            new LeftClickPacket().handle(player);
            boolean picked =
                WorldshaperItem.getBlock(shaper, world).getBlock() == Blocks.GOLD_BLOCK;
            expect(picked != sneaking, what + (picked ? ", picked a block while sneaking"
                : ", did not pick the block sixty below"), failures);
        }
    }

    /**
     * Leaves this to the client, which reports long after. Waiting for it here would hold the
     * server's task queue, and the client may be waiting for that.
     */
    private static void checkRemoval(BlockPos pos, String what, List<String> failures) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            TileEntity before = Minecraft.getMinecraft().world.getTileEntity(pos);
            new RemoveBlockEntityPacket(pos).handle(null);
            expect(before instanceof DepotBlockEntity && before.isInvalid(),
                what + ", stayed on the client as " + before, failures);
        });
    }

    private static void checkDeaths(WorldServer world, String what, List<String> failures) {
        EntityPig attacker = new EntityPig(world);
        attacker.setCustomNameTag("Hogan");
        Map<String, DamageSource> sources = new LinkedHashMap<>();
        sources.put("crushing wheels", PromptDamageSources.CRUSH);
        sources.put("a drill", PromptDamageSources.DRILL);
        sources.put("a saw", PromptDamageSources.SAW);
        sources.put("a moving drill", hitBy(new DrillMovementBehaviour(), world));
        sources.put("a moving saw", hitBy(new SawMovementBehaviour(), world));
        EntityPig blown = new EntityPig(world);
        FanProcessingType.BLASTING.affectEntity(blown, world);
        sources.put("a fan", blown.getLastDamageSource());
        sources.put("a stray potato",
            PromptDamageSources.potatoCannon(new PotatoProjectileEntity(world), null));

        sources.forEach((name, source) -> {
            EntityPig victim = new EntityPig(world);
            String alone = source.getDeathMessage(victim).getUnformattedText();
            victim.setRevengeTarget(attacker);
            String thrown = source.getDeathMessage(victim).getUnformattedText();
            expect(source.getDamageType().startsWith("prompt.") && !alone.contains("death."), what + " " + name + ", reads " + alone, failures);
            expect(name.contains("potato") || thrown.contains("Hogan"),
                what + " " + name + ", leaves the attacker out of " + thrown, failures);
        });

        String shot = PromptDamageSources.potatoCannon(new PotatoProjectileEntity(world), attacker)
            .getDeathMessage(new EntityPig(world)).getUnformattedText();
        expect(shot.equals("Pig was shot by Hogan's Potato Cannon"),
            what + " a potato, reads " + shot, failures);
    }

    /** Runs a breaking actor over a pig, and returns what the pig was hurt by. */
    private static DamageSource hitBy(BlockBreakingMovementBehaviour actor, WorldServer world) {
        BlockPos pos = new BlockPos(0, 200, 0);
        EntityPig pig = new EntityPig(world);
        pig.setPosition(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        world.spawnEntity(pig);
        MovementContext context = new MovementContext(world,
            new StructureBlockInfo(BlockPos.ORIGIN, Blocks.STONE.getDefaultState(), null),
            new BearingContraption());
        actor.damageEntities(context, pos, world);
        pig.setDead();
        return pig.getLastDamageSource();
    }

    private static void checkStatus(WorldServer world, Vec3d origin, String what,
                                    List<String> failures) {
        Listener owner = new Listener(world);
        Straight straight = Straight.of(origin, 100);
        Train plain = straight.train(UUID.randomUUID(), 40);
        GlobalRailwayManager.get().removeTrain(plain.id);
        OwnedTrain train = new OwnedTrain(plain);
        GlobalRailwayManager.get().addTrain(train);

        send(train, new DestinationInstruction("Nowhere"));
        for (int i = 0; i < 100; i++) {
            railway(world);
        }
        train.player = owner;
        for (int i = 0; i < 200; i++) {
            railway(world);
        }
        String header = "<i> Information about Train: Unnamed Train";
        owner.heard(what, List.of(header, " - No station on graph matches 'Nowhere'"), failures);

        // Lost track is a second problem, and a train that has none has to say so.
        train.status.failedMigration();
        railway(world);
        owner.heard(what, List.of(header, " - Tracks are missing beneath the Train"), failures);
        train.status.successfulMigration();
        train.status.successfulNavigation();
        train.status.failedNavigation();
        railway(world);
        owner.heard(what, List.of(header, " - Train is back on Track", " - Navigation succeeded",
            " - No suitable path to the next Scheduled destination could be found"), failures);

        train.status.endOfTrack();
        train.status.trackOK();
        train.status.highStress();
        railway(world);
        owner.heard(what, List.of(header, " - A Carriage has reached the end of its Track",
            " - Forced stop due to Stress on Couplings"), failures);

        BlockPos place = new BlockPos(train.carriages.get(0).positionAnchor);
        train.crash();
        railway(world);
        owner.heard(what, List.of(header, " - Collision with other Train", " - In overworld near ["
            + place.getX() + ", " + place.getY() + ", " + place.getZ() + "]"), failures);

        train.player = null;
        for (int i = 0; i < 4; i++) {
            train.status.crash();
        }
        train.player = owner;
        railway(world);
        expect(owner.said.size() == 7, what + ", was told " + owner.said.size()
            + " lines on coming back, not the last three wrecks", failures);
        owner.said.clear();
        railway(world);
        expect(owner.said.isEmpty(), what + ", was told twice", failures);
    }

    /** The owner is looked up among the players online, where a fake player never is. */
    private static final class OwnedTrain extends Train {

        private @Nullable EntityPlayer player;

        private OwnedTrain(Train train) {
            super(UUID.randomUUID(), null, train.graph, train.carriages, train.carriageSpacing,
                true);
        }

        @Override
        public @Nullable EntityPlayer getOwner(World world) {
            return this.player;
        }
    }

    /** A player who remembers what they were told. */
    private static final class Listener extends FakePlayer {

        private final List<String> said = new ArrayList<>();

        private boolean spectator;

        private Listener(WorldServer world) {
            super(world, new GameProfile(UUID.randomUUID(), "[Prompt check]"));
        }

        @Override
        public void sendStatusMessage(ITextComponent message, boolean actionBar) {
            this.said.add(message.getUnformattedText());
        }

        @Override
        public boolean isSpectator() {
            return this.spectator;
        }

        private void heard(String what, List<String> expected, List<String> failures) {
            expect(this.said.equals(expected), what + ", said " + this.said + ", expected "
                + expected, failures);
            this.said.clear();
        }
    }

    /** A stop that counts how often it is asked for a route, and can stop answering after once. */
    private static final class CountingStop extends DestinationInstruction {

        private final boolean blind;
        private int runs;

        private CountingStop(String filter, boolean blind) {
            super(filter);
            this.blind = blind;
        }

        @Override
        public @Nullable DiscoveredPath start(ScheduleRuntime runtime, World world) {
            this.runs++;
            return this.blind && this.runs > 1 ? null : super.start(runtime, world);
        }
    }

    private record Half(TrackNode node, GlobalStation station, SignalBoundary signal, Train train) {}

    /**
     * Twenty-four pieces of track with a station at each end, and a one-carriage train standing at
     * the near one.
     */
    private record Line(WorldServer world, BlockPos track, Train train) {

        private static Line build(WorldServer world, BlockPos track) {
            lay(world, track, 24);
            IBlockState bogey = AllBlocks.SMALL_BOGEY.getDefaultState()
                .withProperty(AbstractBogeyBlock.AXIS, EnumFacing.Axis.Z);
            world.setBlockState(track.add(0, 1, 1), bogey);
            world.setBlockState(track.add(0, 1, 2), Blocks.SLIME_BLOCK.getDefaultState());
            world.setBlockState(track.add(0, 1, 3), Blocks.SLIME_BLOCK.getDefaultState());
            world.setBlockState(track.add(0, 1, 4), bogey);
            world.setBlockState(track.add(-1, 1, 2),
                AllBlocks.seat(EnumDyeColor.WHITE).getDefaultState());
            // Controls on top facing each way, with a blaze burner behind each to drive.
            IBlockState controls = AllBlocks.CONTROLS.getDefaultState();
            IBlockState burner = AllBlocks.BLAZE_BURNER.getDefaultState()
                .withProperty(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING);
            world.setBlockState(track.add(0, 2, 2),
                controls.withProperty(ControlsBlock.FACING, EnumFacing.SOUTH));
            world.setBlockState(track.add(0, 2, 3), burner);
            world.setBlockState(track.add(1, 1, 2), burner);
            world.setBlockState(track.add(1, 1, 3),
                controls.withProperty(ControlsBlock.FACING, EnumFacing.NORTH));

            BlockPos nearPos = track.east();
            BlockPos farPos = track.add(1, 0, 22);
            for (BlockPos pos : new BlockPos[] { nearPos, farPos }) {
                world.setBlockState(pos, AllBlocks.TRACK_STATION.getDefaultState());
            }
            StationBlockEntity near = station(world, nearPos);
            StationBlockEntity far = station(world, farPos);
            far.edgePoint.flipDirection();
            near.tick();
            far.tick();
            if (!near.updateName(NEAR) || !far.updateName(FAR)) {
                throw new IllegalStateException("a station never joined the network");
            }

            near.enterAssemblyMode(null);
            near.assemble(null);
            GlobalStation point = near.getStation();
            if (point == null || point.getPresentTrain() == null) {
                throw new IllegalStateException("no train: " + near.getLastException());
            }
            Line line = new Line(world, track, point.getPresentTrain());
            line.tick(2);
            return line;
        }

        private StationBlockEntity near() {
            return station(this.world, this.track.east());
        }

        private StationBlockEntity far() {
            return station(this.world, this.track.add(1, 0, 22));
        }

        private Carriage carriage() {
            return this.train.carriages.get(0);
        }

        private @Nullable CarriageContraptionEntity entity() {
            return this.carriage().getEntity();
        }

        private TrackGraph graph() {
            return graphAt(this.world, this.track);
        }

        private @Nullable Train present() {
            GlobalStation point = this.near().getStation();
            return point == null ? null : point.getPresentTrain();
        }

        private boolean arrived() {
            GlobalStation point = this.far().getStation();
            return point != null && point.getPresentTrain() == this.train;
        }

        private void send(String... stops) {
            DestinationInstruction[] instructions = new DestinationInstruction[stops.length];
            for (int i = 0; i < stops.length; i++) {
                instructions[i] = new DestinationInstruction(stops[i]);
            }
            TrainsCheck.send(this.train, instructions);
        }

        /** The order the server ticks them in. */
        private void tick(int ticks) {
            for (int i = 0; i < ticks; i++) {
                railway(this.world.getMinecraftServer().getWorld(0));
                for (Carriage carriage : this.train.carriages) {
                    CarriageContraptionEntity entity = carriage.getEntity();
                    if (entity != null && !entity.isDead) {
                        entity.onUpdate();
                    }
                }
                this.near().tick();
                this.far().tick();
            }
        }

        private boolean runUntil(int ticks, BooleanSupplier done) {
            for (int i = 0; i < ticks && !done.getAsBoolean(); i++) {
                this.tick(1);
            }
            return done.getAsBoolean();
        }
    }

    /** One long edge with no blocks under it. Trains on it head for its far end. */
    private record Straight(TrackGraph graph, TrackNode from, TrackNode to) {

        private static Straight of(Vec3d origin, int length) {
            TrackGraph graph = new TrackGraph();
            GlobalRailwayManager.get().putGraph(graph);
            TrackNode from = node(graph, origin);
            TrackNode to = node(graph, origin.add(0, 0, length));
            graph.connectNodes(discovered(from), discovered(to));
            return new Straight(graph, from, to);
        }

        private GlobalStation station(String name, double position) {
            return stationOn(this.graph, name, this.from, this.to, position);
        }

        private void signal(double position, Vec3d origin) {
            signalOn(this.graph, this.from, this.to, position, origin);
        }

        private Train train(UUID id, double... fronts) {
            return trainOn(id, this.graph, this.from, this.to, fronts);
        }
    }

    private static TrackNode node(TrackGraph graph, Vec3d position) {
        DiscoveredLocation location = new DiscoveredLocation(0, position);
        graph.createNodeIfAbsent(location);
        return graph.locateNode(location);
    }

    private static DiscoveredLocation discovered(TrackNode node) {
        return new DiscoveredLocation(node.getLocation().getDimension(),
            node.getLocation().getLocation());
    }

    private static GlobalStation stationOn(TrackGraph graph, String name, TrackNode from,
                                           TrackNode to, double position) {
        GlobalStation station = EdgePointType.STATION.create();
        station.name = name;
        return put(graph, EdgePointType.STATION, station, from, to, position);
    }

    /** A signal on each side. Neither has a block, only somewhere to pretend one is. */
    private static SignalBoundary signalOn(TrackGraph graph, TrackNode from, TrackNode to,
                                           double position, Vec3d block) {
        SignalBoundary signal = EdgePointType.SIGNAL.create();
        signal.blockEntities(true).put(new BlockPos(block), false);
        signal.blockEntities(false).put(new BlockPos(block), false);
        return put(graph, EdgePointType.SIGNAL, signal, from, to, position);
    }

    private static <T extends TrackEdgePoint> T put(TrackGraph graph, EdgePointType<T> type,
                                                    T point, TrackNode from, TrackNode to,
                                                    double position) {
        point.setId(UUID.randomUUID());
        point.setLocation(from.getLocation(), to.getLocation(), position);
        graph.addPoint(type, point);
        return point;
    }

    /** One bogey to a carriage, with its front wheel at each of {@code fronts}. */
    private static Train trainOn(UUID id, TrackGraph graph, TrackNode from, TrackNode to,
                                 double... fronts) {
        TrackEdge edge = graph.getConnection(from, to);
        List<Carriage> carriages = new ArrayList<>();
        List<Integer> spacing = new ArrayList<>();
        for (int i = 0; i < fronts.length; i++) {
            if (i > 0) {
                spacing.add((int) (fronts[i - 1] - 2 - fronts[i]));
            }
            CarriageBogey bogey = new CarriageBogey(AllBlocks.SMALL_BOGEY.get(), null,
                new TravellingPoint(from, to, edge, fronts[i]),
                new TravellingPoint(from, to, edge, fronts[i] - 2));
            Carriage carriage = new Carriage(bogey, null, 0);
            carriage.presentConductors =
                CarriageContraption.FORWARD | CarriageContraption.BACKWARD;
            carriages.add(carriage);
        }
        Train train = new Train(id, null, graph, carriages, spacing, true);
        train.updateSignalBlocks = true;
        GlobalRailwayManager.get().addTrain(train);
        return train;
    }

    private static void send(Train train, DestinationInstruction... stops) {
        Schedule schedule = new Schedule();
        schedule.cyclic = false;
        for (DestinationInstruction stop : stops) {
            schedule.entries.add(new ScheduleEntry(stop));
        }
        train.runtime.setSchedule(schedule);
    }

    private static void railway(World overworld) {
        GlobalRailwayManager.onWorldTick(new TickEvent.WorldTickEvent(Side.SERVER,
            TickEvent.Phase.START, overworld));
    }

    private static void lay(WorldServer world, BlockPos from, int length) {
        IBlockState track =
            AllBlocks.TRACK.getDefaultState().withProperty(TrackBlock.SHAPE, TrackShape.ZO);
        for (int z = 0; z < length; z++) {
            world.setBlockState(from.south(z), track);
        }
        TrackPropagator.onRailAdded(world, from, track);
    }

    private static StationBlockEntity station(WorldServer world, BlockPos pos) {
        return (StationBlockEntity) world.getTileEntity(pos);
    }

    /** The graph holding the node at the near end of the line. */
    private static TrackGraph graphAt(WorldServer world, BlockPos track) {
        return GlobalRailwayManager.get().getGraph(new TrackNodeLocation(
            new Vec3d(track.getX() + 0.5, track.getY(), track.getZ())).in(world));
    }

    private static List<CarriageContraptionEntity> carriages(WorldServer world, Train train) {
        return world.getEntities(CarriageContraptionEntity.class,
            entity -> !entity.isDead && train.id.equals(entity.trainId));
    }

    private static void sneakClick(WorldServer world, BlockPos pos) {
        Listener player = new Listener(world);
        player.setSneaking(true);
        IBlockState state = world.getBlockState(pos);
        state.getBlock().onBlockActivated(world, pos, state, player, EnumHand.MAIN_HAND,
            EnumFacing.UP, 0.5F, 0.8F, 0.5F);
    }

    private static void expect(boolean condition, String failure, List<String> failures) {
        if (!condition) {
            failures.add(failure);
        }
    }

    private static void attempt(WorldServer world, BlockPos track, String what,
                                List<String> failures, Consumer<String> check) {
        try {
            check.accept(what);
        } catch (RuntimeException e) {
            LOGGER.error("{} threw", what, e);
            failures.add(what + " threw " + e);
        }
        clearRailway();
        clear(world, track);
    }

    private static void clearRailway() {
        GlobalRailwayManager manager = GlobalRailwayManager.get();
        for (Train train : new ArrayList<>(manager.getTrains())) {
            manager.removeTrain(train.id);
        }
        for (TrackGraph graph : new ArrayList<>(manager.getTrackNetworks())) {
            manager.removeGraph(graph);
        }
    }

    private static void clear(WorldServer world, BlockPos track) {
        for (BlockPos pos : BlockPos.getAllInBox(track.add(-3, 0, 0), track.add(5, 3, 24))) {
            if (!world.isAirBlock(pos)) {
                world.setBlockState(pos, Blocks.AIR.getDefaultState(), 2);
            }
        }
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, area(track),
            entity -> !(entity instanceof EntityPlayer))) {
            entity.setDead();
        }
    }

    private static AxisAlignedBB area(BlockPos track) {
        return new AxisAlignedBB(track.add(-3, -1, 0), track.add(6, 5, 25));
    }
}
