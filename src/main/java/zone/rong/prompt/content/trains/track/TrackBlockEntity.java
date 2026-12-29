/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.track;

import java.util.Objects;
import net.minecraft.block.Block;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.foundation.blockEntity.SmartBlockEntity;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/** The curves leaving a block of track, keyed by the block at their far end. */
public class TrackBlockEntity extends SmartBlockEntity {

    private final Map<BlockPos, BezierConnection> connections = new HashMap<>();

    boolean cancelDrops;

    /** Degrees the block leans by, or null where it lies flat. */
    @Nullable Double smoothingAngle;

    /** Turns the track at {@code pos} into a curve end if it is not one yet. */
    public static @Nullable TrackBlockEntity getOrCreate(net.minecraft.world.World world,
                                                         BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (!TrackBlock.isTrack(state)) {
            return null;
        }
        if (state.getBlock() != AllBlocks.TRACK_TURN.get()) {
            world.setBlockState(pos, AllBlocks.TRACK_TURN.getDefaultState()
                .withProperty(TrackBlock.SHAPE, state.getValue(TrackBlock.SHAPE)), 3);
        }
        return world.getTileEntity(pos) instanceof TrackBlockEntity track ? track : null;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public double getMaxRenderDistanceSquared() {
        return 192 * 192;
    }

    public @Nullable Double getSmoothingAngle() {
        return this.smoothingAngle;
    }

    public Map<BlockPos, BezierConnection> getConnections() {
        return this.connections;
    }

    public void addConnection(BezierConnection connection) {
        this.connections.put(connection.getKey(), connection);
        this.notifyUpdate();
        this.world.scheduleUpdate(this.pos, this.getBlockType(), 1);
    }

    /** Drops one curve from this end, turning the block back into plain track with the last one. */
    public void removeConnection(BlockPos target) {
        BezierConnection removed = this.connections.remove(target);
        if (this.smoothingAngle != null && !this.connections.isEmpty()) {
            TrackBlockEntityTilt.undoSmoothing(this);
        }
        this.notifyUpdate();

        IBlockState state = this.world.getBlockState(this.pos);
        if (this.connections.isEmpty() && state.getBlock() == AllBlocks.TRACK_TURN.get()) {
            Block plain = removed == null ? AllBlocks.TRACK.get() : removed.material.block().get();
            this.world.setBlockState(this.pos, plain.getDefaultState()
                .withProperty(TrackBlock.SHAPE, state.getValue(TrackBlock.SHAPE)), 3);
        }
    }

    /** Takes one curve out from both ends, leaving the track on either block. */
    public void breakCurve(BlockPos target, boolean drop) {
        BezierConnection connection = this.connections.get(target);
        if (connection == null) {
            return;
        }
        if (drop) {
            this.spawnItems(connection);
        }
        IBlockState state = this.world.getBlockState(this.pos);
        Vec3d origin = new Vec3d(connection.positions.first());
        for (BezierConnection.Segment segment : connection) {
            Vec3d at = segment.position().add(origin);
            ((WorldServer) this.world).spawnParticle(EnumParticleTypes.BLOCK_CRACK, at.x, at.y,
                at.z, 4, 0.5D, 0.1D, 0.5D, 0, Block.getStateId(state));
        }
        if (this.world.getTileEntity(target) instanceof TrackBlockEntity other) {
            other.removeConnection(this.pos);
        }
        this.removeConnection(target);
        TrackPropagator.onCurveRemoved(this.world, connection);
    }

    /** Tells the far end of every curve that this end is gone, dropping the track it took. */
    public void removeInboundConnections() {
        for (BezierConnection connection : new ArrayList<>(this.connections.values())) {
            if (this.world.getTileEntity(connection.getKey()) instanceof TrackBlockEntity other) {
                other.removeConnection(this.pos);
            }
            if (!this.cancelDrops) {
                this.spawnItems(connection);
            }
        }
    }

    /** Makes sure the far end of each curve holds its own copy. */
    public void validateConnections() {
        for (BezierConnection connection : new ArrayList<>(this.connections.values())) {
            TrackBlockEntity other = getOrCreate(this.world, connection.getKey());
            if (other == null) {
                this.removeConnection(connection.getKey());
                continue;
            }
            if (!other.connections.containsKey(this.pos)) {
                other.addConnection(connection.secondary());
                TrackBlockEntityTilt.tryApplySmoothing(other);
            }
        }
    }

    private void spawnItems(BezierConnection connection) {
        if (!this.world.getGameRules().getBoolean("doTileDrops")) {
            return;
        }
        Vec3d origin = new Vec3d(connection.positions.first());
        for (BezierConnection.Segment segment : connection) {
            if (segment.index() % 2 != 0 || segment.index() == connection.getSegmentCount()) {
                continue;
            }
            Vec3d at = segment.position().add(origin);
            this.spawnItem(at, new ItemStack(connection.material.block().get()));
            if (connection.girder) {
                this.spawnItem(at, new ItemStack(AllBlocks.METAL_GIRDER.get(), 2));
            }
        }
    }

    private void spawnItem(Vec3d at, ItemStack stack) {
        EntityItem item = new EntityItem(this.world, at.x, at.y, at.z, stack);
        item.setDefaultPickupDelay();
        this.world.spawnEntity(item);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        Double leant = this.smoothingAngle;
        this.smoothingAngle = tag.hasKey("Smoothing") ? tag.getDouble("Smoothing") : null;
        if (clientPacket && this.world != null && !Objects.equals(leant, this.smoothingAngle)) {
            this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
        }
        this.connections.clear();
        NBTTagList list = tag.getTagList("Connections", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            BezierConnection connection =
                BezierConnection.read(list.getCompoundTagAt(i), this.pos);
            this.connections.put(connection.getKey(), connection);
        }
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.smoothingAngle != null) {
            tag.setDouble("Smoothing", this.smoothingAngle);
        }
        NBTTagList list = new NBTTagList();
        for (BezierConnection connection : this.connections.values()) {
            list.appendTag(connection.write(this.pos));
        }
        tag.setTag("Connections", list);
        return super.write(tag, clientPacket);
    }
}
