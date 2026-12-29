/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.simpleRelays;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.kinetics.base.AbstractSimpleShaftBlock;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.foundation.advancement.AllAdvancements;
import zone.rong.prompt.foundation.utility.AxisHelper;

/**
 * A cogwheel. Carries rotation along its own axis like a shaft, and also meshes sideways with
 * other cogwheels.
 */
public class CogWheelBlock extends AbstractSimpleShaftBlock implements ICogWheel {

    private static final VoxelShape SMALL_Y = gear(Shapes.boxPixels(2, 6, 2, 14, 10, 14), EnumFacing.Axis.Y);
    private static final VoxelShape SMALL_X = gear(Shapes.boxPixels(6, 2, 2, 10, 14, 14), EnumFacing.Axis.X);
    private static final VoxelShape SMALL_Z = gear(Shapes.boxPixels(2, 2, 6, 14, 14, 10), EnumFacing.Axis.Z);

    private static final VoxelShape LARGE_Y = gear(Shapes.boxPixels(0, 6, 0, 16, 10, 16), EnumFacing.Axis.Y);
    private static final VoxelShape LARGE_X = gear(Shapes.boxPixels(6, 0, 0, 10, 16, 16), EnumFacing.Axis.X);
    private static final VoxelShape LARGE_Z = gear(Shapes.boxPixels(0, 0, 6, 16, 16, 10), EnumFacing.Axis.Z);

    private final boolean large;

    protected CogWheelBlock(BlockProperties properties, boolean large) {
        super(properties);
        this.large = large;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    public static CogWheelBlock small(BlockProperties properties) {
        return new CogWheelBlock(properties, false);
    }

    public static CogWheelBlock large(BlockProperties properties) {
        return new CogWheelBlock(properties, true);
    }

    @Override
    public boolean isLargeCog() {
        return this.large;
    }

    /**
     * Whether a cogwheel could turn here. A large one has no room beside another cogwheel in its own
     * plane, and a small one has none beside a large one.
     */
    public static boolean isValidPosition(boolean large, IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (side.getAxis() == axis) {
                continue;
            }
            IBlockState neighbour = world.getBlockState(pos.offset(side));
            // One that turns about the line between the two shows its face, not its teeth.
            if (neighbour.getPropertyKeys().contains(AXIS) && side.getAxis() == neighbour.getValue(AXIS)) {
                continue;
            }
            if (ICogWheel.isLargeCog(neighbour) || large && ICogWheel.isSmallCog(neighbour)) {
                return false;
            }
        }
        return true;
    }

    /** A cogwheel lines up with what it is set against, unless the placer sneaks. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (placer == null || !placer.isSneaking()) {
            IBlockState below = world.getBlockState(pos.down());
            if (this.large && AllBlocks.ROTATION_SPEED_CONTROLLER.has(below)) {
                return this.getDefaultState().withProperty(AXIS,
                    below.getValue(HorizontalAxisKineticBlock.HORIZONTAL_AXIS) == EnumFacing.Axis.X
                        ? EnumFacing.Axis.Z : EnumFacing.Axis.X);
            }
            IBlockState against = world.getBlockState(pos.offset(facing.getOpposite()));
            if (ICogWheel.isSmallCog(against)) {
                return this.getDefaultState().withProperty(AXIS,
                    ((IRotate) against.getBlock()).getRotationAxis(against));
            }
        }
        return super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand);
    }

    /** The disc of a gear on the shaft that carries it. */
    private static VoxelShape gear(VoxelShape disc, EnumFacing.Axis axis) {
        return Shapes.or(disc, ShaftBlock.shapeFor(axis));
    }

    public VoxelShape shapeFor(EnumFacing.Axis axis) {
        if (this.large) {
            return switch (axis) {
                case X -> LARGE_X;
                case Y -> LARGE_Y;
                case Z -> LARGE_Z;
            };
        }
        return switch (axis) {
            case X -> SMALL_X;
            case Y -> SMALL_Y;
            case Z -> SMALL_Z;
        };
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      java.util.List<AxisAlignedBB> boxes, net.minecraft.entity.Entity entity,
                                      boolean isActualState) {
        this.shapeFor(state.getValue(AXIS)).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return this.shapeFor(state.getValue(AXIS)).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shapeFor(state.getValue(AXIS)).bounds();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && placer instanceof EntityPlayer player && this.meshesAcrossSizes(world, pos, state)) {
            AllAdvancements.COGS.awardTo(player);
        }
    }

    /** Whether a cogwheel of the other size sits diagonally beside this one. */
    private boolean meshesAcrossSizes(World world, BlockPos pos, IBlockState state) {
        EnumFacing.Axis axis = state.getValue(AXIS);
        for (EnumFacing first : AxisHelper.DIRECTIONS) {
            for (EnumFacing second : AxisHelper.DIRECTIONS) {
                if (first.getAxis() == axis || second.getAxis() == axis || first.getAxis() == second.getAxis()) {
                    continue;
                }
                IBlockState other = world.getBlockState(pos.offset(first).offset(second));
                if (other.getBlock() instanceof CogWheelBlock cog && other.getValue(AXIS) == axis
                    && ICogWheel.isLargeCog(other) != ICogWheel.isLargeCog(state)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public float getParticleInitialRadius(IBlockState state) {
        return this.isLargeCog() ? 1.0F : 0.75F;
    }

    @Override
    public float getParticleTargetRadius(IBlockState state) {
        return this.isLargeCog() ? 1.125F : 0.65F;
    }
}
