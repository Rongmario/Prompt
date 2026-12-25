/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.symmetryWand.mirror;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * One mirror plane, or several. It takes the block a player placed and says where its reflections
 * go.
 */
public abstract class SymmetryMirror {

    public static final String EMPTY = "empty";

    public static final String PLANE = "plane";

    public static final String CROSS_PLANE = "cross_plane";

    public static final String TRIPLE_PLANE = "triple_plane";

    protected Vec3d position;

    protected int orientationIndex;

    public boolean enable = true;

    protected SymmetryMirror(Vec3d position) {
        this.position = position;
    }

    public Vec3d getPosition() {
        return this.position;
    }

    public void setPosition(Vec3d position) {
        this.position = position;
    }

    public int getOrientationIndex() {
        return this.orientationIndex;
    }

    public abstract void setOrientation(int index);

    public abstract String typeName();

    public abstract Map<BlockPos, IBlockState> process(BlockPos position, IBlockState state);

    public void process(Map<BlockPos, IBlockState> blocks) {
        Map<BlockPos, IBlockState> result = new HashMap<>();
        for (Map.Entry<BlockPos, IBlockState> entry : blocks.entrySet()) {
            result.putAll(this.process(entry.getKey(), entry.getValue()));
        }
        blocks.putAll(result);
    }

    public void rotate(boolean forward) {
        this.setOrientation(this.orientationIndex + (forward ? 1 : -1));
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("Type", this.typeName());
        tag.setDouble("X", this.position.x);
        tag.setDouble("Y", this.position.y);
        tag.setDouble("Z", this.position.z);
        tag.setInteger("Orientation", this.orientationIndex);
        tag.setBoolean("Enable", this.enable);
        return tag;
    }

    public static SymmetryMirror read(NBTTagCompound tag) {
        Vec3d position = new Vec3d(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
        SymmetryMirror mirror = switch (tag.getString("Type")) {
            case PLANE -> new PlaneMirror(position);
            case CROSS_PLANE -> new CrossPlaneMirror(position);
            case TRIPLE_PLANE -> new TriplePlaneMirror(position);
            default -> new EmptyMirror(position);
        };
        mirror.setOrientation(tag.getInteger("Orientation"));
        mirror.enable = tag.getBoolean("Enable");
        return mirror;
    }

    protected BlockPos difference(BlockPos position) {
        Vec3d diff = this.position.scale(-1.0D)
            .add(position.getX(), position.getY(), position.getZ());
        return new BlockPos((int) diff.x, (int) diff.y, (int) diff.z);
    }

    protected BlockPos flipX(BlockPos position) {
        return new BlockPos(position.getX() - 2 * this.difference(position).getX(),
            position.getY(), position.getZ());
    }

    protected BlockPos flipZ(BlockPos position) {
        return new BlockPos(position.getX(), position.getY(),
            position.getZ() - 2 * this.difference(position).getZ());
    }

    protected BlockPos flipD1(BlockPos position) {
        BlockPos diff = this.difference(position);
        return new BlockPos(position.getX() - diff.getX() + diff.getZ(), position.getY(),
            position.getZ() - diff.getZ() + diff.getX());
    }

    protected BlockPos flipD2(BlockPos position) {
        BlockPos diff = this.difference(position);
        return new BlockPos(position.getX() - diff.getX() - diff.getZ(), position.getY(),
            position.getZ() - diff.getZ() - diff.getX());
    }

    protected IBlockState flipX(IBlockState state) {
        return state.withMirror(Mirror.FRONT_BACK);
    }

    protected IBlockState flipZ(IBlockState state) {
        return state.withMirror(Mirror.LEFT_RIGHT);
    }

    protected IBlockState flipD1(IBlockState state) {
        return state.withRotation(Rotation.COUNTERCLOCKWISE_90).withMirror(Mirror.FRONT_BACK);
    }

    protected IBlockState flipD2(IBlockState state) {
        return state.withRotation(Rotation.COUNTERCLOCKWISE_90).withMirror(Mirror.LEFT_RIGHT);
    }

    /** Turns a block over without a vanilla mirror for it, by flipping the way it faces. */
    protected IBlockState flipY(IBlockState state) {
        for (IProperty<?> property : state.getProperties().keySet()) {
            if (!(property instanceof PropertyDirection direction)) {
                continue;
            }
            EnumFacing facing = state.getValue(direction);
            if (facing == EnumFacing.DOWN) {
                return state.withProperty(direction, EnumFacing.UP);
            }
            if (facing == EnumFacing.UP) {
                return state.withProperty(direction, EnumFacing.DOWN);
            }
        }
        return state;
    }
}
