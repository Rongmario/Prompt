/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.behaviour;

import java.util.function.UnaryOperator;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.storage.MountedFluidStorage;
import zone.rong.prompt.content.contraptions.storage.MountedStorage;
import zone.rong.prompt.content.logistics.filter.FilterItemStack;

/**
 * One actor's state while its structure moves: where the block is in the world right now, how fast
 * it is going, and whatever the behaviour wants to remember between ticks.
 *
 * <p>{@link #data} is saved with the contraption, so a behaviour's progress survives a reload.
 * {@link #temporaryData} is not, and is for things that cannot be written down, such as a
 * deployer's fake player.
 */
public class MovementContext {

    public final World world;
    public final Contraption contraption;
    public final BlockPos localPos;

    public IBlockState state;
    public @Nullable NBTTagCompound blockEntityData;

    /** Where the actor's active area is in the world, or null before it has moved once. */
    public @Nullable Vec3d position;

    public Vec3d motion = Vec3d.ZERO;

    /** The motion with the structure's own rotation taken back out, so it is in block space. */
    public Vec3d relativeMotion = Vec3d.ZERO;

    public UnaryOperator<Vec3d> rotation = vec -> vec;

    /** Set by a behaviour that needs the whole structure to wait for it, such as a drill mid-block. */
    public boolean stall;

    public boolean disabled;
    public boolean firstMovement = true;

    public NBTTagCompound data = new NBTTagCompound();

    public @Nullable Object temporaryData;

    private @Nullable FilterItemStack filter;

    public MovementContext(World world, StructureBlockInfo info, Contraption contraption) {
        this.world = world;
        this.contraption = contraption;
        this.localPos = info.pos();
        this.state = info.state();
        this.blockEntityData = info.nbt();
    }

    /**
     * Create's animation speed, in the same hundredths-of-an-rpm units a kinetic block entity uses,
     * so an actor's renderer can drive itself off how fast the structure is moving.
     */
    public float getAnimationSpeed() {
        if (this.disabled) {
            return 0;
        }
        if (this.world.isRemote && this.contraption.stalled) {
            return 700;
        }
        double length = -this.motion.length();
        if (Math.abs(length) < 1 / 512.0F) {
            return 0;
        }
        return (((int) (length * 1000 + 100 * Math.signum(length))) / 100) * 100;
    }

    /** What the captured block entity's filter slot holds, which lets everything through when empty. */
    public FilterItemStack getFilterFromBE() {
        if (this.filter == null) {
            this.filter = this.blockEntityData == null ? FilterItemStack.EMPTY
                : FilterItemStack.of(new ItemStack(this.blockEntityData.getCompoundTag("Filter")));
        }
        return this.filter;
    }

    /** The actor's own mounted inventory, for a block that carries one. */
    public @Nullable MountedStorage getItemStorage() {
        return this.contraption.getStorage().getItemsAt(this.localPos);
    }

    public @Nullable MountedFluidStorage getFluidStorage() {
        return this.contraption.getStorage().getFluidsAt(this.localPos);
    }

    public static MovementContext readNBT(World world, StructureBlockInfo info, NBTTagCompound tag,
                                          Contraption contraption) {
        MovementContext context = new MovementContext(world, info, contraption);
        context.motion = readVec(tag.getTagList("Motion", 6));
        context.relativeMotion = readVec(tag.getTagList("RelativeMotion", 6));
        if (tag.hasKey("Position")) {
            context.position = readVec(tag.getTagList("Position", 6));
        }
        context.stall = tag.getBoolean("Stall");
        context.firstMovement = tag.getBoolean("FirstMovement");
        context.data = tag.getCompoundTag("Data");
        return context;
    }

    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        tag.setTag("Motion", writeVec(this.motion));
        tag.setTag("RelativeMotion", writeVec(this.relativeMotion));
        if (this.position != null) {
            tag.setTag("Position", writeVec(this.position));
        }
        tag.setBoolean("Stall", this.stall);
        tag.setBoolean("FirstMovement", this.firstMovement);
        tag.setTag("Data", this.data.copy());
        return tag;
    }

    private static NBTTagList writeVec(Vec3d vec) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagDouble(vec.x));
        list.appendTag(new NBTTagDouble(vec.y));
        list.appendTag(new NBTTagDouble(vec.z));
        return list;
    }

    private static Vec3d readVec(NBTTagList list) {
        if (list.tagCount() < 3) {
            return Vec3d.ZERO;
        }
        return new Vec3d(list.getDoubleAt(0), list.getDoubleAt(1), list.getDoubleAt(2));
    }
}
