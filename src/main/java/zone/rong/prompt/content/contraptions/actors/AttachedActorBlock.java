/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.actors;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.BlockLeaves;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.backport.shape.Shapes;
import zone.rong.prompt.backport.shape.VoxelShape;

/**
 * A contraption actor that hangs off the side of the block behind it. It does nothing while the
 * structure stands still, which is also true upstream.
 */
public abstract class AttachedActorBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final Map<EnumFacing, VoxelShape> SHAPES =
        Shapes.forHorizontal(Shapes.boxPixels(0, 2, 0, 16, 14, 3));

    protected AttachedActorBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    protected VoxelShape shape(IBlockState state) {
        return SHAPES.get(state.getValue(FACING));
    }

    /**
     * Faces the clicked side, or carries the neighbour's facing so a row placed along one wall
     * stays aligned.
     */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        if (facing.getAxis().isVertical()) {
            EnumFacing horizontal = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
            return this.getDefaultState().withProperty(FACING, horizontal.getOpposite());
        }
        IBlockState behind = world.getBlockState(pos.offset(facing.getOpposite()));
        EnumFacing chosen = behind.getBlock() instanceof AttachedActorBlock
            ? behind.getValue(FACING) : facing;
        return this.getDefaultState().withProperty(FACING, chosen);
    }

    public boolean canSurvive(IBlockAccess world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        BlockPos behind = pos.offset(facing.getOpposite());
        IBlockState support = world.getBlockState(behind);
        if (support.isSideSolid(world, behind, facing)) {
            return true;
        }
        // Create holds these on any face that collision covers. Forge's solid sides leave pistons out.
        AxisAlignedBB box = support.getCollisionBoundingBox(world, behind);
        if (box == null || support.getBlock() instanceof BlockLeaves || support.getBlock() instanceof BlockStairs) {
            return false;
        }
        boolean alongX = facing.getAxis() == EnumFacing.Axis.X;
        double reach = facing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE
            ? (alongX ? box.maxX : box.maxZ) : 1.0D - (alongX ? box.minX : box.minZ);
        return reach >= 1.0D && box.minY <= 0.0D && box.maxY >= 1.0D
            && (alongX ? box.minZ <= 0.0D && box.maxZ >= 1.0D : box.minX <= 0.0D && box.maxX >= 1.0D);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return side.getAxis().isVertical()
            || this.canSurvive(world, pos, this.getDefaultState().withProperty(FACING, side));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (!world.isRemote && !this.canSurvive(world, pos, state)) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        this.shape(state).addBoxesTo(pos, area, boxes);
    }

    @Override
    public RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos, Vec3d start,
                                            Vec3d end) {
        return this.shape(state).clip(start, end, pos);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.shape(state).bounds();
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
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    /** An actor only comes off with a wrench. Turning it would leave what it hangs on. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        return EnumActionResult.FAIL;
    }
}
