/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import net.minecraft.util.EnumParticleTypes;
import net.minecraft.world.WorldServer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlime;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import zone.rong.prompt.api.contraption.BlockMovementChecks;
import zone.rong.prompt.content.contraptions.bearing.BearingBlock;
import zone.rong.prompt.content.contraptions.chassis.AbstractChassisBlock;
import zone.rong.prompt.content.contraptions.chassis.ChassisBlockEntity;
import zone.rong.prompt.content.contraptions.chassis.StickerBlock;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.mounted.CartAssemblerBlock;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A box in the world saying the blocks inside it move together. It has no model and no collision;
 * the box is the whole entity.
 *
 * <p>An entity rather than block data because glue spans a pair of blocks rather than belonging to
 * either, and because it has to survive one of them being replaced.
 */
public class SuperGlueEntity extends Entity implements IEntityAdditionalSpawnData {

    private static final String FROM_KEY = "From";
    private static final String TO_KEY = "To";
    private static final int NBT_DOUBLE = 6;

    public SuperGlueEntity(World world) {
        super(world);
        this.setSize(0.0F, 0.0F);
        this.noClip = true;
    }

    public SuperGlueEntity(World world, AxisAlignedBB box) {
        this(world);
        this.setEntityBoundingBox(box);
        this.resetPositionToBox();
    }

    /** The box covering both blocks, which is the span one glue entity holds. */
    public static AxisAlignedBB span(BlockPos start, BlockPos end) {
        return new AxisAlignedBB(start, end).expand(1.0D, 1.0D, 1.0D);
    }

    /**
     * Whether the two blocks either side of {@code direction} are already glued together.
     *
     * @param cached a set the search adds each entity it finds to, so a sweep over many faces does
     *               not re-query the world for every one. May be null.
     */
    public static boolean isGlued(World world, BlockPos pos, EnumFacing direction,
                                  @Nullable Set<SuperGlueEntity> cached) {
        BlockPos target = pos.offset(direction);
        if (cached != null) {
            for (SuperGlueEntity glue : cached) {
                if (glue.contains(pos) && glue.contains(target)) {
                    return true;
                }
            }
        }
        for (SuperGlueEntity glue : world.getEntitiesWithinAABB(SuperGlueEntity.class,
            span(pos, target).grow(16.0D))) {
            if (!glue.contains(pos) || !glue.contains(target)) {
                continue;
            }
            if (cached != null) {
                cached.add(glue);
            }
            return true;
        }
        return false;
    }

    /**
     * Every glue box overlapping {@code box}, clipped to it, so a contraption can carry away the
     * part of a span that came with it. A box meeting it at only a face or a single block is
     * dropped, since neither says anything about what moves together.
     */
    public static List<SuperGlueEntity> collectCropped(World world, AxisAlignedBB box) {
        List<SuperGlueEntity> glue = new ArrayList<>();
        for (SuperGlueEntity entity : world.getEntitiesWithinAABB(SuperGlueEntity.class, box)) {
            AxisAlignedBB intersect = box.intersect(entity.getEntityBoundingBox());
            double volume = (intersect.maxX - intersect.minX) * (intersect.maxY - intersect.minY)
                * (intersect.maxZ - intersect.minZ);
            if (volume == 0.0D || volume == 1.0D) {
                continue;
            }
            glue.add(new SuperGlueEntity(world, intersect));
        }
        return glue;
    }

    /**
     * Whether a face can hold glue at all, which is what refuses it on air and on brittle blocks.
     */
    public static boolean isValidFace(World world, BlockPos pos, EnumFacing direction) {
        IBlockState state = world.getBlockState(pos);
        if (BlockMovementChecks.isBlockAttachedTowards(state, world, pos, direction)) {
            return true;
        }
        if (!BlockMovementChecks.isMovementNecessary(state, world, pos)) {
            return false;
        }
        return !BlockMovementChecks.isNotSupportive(world, pos, direction);
    }

    /**
     * Whether a face sticks on its own, with no glue entity needed: the front of a sticker, a
     * sticky piston, a bearing or a gantry carriage, the top of a cart assembler, a slime block, or
     * a chassis face the player has glued.
     */
    public static boolean isSideSticky(World world, BlockPos pos, EnumFacing direction) {
        IBlockState state = world.getBlockState(pos);
        Block block = state.getBlock();

        if (block instanceof StickerBlock) {
            return state.getValue(StickerBlock.FACING) == direction;
        }
        if (MechanicalPistonBlock.isStickyPiston(state) || block instanceof BearingBlock
            || block instanceof GantryCarriageBlock) {
            return state.getValue(DirectionalKineticBlock.FACING) == direction;
        }
        if (block instanceof CartAssemblerBlock) {
            return direction == EnumFacing.UP;
        }
        if (block instanceof BlockSlime) {
            return true;
        }
        if (block instanceof AbstractChassisBlock chassis) {
            return chassis.getGlueableSide(state, direction) != null
                && world.getTileEntity(pos) instanceof ChassisBlockEntity blockEntity
                && blockEntity.isSticky(direction);
        }
        return false;
    }

