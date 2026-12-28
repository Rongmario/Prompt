/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gantry;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlock;
import zone.rong.prompt.content.contraptions.gantry.GantryCarriageBlockEntity;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * The shaft's own half of the gantry. It turns normally, and a carriage hanging off its side reads
 * that rotation as a travel speed instead.
 */
public class GantryShaftBlockEntity extends KineticBlockEntity {

    /** The carriage needs the gearshift's distance limit, so the client is told about it too. */
    @Override
    protected boolean syncSequenceContext() {
        return true;
    }

    public void checkAttachedCarriageBlocks() {
        if (!this.canAssembleOn()) {
            return;
        }
        EnumFacing.Axis axis = this.getBlockState().getValue(GantryShaftBlock.FACING).getAxis();
        for (EnumFacing direction : EnumFacing.VALUES) {
            if (direction.getAxis() == axis) {
                continue;
            }
            BlockPos offset = this.pos.offset(direction);
            IBlockState carriageState = this.world.getBlockState(offset);
            if (!(carriageState.getBlock() instanceof GantryCarriageBlock)
                || carriageState.getValue(GantryCarriageBlock.FACING) != direction) {
                continue;
            }
            if (this.world.getTileEntity(offset) instanceof GantryCarriageBlockEntity carriage) {
                carriage.queueAssembly();
            }
        }
    }

    @Override
    public void onSpeedChanged(float previousSpeed) {
        super.onSpeedChanged(previousSpeed);
        this.checkAttachedCarriageBlocks();
    }

    @Override
    public float propagateRotationTo(KineticBlockEntity target, IBlockState stateFrom,
                                     IBlockState stateTo, BlockPos diff, boolean connectedViaAxes,
                                     boolean connectedViaCogs) {
        float defaultModifier = super.propagateRotationTo(target, stateFrom, stateTo, diff,
            connectedViaAxes, connectedViaCogs);

        if (connectedViaAxes || !stateFrom.getValue(GantryShaftBlock.POWERED)
            || !(stateTo.getBlock() instanceof GantryCarriageBlock)) {
            return defaultModifier;
        }

        EnumFacing direction = EnumFacing.getFacingFromVector(diff.getX(), diff.getY(), diff.getZ());
        if (stateTo.getValue(GantryCarriageBlock.FACING) != direction) {
            return defaultModifier;
        }
        return GantryCarriageBlockEntity.getGantryPinionModifier(
            stateFrom.getValue(GantryShaftBlock.FACING),
            stateTo.getValue(GantryCarriageBlock.FACING));
    }

    @Override
    public boolean isCustomConnection(KineticBlockEntity other, IBlockState state,
                                      IBlockState otherState) {
        if (!(otherState.getBlock() instanceof GantryCarriageBlock)) {
            return false;
        }
        BlockPos diff = other.getPos().subtract(this.pos);
        EnumFacing direction = EnumFacing.getFacingFromVector(diff.getX(), diff.getY(), diff.getZ());
        return otherState.getValue(GantryCarriageBlock.FACING) == direction;
    }

    /**
     * Whether a carriage on this block can start moving. A run only carries one in the direction
     * its ends allow, so a carriage at the far end of a run turning the wrong way stays parked.
     */
    public boolean canAssembleOn() {
        IBlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof GantryShaftBlock) || state.getValue(GantryShaftBlock.POWERED)) {
            return false;
        }
        float speed = this.getPinionMovementSpeed();
        return switch (GantryShaftBlock.partAt(this.world, this.pos, state)) {
            case END -> speed < 0;
            case MIDDLE -> speed != 0;
            case START -> speed > 0;
            case SINGLE -> false;
        };
    }

    public float getPinionMovementSpeed() {
        if (!(this.getBlockState().getBlock() instanceof GantryShaftBlock)) {
            return 0;
        }
        return MathHelper.clamp(convertToLinear(-this.getSpeed()), -0.49F, 0.49F);
    }

    @Override
    protected boolean isNoisy() {
        return false;
    }
}
