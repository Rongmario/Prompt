/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.station;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.decoration.slidingDoor.DoorControlBehaviour;
import zone.rong.prompt.AllSoundEvents;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraft.block.Block;
import zone.rong.prompt.backport.animation.LerpedFloat;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.trains.GlobalRailwayManager;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlock;
import zone.rong.prompt.content.trains.bogey.AbstractBogeyBlockEntity;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.CarriageBogey;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.content.trains.entity.Train;
import zone.rong.prompt.content.trains.entity.TravellingPoint;
import zone.rong.prompt.content.trains.graph.DiscoveredPath;
import zone.rong.prompt.content.trains.graph.EdgePointType;
import zone.rong.prompt.content.trains.graph.TrackEdge;
import zone.rong.prompt.content.trains.graph.TrackGraph;
import zone.rong.prompt.content.trains.graph.TrackGraphLocation;
import zone.rong.prompt.content.trains.graph.TrackNode;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation;
import zone.rong.prompt.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import zone.rong.prompt.content.trains.schedule.Schedule;
import zone.rong.prompt.content.trains.schedule.ScheduleItem;
import zone.rong.prompt.content.trains.track.ITrackBlock;
import zone.rong.prompt.content.trains.track.TrackTargetingBehaviour;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.config.TrainsConfig;

/**
 * A station: the stop a schedule names, and the place a train is built and taken apart.
 *
 * <p>In assembly mode the station walks the track ahead of it looking for bogeys, and turns the
 * structures standing on them into a train. Out of assembly mode it reports the train standing at
 * it and hands it back as blocks when asked.
 *
 * <p>Create drives all of this from two screens. Neither is ported, so the station is driven by
 * clicking it and by redstone.
 */
public class StationBlockEntity extends SmartBlockEntity {

    public TrackTargetingBehaviour<GlobalStation> edgePoint;

    private @Nullable EnumFacing assemblyDirection;
    private int assemblyLength;
    private final int[] bogeyLocations = new int[TrainsConfig.MAX_BOGEY_COUNT];
    private final AbstractBogeyBlock[] bogeyTypes =
        new AbstractBogeyBlock[TrainsConfig.MAX_BOGEY_COUNT];
    private final boolean[] upsideDownBogeys = new boolean[TrainsConfig.MAX_BOGEY_COUNT];
    private int bogeyCount;

    private @Nullable NBTTagCompound disassembledIdentity;
    /** Mirrored onto the block state, because that is what the comparator reads. */
    private boolean trainPresent;

    private @Nullable ITextComponent lastException;

