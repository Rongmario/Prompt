/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.filter;

import zone.rong.prompt.content.fluids.pipes.SmartFluidPipeBlock;
import zone.rong.prompt.content.redstone.analogLever.AnalogLeverBlock;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.deployer.DeployerBlock;
import zone.rong.prompt.content.kinetics.saw.SawBlock;
import zone.rong.prompt.content.logistics.funnel.AbstractFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.content.logistics.funnel.FunnelBlock;
import zone.rong.prompt.content.logistics.itemHatch.ItemHatchBlock;
import zone.rong.prompt.content.redstone.smartObserver.SmartObserverBlock;
import zone.rong.prompt.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.ValueBoxTransform;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.VecHelper;

/** Where each machine keeps its filter, as Create's slot positioning classes place them. */
public final class FilterSlots {

    private FilterSlots() {}

    private static Vec3d pixels(double x, double y, double z) {
        return new Vec3d(x / 16, y / 16, z / 16);
    }

    private static Vec3d turned(Vec3d offset, EnumFacing side) {
        return VecHelper.rotateCentered(offset, AngleHelper.horizontalAngle(side),
            EnumFacing.Axis.Y);
    }

    /** A sided slot on the four walls only. */
    private static ValueBoxTransform walls(double y, double z) {
        return new ValueBoxTransform.Sided(8, y, z) {
            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                return side.getAxis().isHorizontal();
            }
        };
    }

    public static ValueBoxTransform basin() {
        return walls(12, 16.05);
    }

    public static ValueBoxTransform smartChute() {
        return walls(11, 15.5);
    }

    public static ValueBoxTransform funnel() {
        return new ValueBoxTransform.Sided(8, 8, 8) {
            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
                if (facing == null) {
                    return false;
                }
                if (facing.getAxis().isVertical()) {
                    return side.getAxis().isHorizontal();
                }
                if (state.getBlock() instanceof BeltFunnelBlock
                    && state.getValue(BeltFunnelBlock.SHAPE) == BeltFunnelBlock.Shape.EXTENDED) {
                    return side == EnumFacing.UP;
                }
                return side == facing;
            }

            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
                if (state.getBlock() instanceof BeltFunnelBlock) {
                    return switch (state.getValue(BeltFunnelBlock.SHAPE)) {
                        case EXTENDED -> turned(pixels(8, 15.5, 13), facing);
                        case PULLING, PUSHING -> turned(pixels(8, 12, 8.675), side);
                        default -> turned(pixels(8, 13, 7.5), side);
                    };
                }
                if (facing.getAxis().isVertical()) {
                    return turned(pixels(8, facing == EnumFacing.DOWN ? 14 : 2, 15.5), side);
                }
                return turned(pixels(8, 12.2, 8.55), side);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                EnumFacing facing = AbstractFunnelBlock.getFunnelFacing(state);
                if (facing.getAxis().isVertical()) {
                    super.rotate(state, side, matrix);
                    return;
                }
                if (state.getBlock() instanceof BeltFunnelBlock) {
                    BeltFunnelBlock.Shape shape = state.getValue(BeltFunnelBlock.SHAPE);
                    if (shape != BeltFunnelBlock.Shape.EXTENDED) {
                        super.rotate(state, side, matrix);
                        if (shape == BeltFunnelBlock.Shape.PULLING
                            || shape == BeltFunnelBlock.Shape.PUSHING) {
                            rotateX(matrix, -22.5F);
                        }
                        return;
                    }
                } else if (state.getBlock() instanceof FunnelBlock) {
                    super.rotate(state, side, matrix);
                    rotateX(matrix, -22.5F);
                    return;
                }
                rotateY(matrix, AngleHelper.horizontalAngle(facing));
                rotateX(matrix, 90);
            }
        };
    }

    public static ValueBoxTransform hatch() {
        return new ValueBoxTransform() {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                return turned(pixels(8, 5.15, 9.5), state.getValue(ItemHatchBlock.FACING));
            }

            @Override
            public float getScale() {
                return super.getScale() * 0.965F;
            }

            @Override
            public boolean testHit(IBlockState state, EnumFacing side, Vec3d localHit) {
                return localHit.distanceTo(this.getLocalOffset(state, side).subtract(0, 0.125, 0))
                    < this.getScale() / 2;
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                rotateY(matrix, AngleHelper.horizontalAngle(state.getValue(ItemHatchBlock.FACING)));
                rotateX(matrix, -45);
            }
        };
    }

    public static ValueBoxTransform creativeCrate() {
        return new ValueBoxTransform() {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                return pixels(8, 13.5, 8);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                rotateX(matrix, 90);
            }
        };
    }

    public static ValueBoxTransform saw() {
        return new ValueBoxTransform() {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                if (state.getValue(SawBlock.FACING) != EnumFacing.UP) {
                    return null;
                }
                int offset = state.getValue(SawBlock.FLIPPED) ? -3 : 3;
                return state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
                    ? pixels(8 + offset, 12.5, 8) : pixels(8, 12.5, 8 + offset);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                rotateY(matrix,
                    (state.getValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE)
                        ? 90 : 0) + (state.getValue(SawBlock.FLIPPED) ? 0 : 180));
                rotateX(matrix, 90);
            }
        };
    }

    public static ValueBoxTransform deployer() {
        return new ValueBoxTransform.Sided(8, 8, 15.5) {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                Vec3d behind = new Vec3d(state.getValue(DeployerBlock.FACING).getDirectionVec());
                return super.getLocalOffset(state, side).subtract(behind.scale(2 / 16.0));
            }

            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                return side.getAxis() != state.getValue(DeployerBlock.FACING).getAxis()
                    && side.getAxis()
                        != ((DeployerBlock) state.getBlock()).getRotationAxis(state);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                if (side.getAxis().isVertical()) {
                    rotateY(matrix, 180
                        + AngleHelper.horizontalAngle(state.getValue(DeployerBlock.FACING)));
                }
                super.rotate(state, side, matrix);
            }
        };
    }

    /** The smart observer and the threshold switch. */
    public static ValueBoxTransform detector(boolean slotAtBottom) {
        return new ValueBoxTransform.Sided(8, 8, 15.5) {
            private EnumFacing facing(IBlockState state) {
                return state.getBlock() instanceof SmartObserverBlock
                    ? state.getValue(SmartObserverBlock.FACING)
                    : state.getValue(ThresholdSwitchBlock.FACING);
            }

            @Override
            public boolean isSideActive(IBlockState state, EnumFacing side) {
                EnumFacing target = state.getBlock() instanceof SmartObserverBlock
                    ? SmartObserverBlock.getTargetDirection(state)
                    : ThresholdSwitchBlock.getTargetDirection(state);
                if (side == target) {
                    return false;
                }
                if (side == target.getOpposite()) {
                    return true;
                }
                if (target.getAxis().isHorizontal()) {
                    return side == EnumFacing.UP || side == EnumFacing.DOWN && slotAtBottom;
                }
                EnumFacing facing = this.facing(state);
                if (facing.getAxis().isVertical()) {
                    return false;
                }
                EnumFacing mirrored = target == EnumFacing.UP ? side.getOpposite() : side;
                return slotAtBottom ? mirrored.getAxis() == facing.rotateY().getAxis()
                    : mirrored == facing;
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                super.rotate(state, side, matrix);
                EnumFacing facing = this.facing(state);
                if (facing.getAxis().isHorizontal() && side == EnumFacing.UP) {
                    matrix.rotateZ((float) Math.toRadians(
                        180 - AngleHelper.horizontalAngle(facing)));
                }
            }
        };
    }

    /** The smart fluid pipe, tilted on the dial opposite its mount. */
    public static ValueBoxTransform smartPipe() {
        return new ValueBoxTransform() {
            @Override
            public Vec3d getLocalOffset(IBlockState state, EnumFacing side) {
                AnalogLeverBlock.Face face = state.getValue(SmartFluidPipeBlock.FACE);
                double y = face == AnalogLeverBlock.Face.CEILING ? 0.55
                    : face == AnalogLeverBlock.Face.WALL ? 11.4 : 15.45;
                double z = face == AnalogLeverBlock.Face.CEILING ? 4.6
                    : face == AnalogLeverBlock.Face.WALL ? 0.55 : 4.625;
                return VecHelper.rotateCentered(new Vec3d(0.5, y / 16, z / 16), this.angle(state),
                    EnumFacing.Axis.Y);
            }

            @Override
            public void rotate(IBlockState state, EnumFacing side, Matrix4f matrix) {
                rotateY(matrix, this.angle(state));
                rotateX(matrix, state.getValue(SmartFluidPipeBlock.FACE) == AnalogLeverBlock.Face.CEILING
                    ? -45 : 45);
            }

            @Override
            public float getScale() {
                return super.getScale() * 1.02F;
            }

            private float angle(IBlockState state) {
                float angle = AngleHelper.horizontalAngle(state.getValue(SmartFluidPipeBlock.FACING));
                return state.getValue(SmartFluidPipeBlock.FACE) == AnalogLeverBlock.Face.WALL
                    ? angle + 180 : angle;
            }
        };
    }
}
