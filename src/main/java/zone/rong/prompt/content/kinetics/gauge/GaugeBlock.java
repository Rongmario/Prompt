/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.gauge;

import java.util.List;
import java.util.Random;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;
import zone.rong.prompt.content.contraptions.ContraptionWorld;
import zone.rong.prompt.content.kinetics.base.DirectionalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.IRotate;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A gauge. It sits against the block it is placed on and takes a shaft through its own axis.
 */
public abstract class GaugeBlock extends DirectionalAxisKineticBlock {

    protected GaugeBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    /** A plate against the face it sits on and the dial's housing above it, both lengthways to the shaft. */
    private VoxelShape shapeFor(IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        EnumFacing.Axis shaft = this.getRotationAxis(state);
        return Shapes.or(box(facing, shaft, 0, 2, 0, 1), box(facing, shaft, 2, 14, 1, 2));
    }

    /**
     * @param from where the box starts, in pixels out from the face it sits on
     * @param ends what it falls short of the block by along the shaft
     * @param sides what it falls short by across the shaft
     */
    private static VoxelShape box(EnumFacing facing, EnumFacing.Axis shaft, int from, int to, int ends, int sides) {
        double[] min = new double[3];
        double[] max = new double[3];
        for (EnumFacing.Axis axis : EnumFacing.Axis.values()) {
            int inset = axis == shaft ? ends : sides;
            boolean outwards = axis == facing.getAxis();
            boolean positive = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
            min[axis.ordinal()] = outwards ? positive ? from : 16 - to : inset;
            max[axis.ordinal()] = outwards ? positive ? to : 16 - from : 16 - inset;
        }
        return Shapes.boxPixels(min[0], min[1], min[2], max[0], max[1], max[2]);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shapeFor(state).bounds();
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        this.shapeFor(state).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start, Vec3d end) {
        return this.shapeFor(state).clip(start, end, pos);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    /** A gauge put on the end of a shaft carries it on, and faces the placer from the side. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        BlockPos placedOnPos = pos.offset(facing.getOpposite());
        IBlockState placedOn = world.getBlockState(placedOnPos);
        if (placer == null || !(placedOn.getBlock() instanceof IRotate rotate)
            || !rotate.hasShaftTowards(world, placedOnPos, placedOn, facing)) {
            return super.getStateForPlacement(world, pos, facing, hitX, hitY, hitZ, meta, placer, hand);
        }

        EnumFacing horizontal = placer.getHorizontalFacing();
        Vec3d look = placer.getLookVec();
        boolean lookPositive = EnumFacing.getFacingFromVector((float) look.x, (float) look.y,
            (float) look.z).getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        IBlockState state = this.getDefaultState();
        return switch (facing.getAxis()) {
            case X -> state.withProperty(FACING, lookPositive ? EnumFacing.NORTH : EnumFacing.SOUTH)
                .withProperty(AXIS_ALONG_FIRST_COORDINATE, true);
            case Y -> state.withProperty(FACING, horizontal.getOpposite())
                .withProperty(AXIS_ALONG_FIRST_COORDINATE,
                    horizontal.getAxis() == EnumFacing.Axis.X);
            case Z -> state.withProperty(FACING, lookPositive ? EnumFacing.WEST : EnumFacing.EAST)
                .withProperty(AXIS_ALONG_FIRST_COORDINATE, false);
        };
    }

    @Override
    protected boolean isAlongFirstWhenFacing(EnumFacing look) {
        return look.getAxis() != EnumFacing.Axis.X;
    }

    /** Whether the dial shows on a side. The shaft, the mounting and a solid neighbour all hide it. */
    public boolean shouldRenderHeadOnFace(World world, BlockPos pos, IBlockState state,
                                          EnumFacing face) {
        EnumFacing facing = state.getValue(FACING);
        EnumFacing.Axis rotationAxis = this.getRotationAxis(state);
        if (face.getAxis().isVertical() || face == facing.getOpposite()
            || face.getAxis() == rotationAxis
            || rotationAxis == EnumFacing.Axis.Y && face != facing) {
            return false;
        }
        BlockPos neighbour = pos.offset(face);
        return world instanceof ContraptionWorld || !world.getBlockState(neighbour)
            .doesSideBlockRendering(world, neighbour, face.getOpposite());
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (!(world.getTileEntity(pos) instanceof GaugeBlockEntity gauge) || gauge.dialTarget == 0) {
            return;
        }
        // Redstone dust with no red at all is drawn fully red.
        float red = Math.max((gauge.colour >> 16 & 0xFF) / 255.0F, 1.0E-4F);
        float green = (gauge.colour >> 8 & 0xFF) / 255.0F;
        float blue = (gauge.colour & 0xFF) / 255.0F;

        for (EnumFacing face : EnumFacing.HORIZONTALS) {
            if (!this.shouldRenderHeadOnFace(world, pos, state, face)) {
                continue;
            }
            int count = gauge.dialTarget > 1 ? 4 : 1;
            if (count == 1 && random.nextFloat() > 1 / 4.0F) {
                continue;
            }
            Vec3d outward = new Vec3d(face.getDirectionVec());
            for (int i = 0; i < count; i++) {
                double up = random.nextFloat() - 0.5D;
                double side = random.nextFloat() - 0.5D;
                Vec3d at = VecHelper.getCenterOf(pos).add(outward.scale(0.55D))
                    .add(new Vec3d(outward.z * side, up, outward.x * side).normalize().scale(0.3D));
                world.spawnParticle(EnumParticleTypes.REDSTONE, at.x, at.y, at.z, red, green, blue);
            }
        }
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof GaugeBlockEntity gauge
            ? MathHelper.ceil(MathHelper.clamp(gauge.dialTarget * 14, 0, 15)) : 0;
    }

    public static class Speed extends GaugeBlock {

        public Speed(BlockProperties properties) {
            super(properties);
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new SpeedGaugeBlockEntity();
        }
    }

    public static class Stress extends GaugeBlock {

        public Stress(BlockProperties properties) {
            super(properties);
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new StressGaugeBlockEntity();
        }
    }
}
