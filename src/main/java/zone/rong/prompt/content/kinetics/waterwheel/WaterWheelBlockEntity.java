/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.waterwheel;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.oredict.OreDictionary;
import zone.rong.prompt.content.kinetics.base.GeneratingKineticBlockEntity;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Reads the water around the wheel's rim and turns it into a speed.
 *
 * <p>Each block next to the rim contributes the sign of how well its flow lines up with the way
 * that point of the rim would travel. A wheel in a straight river scores on all of them and turns;
 * a wheel in still water or in flows that cancel does not.
 */
public class WaterWheelBlockEntity extends GeneratingKineticBlockEntity {

    /** The four blocks around a small wheel's rim, per axis. */
    public static final Map<EnumFacing.Axis, Set<BlockPos>> SMALL_OFFSETS =
        new EnumMap<>(EnumFacing.Axis.class);

    /** The twelve blocks around a large wheel's rim, per axis. */
    public static final Map<EnumFacing.Axis, Set<BlockPos>> LARGE_OFFSETS =
        new EnumMap<>(EnumFacing.Axis.class);

    static {
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            Set<BlockPos> small = new HashSet<>();
            for (EnumFacing direction : EnumFacing.values()) {
                if (direction.getAxis() != axis) {
                    small.add(BlockPos.ORIGIN.offset(direction));
                }
            }
            SMALL_OFFSETS.put(axis, small);

            Set<BlockPos> large = new HashSet<>();
            for (EnumFacing direction : EnumFacing.values()) {
                if (direction.getAxis() == axis) {
                    continue;
                }
                BlockPos central = BlockPos.ORIGIN.offset(direction, 2);
                large.add(central);
                for (EnumFacing sideways : EnumFacing.values()) {
                    if (sideways.getAxis() == axis || sideways.getAxis() == direction.getAxis()) {
                        continue;
                    }
                    large.add(central.offset(sideways));
                }
            }
            LARGE_OFFSETS.put(axis, large);
        }
    }

    public int flowScore;

    /** The planks the wheel is drawn in. */
    public IBlockState material = defaultMaterial();

    public WaterWheelBlockEntity() {
        // Water can change flow direction without telling its neighbours, so the score is also
        // re-read on a slow timer rather than only on a block update.
        this.setLazyTickRate(60);
    }

    private static IBlockState defaultMaterial() {
        return Blocks.PLANKS.getDefaultState().withProperty(BlockPlanks.VARIANT, BlockPlanks.EnumType.SPRUCE);
    }

    /** Rebuilds the wheel in whatever planks the stack holds. */
    public boolean applyMaterialIfValid(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemBlock item) || !isPlanks(stack)) {
            return false;
        }
        IBlockState planks = item.getBlock().getStateFromMeta(item.getMetadata(stack.getMetadata()));
        if (planks == this.material) {
            return false;
        }
        if (!this.world.isRemote) {
            this.material = planks;
            this.notifyUpdate();
            this.world.playEvent(2001, this.pos, Block.getStateId(planks));
        }
        return true;
    }

    private static boolean isPlanks(ItemStack stack) {
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (OreDictionary.getOreName(id).equals("plankWood")) {
                return true;
            }
        }
        return false;
    }

    protected int getSize() {
        return 1;
    }

    protected Set<BlockPos> getOffsetsToCheck() {
        return (this.getSize() == 1 ? SMALL_OFFSETS : LARGE_OFFSETS).get(this.getAxis());
    }

    protected EnumFacing.Axis getAxis() {
        IBlockState state = this.getBlockState();
        return state.getBlock() instanceof IRotate rotate
            ? rotate.getRotationAxis(state) : EnumFacing.Axis.X;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.LAVA_WHEEL, AllAdvancements.WATER_WHEEL);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        this.determineAndApplyFlowScore();
    }

    public void determineAndApplyFlowScore() {
        EnumFacing.Axis axis = this.getAxis();
        // Flow along the wheel's own axis cannot turn it, so it is projected out.
        Vec3d wheelPlane = new Vec3d(
            axis == EnumFacing.Axis.X ? 0 : 1,
            axis == EnumFacing.Axis.Y ? 0 : 1,
            axis == EnumFacing.Axis.Z ? 0 : 1);

        int score = 0;
        boolean lava = false;
        for (BlockPos offset : this.getOffsetsToCheck()) {
            BlockPos target = offset.add(this.pos);
            lava |= this.world.getBlockState(target).getMaterial() == Material.LAVA;
            Vec3d flow = multiply(this.getFlowVectorAtPosition(target), wheelPlane);
            if (flow.lengthSquared() == 0) {
                continue;
            }

            flow = flow.normalize();
            Vec3d normal = new Vec3d(offset.getX(), offset.getY(), offset.getZ()).normalize();
            Vec3d positiveMotion = VecHelper.rotate(normal, 90, axis);
            double dot = flow.dotProduct(positiveMotion);
            if (Math.abs(dot) > 0.5) {
                score += (int) Math.signum(dot);
            }
        }

        this.setFlowScoreAndUpdate(score);
        if (score != 0 && !this.world.isRemote) {
            this.award(lava ? AllAdvancements.LAVA_WHEEL : AllAdvancements.WATER_WHEEL);
        }
    }

    /**
     * {@code modifyAcceleration} is what a fluid block uses to push an entity along, which is the
     * flow vector. Going through it rather than {@code BlockLiquid#getFlow} keeps Forge fluids
     * working and needs no access transformer. The entity argument is unused by both.
     */
    public Vec3d getFlowVectorAtPosition(BlockPos pos) {
        IBlockState state = this.world.getBlockState(pos);
        return state.getBlock().modifyAcceleration(this.world, pos, null, Vec3d.ZERO);
    }

    public void setFlowScoreAndUpdate(int score) {
        if (this.flowScore == score) {
            return;
        }
        this.flowScore = score;
        this.updateGeneratedRotation();
        this.markDirty();
    }

    @Override
    public float getGeneratedSpeed() {
        return MathHelper.clamp(this.flowScore, -1, 1) * 8.0F / this.getSize();
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        this.flowScore = tag.getInteger("FlowScore");
        this.material = tag.hasKey("Material")
            ? NBTUtil.readBlockState(tag.getCompoundTag("Material")) : defaultMaterial();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag = super.write(tag, clientPacket);
        tag.setInteger("FlowScore", this.flowScore);
        tag.setTag("Material", NBTUtil.writeBlockState(new NBTTagCompound(), this.material));
        return tag;
    }

    /**
     * The wheel is drawn well outside its own block, so the renderer has to stay alive when only
     * the rim is on screen.
     */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(this.pos).grow(this.getSize());
    }

    private static Vec3d multiply(Vec3d vector, Vec3d by) {
        return new Vec3d(vector.x * by.x, vector.y * by.y, vector.z * by.z);
    }
}
