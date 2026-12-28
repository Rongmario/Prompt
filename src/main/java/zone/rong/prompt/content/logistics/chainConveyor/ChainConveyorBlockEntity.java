/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import zone.rong.prompt.foundation.utility.ServerSpeedProvider;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.common.util.Constants;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.logistics.box.PackageEntity;
import zone.rong.prompt.content.logistics.box.PackageItem;
import zone.rong.prompt.content.logistics.packagePort.frogport.FrogportBlockEntity;
import zone.rong.prompt.foundation.utility.VecHelper;
import zone.rong.prompt.infrastructure.config.LogisticsConfig;

/**
 * A wheel of the chain conveyor. Packages circle it until their address is served by a frogport
 * on the wheel, or by a chain the routing table points them down.
 */
public class ChainConveyorBlockEntity extends KineticBlockEntity {

    /** Create's own limit on a chain, in blocks. */
    public static final double MIN_LENGTH = 2.5D;

    /** Degrees to either side of the line between two wheels at which its chains leave. */
    private static final float OFF_BRANCH = 35.0F;

    private final Set<BlockPos> connections = new HashSet<>();

    /** Frogports beside the wheel and beside its chains, by their offset from the wheel. */
    public final Map<BlockPos, ConnectedPort> loopPorts = new HashMap<>();

    public final Map<BlockPos, ConnectedPort> travelPorts = new HashMap<>();

    public final ChainConveyorRoutingTable routingTable = new ChainConveyorRoutingTable();

    private final List<ChainConveyorPackage> loopingPackages = new ArrayList<>();

    private final Map<BlockPos, List<ChainConveyorPackage>> travellingPackages = new HashMap<>();

    private Map<BlockPos, ConnectionStats> connectionStats;

    private boolean reversed;

    private boolean checkInvalid = true;

    private BlockPos destroyedChain;

    /** Set when the chains must not drop, since the player already has them. */
    public boolean cancelDrops;

    /** The chains this wheel holds, each as an offset from it. */
    public boolean isReversed() {
        return this.reversed;
    }

    public Set<BlockPos> getConnections() {
        return this.connections;
    }

    public List<ChainConveyorPackage> getLoopingPackages() {
        return this.loopingPackages;
    }

    public Map<BlockPos, List<ChainConveyorPackage>> getTravellingPackages() {
        return this.travellingPackages;
    }

    public int packageCount() {
        int count = this.loopingPackages.size();
        for (List<ChainConveyorPackage> travelling : this.travellingPackages.values()) {
            count += travelling.size();
        }
        return count;
    }

    public boolean canAcceptMorePackages() {
        return this.packageCount() < LogisticsConfig.CHAIN_CONVEYOR_CAPACITY;
    }

    /** The origin asks about the wheel, and an offset about the chain towards that neighbour. */
    public boolean canAcceptPackagesFor(BlockPos connection) {
        if (BlockPos.ORIGIN.equals(connection)) {
            return this.canAcceptMorePackages();
        }
        return this.connections.contains(connection)
            && this.wheelAt(connection) instanceof ChainConveyorBlockEntity other
            && other.canAcceptMorePackages();
    }

    public void addLoopingPackage(ChainConveyorPackage box) {
        this.loopingPackages.add(box);
        this.notifyUpdate();
    }

    public boolean addTravellingPackage(ChainConveyorPackage box, BlockPos connection) {
        if (!this.connections.contains(connection)) {
            return false;
        }
        this.travellingPackages.computeIfAbsent(connection, key -> new ArrayList<>()).add(box);
        this.notifyUpdate();
        return true;
    }

    public boolean addPackage(ChainConveyorPackage box, BlockPos connection) {
        if (BlockPos.ORIGIN.equals(connection)) {
            this.addLoopingPackage(box);
            return true;
        }
        return this.addTravellingPackage(box, connection);
    }

