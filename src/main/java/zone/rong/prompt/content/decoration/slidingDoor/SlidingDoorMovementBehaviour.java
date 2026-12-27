/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.slidingDoor;

import java.lang.ref.WeakReference;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.Nullable;
import zone.rong.prompt.api.behaviour.MovementBehaviour;
import zone.rong.prompt.backport.animation.LerpedFloat;
import zone.rong.prompt.backport.render.MultiBufferSource;
import zone.rong.prompt.backport.render.PoseStack;
import zone.rong.prompt.client.SlidingDoorRenderer;
import zone.rong.prompt.content.contraptions.Contraption;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.contraptions.StructureBlockInfo;
import zone.rong.prompt.content.contraptions.behaviour.MovementContext;
import zone.rong.prompt.content.contraptions.elevator.ElevatorColumn;
import zone.rong.prompt.content.contraptions.elevator.ElevatorContraption;
import zone.rong.prompt.content.trains.entity.Carriage;
import zone.rong.prompt.content.trains.entity.CarriageContraptionEntity;
import zone.rong.prompt.content.trains.station.GlobalStation;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * Opens a carried door once its train waits at a station or its elevator reaches a floor, along
 * with any door standing beside it in the world.
 */
public class SlidingDoorMovementBehaviour implements MovementBehaviour {

    @Override
    public boolean mustTickWhileDisabled() {
        return true;
    }

    @Override
    public boolean disableBlockEntityRendering() {
        return true;
    }

    @Override
    public void tick(MovementContext context) {
        StructureBlockInfo info = context.contraption.getBlocks().get(context.localPos);
        if (info == null || !(info.state().getBlock() instanceof BlockDoor)
            || info.state().getValue(BlockDoor.HALF) != BlockDoor.EnumDoorHalf.LOWER) {
            return;
        }
        boolean open = info.state().getValue(BlockDoor.OPEN);
        if (!context.world.isRemote) {
            this.tickOpen(context, info, open);
            return;
        }
        LerpedFloat animation = animation(context, open);
        boolean wasSettled = animation.settled();
        animation.chase(open ? 1 : 0, 0.15F, LerpedFloat.Chaser.LINEAR).tickChaser();
        if (!open && !wasSettled && animation.settled() && context.position != null) {
            context.world.playSound(context.position.x, context.position.y, context.position.z,
                SoundEvents.BLOCK_IRON_DOOR_CLOSE, SoundCategory.BLOCKS, 0.125F, 1.0F, false);
        }
    }

    private static LerpedFloat animation(MovementContext context, boolean open) {
        if (!(context.temporaryData instanceof LerpedFloat)) {
            context.temporaryData = LerpedFloat.linear().startWithValue(open ? 1 : 0);
        }
        return (LerpedFloat) context.temporaryData;
    }

    private void tickOpen(MovementContext context, StructureBlockInfo info, boolean open) {
        boolean shouldOpen = this.shouldOpen(context);
        if (context.firstMovement && shouldOpen) {
            return;
        }
        // Only a change of mind moves the door, so one worked by hand stays as it was left.
        boolean changed = !context.data.hasKey("Open") || context.data.getBoolean("Open") != shouldOpen;
        context.data.setBoolean("Open", shouldOpen);
        if (!changed || open == shouldOpen) {
            return;
        }
        context.contraption.entity.setBlock(context.localPos, new StructureBlockInfo(info.pos(),
            info.state().withProperty(BlockDoor.OPEN, shouldOpen), info.nbt()));

        EnumFacing side = doorSide(context, info.state());
        BlockPos beside = new BlockPos(context.position).offset(side);
        IBlockState neighbour = context.world.getBlockState(beside);
        if (neighbour.getBlock() instanceof BlockDoor door
            && neighbour.getActualState(context.world, beside).getValue(BlockDoor.FACING).getAxis() == side.getAxis()) {
            door.toggleDoor(context.world, beside, shouldOpen);
        }
        if (shouldOpen) {
            context.world.playSound(null, new BlockPos(context.position), SoundEvents.BLOCK_IRON_DOOR_OPEN,
                SoundCategory.BLOCKS, 0.125F, 1.0F);
        }
    }

