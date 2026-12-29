/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions;

import javax.annotation.Nullable;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import zone.rong.prompt.content.contraptions.bearing.BearingContraption;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A contraption that turns about one axis and slides along it: pistons, pulleys, bearings.
 *
 * <p>The controller block owns the angle and the position. This entity is told both, which is why
 * neither is interpolated from motion and why the server never pushes it around.
 */
public class ControlledContraptionEntity extends AbstractContraptionEntity {

    protected @Nullable BlockPos controllerPos;
    protected @Nullable EnumFacing.Axis rotationAxis;
    protected float prevAngle;
    protected float angle;
    protected float angleDelta;

    public ControlledContraptionEntity(World world) {
        super(world);
    }

    public static ControlledContraptionEntity create(World world, IControlContraption controller,
                                                     Contraption contraption) {
        ControlledContraptionEntity entity = new ControlledContraptionEntity(world);
        entity.controllerPos = controller.getBlockPosition();
        entity.setContraption(contraption);
        return entity;
    }

    public void setAngle(float angle) {
        this.angle = angle;
    }

    public float getAngle(float partialTicks) {
        return partialTicks == 1.0F ? this.angle
            : AngleHelper.angleLerp(partialTicks, this.prevAngle, this.angle);
    }

    public void setRotationAxis(EnumFacing.Axis rotationAxis) {
        this.rotationAxis = rotationAxis;
    }

    public @Nullable EnumFacing.Axis getRotationAxis() {
        return this.rotationAxis;
    }

    /** An actor on a bearing's own axis never changes block, so it goes by a timer instead. */
    @Override
    protected boolean shouldActorTrigger(MovementContext context, MovementBehaviour behaviour,
                                         Vec3d actorPosition, BlockPos gridPosition) {
        if (super.shouldActorTrigger(context, behaviour, actorPosition, gridPosition)) {
            return true;
        }
        if (!(this.contraption instanceof BearingContraption bearing)) {
            return false;
        }
        Vec3d axis = new Vec3d(bearing.getFacing().getDirectionVec());
        if (behaviour.getActiveAreaOffset(context).crossProduct(axis).lengthSquared() != 0.0D
            || new Vec3d(context.localPos).crossProduct(axis).lengthSquared() != 0.0D) {
            return false;
        }
        context.motion = axis.scale(this.angleDelta / 360.0D);
        context.relativeMotion = context.motion;
        int timer = context.data.getInteger("StationaryTimer");
        context.data.setInteger("StationaryTimer", timer > 0 ? timer - 1 : 20);
        return timer <= 0;
    }

    @Override
    protected void tickContraption() {
        this.angleDelta = this.angle - this.prevAngle;
        this.prevAngle = this.angle;
        this.tickActors();

        if (this.controllerPos == null || !this.world.isBlockLoaded(this.controllerPos)) {
            return;
        }
        IControlContraption controller = this.getController();
        if (controller == null) {
            this.setDead();
            return;
        }
        if (!controller.isAttachedTo(this)) {
            controller.attach(this);
            if (this.world.isRemote) {
                this.setPosition(this.posX, this.posY, this.posZ);
            }
        }
    }

    protected @Nullable IControlContraption getController() {
        if (this.controllerPos == null || !this.world.isBlockLoaded(this.controllerPos)) {
            return null;
        }
        TileEntity blockEntity = this.world.getTileEntity(this.controllerPos);
        return blockEntity instanceof IControlContraption controller ? controller : null;
    }

    @Override
    public Vec3d applyRotation(Vec3d localPos, float partialTicks) {
        if (this.rotationAxis == null) {
            return localPos;
        }
        return VecHelper.rotate(localPos, this.getAngle(partialTicks), this.rotationAxis);
    }

    @Override
    public Vec3d reverseRotation(Vec3d globalPos, float partialTicks) {
        if (this.rotationAxis == null) {
            return globalPos;
        }
        return VecHelper.rotate(globalPos, -this.getAngle(partialTicks), this.rotationAxis);
    }

    @Override
    public ContraptionRotationState getRotationState() {
        ContraptionRotationState state = new ContraptionRotationState();
        if (this.rotationAxis == EnumFacing.Axis.X) {
            state.xRotation = this.angle;
        } else if (this.rotationAxis == EnumFacing.Axis.Y) {
            state.yRotation = this.angle;
        } else if (this.rotationAxis == EnumFacing.Axis.Z) {
            state.zRotation = this.angle;
        }
        return state;
    }

    @Override
    protected StructureTransform makeStructureTransform() {
        BlockPos offset = new BlockPos(this.getAnchorVec().add(0.5D, 0.5D, 0.5D));
        return new StructureTransform(offset,
            this.rotationAxis == EnumFacing.Axis.X ? this.angle : 0.0F,
            this.rotationAxis == EnumFacing.Axis.Y ? this.angle : 0.0F,
            this.rotationAxis == EnumFacing.Axis.Z ? this.angle : 0.0F);
    }

    @Override
    protected void onContraptionStalled() {
        IControlContraption controller = this.getController();
        if (controller != null) {
            controller.onStall();
        }
        super.onContraptionStalled();
    }

    @Override
    protected float getStalledAngle() {
        return this.angle;
    }

    @Override
    protected void handleStallInformation(double x, double y, double z, float angle) {
        this.setPosition(x, y, z);
        this.angle = this.prevAngle = angle;
    }

    @Override
    protected void readAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.readAdditional(tag, spawnPacket);
        // Stored relative, because the entity's own position is written first and the controller
        // may be in a different chunk by the time this is read back.
        if (tag.hasKey("ControllerRelative")) {
            this.controllerPos = BlockPos.fromLong(tag.getLong("ControllerRelative"))
                .add(this.getBlockPosition());
        }
        if (tag.hasKey("Axis")) {
            this.rotationAxis = EnumFacing.Axis.values()[tag.getInteger("Axis")];
        }
        this.angle = this.prevAngle = tag.getFloat("Angle");
    }

    @Override
    protected void writeAdditional(NBTTagCompound tag, boolean spawnPacket) {
        super.writeAdditional(tag, spawnPacket);
        if (this.controllerPos != null) {
            tag.setLong("ControllerRelative",
                this.controllerPos.subtract(this.getBlockPosition()).toLong());
        }
        if (this.rotationAxis != null) {
            tag.setInteger("Axis", this.rotationAxis.ordinal());
        }
        tag.setFloat("Angle", this.angle);
    }

    /** The controller tells the client where it is, so vanilla's own interpolation is ignored. */
    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch,
                                             int steps, boolean teleport) {}
}