    /** Takes the package nearest a position off the wheel or one of its chains. */
    public ItemStack takePackage(BlockPos connection, float chainPosition) {
        boolean looping = BlockPos.ORIGIN.equals(connection);
        List<ChainConveyorPackage> list =
            looping ? this.loopingPackages : this.travellingPackages.get(connection);
        if (list == null) {
            return ItemStack.EMPTY;
        }

        ChainConveyorPackage best = null;
        float bestDiff = Float.MAX_VALUE;
        for (ChainConveyorPackage box : list) {
            float diff = looping
                ? Math.abs(MathHelper.wrapDegrees(box.chainPosition - chainPosition))
                : Math.abs(box.chainPosition - chainPosition);
            if (diff <= bestDiff) {
                bestDiff = diff;
                best = box;
            }
        }
        if (best == null) {
            return ItemStack.EMPTY;
        }
        list.remove(best);
        this.notifyUpdate();
        return best.item.copy();
    }

    public void addConnection(BlockPos offset) {
        if (this.connections.add(offset)) {
            this.connectionStats = null;
            this.detachKinetics();
            this.updateSpeed = true;
            this.notifyUpdate();
        }
    }

    public void removeConnection(BlockPos offset) {
        if (!this.connections.contains(offset)) {
            return;
        }

        // The wheels this one turns are found along its chains, so they are cut loose first.
        this.detachKinetics();
        this.connections.remove(offset);
        this.connectionStats = null;
        this.updateSpeed = true;

        List<ChainConveyorPackage> travelling = this.travellingPackages.remove(offset);
        if (travelling != null && !this.world.isRemote) {
            travelling.forEach(this::drop);
        }
        this.notifyUpdate();
    }

