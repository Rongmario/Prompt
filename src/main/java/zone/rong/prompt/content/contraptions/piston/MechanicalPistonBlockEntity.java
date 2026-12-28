/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.piston;

import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.contraptions.MoverValueBox;
import zone.rong.prompt.content.kinetics.base.IRotate;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.contraptions.ControlledContraptionEntity;
import zone.rong.prompt.content.contraptions.piston.MechanicalPistonBlock.PistonState;

/**
 * The mechanical piston's own half of the actuator: how far it can travel, which way, and the
 * {@link PistonState} the base shows while it is out.
 */
public class MechanicalPistonBlockEntity extends LinearActuatorBlockEntity {

    private int extensionLength;
    private PistonState pistonState = PistonState.RETRACTED;

    public PistonState getPistonState() {
        return this.pistonState;
    }

    /**
     * The state is not in the block's metadata, so changing it has to re-bake the chunk by hand.
     * Create gets that from setting a block state.
     */
    public void setPistonState(PistonState pistonState) {
        if (this.pistonState == pistonState) {
            return;
        }
        this.pistonState = pistonState;
        if (this.world == null) {
            return;
        }
        this.notifyUpdate();
        this.world.markBlockRangeForRenderUpdate(this.pos, this.pos);
    }

    @Override
    protected void assemble() throws AssemblyException {
        if (!(this.getBlockState().getBlock() instanceof MechanicalPistonBlock)) {
            return;
        }

        EnumFacing direction = this.getBlockState().getValue(MechanicalPistonBlock.FACING);
        PistonContraption contraption = new PistonContraption(direction,
            this.getMovementSpeed() < 0);
        if (!contraption.assemble(this.world, this.pos)) {
            return;
        }

        // Already against its own limit, so there is nowhere to travel and nothing to assemble.
        this.extensionLength = contraption.getExtensionLength();
        float resulting = contraption.getInitialExtensionProgress()
            + Math.signum(this.getMovementSpeed()) * 0.5F;
        if (resulting <= 0 || resulting >= this.extensionLength) {
            return;
        }

        BlockPos start =
            BlockPos.ORIGIN.offset(direction, contraption.getInitialExtensionProgress());
        EnumFacing travel = this.getMovementSpeed() < 0 ? direction.getOpposite() : direction;
        if (ContraptionCollider.isCollidingWithWorld(this.world, contraption,
            contraption.anchor.add(start).offset(travel), travel)) {
            return;
        }

        this.running = true;
        this.offset = contraption.getInitialExtensionProgress();
        this.sendData();
        this.clientOffsetDiff = 0;

        contraption.removeBlocksFromWorld(this.world, start);
        this.movedContraption = ControlledContraptionEntity.create(this.world, this, contraption);
        this.resetContraptionToOffset();
        this.forceMove = true;
        this.world.spawnEntity(this.movedContraption);

        AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(this.world, this.pos);
        if (contraption.containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }
    }

    @Override
    public void disassemble() {
        if (!this.running && this.movedContraption == null) {
            return;
        }
        if (!this.removed) {
            this.setPistonState(PistonState.EXTENDED);
        }
        if (this.movedContraption != null) {
            this.resetContraptionToOffset();
            this.movedContraption.disassemble();
            if (this.removed) {
                MechanicalPistonBlock.destroyExtension(this.world, this.pos,
                    ((PistonContraption) this.movedContraption.getContraption()).getOrientation(), true);
            }
            AllSoundEvents.CONTRAPTION_DISASSEMBLE.playOnServer(this.world, this.pos);
        }
        this.running = false;
        this.movedContraption = null;
        this.sendData();
    }

    /** Whatever stopped it may be able to move, so it tries again with that picked up too. */
    @Override
    protected void collided() {
        super.collided();
        if (!this.running && this.getMovementSpeed() > 0) {
            this.assembleNextTick = true;
        }
    }

    /**
     * The sign comes out of the facing. A piston pointing along a negative axis, or along Z at all,
     * travels the other way for a given rotation, which is Create's own correction.
     */
    @Override
    public float getMovementSpeed() {
        float movementSpeed = MathHelper.clamp(convertToLinear(this.getSpeed()), -0.49F, 0.49F);
        EnumFacing facing = this.getBlockState().getValue(MechanicalPistonBlock.FACING);
        int modifier = facing.getAxisDirection().getOffset()
            * (facing.getAxis() == EnumFacing.Axis.Z ? -1 : 1);
        movementSpeed = movementSpeed * -modifier + this.clientOffsetDiff / 2.0F;
        return MathHelper.clamp(movementSpeed, -this.offset,
            this.getExtensionRange() - this.offset);
    }

    @Override
    protected int getExtensionRange() {
        return this.extensionLength;
    }

    @Override
    protected int getInitialOffset() {
        return this.movedContraption == null
            || !(this.movedContraption.getContraption() instanceof PistonContraption contraption)
            ? 0 : contraption.getInitialExtensionProgress();
    }

    @Override
    protected Vec3d toMotionVector(float speed) {
        EnumFacing facing = this.getBlockState().getValue(MechanicalPistonBlock.FACING);
        return new Vec3d(facing.getDirectionVec()).scale(speed);
    }

    /** Reads the facing off the structure, because a base that just broke has no state left. */
    @Override
    protected Vec3d toPosition(float offset) {
        PistonContraption contraption = (PistonContraption) this.movedContraption.getContraption();
        BlockPos anchor = contraption.anchor;
        return new Vec3d(contraption.getOrientation().getDirectionVec()).scale(offset)
            .add(anchor.getX(), anchor.getY(), anchor.getZ());
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        tag.setInteger("ExtensionLength", this.extensionLength);
        tag.setInteger("PistonState", this.pistonState.ordinal());
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.extensionLength = tag.getInteger("ExtensionLength");
        this.pistonState = PistonState.values()[tag.getInteger("PistonState")];
        super.read(tag, clientPacket);
    }

    @Override
    protected ValueBoxTransform getMovementModeSlot() {
        return MoverValueBox.behind(DirectionalAxisKineticBlock.FACING, (state, side) ->
            side.getAxis() != ((IRotate) state.getBlock()).getRotationAxis(state));
    }
}
