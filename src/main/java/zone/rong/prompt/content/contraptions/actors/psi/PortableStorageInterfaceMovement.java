/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors.psi;

import javax.annotation.Nullable;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.PortableStorageInterfaceRenderer;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.trains.entity.CarriageContraption;
import zone.rong.prompt.foundation.utility.VecHelper;

/** The riding half of a pair, which holds its structure in front of the standing half. */
public class PortableStorageInterfaceMovement implements MovementBehaviour {

    private static final String WORKING_POS = "WorkingPos";

    /** A carriage faster than this passes by. */
    private static final double CARRIAGE_SPEED = 1 / 4.0;

    @Override
    public Vec3d getActiveAreaOffset(MovementContext context) {
        return new Vec3d(context.state.getValue(PortableStorageInterfaceBlock.FACING).getDirectionVec())
            .scale(1.85);
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        PortableStorageInterfaceRenderer.renderInContraption(context, pose, buffer, partialTick, packedLight);
    }

    @Override
    public void visitNewPosition(MovementContext context, BlockPos pos) {
        if (!passing(context) && !this.findInterface(context, pos)) {
            context.data.removeTag(WORKING_POS);
        }
    }

    @Override
    public void tick(MovementContext context) {
        if (context.world.isRemote) {
            getAnimation(context).tickChaser();
        }
        if (passing(context)) {
            return;
        }
        if (context.world.isRemote) {
            if (!this.findInterface(context, new BlockPos(context.position))) {
                this.reset(context);
            }
            return;
        }
        if (!context.data.hasKey(WORKING_POS)) {
            if (context.stall) {
                this.cancelStall(context);
            }
            return;
        }

        BlockPos pos = BlockPos.fromLong(context.data.getLong(WORKING_POS));
        Vec3d target = VecHelper.getCenterOf(pos);
        // Stopped at the closest it will come, before the next step carries it away again.
        if (!context.stall && !(context.contraption instanceof CarriageContraption)
            && context.position.distanceTo(target)
                < target.distanceTo(context.position.add(context.motion))) {
            context.stall = true;
        }

        EnumFacing facing = currentFacing(context);
        PortableStorageInterfaceBlockEntity standing =
            facing == null ? null : standingAt(context, pos, facing);
        if (standing == null) {
            this.reset(context);
            return;
        }
        if (standing.connectedEntity == null) {
            standing.startTransferringTo(context.contraption, context.contraption.entity, standing.distance);
        }
        boolean finished = standing.transferTimer <= PortableStorageInterfaceBlockEntity.ANIMATION;
        standing.keepAlive = 2;
        if (context.stall && finished) {
            context.stall = false;
        }
    }

    private static boolean passing(MovementContext context) {
        return context.contraption instanceof CarriageContraption && context.motion.length() > CARRIAGE_SPEED;
    }

    /** Joins up with a standing interface in one of the two blocks ahead. */
    public boolean findInterface(MovementContext context, BlockPos pos) {
        EnumFacing facing = currentFacing(context);
        if (facing == null) {
            return false;
        }
        PortableStorageInterfaceBlockEntity standing = standingAt(context, pos, facing);
        if (standing == null) {
            standing = standingAt(context, pos.offset(facing), facing);
        }
        if (standing == null) {
            return false;
        }

        context.data.setLong(WORKING_POS, standing.getPos().toLong());
        if (!context.world.isRemote) {
            Vec3d gap = VecHelper.project(VecHelper.getCenterOf(standing.getPos()).subtract(context.position),
                new Vec3d(facing.getDirectionVec()));
            standing.startTransferringTo(context.contraption, context.contraption.entity,
                (float) (gap.length() + 1.85 - 1));
        } else if (context.contraption instanceof CarriageContraption
            || context.contraption.entity.isStalled() || context.motion.lengthSquared() == 0) {
            getAnimation(context).chase(standing.distance / 2, 0.25, LerpedFloat.Chaser.LINEAR);
        }
        return true;
    }

    @Override
    public void cancelStall(MovementContext context) {
        this.reset(context);
    }

    private void reset(MovementContext context) {
        context.data.removeTag(WORKING_POS);
        context.stall = false;
        getAnimation(context).chase(0, 0.25, LerpedFloat.Chaser.LINEAR);
    }

    /** An unpowered interface of the same kind, facing back at this one. */
    private static @Nullable PortableStorageInterfaceBlockEntity standingAt(MovementContext context,
                                                                            BlockPos pos, EnumFacing facing) {
        IBlockState state = context.world.getBlockState(pos);
        return state.getBlock() == context.state.getBlock()
            && state.getValue(PortableStorageInterfaceBlock.FACING) == facing.getOpposite()
            && context.world.getTileEntity(pos) instanceof PortableStorageInterfaceBlockEntity standing
            && !standing.isPowered() ? standing : null;
    }

    /** Where this interface points now, or null while the structure has it turned between two faces. */
    private static @Nullable EnumFacing currentFacing(MovementContext context) {
        Vec3d direction = context.rotation.apply(
            new Vec3d(context.state.getValue(PortableStorageInterfaceBlock.FACING).getDirectionVec()));
        EnumFacing nearest = EnumFacing.getFacingFromVector((float) direction.x, (float) direction.y,
            (float) direction.z);
        return direction.distanceTo(new Vec3d(nearest.getDirectionVec())) > 0.5 ? null : nearest;
    }

    public static LerpedFloat getAnimation(MovementContext context) {
        if (context.temporaryData instanceof LerpedFloat animation) {
            return animation;
        }
        LerpedFloat animation = LerpedFloat.linear();
        context.temporaryData = animation;
        return animation;
    }
}