    /** Slime along the twelve edges of the box. */
    public void spawnParticles() {
        if (!(this.world instanceof WorldServer server)) {
            return;
        }
        AxisAlignedBB box = this.getEntityBoundingBox();
        double[] min = {box.minX, box.minY, box.minZ};
        double[] max = {box.maxX, box.maxY, box.maxZ};
        for (int axis = 0; axis < 3; axis++) {
            for (int corner = 0; corner < 4; corner++) {
                for (double along = min[axis]; along <= max[axis]; along += 0.5) {
                    double[] at = new double[3];
                    at[axis] = along;
                    at[(axis + 1) % 3] = (corner & 1) == 0 ? min[(axis + 1) % 3] : max[(axis + 1) % 3];
                    at[(axis + 2) % 3] = (corner & 2) == 0 ? min[(axis + 2) % 3] : max[(axis + 2) % 3];
                    server.spawnParticle(EnumParticleTypes.SLIME, at[0], at[1], at[2], 1, 0, 0, 0, 0.0);
                }
            }
        }
    }

    public boolean contains(BlockPos pos) {
        return this.getEntityBoundingBox().contains(VecHelper.getCenterOf(pos));
    }

    public void resetPositionToBox() {
        AxisAlignedBB box = this.getEntityBoundingBox();
        this.posX = (box.minX + box.maxX) / 2.0D;
        this.posY = box.minY;
        this.posZ = (box.minZ + box.maxZ) / 2.0D;
    }

    @Override
    protected void entityInit() {}

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        this.prevRotationPitch = this.rotationPitch;
        this.prevRotationYaw = this.rotationYaw;

        // A flat box means the span was cropped down to nothing, so there is nothing left to hold.
        AxisAlignedBB box = this.getEntityBoundingBox();
        if (box.maxX - box.minX == 0.0D) {
            this.setDead();
        }
    }

    @Override
    public void setPosition(double x, double y, double z) {
        AxisAlignedBB box = this.getEntityBoundingBox();
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        // Entity's own constructor calls this before the box exists.
        if (box == null) {
            return;
        }
        double centerX = (box.minX + box.maxX) / 2.0D;
        double centerZ = (box.minZ + box.maxZ) / 2.0D;
        this.setEntityBoundingBox(box.offset(x - centerX, y - box.minY, z - centerZ));
    }

    /** Glue is torn off rather than pushed around, so anything that moves it removes it. */
    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (!this.world.isRemote && !this.isDead && x * x + y * y + z * z > 0.0D) {
            this.setDead();
        }
    }

    @Override
    public void addVelocity(double x, double y, double z) {
        if (!this.world.isRemote && !this.isDead && x * x + y * y + z * z > 0.0D) {
            this.setDead();
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        return false;
    }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    @Override
    public EnumPushReaction getPushReaction() {
        return EnumPushReaction.IGNORE;
    }

    @Override
    public float getEyeHeight() {
        return 0.0F;
    }

    @Override
    public void onStruckByLightning(EntityLightningBolt lightning) {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.setEntityBoundingBox(readBox(tag).offset(this.posX, this.posY, this.posZ));
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        writeBox(tag, this.getEntityBoundingBox().offset(-this.posX, -this.posY, -this.posZ));
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        NBTTagCompound tag = new NBTTagCompound();
        this.writeEntityToNBT(tag);
        new PacketBuffer(buffer).writeCompoundTag(tag);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        try {
            this.readEntityFromNBT(new PacketBuffer(buffer).readCompoundTag());
        } catch (IOException e) {
            throw new IllegalStateException("Malformed super glue spawn data", e);
        }
    }

    /** Stored relative to the entity's position, so moving the entity moves the box with it. */
    public static void writeBox(NBTTagCompound tag, AxisAlignedBB box) {
        tag.setTag(FROM_KEY, writeVec(new Vec3d(box.minX, box.minY, box.minZ)));
        tag.setTag(TO_KEY, writeVec(new Vec3d(box.maxX, box.maxY, box.maxZ)));
    }

    public static AxisAlignedBB readBox(NBTTagCompound tag) {
        return new AxisAlignedBB(readVec(tag.getTagList(FROM_KEY, NBT_DOUBLE)),
            readVec(tag.getTagList(TO_KEY, NBT_DOUBLE)));
    }

    private static NBTTagList writeVec(Vec3d vec) {
        NBTTagList list = new NBTTagList();
        list.appendTag(new NBTTagDouble(vec.x));
        list.appendTag(new NBTTagDouble(vec.y));
        list.appendTag(new NBTTagDouble(vec.z));
        return list;
    }

    private static Vec3d readVec(NBTTagList list) {
        return new Vec3d(list.getDoubleAt(0), list.getDoubleAt(1), list.getDoubleAt(2));
    }
}
