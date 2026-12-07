/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import java.io.IOException;

import javax.annotation.Nullable;

import io.netty.buffer.ByteBuf;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IEntityAdditionalSpawnData;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The entity side of a moving structure: a position, a rotation, and the {@link Contraption} whose
 * blocks are drawn around it.
 *
 * <p>Subclasses say how the structure moves. This class owns what every mover shares, which is the
 * mapping between a block's position inside the structure and where it actually is in the world,
 * and the round trip that gets the whole structure to a client.
 *
 * <p>The structure's own blocks are sent once, at spawn, through
 * {@link IEntityAdditionalSpawnData}. Create sends them in its own packet and sends later block
 * changes too; nothing here changes a block mid-flight yet, so one payload at spawn is enough. See
 * {@code docs/divergences.md}.
 */
public abstract class AbstractContraptionEntity extends Entity
    implements IEntityAdditionalSpawnData {

    private static final DataParameter<Boolean> STALLED =
        EntityDataManager.createKey(AbstractContraptionEntity.class, DataSerializers.BOOLEAN);

    protected @Nullable Contraption contraption;

    /** Set once the entity has a contraption and has been placed, which is what rendering waits for. */
    protected boolean initialized;

    /** True on the tick the entity appeared, when there is no previous position to interpolate from. */
    protected boolean prevPosInvalid = true;

    /** Set while disassembling, so removing the entity does not also stop the actors twice. */
    protected boolean skipActorStop;

    protected AbstractContraptionEntity(World world) {
        super(world);
        this.setSize(1.0F, 1.0F);
        this.noClip = true;
        this.isImmuneToFire = true;
    }

    protected abstract void tickContraption();

    /** Turns a vector in the structure's own coordinates by however far the structure has turned. */
    public abstract Vec3d applyRotation(Vec3d localPos, float partialTicks);

    public abstract Vec3d reverseRotation(Vec3d globalPos, float partialTicks);

    public abstract ContraptionRotationState getRotationState();

    /** The transform disassembly puts the blocks back through. */
    protected abstract StructureTransform makeStructureTransform();

    /** Where the structure visually stops when it is stalled, in degrees. */
    protected abstract float getStalledAngle();

    public void setContraption(@Nullable Contraption contraption) {
        this.contraption = contraption;
        if (contraption == null) {
            return;
        }
        contraption.entity = this;
        if (this.contraption.bounds != null) {
            this.setEntityBoundingBox(this.contraption.bounds.offset(this.getAnchorVec()));
        }
    }

    public @Nullable Contraption getContraption() {
        return this.contraption;
    }

    /** Where the structure's own origin sits in the world. */
    public Vec3d getAnchorVec() {
        return this.getPositionVector();
    }

    public Vec3d getPrevAnchorVec() {
        return new Vec3d(this.prevPosX, this.prevPosY, this.prevPosZ);
    }

    /**
     * An extra yaw a rider is turned by on top of the structure's own, which a bearing uses to keep
     * a mounted contraption's passenger facing the same way.
     */
    public float getYawOffset() {
        return 0.0F;
    }

    public Vec3d toGlobalVector(Vec3d localVec, float partialTicks) {
        return this.toGlobalVector(localVec, partialTicks, false);
    }

    /**
     * @param prevAnchor interpolate from last tick's anchor rather than this tick's, which is what
     *                   a renderer wants and a collision check does not
     */
    public Vec3d toGlobalVector(Vec3d localVec, float partialTicks, boolean prevAnchor) {
        Vec3d anchor = prevAnchor ? this.getPrevAnchorVec() : this.getAnchorVec();
        // Rotation is about the anchor block's centre, not its corner.
        Vec3d offset = VecHelper.CENTER_OF_ORIGIN;
        return this.applyRotation(localVec.subtract(offset), partialTicks).add(offset).add(anchor);
    }

    public Vec3d toLocalVector(Vec3d globalVec, float partialTicks) {
        return this.toLocalVector(globalVec, partialTicks, false);
    }

    public Vec3d toLocalVector(Vec3d globalVec, float partialTicks, boolean prevAnchor) {
        Vec3d anchor = prevAnchor ? this.getPrevAnchorVec() : this.getAnchorVec();
        Vec3d offset = VecHelper.CENTER_OF_ORIGIN;
        return this.reverseRotation(globalVec.subtract(anchor).subtract(offset), partialTicks)
            .add(offset);
    }

    @Override
    protected void entityInit() {
        this.dataManager.register(STALLED, false);
    }

    @Override
    public void onUpdate() {
        if (this.contraption == null) {
            this.setDead();
            return;
        }

        this.prevPosInvalid = false;
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;

        if (!this.initialized) {
            this.initialized = true;
            this.contraptionInitialize();
        }

        this.tickContraption();
        super.onUpdate();
    }

    /** Run once, on the first tick the entity has both a world and a contraption. */
    protected void contraptionInitialize() {}

    /**
     * Ticks the blocks inside the structure that do something as it moves: drills, saws, deployers.
     * Filled in with the actors themselves.
     */
    protected void tickActors() {}

    /**
     * The structure has stopped against something it cannot move. Create tells the client over its
     * own channel; nothing here has one, and the data watcher already carries the stalled flag.
     */
    protected void onContraptionStalled() {}

    public boolean isStalled() {
        return this.dataManager.get(STALLED);
    }

    protected void setStalled(boolean stalled) {
        this.dataManager.set(STALLED, stalled);
    }

    /**
     * Puts the structure back into the world and removes the entity.
     */
    public void disassemble() {
        if (this.contraption == null || this.isDead) {
            return;
        }

        StructureTransform transform = this.makeStructureTransform();
        this.skipActorStop = true;
        this.contraption.stop(this.world);
        this.contraption.addBlocksToWorld(this.world, transform);
        this.removePassengers();
        this.setDead();
    }

    public boolean isReadyForRender() {
        return this.initialized;
    }

    public boolean isPrevPosInvalid() {
        return this.prevPosInvalid;
    }

    @Override
    public void setDead() {
        if (!this.world.isRemote && !this.isDead && this.contraption != null && !this.skipActorStop) {
            this.contraption.stop(this.world);
        }
        super.setDead();
    }

    /**
     * Keeps the bounding box around the structure wherever the entity goes, so culling and entity
     * lookups see the whole thing rather than a one block cube.
     */
    @Override
    public void setPosition(double x, double y, double z) {
        if (this.contraption == null || this.contraption.bounds == null) {
            super.setPosition(x, y, z);
            return;
        }
        this.posX = x;
        this.posY = y;
        this.posZ = z;
        this.setEntityBoundingBox(this.contraption.bounds.offset(x, y, z));
    }

    /**
     * The motion a rider inherits and a renderer interpolates from. A mover sets this itself, since
     * it already knows where the structure is going.
     */
    public void setContraptionMotion(Vec3d motion) {
        this.motionX = motion.x;
        this.motionY = motion.y;
        this.motionZ = motion.z;
    }

    public Vec3d getContraptionMotion() {
        return new Vec3d(this.motionX, this.motionY, this.motionZ);
    }

    public void move(double x, double y, double z) {
        this.setPosition(this.posX + x, this.posY + y, this.posZ + z);
    }

    /** A contraption is moved by its mover, never by anything pushing it. */
    @Override
    public void move(MoverType type, double x, double y, double z) {
        if (type == MoverType.SELF) {
            super.move(type, x, y, z);
        }
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    @Override
    public boolean isInWater() {
        // Fluid pushing on a structure this size costs far more than it is worth, and nothing reads
        // the result.
        return false;
    }

    @Override
    protected void doWaterSplashEffect() {}

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
        this.readAdditional(tag, false);
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
        this.writeAdditional(tag, false);
    }

    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        if (tag.isEmpty()) {
            return;
        }
        this.initialized = tag.getBoolean("Initialized");
        this.setContraption(Contraption.fromNBT(this.world, tag.getCompoundTag("Contraption"),
            spawnPacket));
        this.setStalled(tag.getBoolean("Stalled"));
    }

    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        if (this.contraption != null) {
            tag.setTag("Contraption", this.contraption.writeNBT(new NBTTagCompound(), spawnPacket));
        }
        tag.setBoolean("Stalled", this.isStalled());
        tag.setBoolean("Initialized", this.initialized);
    }

    @Override
    public void writeSpawnData(ByteBuf buffer) {
        NBTTagCompound tag = new NBTTagCompound();
        this.writeAdditional(tag, true);
        new PacketBuffer(buffer).writeCompoundTag(tag);
    }

    @Override
    public void readSpawnData(ByteBuf buffer) {
        try {
            this.readAdditional(new PacketBuffer(buffer).readCompoundTag(), true);
        } catch (IOException e) {
            throw new IllegalStateException("Malformed contraption spawn data", e);
        }
    }

    /**
     * How far the structure has turned, as three angles plus a second yaw a rider is turned by.
     *
     * <p>Create builds a rotation matrix from these for collision. That lives in the collision API
     * and arrives with it, so this only carries the angles.
     */
    public static final class ContraptionRotationState {

        public static final ContraptionRotationState NONE = new ContraptionRotationState();

        public float xRotation;
        public float yRotation;
        public float zRotation;
        public float secondYRotation;

        public boolean hasVerticalRotation() {
            return this.xRotation != 0.0F || this.zRotation != 0.0F;
        }

        public float getYawOffset() {
            return this.secondYRotation;
        }
    }

    /** The structure's bounding box in world space, which culling and entity lookups read. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        if (this.contraption == null || this.contraption.bounds == null) {
            return super.getRenderBoundingBox();
        }
        return this.contraption.bounds.offset(this.getAnchorVec());
    }

    /** The anchor block, for a mover that needs to find the block it is attached to. */
    public BlockPos getBlockPosition() {
        return new BlockPos(this.posX, this.posY, this.posZ);
    }

}