    /** Breaks a chain's links apart along its length, as items or only for show. */
    public void chainDestroyed(BlockPos offset, boolean spawnDrops, boolean sendEffect) {
        if (sendEffect) {
            this.destroyedChain = offset;
            this.sendData();
        }
        if (!spawnDrops) {
            return;
        }

        int cost = ChainConveyorConnections.cost(offset);
        boolean spread = this.forPointsAlongChain(offset, cost, point -> this.world.spawnEntity(
            new EntityItem(this.world, point.x, point.y, point.z, AllItems.CHAIN.asStack())));
        if (!spread) {
            Block.spawnAsEntity(this.world, this.pos, AllItems.CHAIN.asStack(cost));
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        if (this.world.isRemote) {
            return;
        }
        for (BlockPos offset : this.connections) {
            this.chainDestroyed(offset, !this.cancelDrops, false);
            if (this.wheelAt(offset) instanceof ChainConveyorBlockEntity other) {
                other.removeConnection(BlockPos.ORIGIN.subtract(offset));
            }
        }
        this.loopingPackages.forEach(this::drop);
        this.travellingPackages.values().forEach(list -> list.forEach(this::drop));
        this.loopingPackages.clear();
        this.travellingPackages.clear();
    }

    /** A structure takes a wheel away without breaking it, so the far end looks again. */
    @Override
    public void lazyTick() {
        super.lazyTick();
        if (!this.world.isRemote) {
            this.removeInvalidConnections();
        }
    }

    @Override
    public void tick() {
        super.tick();

        if (this.checkInvalid && !this.world.isRemote) {
            this.checkInvalid = false;
            this.removeInvalidConnections();
        }

        float speed = this.getSpeed() / 360.0F * (this.world.isRemote ? ServerSpeedProvider.get() : 1);
        float distancePerTick = Math.abs(speed);
        float degreesPerTick = speed / ((float) Math.PI * 1.5F) * 360.0F;
        boolean reversedPreviously = this.reversed;

        this.prepareStats();

        if (!this.world.isRemote) {
            this.routingTable.tick();
            if (this.routingTable.shouldAdvertise()) {
                for (BlockPos offset : this.connections) {
                    if (this.wheelAt(offset) instanceof ChainConveyorBlockEntity other) {
                        this.routingTable.advertiseTo(offset, other.routingTable);
                    }
                }
                this.routingTable.changed = false;
                this.routingTable.lastUpdate = 0;
            }
        }

        if (speed != 0) {
            if (reversedPreviously != this.reversed) {
                this.handOverTravelling();
            }
            this.tickTravelling(distancePerTick);
            this.tickLooping(degreesPerTick);
        }

        this.updatePackagePositions();
        if (this.world.isRemote) {
            long time = this.world.getTotalWorldTime();
            this.loopingPackages.forEach(box -> box.tickSwing(time, this.reversed));
            this.travellingPackages.values()
                .forEach(list -> list.forEach(box -> box.tickSwing(time, this.reversed)));
        }
    }

    /** The chains run the other way, so each box now belongs to the wheel it was heading to. */
    private void handOverTravelling() {
        for (Map.Entry<BlockPos, List<ChainConveyorPackage>> entry
            : this.travellingPackages.entrySet()) {
            BlockPos offset = entry.getKey();
            if (!(this.wheelAt(offset) instanceof ChainConveyorBlockEntity other)) {
                continue;
            }
            for (Iterator<ChainConveyorPackage> iterator = entry.getValue().iterator();
                 iterator.hasNext();) {
                ChainConveyorPackage box = iterator.next();
                if (box.justFlipped) {
                    continue;
                }
                box.justFlipped = true;
                box.chainPosition = (float) length(offset) - 22 / 16.0F - box.chainPosition;
                other.addTravellingPackage(box, BlockPos.ORIGIN.subtract(offset));
                iterator.remove();
            }
        }
        this.notifyUpdate();
    }

    private void tickTravelling(float distancePerTick) {
        for (Map.Entry<BlockPos, List<ChainConveyorPackage>> entry
            : this.travellingPackages.entrySet()) {
            BlockPos target = entry.getKey();
            ConnectionStats stats = this.connectionStats.get(target);
            if (stats == null) {
                continue;
            }

            travelling:
            for (Iterator<ChainConveyorPackage> iterator = entry.getValue().iterator();
                 iterator.hasNext();) {
                ChainConveyorPackage box = iterator.next();
                box.justFlipped = false;

                float previous = box.chainPosition;
                box.chainPosition =
                    Math.min(stats.chainLength(), box.chainPosition + distancePerTick);
                if (this.world.isRemote) {
                    continue;
                }
                float ahead =
                    Math.min(stats.chainLength(), box.chainPosition + distancePerTick * 4);

                for (Map.Entry<BlockPos, ConnectedPort> port : this.travelPorts.entrySet()) {
                    float position = port.getValue().chainPosition();
                    if (previous > position || !target.equals(port.getValue().connection())) {
                        continue;
                    }
                    boolean early = box.chainPosition < position;
                    if (early && ahead < position
                        || !PackageItem.matchAddress(box.item, port.getValue().filter())) {
                        continue;
                    }
                    if (early) {
                        this.notifyPortToAnticipate(port.getKey());
                        continue;
                    }
                    if (!this.exportToPort(box, port.getKey())) {
                        continue;
                    }
                    iterator.remove();
                    this.notifyUpdate();
                    continue travelling;
                }

                if (box.chainPosition < stats.chainLength()) {
                    continue;
                }
                if (this.wheelAt(target) instanceof ChainConveyorBlockEntity other) {
                    box.chainPosition = this.arrivalAngle(stats);
                    other.addLoopingPackage(box);
                    iterator.remove();
                    this.notifyUpdate();
                }
            }
        }
    }

    private void tickLooping(float degreesPerTick) {
        looping:
        for (Iterator<ChainConveyorPackage> iterator = this.loopingPackages.iterator();
             iterator.hasNext();) {
            ChainConveyorPackage box = iterator.next();
            box.justFlipped = false;

            float previous = box.chainPosition;
            box.chainPosition = wrapAngle(box.chainPosition + degreesPerTick);
            if (this.world.isRemote) {
                continue;
            }
            float ahead = wrapAngle(box.chainPosition + degreesPerTick * 4);

            for (Map.Entry<BlockPos, ConnectedPort> port : this.loopPorts.entrySet()) {
                float angle = port.getValue().chainPosition();
                boolean early = !this.crossed(box.chainPosition, previous, angle);
                if (early && !this.crossed(ahead, previous, angle)
                    || !PackageItem.matchAddress(box.item, port.getValue().filter())) {
                    continue;
                }
                if (early) {
                    this.notifyPortToAnticipate(port.getKey());
                    continue;
                }
                if (!this.exportToPort(box, port.getKey())) {
                    continue;
                }
                iterator.remove();
                this.notifyUpdate();
                continue looping;
            }

            for (BlockPos connection : this.connections) {
                ConnectionStats stats = this.connectionStats.get(connection);
                if (stats == null
                    || !this.crossed(box.chainPosition, previous, stats.tangentAngle())
                    || !this.routingTable.getExitFor(box.item).equals(connection)) {
                    continue;
                }
                if (this.wheelAt(connection) instanceof ChainConveyorBlockEntity other
                    && other.loopingPackages.size() >= LogisticsConfig.CHAIN_CONVEYOR_CAPACITY) {
                    continue;
                }
                box.chainPosition = 0;
                this.addTravellingPackage(box, connection);
                iterator.remove();
                continue looping;
            }
        }
    }

    public boolean crossed(float position, float previous, float angle) {
        float before = Math.signum(MathHelper.wrapDegrees(previous - angle));
        float after = Math.signum(MathHelper.wrapDegrees(position - angle));
        // The sign flips backwards on the far side of the circle too, which this ignores.
        return this.reversed ? before > after : before < after;
    }

    private boolean exportToPort(ChainConveyorPackage box, BlockPos offset) {
        if (!(this.world.getTileEntity(this.pos.add(offset)) instanceof FrogportBlockEntity port)
            || port.isAnimationInProgress() || port.isBackedUp()) {
            return false;
        }
        port.startAnimation(box.item, false);
        return true;
    }

    private void notifyPortToAnticipate(BlockPos offset) {
        if (this.world.getTileEntity(this.pos.add(offset)) instanceof FrogportBlockEntity port) {
            port.sendAnticipate();
        }
    }

    private void removeInvalidConnections() {
        boolean removed = this.connections.removeIf(offset -> this.world.isBlockLoaded(this.pos.add(offset))
            && !(this.wheelAt(offset) instanceof ChainConveyorBlockEntity other
            && other.connections.contains(BlockPos.ORIGIN.subtract(offset))));
        if (removed) {
            this.connectionStats = null;
            this.notifyUpdate();
        }
    }

    private @Nullable ChainConveyorBlockEntity wheelAt(BlockPos offset) {
        TileEntity entity = this.world.getTileEntity(this.pos.add(offset));
        return entity instanceof ChainConveyorBlockEntity wheel ? wheel : null;
    }

    public void prepareStats() {
        float speed = this.getSpeed();
        if (speed != 0 && this.reversed != speed < 0) {
            this.reversed = speed < 0;
            this.connectionStats = null;
        }
        if (this.connectionStats != null) {
            return;
        }

        this.connectionStats = new HashMap<>();
        int turn = this.reversed ? -1 : 1;
        for (BlockPos connection : this.connections) {
            float direction = (float) Math.toDegrees(
                Math.atan2(connection.getX(), connection.getZ()));
            float angle = wrapAngle(direction - OFF_BRANCH * turn);
            float opposite = wrapAngle(angle + 180 + 2 * OFF_BRANCH * turn);
            Vec3d start = chainEnd(this.pos, angle);
            Vec3d end = chainEnd(this.pos.add(connection), opposite);
            this.connectionStats.put(connection,
                new ConnectionStats(angle, (float) start.distanceTo(end), start, end));
        }
    }

    private static Vec3d chainEnd(BlockPos wheel, float angle) {
        return bottomCenter(wheel)
            .add(VecHelper.rotate(new Vec3d(0, 0, 1.25D), angle, EnumFacing.Axis.Y))
            .add(0, 6 / 16.0D, 0);
    }

    private static Vec3d bottomCenter(BlockPos pos) {
        return new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
    }

    public @Nullable ConnectionStats getStats(BlockPos connection) {
        this.prepareStats();
        return this.connectionStats.get(connection);
    }

    /** Where a box at that position hangs from, on the wheel or on one of its chains. */
    public @Nullable Vec3d getPackagePosition(float chainPosition, BlockPos connection) {
        if (BlockPos.ORIGIN.equals(connection)) {
            return bottomCenter(this.pos).add(VecHelper.rotate(
                new Vec3d(0, 6 / 16.0D, 0.875D), chainPosition, EnumFacing.Axis.Y));
        }
        ConnectionStats stats = this.getStats(connection);
        if (stats == null) {
            return null;
        }
        Vec3d along = stats.end().subtract(stats.start()).normalize();
        return stats.start().add(along.scale(Math.min(stats.chainLength(), chainPosition)));
    }

    private void updatePackagePositions() {
        this.prepareStats();
        this.travellingPackages.forEach((target, list) -> {
            ConnectionStats stats = this.connectionStats.get(target);
            if (stats == null) {
                return;
            }
            Vec3d along = stats.end().subtract(stats.start());
            for (ChainConveyorPackage box : list) {
                box.worldPosition = this.getPackagePosition(box.chainPosition, target);
                box.yaw = MathHelper.wrapDegrees(
                    (float) Math.toDegrees(Math.atan2(along.x, along.z)) - 90);
            }
        });
        for (ChainConveyorPackage box : this.loopingPackages) {
            box.worldPosition = this.getPackagePosition(box.chainPosition, BlockPos.ORIGIN);
            box.yaw = MathHelper.wrapDegrees(box.chainPosition) + (this.reversed ? 180 : 0);
        }
    }

    private void drop(ChainConveyorPackage box) {
        if (box.worldPosition == null) {
            this.updatePackagePositions();
        }
        Vec3d at = box.worldPosition == null ? bottomCenter(this.pos) : box.worldPosition;
        this.world.spawnEntity(
            PackageEntity.fromItemStack(this.world, at.subtract(0, 0.5D, 0), box.item));
    }

    /** Runs a callback along both strands of a chain. */
    private boolean forPointsAlongChain(BlockPos connection, int points, Consumer<Vec3d> callback) {
        ConnectionStats stats = this.getStats(connection);
        if (stats == null) {
            return false;
        }

        Vec3d direction = stats.end().subtract(stats.start());
        Vec3d center = VecHelper.getCenterOf(this.pos);
        Vec3d normal = direction.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d offset = stats.start().subtract(center);
        Vec3d mirrored =
            center.add(offset.add(normal.scale(-2 * normal.dotProduct(offset))));

        for (int strand = 0; strand < 2; strand++) {
            int steps = points / 2 + (strand == 0 ? points % 2 : 0);
            Vec3d start = strand == 0 ? stats.start() : mirrored;
            for (int i = 0; i < steps; i++) {
                callback.accept(start.add(direction.scale((0.5D + i) / steps)));
            }
        }
        return true;
    }

    private void spawnDestroyParticles(BlockPos connection) {
        int chain = Block.getStateId(Blocks.IRON_BARS.getDefaultState());
        this.forPointsAlongChain(connection, (int) Math.round(length(connection) * 8),
            point -> this.world.spawnParticle(EnumParticleTypes.BLOCK_CRACK, point.x, point.y,
                point.z, 0, 0, 0, chain));
    }

    public static double length(BlockPos offset) {
        return Math.sqrt(offset.getX() * offset.getX() + offset.getY() * offset.getY()
            + offset.getZ() * offset.getZ());
    }

    /** Where on the far wheel something arrives after running down this chain. */
    public float arrivalAngle(ConnectionStats stats) {
        return wrapAngle(
            stats.tangentAngle() + 180 + 2 * OFF_BRANCH * (this.reversed ? -1 : 1));
    }

    public static float wrapAngle(float angle) {
        angle %= 360;
        return angle < 0 ? angle + 360 : angle;
    }

    @Override
    public List<BlockPos> addPropagationLocations(IRotate block, IBlockState state,
                                                  List<BlockPos> neighbours) {
        for (BlockPos offset : this.connections) {
            BlockPos wheel = this.pos.add(offset);
            if (this.world.isBlockLoaded(wheel)) {
                neighbours.add(wheel);
            }
        }
        return super.addPropagationLocations(block, state, neighbours);
    }

    /** Two wheels on one chain turn together, one to one. */
    @Override
    public float propagateRotationTo(KineticBlockEntity target, IBlockState stateFrom,
                                     IBlockState stateTo, BlockPos diff, boolean connectedByAxis,
                                     boolean connectedByGears) {
        if (this.connections.contains(diff)) {
            return target instanceof ChainConveyorBlockEntity ? 1 : 0;
        }
        return super.propagateRotationTo(target, stateFrom, stateTo, diff, connectedByAxis,
            connectedByGears);
    }

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(this.connections.isEmpty() ? 3 : 64);
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (clientPacket && this.destroyedChain != null) {
            tag.setLong("DestroyedChain", this.destroyedChain.toLong());
            this.destroyedChain = null;
        }

        NBTTagList chains = new NBTTagList();
        for (BlockPos offset : this.connections) {
            chains.appendTag(new NBTTagLong(offset.toLong()));
        }
        tag.setTag("Chains", chains);

        NBTTagList travelling = new NBTTagList();
        this.travellingPackages.forEach((target, list) -> {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Target", target.toLong());
            entry.setTag("Packages", writePackages(list, clientPacket));
            travelling.appendTag(entry);
        });
        tag.setTag("Travelling", travelling);
        tag.setTag("Looping", writePackages(this.loopingPackages, clientPacket));
        return super.write(tag, clientPacket);
    }