    private boolean shouldOpen(MovementContext context) {
        if (context.disabled || context.position == null) {
            return false;
        }
        Contraption contraption = context.contraption;
        boolean waiting = context.motion.length() < 1 / 128.0D && !contraption.entity.isStalled()
            || contraption instanceof ElevatorContraption elevator && elevator.arrived;
        if (!waiting) {
            context.temporaryData = null;
            return false;
        }
        if (!(context.temporaryData instanceof WeakReference<?> found
            && found.get() instanceof DoorControlBehaviour known && !known.blockEntity.isInvalid())) {
            DoorControlBehaviour controls = findControls(context);
            context.temporaryData = controls == null ? null : new WeakReference<>(controls);
        }
        return context.temporaryData instanceof WeakReference<?> reference
            && reference.get() instanceof DoorControlBehaviour controls
            && controls.mode != DoorControl.NONE
            && (controls.mode == DoorControl.ALL || controls.mode.matches(doorSide(context, context.state)));
    }

    /** The station or floor contact the structure is waiting at. */
    private static @Nullable DoorControlBehaviour findControls(MovementContext context) {
        if (context.contraption instanceof ElevatorContraption elevator) {
            Integer targetY = elevator.getCurrentTargetY(context.world);
            ElevatorColumn column = elevator.getGlobalColumn() == null ? null
                : ElevatorColumn.get(context.world, elevator.getGlobalColumn());
            return targetY == null || column == null ? null
                : BlockEntityBehaviour.get(context.world, column.contactAt(targetY), DoorControlBehaviour.TYPE);
        }
        if (!(context.contraption.entity instanceof CarriageContraptionEntity carriageEntity)) {
            return null;
        }
        Carriage carriage = carriageEntity.getCarriage();
        GlobalStation station = carriage == null || carriage.train == null ? null
            : carriage.train.getCurrentStation();
        if (station == null) {
            return null;
        }
        World world = DimensionManager.getWorld(station.getBlockEntityDimension());
        BlockPos pos = station.getBlockEntityPos();
        return world == null || !world.isBlockLoaded(pos) ? null
            : BlockEntityBehaviour.get(world, pos, DoorControlBehaviour.TYPE);
    }

    /** The side of the structure a door is on, as it now faces in the world. */
    private static EnumFacing doorSide(MovementContext context, IBlockState state) {
        EnumFacing facing = state.getValue(BlockDoor.FACING);
        AxisAlignedBB bounds = context.contraption.bounds;
        Vec3d out = VecHelper.getCenterOf(context.localPos)
            .add(new Vec3d(facing.getDirectionVec()).scale(-0.45D))
            .subtract(bounds.getCenter());
        double along = facing.getAxis() == EnumFacing.Axis.X ? out.x : out.z;
        EnumFacing side = EnumFacing.getFacingFromAxis(along < 0
            ? EnumFacing.AxisDirection.NEGATIVE : EnumFacing.AxisDirection.POSITIVE, facing.getAxis());
        Vec3d turned = context.rotation.apply(new Vec3d(side.getDirectionVec()));
        return EnumFacing.getFacingFromVector((float) turned.x, (float) turned.y, (float) turned.z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInContraption(MovementContext context, ContraptionWorld renderWorld, PoseStack pose,
                                    MultiBufferSource buffer, float partialTick, int packedLight) {
        IBlockState state = renderWorld.getBlockState(context.localPos);
        if (!(state.getBlock() instanceof BlockDoor)
            || state.getValue(BlockDoor.HALF) != BlockDoor.EnumDoorHalf.LOWER) {
            return;
        }
        state = state.getActualState(renderWorld, context.localPos);
        SlidingDoorRenderer.draw(state,
            animation(context, state.getValue(BlockDoor.OPEN)).getValue(partialTick), pose, buffer, packedLight);
    }
}
