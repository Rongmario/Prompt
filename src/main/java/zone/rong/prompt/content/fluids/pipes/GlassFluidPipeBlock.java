/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.fluids.pipes;

import zone.rong.prompt.content.decoration.girder.BracketedBlockEntityBehaviour;
import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.math.RayTraceResult;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A windowed pipe. It is a straight segment along one axis, which is all Create's is.
 */
public class GlassFluidPipeBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<EnumFacing.Axis> AXIS = BlockRotatedPillar.AXIS;

    private static final AxisAlignedBB SHAPE_X =
        new AxisAlignedBB(0, 4 / 16.0D, 4 / 16.0D, 1, 12 / 16.0D, 12 / 16.0D);

    private static final AxisAlignedBB SHAPE_Y =
        new AxisAlignedBB(4 / 16.0D, 0, 4 / 16.0D, 12 / 16.0D, 1, 12 / 16.0D);

    private static final AxisAlignedBB SHAPE_Z =
        new AxisAlignedBB(4 / 16.0D, 4 / 16.0D, 0, 12 / 16.0D, 12 / 16.0D, 1);

    public GlassFluidPipeBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.Y));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, EnumFacing.Axis.values()[Math.min(2, meta & 3)]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AXIS).ordinal();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new StraightPipeBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(AXIS, facing.getAxis());
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        if (player != null && BracketedBlockEntityBehaviour.tryRemove(world, pos, player)) {
            return EnumActionResult.SUCCESS;
        }
        if (!world.isRemote) {
            EnumFacing.Axis axis = state.getValue(AXIS);
            FluidPipeBlock.toPlain(world, pos, FluidPipeBlock.ends(axis),
                EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis));
            IWrenchable.playRotateSound(world, pos);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos,
                                  EntityPlayer player) {
        return AllBlocks.FLUID_PIPE.asStack();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(AXIS)) {
            case X: return SHAPE_X;
            case Z: return SHAPE_Z;
            default: return SHAPE_Y;
        }
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