    private static NBTTagList writePackages(List<ChainConveyorPackage> packages,
                                            boolean clientPacket) {
        NBTTagList list = new NBTTagList();
        for (ChainConveyorPackage box : packages) {
            list.appendTag(box.write(clientPacket));
        }
        return list;
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        if (clientPacket && tag.hasKey("DestroyedChain") && this.world != null) {
            this.spawnDestroyParticles(BlockPos.fromLong(tag.getLong("DestroyedChain")));
        }

        this.connections.clear();
        NBTTagList chains = tag.getTagList("Chains", Constants.NBT.TAG_LONG);
        for (int i = 0; i < chains.tagCount(); i++) {
            this.connections.add(BlockPos.fromLong(((NBTTagLong) chains.get(i)).getLong()));
        }

        this.travellingPackages.clear();
        NBTTagList travelling = tag.getTagList("Travelling", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < travelling.tagCount(); i++) {
            NBTTagCompound entry = travelling.getCompoundTagAt(i);
            List<ChainConveyorPackage> list = new ArrayList<>();
            readPackages(entry.getTagList("Packages", Constants.NBT.TAG_COMPOUND), list);
            this.travellingPackages.put(BlockPos.fromLong(entry.getLong("Target")), list);
        }
        this.loopingPackages.clear();
        readPackages(tag.getTagList("Looping", Constants.NBT.TAG_COMPOUND), this.loopingPackages);

        this.connectionStats = null;
        if (this.world != null) {
            this.updatePackagePositions();
        }
    }

    private static void readPackages(NBTTagList tags, List<ChainConveyorPackage> into) {
        for (int i = 0; i < tags.tagCount(); i++) {
            into.add(ChainConveyorPackage.read(tags.getCompoundTagAt(i)));
        }
    }

    public record ConnectionStats(float tangentAngle, float chainLength, Vec3d start, Vec3d end) {}

    /** A frogport by the wheel, or by the chain leaving it by {@code connection}. */
    public record ConnectedPort(float chainPosition, BlockPos connection, String filter) {}
}
