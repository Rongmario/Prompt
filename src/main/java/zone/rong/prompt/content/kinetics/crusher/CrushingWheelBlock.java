/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.crusher;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * One half of a crusher. Two wheels turning into each other spawn a controller block between them,
 * which is what actually grinds whatever falls in.
 */
public class CrushingWheelBlock extends RotatedPillarKineticBlock {

    public CrushingWheelBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        return face.getAxis() == state.getValue(AXIS);
    }

    /**
     * Decides whether the gap on one side of this wheel holds a controller, and which way that
     * controller throws its output.
     *
     * <p>A controller exists when another wheel sits two blocks away on the same axis, and it is
     * valid only when the two turn into each other. The throw direction is the cross product of
     * the wheel's axis and the side, signed by which way this wheel turns.
     */
    public void updateControllers(IBlockState state, World world, BlockPos pos, EnumFacing side) {
        if (world == null || side.getAxis() == state.getValue(AXIS)) {
            return;
        }

        BlockPos controllerPos = pos.offset(side);
        BlockPos otherWheelPos = pos.offset(side, 2);

        IBlockState controllerState = world.getBlockState(controllerPos);
        boolean controllerExists = controllerState.getBlock() == AllBlocks.CRUSHING_WHEEL_CONTROLLER.get();
        boolean controllerIsValid = controllerExists
            && controllerState.getValue(CrushingWheelControllerBlock.VALID);
        EnumFacing controllerOldDirection = controllerExists
            ? controllerState.getValue(CrushingWheelControllerBlock.FACING) : null;

        boolean controllerShouldExist = false;
        boolean controllerShouldBeValid = false;
        EnumFacing controllerNewDirection = EnumFacing.DOWN;

        IBlockState otherState = world.getBlockState(otherWheelPos);
        if (otherState.getBlock() == AllBlocks.CRUSHING_WHEEL.get()) {
            controllerShouldExist = otherState.getValue(AXIS) == state.getValue(AXIS);

            CrushingWheelBlockEntity wheel = wheelAt(world, pos);
            CrushingWheelBlockEntity other = wheelAt(world, otherWheelPos);
            if (wheel != null && other != null && wheel.getSpeed() != 0 && other.getSpeed() != 0
                && (wheel.getSpeed() > 0) != (other.getSpeed() > 0)) {
                controllerNewDirection = throwDirection(state.getValue(AXIS), side, wheel.getSpeed());
                controllerShouldBeValid = true;
            }
        }

        if (!controllerShouldExist) {
            if (controllerExists) {
                world.setBlockState(controllerPos, Blocks.AIR.getDefaultState(), 3);
            }
            return;
        }

        if (!controllerExists) {
            if (!controllerState.getBlock().isReplaceable(world, controllerPos)) {
                return;
            }
            world.setBlockState(controllerPos, AllBlocks.CRUSHING_WHEEL_CONTROLLER.getDefaultState()
                .withProperty(CrushingWheelControllerBlock.VALID, controllerShouldBeValid)
                .withProperty(CrushingWheelControllerBlock.FACING, controllerNewDirection), 3);
        } else if (controllerIsValid != controllerShouldBeValid
            || controllerOldDirection != controllerNewDirection) {
            world.setBlockState(controllerPos, controllerState
                .withProperty(CrushingWheelControllerBlock.VALID, controllerShouldBeValid)
                .withProperty(CrushingWheelControllerBlock.FACING, controllerNewDirection), 3);
        }

        AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()
            .updateSpeed(world.getBlockState(controllerPos), world, controllerPos);
    }

    private static EnumFacing throwDirection(EnumFacing.Axis wheelAxis, EnumFacing side, float speed) {
        int sign = Math.round(Math.signum(speed)) * side.getAxisDirection().getOffset();
        Vec3d direction = unit(wheelAxis).crossProduct(unit(side.getAxis())).scale(sign);
        return EnumFacing.getFacingFromVector((float) direction.x, (float) direction.y,
            (float) direction.z);
    }

    private static Vec3d unit(EnumFacing.Axis axis) {
        return new Vec3d(axis == EnumFacing.Axis.X ? 1 : 0, axis == EnumFacing.Axis.Y ? 1 : 0,
            axis == EnumFacing.Axis.Z ? 1 : 0);
    }

    private static CrushingWheelBlockEntity wheelAt(World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof CrushingWheelBlockEntity wheel ? wheel : null;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            if (side.getAxis() == state.getValue(AXIS)) {
                continue;
            }
            BlockPos neighbour = pos.offset(side);
            if (world.getBlockState(neighbour).getBlock() == AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()) {
                world.setBlockToAir(neighbour);
            }
        }
        super.breakBlock(world, pos, state);
    }

    /**
     * The rim drags whatever stands on it sideways, which is how an entity is fed into the gap.
     */
    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (entity.posY < pos.getY() + 1.25F || !entity.onGround) {
            return;
        }

        CrushingWheelBlockEntity wheel = wheelAt(world, pos);
        float speed = wheel == null ? 0 : wheel.getSpeed();

        double x = 0;
        double z = 0;
        if (state.getValue(AXIS) == EnumFacing.Axis.X) {
            z = speed / 20.0F;
            x += (pos.getX() + 0.5F - entity.posX) * 0.1F;
        }
        if (state.getValue(AXIS) == EnumFacing.Axis.Z) {
            x = speed / -20.0F;
            z += (pos.getZ() + 0.5F - entity.posZ) * 0.1F;
        }
        entity.motionX += x;
        entity.motionZ += z;
    }

    /**
     * Two wheels only ever touch end to end, on their own axis. Anything else would grind the
     * wheel itself.
     */
    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        if (!super.canPlaceBlockAt(world, pos)) {
            return false;
        }
        for (EnumFacing side : AxisHelper.DIRECTIONS) {
            IBlockState neighbour = world.getBlockState(pos.offset(side));
            if (neighbour.getBlock() == AllBlocks.CRUSHING_WHEEL.get()
                && neighbour.getValue(AXIS) != side.getAxis()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new CrushingWheelBlockEntity();
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return 1.0F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return 1.125F;
    }
}
