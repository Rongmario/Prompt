/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagDouble;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.bearing.StabilizedContraption;
import zone.rong.prompt.content.contraptions.minecart.MinecartSim;
import zone.rong.prompt.content.contraptions.mounted.CartMovementMode;
import zone.rong.prompt.content.contraptions.mounted.MountedContraption;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A structure that is carried by something else and turns to face wherever that is going: a cart
 * contraption, and the structure a stabilized bearing holds level.
 *
 * <p>Unlike {@link ControlledContraptionEntity}, nothing drives this about one axis. The yaw is
 * chased towards the direction of travel so a cart rounding a corner swings round rather than
 * snapping, and the pitch follows a slope. Create calls that two axes at once.
 *
 * <p>The yaw is stored on top of the orientation the structure was assembled at, which is why
 * {@link #getInitialYaw()} appears in every transform.
 */
public class OrientedContraptionEntity extends AbstractContraptionEntity {

    private static final DataParameter<Integer> INITIAL_ORIENTATION =
        EntityDataManager.createKey(OrientedContraptionEntity.class, DataSerializers.VARINT);

    protected Vec3d motionBeforeStall = Vec3d.ZERO;
    protected boolean forceAngle;
    protected boolean manuallyPlaced;

    public float prevYaw;
    public float yaw;
    public float targetYaw;

    public float prevPitch;
    public float pitch;

    /** A freshly placed cart contraption would otherwise hurt whoever put it down. */
    public int nonDamageTicks = 10;

    public OrientedContraptionEntity(World world) {
        super(world);
    }

    public static OrientedContraptionEntity create(World world, Contraption contraption,
                                                   EnumFacing initialOrientation) {
        OrientedContraptionEntity entity = new OrientedContraptionEntity(world);
        entity.setContraption(contraption);
        entity.setInitialOrientation(initialOrientation);
        entity.startAtInitialYaw();
        return entity;
    }

    public static OrientedContraptionEntity createAtYaw(World world, Contraption contraption,
                                                        EnumFacing initialOrientation,
                                                        float initialYaw) {
        OrientedContraptionEntity entity = create(world, contraption, initialOrientation);
        entity.startAtYaw(initialYaw);
        entity.manuallyPlaced = true;
        return entity;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(INITIAL_ORIENTATION, EnumFacing.UP.getIndex());
    }

    public void setInitialOrientation(EnumFacing facing) {
        this.dataManager.set(INITIAL_ORIENTATION, facing.getIndex());
    }

    public EnumFacing getInitialOrientation() {
        return EnumFacing.byIndex(this.dataManager.get(INITIAL_ORIENTATION));
    }

    /** Vertical means no orientation was ever set, which is how a fresh entity reads. */
    public boolean isInitialOrientationPresent() {
        return this.getInitialOrientation().getAxis().isHorizontal();
    }

    public float getInitialYaw() {
        return (this.isInitialOrientationPresent() ? this.getInitialOrientation() : EnumFacing.SOUTH)
            .getHorizontalAngle();
    }

    @Override
    public float getYawOffset() {
        return this.getInitialYaw();
    }

    public void startAtInitialYaw() {
        this.startAtYaw(this.getInitialYaw());
    }

    public void startAtYaw(float yaw) {
        this.targetYaw = this.yaw = this.prevYaw = yaw;
        this.forceAngle = true;
    }

    public float getViewYaw(float partialTicks) {
        return -(partialTicks == 1.0F ? this.yaw
            : AngleHelper.angleLerp(partialTicks, this.prevYaw, this.yaw));
    }

    public float getViewPitch(float partialTicks) {
        return partialTicks == 1.0F ? this.pitch
            : AngleHelper.angleLerp(partialTicks, this.prevPitch, this.pitch);
    }

    @Override
    public ContraptionRotationState getRotationState() {
        ContraptionRotationState state = new ContraptionRotationState();
        float yawOffset = this.getYawOffset();
        state.zRotation = this.pitch;
        state.yRotation = -this.yaw + yawOffset;

        // Both at once cannot be one Y rotation, so the assembly yaw is kept apart from the
        // travelling yaw and the renderer applies them in order.
        if (this.pitch != 0 && this.yaw != 0) {
            state.secondYRotation = -this.yaw;
            state.yRotation = yawOffset;
        }
        return state;
    }

    @Override
    public Vec3d applyRotation(Vec3d localPos, float partialTicks) {
        localPos = VecHelper.rotate(localPos, this.getInitialYaw(), EnumFacing.Axis.Y);
        localPos = VecHelper.rotate(localPos, this.getViewPitch(partialTicks), EnumFacing.Axis.Z);
        localPos = VecHelper.rotate(localPos, this.getViewYaw(partialTicks), EnumFacing.Axis.Y);
        return localPos;
    }

    @Override
    public Vec3d reverseRotation(Vec3d globalPos, float partialTicks) {
        globalPos = VecHelper.rotate(globalPos, -this.getViewYaw(partialTicks), EnumFacing.Axis.Y);
        globalPos = VecHelper.rotate(globalPos, -this.getViewPitch(partialTicks), EnumFacing.Axis.Z);
        globalPos = VecHelper.rotate(globalPos, -this.getInitialYaw(), EnumFacing.Axis.Y);
        return globalPos;
    }

    /** A cart's own origin is its centre, so the structure sits half a block back along each axis. */
    @Override
    public Vec3d getAnchorVec() {
        return super.getAnchorVec().subtract(0.5D, 0.0D, 0.5D);
    }

    @Override
    public Vec3d getPrevAnchorVec() {
        return super.getPrevAnchorVec().subtract(0.5D, 0.0D, 0.5D);
    }

    @Override
    protected StructureTransform makeStructureTransform() {
        BlockPos offset = new BlockPos(this.getAnchorVec().add(0.5D, 0.5D, 0.5D));
        return new StructureTransform(offset, 0.0F, -this.yaw + this.getInitialYaw(), 0.0F);
    }

    @Override
    protected float getStalledAngle() {
        return this.yaw;
    }

    @Override
    protected void handleStallInformation(double x, double y, double z, float angle) {
        this.yaw = angle;
    }

    /** Dismounting is what takes a cart contraption apart, so the item can be picked back up. */
    @Override
    public void dismountRidingEntity() {
        if (!this.world.isRemote && this.isEntityAlive()) {
            this.disassemble();
        }
        super.dismountRidingEntity();
    }

    @Override
    protected void tickContraption() {
        if (this.nonDamageTicks > 0) {
            this.nonDamageTicks--;
        }

        Entity vehicle = this.getRidingEntity();
        if (vehicle == null) {
            return;
        }

        boolean rotationLock = false;
        boolean pauseWhileRotating = false;
        if (this.contraption instanceof MountedContraption mounted) {
            rotationLock = mounted.rotationMode == CartMovementMode.ROTATION_LOCKED;
            pauseWhileRotating = mounted.rotationMode == CartMovementMode.ROTATE_PAUSED;
        }

        // A stabilized structure stays attached to its bearing rather than to whatever is at the
        // bottom of the stack, because that bearing is what it has to stay level against.
        Entity riding = vehicle;
        while (riding.getRidingEntity() != null
            && !(this.contraption instanceof StabilizedContraption)) {
            riding = riding.getRidingEntity();
        }

        boolean wasStalled = this.isStalled();
        boolean rotating = this.updateOrientation(rotationLock, wasStalled, riding);
        if (!rotating || !pauseWhileRotating) {
            this.tickActors();
        }

        boolean stalled = this.isStalled();
        if (stalled) {
            if (!wasStalled) {
                this.motionBeforeStall = new Vec3d(riding.motionX, riding.motionY, riding.motionZ);
            }
            riding.motionX = 0.0D;
            riding.motionY = 0.0D;
            riding.motionZ = 0.0D;
        }
        if (wasStalled && !stalled) {
            riding.motionX = this.motionBeforeStall.x;
            riding.motionY = this.motionBeforeStall.y;
            riding.motionZ = this.motionBeforeStall.z;
            this.motionBeforeStall = Vec3d.ZERO;
        }
    }

    /**
     * Turns the structure towards where its carrier is going.
     *
     * @return true while the yaw is still catching up, which a cart in
     *         {@link CartMovementMode#ROTATE_PAUSED} uses to hold its actors
     */
    protected boolean updateOrientation(boolean rotationLock, boolean wasStalled, Entity riding) {
        if (this.contraption instanceof StabilizedContraption stabilized) {
            if (!(riding instanceof OrientedContraptionEntity parent)) {
                return false;
            }
            if (stabilized.getFacing().getAxis().isVertical()) {
                return false;
            }
            this.prevYaw = this.yaw;
            this.yaw = MathHelper.wrapDegrees(this.getInitialYaw() - parent.getInitialYaw())
                - parent.getViewYaw(1.0F);
            return false;
        }

        this.prevYaw = this.yaw;
        if (wasStalled) {
            return false;
        }

        Vec3d locationDiff = new Vec3d(riding.posX - riding.prevPosX,
            riding.posY - riding.prevPosY, riding.posZ - riding.prevPosZ);
        Vec3d movement = riding instanceof EntityMinecart
            ? new Vec3d(riding.motionX, riding.motionY, riding.motionZ) : locationDiff;
        Vec3d motion = movement.normalize();

        if (rotationLock) {
            return false;
        }

        // A cart's motion vector wobbles off the rail it is on, so it is projected back onto the
        // rail's own direction before it is read as a heading.
        if (riding instanceof EntityMinecart cart) {
            BlockPos railPos = MinecartSim.getCurrentRailPos(cart);
            IBlockState railState = this.world.getBlockState(railPos);
            if (railState.getBlock() instanceof BlockRailBase rail) {
                motion = VecHelper.project(motion,
                    MinecartSim.getRailVec(rail.getRailDirection(this.world, railPos, railState, cart)));
            }
        }

        if (motion.length() > 0) {
            this.targetYaw = yawFromVector(motion);
            if (this.targetYaw < 0) {
                this.targetYaw += 360;
            }
            if (this.yaw < 0) {
                this.yaw += 360;
            }
        }

        this.prevYaw = this.yaw;
        // A long structure turns more slowly, so a train car does not whip round its own centre.
        float maxApproach = (float) (motion.length() * 12.0F
            / Math.max(1.0F, (this.getEntityBoundingBox().maxX - this.getEntityBoundingBox().minX) / 6.0F));
        float hint = AngleHelper.shortestAngleDiff(this.yaw, yawFromVector(locationDiff));
        float approach = MathHelper.clamp(
            AngleHelper.shortestAngleDiff(this.yaw, this.targetYaw, hint), -maxApproach, maxApproach);
        this.yaw += approach;

        if (Math.abs(AngleHelper.shortestAngleDiff(this.yaw, this.targetYaw)) < 1.0F) {
            this.yaw = this.targetYaw;
            return false;
        }
        return true;
    }

    @Override
    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.readAdditional(tag, spawnPacket);

        if (tag.hasKey("InitialOrientation")) {
            this.setInitialOrientation(EnumFacing.byIndex(tag.getInteger("InitialOrientation")));
        }
        this.yaw = tag.getFloat("Yaw");
        this.pitch = tag.getFloat("Pitch");
        this.manuallyPlaced = tag.getBoolean("Placed");

        if (tag.hasKey("ForceYaw")) {
            this.startAtYaw(tag.getFloat("ForceYaw"));
        }

        NBTTagList cached = tag.getTagList("CachedMotion", 6);
        if (cached.tagCount() >= 3) {
            this.motionBeforeStall =
                new Vec3d(cached.getDoubleAt(0), cached.getDoubleAt(1), cached.getDoubleAt(2));
            if (!this.motionBeforeStall.equals(Vec3d.ZERO)) {
                this.yaw += yawFromVector(this.motionBeforeStall);
                this.targetYaw = this.prevYaw = this.yaw;
            }
            this.motionX = this.motionY = this.motionZ = 0.0D;
        }
    }

    @Override
    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.writeAdditional(tag, spawnPacket);

        NBTTagList cached = new NBTTagList();
        cached.appendTag(new NBTTagDouble(this.motionBeforeStall.x));
        cached.appendTag(new NBTTagDouble(this.motionBeforeStall.y));
        cached.appendTag(new NBTTagDouble(this.motionBeforeStall.z));
        tag.setTag("CachedMotion", cached);

        EnumFacing orientation = this.getInitialOrientation();
        if (orientation.getAxis().isHorizontal()) {
            tag.setInteger("InitialOrientation", orientation.getIndex());
        }
        if (this.forceAngle) {
            tag.setFloat("ForceYaw", this.yaw);
            this.forceAngle = false;
        }

        tag.setBoolean("Placed", this.manuallyPlaced);
        tag.setFloat("Yaw", this.yaw);
        tag.setFloat("Pitch", this.pitch);
    }

    @Override
    public void notifyDataManagerChange(DataParameter<?> key) {
        super.notifyDataManagerChange(key);
        if (INITIAL_ORIENTATION.equals(key) && this.isInitialOrientationPresent()
            && !this.manuallyPlaced) {
            this.startAtInitialYaw();
        }
    }
}
