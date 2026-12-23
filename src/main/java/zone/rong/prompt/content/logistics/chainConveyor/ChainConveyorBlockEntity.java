/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.chainConveyor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagLong;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * A chain conveyor wheel: the chains it holds, and the packages riding them.
 *
 * <p>A connection is kept by both ends, as an offset from the wheel that holds it, so a chain
 * survives either end being unloaded and moved.
 */
public class ChainConveyorBlockEntity extends KineticBlockEntity {

    /** Create's own limits on a chain, in blocks. */
    public static final double MAX_LENGTH = 16.0D;

    public static final double MIN_LENGTH = 2.5D;

    /** Chain travel in blocks per tick at one rotation unit, matching the belt's own feel. */
    private static final float BLOCKS_PER_TICK_PER_RPM = 1 / 512.0F;

    private final Set<BlockPos> connections = new HashSet<>();

    private final List<TravellingPackage> packages = new ArrayList<>();

    /** The chains this wheel holds, each as an offset from it. */
    public Set<BlockPos> getConnections() {
        return this.connections;
    }

    public List<TravellingPackage> getPackages() {
        return this.packages;
    }

    public void addConnection(BlockPos offset) {
        if (this.connections.add(offset)) {
            this.detachKinetics();
            this.updateSpeed = true;
            this.markDirty();
            this.sendData();
        }
    }

    public void removeConnection(BlockPos offset) {
        if (!this.connections.contains(offset)) {
            return;
        }

        // The wheels this one turns are found along its chains, so they are cut loose first.
        this.detachKinetics();
        this.connections.remove(offset);
        this.updateSpeed = true;

        for (Iterator<TravellingPackage> iterator = this.packages.iterator(); iterator.hasNext();) {
            TravellingPackage riding = iterator.next();
            if (!riding.to.equals(offset)) {
                continue;
            }
            iterator.remove();
            if (!this.world.isRemote) {
                Block.spawnAsEntity(this.world, this.pos, riding.stack);
            }
        }
        this.markDirty();
        this.sendData();
    }

    /** Puts a package on the chain towards that neighbour. Fails if there is no such chain. */
    public boolean put(BlockPos offset, ItemStack stack) {
        if (!this.connections.contains(offset) || stack.isEmpty()) {
            return false;
        }
        this.packages.add(new TravellingPackage(stack.copy(), offset, 0.0F));
        this.markDirty();
        this.sendData();
        return true;
    }

    /** The chain the wheel would use when nothing picks one, which is the only one on a loop. */
    public @Nullable BlockPos firstConnection() {
        return this.connections.isEmpty() ? null : this.connections.iterator().next();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.packages.isEmpty()) {
            return;
        }

        float speed = this.getSpeed();
        if (speed == 0) {
            return;
        }

        // The chain is a loop, so the way the wheel turns does not change which end a package
        // reaches. Deliveries wait until the walk is over because they may put onto this list.
        List<TravellingPackage> arrived = new ArrayList<>();
        for (TravellingPackage riding : this.packages) {
            riding.progress += (float) (Math.abs(speed) * BLOCKS_PER_TICK_PER_RPM
                / length(riding.to));
            if (riding.progress >= 1.0F) {
                arrived.add(riding);
            }
        }
        if (arrived.isEmpty()) {
            return;
        }

        this.packages.removeAll(arrived);
        if (this.world.isRemote) {
            return;
        }
        for (TravellingPackage riding : arrived) {
            this.deliver(this.pos.add(riding.to), riding.stack, opposite(riding.to));
        }
        this.markDirty();
        this.sendData();
    }

    public static double length(BlockPos offset) {
        return Math.sqrt(offset.getX() * offset.getX() + offset.getY() * offset.getY()
            + offset.getZ() * offset.getZ());
    }

    private static BlockPos opposite(BlockPos offset) {
        return new BlockPos(-offset.getX(), -offset.getY(), -offset.getZ());
    }

    /**
     * A package that has reached a wheel goes into whatever is next to it, or on along another of
     * that wheel's chains, and falls out only when there is nowhere left for it.
     */
    private void deliver(BlockPos wheelPos, ItemStack stack, BlockPos cameFrom) {
        stack = this.insertNextTo(wheelPos, stack);
        if (stack.isEmpty()) {
            return;
        }

        TileEntity entity = this.world.getTileEntity(wheelPos);
        if (entity instanceof ChainConveyorBlockEntity wheel) {
            for (BlockPos offset : wheel.getConnections()) {
                if (!offset.equals(cameFrom) && wheel.put(offset, stack)) {
                    return;
                }
            }
        }

        Vec3d drop = new Vec3d(wheelPos).add(0.5D, -0.25D, 0.5D);
        this.world.spawnEntity(new EntityItem(this.world, drop.x, drop.y, drop.z, stack));
    }

    /** Fills the inventories beside a wheel and returns what did not fit. */
    private ItemStack insertNextTo(BlockPos wheelPos, ItemStack stack) {
        for (EnumFacing side : EnumFacing.values()) {
            TileEntity neighbour = this.world.getTileEntity(wheelPos.offset(side));
            if (neighbour == null || neighbour instanceof ChainConveyorBlockEntity) {
                continue;
            }
            IItemHandler handler = neighbour.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side.getOpposite());
            if (handler == null) {
                continue;
            }
            stack = ItemHandlerHelper.insertItemStacked(handler, stack, false);
            if (stack.isEmpty()) {
                break;
            }
        }
        return stack;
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
        NBTTagList chains = new NBTTagList();
        for (BlockPos offset : this.connections) {
            chains.appendTag(new NBTTagLong(offset.toLong()));
        }
        tag.setTag("Chains", chains);

        NBTTagList riding = new NBTTagList();
        for (TravellingPackage travelling : this.packages) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag("Stack", travelling.stack.writeToNBT(new NBTTagCompound()));
            entry.setLong("To", travelling.to.toLong());
            entry.setFloat("Progress", travelling.progress);
            riding.appendTag(entry);
        }
        tag.setTag("Packages", riding);
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);

        this.connections.clear();
        NBTTagList chains = tag.getTagList("Chains", 4);
        for (int i = 0; i < chains.tagCount(); i++) {
            this.connections.add(BlockPos.fromLong(
                ((NBTTagLong) chains.get(i)).getLong()));
        }

        this.packages.clear();
        NBTTagList riding = tag.getTagList("Packages", 10);
        for (int i = 0; i < riding.tagCount(); i++) {
            NBTTagCompound entry = riding.getCompoundTagAt(i);
            this.packages.add(new TravellingPackage(new ItemStack(entry.getCompoundTag("Stack")),
                BlockPos.fromLong(entry.getLong("To")), entry.getFloat("Progress")));
        }
    }

    /** One package on one chain, told how far along it is. */
    public static final class TravellingPackage {

        public final ItemStack stack;

        public final BlockPos to;

        public float progress;

        TravellingPackage(ItemStack stack, BlockPos to, float progress) {
            this.stack = stack;
            this.to = to;
            this.progress = progress;
        }
    }
}
