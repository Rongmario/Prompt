/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.copycat;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDirectional;
import net.minecraft.block.BlockPane;
import net.minecraft.block.BlockStainedGlassPane;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.decoration.palettes.WindowPaneBlock;

/**
 * A copycat panel. It is a thin slice of a block, laid against the side of its space you look at.
 *
 * <p>Click it with a plain block and the slice wears that block's faces. It also wears bars and
 * trapdoors.
 */
public class CopycatPanelBlock extends CopycatBlock {

    public static final PropertyDirection FACING = BlockDirectional.FACING;

    private static final double THICKNESS = 3 / 16.0D;

    public CopycatPanelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected boolean ignoresConnectivity(IBlockAccess world, IBlockState state, EnumFacing face,
                                          BlockPos from, BlockPos to) {
        EnumFacing support = state.getValue(FACING);
        IBlockState other = world.getBlockState(to);
        if (other.getBlock() != this) {
            return face != support;
        }
        return support.getOpposite() == other.getValue(FACING) && ahead(support, from, to) <= 0;
    }

    @Override
    public boolean connectsTexturesToward(IBlockAccess world, BlockPos from, BlockPos to, IBlockState state) {
        EnumFacing support = state.getValue(FACING);
        if (to.equals(from.offset(support.getOpposite()))) {
            return false;
        }
        IBlockState other = world.getBlockState(to);
        if (other.getBlock() != this) {
            return ahead(support, from, to) != -1;
        }
        return other.getValue(FACING) == support.getOpposite()
            || other == state && ahead(support, from, to) == 0;
    }

    /** How far {@code from} lies from {@code to}, going away from the support. */
    private static int ahead(EnumFacing support, BlockPos from, BlockPos to) {
        BlockPos step = from.subtract(to);
        return -(step.getX() * support.getXOffset() + step.getY() * support.getYOffset()
            + step.getZ() * support.getZOffset());
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return this.extendedState(FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING,
            placer == null ? facing.getOpposite() : getLookingDirection(placer));
    }

    @Override
    protected boolean isAcceptedRegardless(IBlockState material) {
        Block block = material.getBlock();
        return block instanceof BlockTrapDoor || block instanceof BlockPane
            && block != Blocks.GLASS_PANE && !(block instanceof BlockStainedGlassPane)
            && !(block instanceof WindowPaneBlock);
    }

    /** A trapdoor lies the way the panel does. */
    @Override
    protected IBlockState prepareMaterial(IBlockState state, EntityPlayer player, float hitY,
                                          IBlockState material) {
        if (!(material.getBlock() instanceof BlockTrapDoor)) {
            return material;
        }
        EnumFacing facing = state.getValue(FACING);
        boolean open = facing.getAxis().isHorizontal();
        boolean top = open ? hitY > 0.5F : facing == EnumFacing.UP;
        return material.withProperty(BlockTrapDoor.OPEN, open)
            .withProperty(BlockTrapDoor.HALF,
                top ? BlockTrapDoor.DoorHalf.TOP : BlockTrapDoor.DoorHalf.BOTTOM)
            .withProperty(BlockTrapDoor.FACING,
                open ? facing.getOpposite() : player.getHorizontalFacing());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(FACING)) {
            case DOWN: return new AxisAlignedBB(0, 0, 0, 1, THICKNESS, 1);
            case UP: return new AxisAlignedBB(0, 1 - THICKNESS, 0, 1, 1, 1);
            case NORTH: return new AxisAlignedBB(0, 0, 0, 1, 1, THICKNESS);
            case SOUTH: return new AxisAlignedBB(0, 0, 1 - THICKNESS, 1, 1, 1);
            case WEST: return new AxisAlignedBB(0, 0, 0, THICKNESS, 1, 1);
            default: return new AxisAlignedBB(1 - THICKNESS, 0, 0, 1, 1, 1);
        }
    }

    /** An opaque panel covers its face, so the block behind need not draw there. */
    @Override
    public boolean doesSideBlockRendering(IBlockState state, IBlockAccess world, BlockPos pos,
                                          EnumFacing face) {
        IBlockState material = getMaterial(world, pos);
        return face == state.getValue(FACING) && material != null && material.isOpaqueCube();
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