    /** The schedule handed to every train that arrives, which funnels and the screen reach. */
    public final ItemStackHandler autoSchedule = new ItemStackHandler(1) {

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack.getItem() instanceof ScheduleItem
                ? super.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            StationBlockEntity.this.markDirty();
            StationBlockEntity.this.applyAutoSchedule();
        }
    };

    /** How far the flag has risen, on the client. */
    public final LerpedFloat flag = LerpedFloat.linear().startWithValue(0);

    public StationBlockEntity() {
        this.setLazyTickRate(20);
    }

    public DoorControlBehaviour doorControls;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        this.registerAwardables(behaviours,
            AllAdvancements.CONTRAPTION_ACTORS, AllAdvancements.TRAIN, AllAdvancements.LONG_TRAIN, AllAdvancements.CONDUCTOR);
        this.edgePoint = new TrackTargetingBehaviour<>(this, EdgePointType.STATION);
        behaviours.add(this.edgePoint);
        behaviours.add(this.doorControls = new DoorControlBehaviour(this));
    }

    /** The train that was arriving or standing here last tick. */
    private @Nullable Train imminentTrain;

    public @Nullable GlobalStation getStation() {
        return this.edgePoint.getEdgePoint();
    }

    public boolean isAssembling() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof StationBlock && state.getValue(StationBlock.ASSEMBLING);
    }

    public @Nullable ITextComponent getLastException() {
        return this.lastException;
    }

    public int getAssemblyLength() {
        return this.assemblyLength;
    }

    public int getBogeyCount() {
        return this.bogeyCount;
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (this.isAssembling() && !this.world.isRemote) {
            this.refreshAssemblyInfo();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote) {
            this.flag.chase(this.trainPresent ? 1 : 0, 0.1F, LerpedFloat.Chaser.LINEAR);
            this.flag.tickChaser();
            // The overlay along the track is drawn from what the client finds there.
            if (this.isAssembling()) {
                this.refreshAssemblyInfo();
            }
            return;
        }

        GlobalStation station = this.getStation();
        if (station == null) {
            return;
        }

        Train imminent = station.getImminentTrain();
        boolean present = imminent != null && imminent.getCurrentStation() == station;
        if (this.imminentTrain == null && imminent != null) {
            this.computer.queue("train_imminent", imminent.name);
        }
        if (present != this.trainPresent) {
            Train train = present ? imminent : this.imminentTrain;
            if (train != null) {
                this.computer.queue(present ? "train_arrival" : "train_departure", train.name);
            }
            this.trainPresent = present;
            this.applyAutoSchedule();
            this.notifyUpdate();
            this.world.notifyNeighborsOfStateChange(this.pos, this.getBlockState().getBlock(),
                false);
        }
        this.imminentTrain = imminent;
    }

    private void applyAutoSchedule() {
        if (this.world == null || this.world.isRemote) {
            return;
        }
        ItemStack stack = this.autoSchedule.getStackInSlot(0);
        Schedule schedule = stack.isEmpty() ? null : ScheduleItem.getSchedule(stack);
        GlobalStation station = this.getStation();
        Train train = station == null ? null : station.getPresentTrain();
        if (schedule == null || schedule.entries.isEmpty() || train == null) {
            return;
        }
        train.runtime.setSchedule(schedule, true);
        this.award(AllAdvancements.CONDUCTOR);
        AllSoundEvents.CONFIRM.playOnServer(this.world, this.pos);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
            || super.hasCapability(capability, side);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(this.autoSchedule);
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void destroy() {
        super.destroy();
        Block.spawnAsEntity(this.world, this.pos, this.autoSchedule.getStackInSlot(0));
    }

    public boolean isTrainPresent() {
        return this.trainPresent;
    }

    /** Only straight, flat track can hold a train, because a carriage is built out of blocks. */
    public boolean tryEnterAssemblyMode() {
        if (!this.edgePoint.hasValidTrack()) {
            return false;
        }
        BlockPos target = this.edgePoint.getGlobalPosition();
        Vec3d axis = this.edgePoint.getTrack()
            .getTrackAxes(this.world, target, this.edgePoint.getTrackBlockState()).get(0);
        int nonZero = 0;
        for (double component : new double[] { axis.x, axis.y, axis.z }) {
            if (component != 0) {
                nonZero++;
            }
        }
        return nonZero == 1;
    }

    public boolean enterAssemblyMode(@Nullable EntityPlayer sender) {
        if (this.isAssembling()) {
            return false;
        }
        this.tryDisassembleTrain(sender);
        if (!this.tryEnterAssemblyMode()) {
            return false;
        }

        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof StationBlock)) {
            return true;
        }
        this.world.setBlockState(this.pos, state.withProperty(StationBlock.ASSEMBLING, true), 3);
        this.refreshBlockState();
        this.assemblyDirection = null;
        this.refreshAssemblyInfo();
        if (!this.updateStationState(station -> station.assembling = true)) {
            return false;
        }
        this.refreshTrainsHeadingHere();
        return true;
    }

    public boolean exitAssemblyMode() {
        if (!this.isAssembling()) {
            return false;
        }
        this.assemblyLength = 0;
        IBlockState state = this.getBlockState();
        this.world.setBlockState(this.pos, state.withProperty(StationBlock.ASSEMBLING, false), 3);
        this.refreshBlockState();
        return this.updateStationState(station -> station.assembling = false);
    }

    public boolean tryDisassembleTrain(@Nullable EntityPlayer sender) {
        GlobalStation station = this.getStation();
        if (station == null) {
            return false;
        }
        Train train = station.getPresentTrain();
        if (train == null) {
            return false;
        }
        EnumFacing direction = this.getAssemblyDirection();
        if (direction == null) {
            return false;
        }
        if (!train.disassemble(direction, this.edgePoint.getGlobalPosition().up())) {
            return false;
        }
        this.disassembledIdentity = new NBTTagCompound();
        this.disassembledIdentity.setString("Name", train.name);
        this.disassembledIdentity.setString("IconType", train.iconType.toString());
        this.disassembledIdentity.setInteger("MapColorIndex", train.mapColorIndex);
        this.markDirty();
        this.dropSchedule(sender, train);
        return true;
    }

    private void dropSchedule(@Nullable EntityPlayer sender, Train train) {
        Schedule schedule = train.runtime.returnSchedule();
        if (schedule == null) {
            return;
        }
        ItemStack stack = new ItemStack(AllItems.SCHEDULE.get());
        ScheduleItem.setSchedule(stack, schedule);

        if (sender != null && sender.getHeldItemMainhand().isEmpty()) {
            if (!sender.inventory.addItemStackToInventory(stack)) {
                sender.dropItem(stack, false);
            }
            return;
        }

        EntityItem item = new EntityItem(this.world, this.pos.getX() + 0.5D,
            this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D, stack);
        item.motionX = 0;
        item.motionY = 0;
        item.motionZ = 0;
        this.world.spawnEntity(item);
    }

    /**
     * Turns the station round. The point on the graph faces the old way, so it goes and the next
     * tick makes a new one. A parked train could not be set down on the other side, so it refuses.
     */
    public boolean flip() {
        GlobalStation station = this.getStation();
        if (station != null) {
            if (station.getPresentTrain() != null) {
                return false;
            }
            station.blockEntityRemoved(this.pos, true);
            station.invalidate(this.world);
        }
        this.edgePoint.flipDirection();
        this.assemblyDirection = null;
        return true;
    }

    public boolean updateName(String name) {
        if (!this.updateStationState(station -> station.name = name)) {
            return false;
        }
        this.notifyUpdate();
        return true;
    }

    private boolean updateStationState(Consumer<GlobalStation> update) {
        GlobalStation station = this.getStation();
        if (station == null) {
            return false;
        }
        update.accept(station);
        GlobalRailwayManager.get().markTracksDirty();
        return true;
    }

    /** Which way a train assembled here faces, taken from the track and the station's own side. */
    public @Nullable EnumFacing getAssemblyDirection() {
        if (this.assemblyDirection != null) {
            return this.assemblyDirection;
        }
        return this.assemblyDirection = this.edgePoint.getTrackDirection();
    }

    /**
     * Walks the track away from the station, noting how far it runs and where the bogeys standing
     * on it are. Everything the assembly needs comes out of this.
     */
    public void refreshAssemblyInfo() {
        if (!this.edgePoint.hasValidTrack()) {
            return;
        }
        if (this.world.isRemote) {
            // The client has no graph to ask, and is not told when the station is flipped.
            this.assemblyDirection = null;
        } else {
            GlobalStation station = this.getStation();
            if (station == null || station.getPresentTrain() != null) {
                return;
            }
        }
        EnumFacing direction = this.getAssemblyDirection();
        if (direction == null) {
            return;
        }

        BlockPos target = this.edgePoint.getGlobalPosition();
        IBlockState trackState = this.edgePoint.getTrackBlockState();
        ITrackBlock track = this.edgePoint.getTrack();
        BlockPos bogeyOffset =
            new BlockPos(track.getUpNormal(this.world, target, trackState));

        Arrays.fill(this.bogeyLocations, -1);
        Arrays.fill(this.bogeyTypes, null);
        int bogeyIndex = 0;

        BlockPos current = target.offset(direction);
        int maxLength = TrainsConfig.MAX_ASSEMBLY_LENGTH;

        for (int i = 0; i < maxLength; i++) {
            if (i == maxLength - 1) {
                this.assemblyLength = i;
                break;
            }
            if (!track.trackEquals(trackState, this.world.getBlockState(current))) {
                this.assemblyLength = Math.max(0, i - 1);
                break;
            }

            IBlockState above = this.world.getBlockState(bogeyOffset.add(current));
            if (bogeyIndex < this.bogeyLocations.length) {
                IBlockState found = above;
                boolean upsideDown = !(above.getBlock() instanceof AbstractBogeyBlock bogey
                    && !bogey.isUpsideDown(above));
                if (upsideDown) {
                    found = this.world.getBlockState(current.subtract(bogeyOffset));
                }
                if (found.getBlock() instanceof AbstractBogeyBlock bogey
                    && bogey.isUpsideDown(found) == upsideDown) {
                    this.bogeyTypes[bogeyIndex] = bogey;
                    this.bogeyLocations[bogeyIndex] = i;
                    this.upsideDownBogeys[bogeyIndex] = upsideDown;
                    bogeyIndex++;
                }
            }

            current = current.offset(direction);
        }

        this.bogeyCount = bogeyIndex;
    }

    /** Whether {@code track} is part of the run this station is assembling on. */
    public boolean coversAssemblyTrack(BlockPos track) {
        return this.assemblyOffset(track) >= 0;
    }

    private int assemblyOffset(BlockPos track) {
        EnumFacing direction = this.getAssemblyDirection();
        if (!this.isAssembling() || direction == null || !this.edgePoint.hasValidTrack()) {
            return -1;
        }
        BlockPos start = this.edgePoint.getGlobalPosition();
        for (int i = 0; i <= this.assemblyLength; i++) {
            if (track.equals(start.offset(direction, i + 1))) {
                return i;
            }
        }
        return -1;
    }

    /** Whether another bogey may stand so many blocks along the assembly track. */
    public boolean isValidBogeyOffset(int offset) {
        boolean free = offset == 0 || offset >= 3 && this.bogeyCount > 0;
        for (int i = 0; i < this.bogeyCount; i++) {
            free &= Math.abs(offset - this.bogeyLocations[i]) > 2;
        }
        return free;
    }

    public boolean hasBogeyAt(int offset) {
        for (int i = 0; i < this.bogeyCount; i++) {
            if (this.bogeyLocations[i] == offset) {
                return true;
            }
        }
        return false;
    }

    /**
     * The first bogey goes on the marked block nearest the station, and the rest clear of each
     * other. A click where none may go changes the size of the bogey beside it.
     */
    public boolean allowsBogey(BlockPos track, EntityPlayer player) {
        this.refreshAssemblyInfo();
        int offset = this.assemblyOffset(track);
        if (this.isValidBogeyOffset(offset)) {
            return true;
        }

        BlockPos up = new BlockPos(this.edgePoint.getTrack()
            .getUpNormal(this.world, track, this.world.getBlockState(track)));
        EnumFacing direction = this.getAssemblyDirection();
        for (int i = -1; i <= 1; i++) {
            BlockPos pos = track.offset(direction, i).add(up);
            IBlockState state = this.world.getBlockState(pos);
            if (state.getBlock() instanceof AbstractBogeyBlock bogey) {
                bogey.onWrenched(state, this.world, pos, EnumFacing.UP, player);
                break;
            }
        }
        return false;
    }

    /**
     * Turns what is standing on the track into a train.
     *
     * <p>Each bogey gets two travelling points, half its wheel spacing either side of its centre.
     * The points are made by stepping along the graph half a block at a time from the station, so
     * every one lands on the edge it actually belongs to.
     */
    public void assemble(@Nullable UUID playerId) {
        this.refreshAssemblyInfo();
        this.lastException = null;

        if (!this.edgePoint.hasValidTrack()) {
            return;
        }
        EnumFacing direction = this.getAssemblyDirection();
        if (direction == null) {
            return;
        }
        if (this.bogeyCount == 0) {
            this.exception(PromptLang.translateDirect("train_assembly.no_bogeys"));
            return;
        }
        if (this.bogeyLocations[0] != 0) {
            this.exception(PromptLang.translateDirect("train_assembly.frontmost_bogey_at_station"));
            return;
        }

        BlockPos trackPosition = this.edgePoint.getGlobalPosition();
        IBlockState trackState = this.edgePoint.getTrackBlockState();
        ITrackBlock track = this.edgePoint.getTrack();
        BlockPos bogeyOffset = new BlockPos(track.getUpNormal(this.world, trackPosition, trackState));

        List<Double> pointOffsets = new ArrayList<>();
        int previous = -100;
        for (int i = 0; i < this.bogeyLocations.length; i++) {
            int location = this.bogeyLocations[i];
            if (location == -1) {
                break;
            }
            if (location - previous < 3) {
                this.exception(PromptLang.translateDirect("train_assembly.bogeys_too_close", i, i + 1));
                return;
            }
            double spacing = this.bogeyTypes[i].getWheelPointSpacing();
            pointOffsets.add(location + 0.5D - spacing / 2);
            pointOffsets.add(location + 0.5D + spacing / 2);
            previous = location;
        }

        List<TravellingPoint> points = this.createPoints(trackPosition, trackState, track,
            direction, pointOffsets);
        if (points == null) {
            this.exception(PromptLang.translateDirect("station.no_network_ahead"));
            return;
        }

        // The graph comes from the node the first point landed on. A long straight run only has
        // nodes every sixteen blocks, so the track beside the station is usually not one.
        TrackGraph graph =
            GlobalRailwayManager.get().getGraph(points.get(0).node1.getLocation());
        if (graph == null) {
            this.exception(PromptLang.translateDirect("station.no_network_ahead"));
            return;
        }

        List<CarriageContraption> contraptions = new ArrayList<>();
        List<Carriage> carriages = new ArrayList<>();
        List<Integer> spacing = new ArrayList<>();

        for (int index = 0; index < this.bogeyCount; index++) {
            int pointIndex = index * 2;
            if (index > 0) {
                spacing.add(this.bogeyLocations[index] - this.bogeyLocations[index - 1]);
            }

            CarriageContraption contraption = new CarriageContraption(direction);
            BlockPos bogeyPos = this.bogeyPos(trackPosition, bogeyOffset, direction, index);

            try {
                if (!contraption.assemble(this.world, bogeyPos)) {
                    this.exception(PromptLang.translateDirect("train_assembly.nothing_attached", index + 1));
                    return;
                }
            } catch (AssemblyException exception) {
                this.exception(exception.component);
                return;
            }

            contraption.soundQueue.offset = this.bogeyLocations[index] + 1;

            CarriageBogey firstBogey = new CarriageBogey(this.bogeyTypes[index],
                this.bogeyData(contraption.anchor), points.get(pointIndex),
                points.get(pointIndex + 1));

            CarriageBogey secondBogey = null;
            int bogeySpacing = 0;
            BlockPos secondBogeyPos = contraption.getSecondBogeyPos();

            if (secondBogeyPos != null) {
                if (index == this.bogeyCount - 1 || !secondBogeyPos.equals(
                    this.bogeyPos(trackPosition, bogeyOffset, direction, index + 1))) {
                    this.exception(PromptLang.translateDirect("train_assembly.not_connected_in_order"));
                    return;
                }
                bogeySpacing = this.bogeyLocations[index + 1] - this.bogeyLocations[index];
                secondBogey = new CarriageBogey(this.bogeyTypes[index + 1],
                    this.bogeyData(secondBogeyPos), points.get(pointIndex + 2),
                    points.get(pointIndex + 3));
                index++;
            } else if (!this.bogeyTypes[index].allowsSingleBogeyCarriage()) {
                this.exception(PromptLang.translateDirect("train_assembly.single_bogey_carriage"));
                return;
            }

            contraptions.add(contraption);
            carriages.add(new Carriage(firstBogey, secondBogey, bogeySpacing));
        }

        int controls = 0;
        for (CarriageContraption contraption : contraptions) {
            controls |= contraption.getControls();
        }
        if ((controls & CarriageContraption.FORWARD) == 0) {
            this.exception(PromptLang.translateDirect("train_assembly.no_controls"));
            return;
        }

        for (CarriageContraption contraption : contraptions) {
            contraption.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
            contraption.expandBoundsAroundAxis(EnumFacing.Axis.Y);
        }

        for (int i = 0; i < carriages.size(); i++) {
            carriages.get(i).presentConductors = contraptions.get(i).getBlockConductors();
        }
        Train train = new Train(UUID.randomUUID(), playerId, graph, carriages, spacing,
            (controls & CarriageContraption.BACKWARD) != 0);
        // A train rebuilt here takes the name of the last one taken apart here.
        if (this.disassembledIdentity != null) {
            train.name = this.disassembledIdentity.getString("Name");
            train.iconType =
                new ResourceLocation(this.disassembledIdentity.getString("IconType"));
            train.mapColorIndex = this.disassembledIdentity.getInteger("MapColorIndex");
            this.disassembledIdentity = null;
        }

        for (int i = 0; i < contraptions.size(); i++) {
            carriages.get(i).setContraption(this.world, contraptions.get(i));
            if (contraptions.get(i).containsBlockBreakers()) {
                this.award(AllAdvancements.CONTRAPTION_ACTORS);
            }
        }

        GlobalStation station = this.getStation();
        if (station != null) {
            train.setCurrentStation(station);
            station.reserveFor(train);
        }

        train.collectInitiallyOccupiedSignalBlocks();
        GlobalRailwayManager.get().addTrain(train);
        this.award(AllAdvancements.TRAIN);
        if (contraptions.size() >= 6) {
            this.award(AllAdvancements.LONG_TRAIN);
        }
        this.exitAssemblyMode();
    }

    private BlockPos bogeyPos(BlockPos track, BlockPos up, EnumFacing direction, int index) {
        BlockPos beside = this.upsideDownBogeys[index] ? track.subtract(up) : track.add(up);
        return beside.offset(direction, this.bogeyLocations[index] + 1);
    }

    private NBTTagCompound bogeyData(@Nullable BlockPos pos) {
        if (pos != null
            && this.world.getTileEntity(pos) instanceof AbstractBogeyBlockEntity bogey) {
            NBTTagCompound data = bogey.getBogeyData().copy();
            IBlockState state = this.world.getBlockState(pos);
            if (state.getBlock() instanceof AbstractBogeyBlock block && block.isUpsideDown(state)) {
                data.setBoolean(CarriageBogey.UPSIDE_DOWN_KEY, true);
            }
            return data;
        }
        return new NBTTagCompound();
    }

    /** The node the station's own track piece ends on, in the assembly direction. */
    private @Nullable TrackNodeLocation findStartLocation(BlockPos trackPosition,
                                                          IBlockState trackState,
                                                          ITrackBlock track,
                                                          EnumFacing direction) {
        Vec3d center = new Vec3d(trackPosition.getX() + 0.5D,
            trackPosition.getY() + track.getElevationAtCenter(this.world, trackPosition, trackState),
            trackPosition.getZ() + 0.5D);
        Vec3d targetOffset = new Vec3d(direction.getDirectionVec());

        Collection<DiscoveredLocation> ends = track.getConnected(this.world, trackPosition,
            trackState, this.world.provider.getDimension());
        for (DiscoveredLocation end : ends) {
            Vec3d offset = end.getLocation().subtract(center).normalize();
            if (targetOffset.squareDistanceTo(offset) < 1.0E-6D) {
                return end;
            }
        }
        return null;
    }

    /**
     * Steps along the graph in half-block increments, placing a travelling point every time the
     * walk passes one of the offsets the bogeys asked for.
     */
    private @Nullable List<TravellingPoint> createPoints(BlockPos trackPosition,
                                                         IBlockState trackState, ITrackBlock track,
                                                         EnumFacing direction,
                                                         List<Double> pointOffsets) {
        TrackNodeLocation location =
            this.findStartLocation(trackPosition, trackState, track, direction);
        if (location == null) {
            return null;
        }

        List<TravellingPoint> points = new ArrayList<>();
        Vec3d directionVec = new Vec3d(direction.getDirectionVec());
        TrackGraph graph = null;
        TrackNode secondNode = null;

        for (int step = 0; step < this.assemblyLength * 2 + 40; step++) {
            double walked = step / 2.0D;
            if (points.size() == pointOffsets.size()) {
                break;
            }

            TrackNodeLocation currentLocation = location;
            location = new TrackNodeLocation(
                location.getLocation().add(directionVec.scale(0.5D)))
                .in(location.getDimension());

            if (graph == null) {
                graph = GlobalRailwayManager.get().getGraph(currentLocation);
            }
            if (graph == null) {
                continue;
            }
            TrackNode node = graph.locateNode(currentLocation);
            if (node == null) {
                continue;
            }

            for (int pointIndex = points.size(); pointIndex < pointOffsets.size(); pointIndex++) {
                double offset = pointOffsets.get(pointIndex);
                if (offset > walked) {
                    break;
                }
                double positionOnEdge = walked - offset;
                Map<TrackNode, TrackEdge> connections = graph.getConnectionsFrom(node);

                if (secondNode == null) {
                    for (Map.Entry<TrackNode, TrackEdge> entry : connections.entrySet()) {
                        Vec3d edgeDirection = entry.getValue().getDirection(true).normalize();
                        if (Math.abs(edgeDirection.dotProduct(directionVec) + 1) < 1.0E-4D) {
                            secondNode = entry.getKey();
                        }
                    }
                }
                if (secondNode == null) {
                    return null;
                }

                TrackEdge edge = connections.get(secondNode);
                if (edge == null) {
                    return null;
                }
                points.add(new TravellingPoint(node, secondNode, edge, positionOnEdge));
            }

            secondNode = node;
        }

        return points.size() == pointOffsets.size() ? points : null;
    }

    private void exception(ITextComponent message) {
        this.lastException = message;
        this.notifyUpdate();
    }

    /** Sends every train heading here back through the pathfinder, now that this stop is shut. */
    private void refreshTrainsHeadingHere() {
        GlobalStation station = this.getStation();
        if (station == null) {
            return;
        }
        for (Train train : GlobalRailwayManager.get().getTrains()) {
            if (train.navigation.destination != station) {
                continue;
            }
            DiscoveredPath preferred = train.runtime.paused
                ? null : train.runtime.startCurrentInstruction(this.world);
            train.navigation.startNavigation(preferred != null ? preferred
                : train.navigation.findPathTo(station, Double.MAX_VALUE));
        }
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.trainPresent = tag.getBoolean("TrainPresent");
        this.autoSchedule.deserializeNBT(tag.getCompoundTag("AutoSchedule"));
        this.disassembledIdentity =
            tag.hasKey("PreviousTrain") ? tag.getCompoundTag("PreviousTrain") : null;
        this.lastException = tag.hasKey("Exception")
            ? ITextComponent.Serializer.jsonToComponent(tag.getString("Exception")) : null;
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setBoolean("TrainPresent", this.trainPresent);
        tag.setTag("AutoSchedule", this.autoSchedule.serializeNBT());
        if (this.disassembledIdentity != null) {
            tag.setTag("PreviousTrain", this.disassembledIdentity);
        }
        if (this.lastException != null) {
            tag.setString("Exception", ITextComponent.Serializer.componentToJson(this.lastException));
        }
        return super.write(tag, clientPacket);
    }

    /** A station that is taken out stops being a stop at all. */
    @Override
    public void remove() {
        super.remove();
        GlobalStation station = this.getStation();
        if (station != null && !this.world.isRemote) {
            TrackGraphLocation location = this.edgePoint.determineGraphLocation();
            if (location != null) {
                location.graph.removePoint(EdgePointType.STATION, station.getId());
            }
        }
    }

    /** The marker sits on the track, which may be some way off. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
