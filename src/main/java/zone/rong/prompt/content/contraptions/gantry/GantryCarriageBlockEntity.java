/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.gantry;

import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import java.util.List;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.content.contraptions.IDisplayAssemblyExceptions;
import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.content.contraptions.AssemblyException;
import zone.rong.prompt.content.contraptions.ContraptionCollider;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlock;
import zone.rong.prompt.content.kinetics.gantry.GantryShaftBlockEntity;
import zone.rong.prompt.content.kinetics.transmission.sequencer.SequencerInstructions;

/**
 * The carriage's own block entity. It assembles when its shaft starts turning and plays no part in
 * the travel afterwards, because that belongs to {@link GantryContraptionEntity}.
 */
public class GantryCarriageBlockEntity extends KineticBlockEntity
    implements IDisplayAssemblyExceptions {

    private boolean assembleNextTick;
    private @Nullable AssemblyException lastException;

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        this.registerAwardables(behaviours, AllAdvancements.CONTRAPTION_ACTORS);
    }

    @Override
    public @Nullable AssemblyException getLastAssemblyException() {
        return this.lastException;
    }

    public void queueAssembly() {
        this.assembleNextTick = true;
    }

    public void checkValidGantryShaft() {
        if (this.shouldAssemble()) {
            this.queueAssembly();
        }
    }

    @Override
    public void initialize() {
        super.initialize();
        IBlockState state = this.getBlockState();
        if (state.getBlock() instanceof GantryCarriageBlock carriage
            && !carriage.canSurvive(state, this.world, this.pos)) {
            this.world.destroyBlock(this.pos, true);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.world.isRemote || !this.assembleNextTick) {
            return;
        }
        this.assembleNextTick = false;
        this.tryAssemble();
    }

    private void tryAssemble() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof GantryCarriageBlock)) {
            return;
        }
        if (!(this.world.getTileEntity(this.pos.offset(
            state.getValue(GantryCarriageBlock.FACING).getOpposite()))
            instanceof GantryShaftBlockEntity shaft)) {
            return;
        }
        IBlockState shaftState = shaft.getBlockState();
        if (!GantryShaftBlock.isGantryShaft(shaftState)) {
            return;
        }

        EnumFacing direction = state.getValue(GantryCarriageBlock.FACING);
        EnumFacing shaftOrientation = shaftState.getValue(GantryShaftBlock.FACING);
        EnumFacing movementDirection = shaft.getPinionMovementSpeed() < 0
            ? shaftOrientation.getOpposite() : shaftOrientation;

        GantryContraption contraption = new GantryContraption(direction);
        try {
            this.lastException = null;
            if (!contraption.assemble(this.world, this.pos)) {
                return;
            }
        } catch (AssemblyException e) {
            this.lastException = e;
            this.sendData();
            return;
        }
        this.sendData();

        if (ContraptionCollider.isCollidingWithWorld(this.world, contraption,
            this.pos.offset(movementDirection), movementDirection)) {
            return;
        }

        contraption.removeBlocksFromWorld(this.world, BlockPos.ORIGIN);
        GantryContraptionEntity entity =
            GantryContraptionEntity.create(this.world, contraption, shaftOrientation);
        entity.setPosition(this.pos.getX(), this.pos.getY(), this.pos.getZ());
        this.world.spawnEntity(entity);
        AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(this.world, this.pos);
        if (contraption.containsBlockBreakers()) {
            this.award(AllAdvancements.CONTRAPTION_ACTORS);
        }

        if (shaft.sequenceContext != null
            && shaft.sequenceContext.instruction() == SequencerInstructions.TURN_DISTANCE) {
            entity.limitMovement(
                shaft.sequenceContext.getEffectiveValue(shaft.getTheoreticalSpeed()));
        }
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, IBlockState stateFrom,
                                     IBlockState stateTo, BlockPos diff, boolean connectedViaAxes,
                                     boolean connectedViaCogs) {
        float defaultModifier = super.propagateRotationTo(target, stateFrom, stateTo, diff,
            connectedViaAxes, connectedViaCogs);

        if (connectedViaAxes || !GantryShaftBlock.isGantryShaft(stateTo)
            || !stateTo.getValue(GantryShaftBlock.POWERED)) {
            return defaultModifier;
        }

        EnumFacing direction = EnumFacing.getFacingFromVector(diff.getX(), diff.getY(), diff.getZ());
        if (stateFrom.getValue(GantryCarriageBlock.FACING) != direction.getOpposite()) {
            return defaultModifier;
        }
        return getGantryPinionModifier(stateTo.getValue(GantryShaftBlock.FACING),
            stateFrom.getValue(GantryCarriageBlock.FACING));
    }

    /**
     * Which way round the pinion turns for a given shaft. The shaft's own direction gives the sign,
     * and half the mountings see it mirrored because the pinion meshes from the other side.
     */
    public static float getGantryPinionModifier(EnumFacing shaft, EnumFacing pinionDirection) {
        EnumFacing.Axis shaftAxis = shaft.getAxis();
        float directionModifier = shaft.getAxisDirection().getOffset();

        boolean mirrored = switch (shaftAxis) {
            case Y -> pinionDirection == EnumFacing.NORTH || pinionDirection == EnumFacing.EAST;
            case X -> pinionDirection == EnumFacing.DOWN || pinionDirection == EnumFacing.SOUTH;
            case Z -> pinionDirection == EnumFacing.UP || pinionDirection == EnumFacing.WEST;
        };
        return mirrored ? -directionModifier : directionModifier;
    }

    private boolean shouldAssemble() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof GantryCarriageBlock)) {
            return false;
        }
        BlockPos shaftPos = this.pos.offset(state.getValue(GantryCarriageBlock.FACING).getOpposite());
        IBlockState shaftState = this.world.getBlockState(shaftPos);
        if (!(shaftState.getBlock() instanceof GantryShaftBlock)
            || shaftState.getValue(GantryShaftBlock.POWERED)) {
            return false;
        }
        return this.world.getTileEntity(shaftPos) instanceof GantryShaftBlockEntity shaft
            && shaft.canAssembleOn();
    }

    @Override
    protected NBTTagCompound write(NBTTagCompound tag, boolean clientPacket) {
        if (this.lastException != null) {
            tag.setTag("LastException", this.lastException.serialize());
        }
        return super.write(tag, clientPacket);
    }

    @Override
    protected void read(NBTTagCompound tag, boolean clientPacket) {
        this.lastException = tag.hasKey("LastException")
            ? AssemblyException.deserialize(tag.getCompoundTag("LastException")) : null;
        super.read(tag, clientPacket);
    }
}
