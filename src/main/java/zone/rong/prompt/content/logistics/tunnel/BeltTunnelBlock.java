/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tunnel;

import zone.rong.prompt.content.kinetics.belt.BeltHelper;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity.CasingType;
import zone.rong.prompt.content.kinetics.belt.BeltBlockEntity;
import net.minecraft.item.ItemStack;
import java.util.List;
import net.minecraft.entity.Entity;
import java.util.Locale;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.content.logistics.funnel.BeltFunnelBlock;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;

/**
 * The andesite tunnel. It sits on a belt and takes its shape from what the belt runs into, so a
 * side output turns it into a T and two turn it into a cross.
 */
public class BeltTunnelBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    public static final PropertyEnum<EnumFacing.Axis> HORIZONTAL_AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z);

    private static final AxisAlignedBB SHAPE_BOX = new AxisAlignedBB(0, 0, 0, 1, 1, 1);

    public BeltTunnelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(SHAPE, Shape.STRAIGHT)
            .withProperty(HORIZONTAL_AXIS, EnumFacing.Axis.X));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, HORIZONTAL_AXIS);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(SHAPE, Shape.values()[meta & 7])
            .withProperty(HORIZONTAL_AXIS,
                (meta & 8) == 0 ? EnumFacing.Axis.X : EnumFacing.Axis.Z);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SHAPE).ordinal()
            | (state.getValue(HORIZONTAL_AXIS) == EnumFacing.Axis.Z ? 8 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BeltTunnelBlockEntity();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE_BOX;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB area,
                                      List<AxisAlignedBB> boxes, Entity entity, boolean isActualState) {
        BeltTunnelShapes.get(state).addBoxesTo(pos, area, boxes);
    }

    public static boolean hasWindow(IBlockState state) {
        Shape shape = state.getValue(SHAPE);
        return shape == Shape.WINDOW || shape == Shape.CLOSED;
    }

    public static boolean isStraight(IBlockState state) {
        return hasWindow(state) || state.getValue(SHAPE) == Shape.STRAIGHT;
    }

    public static boolean isJunction(IBlockState state) {
        Shape shape = state.getValue(SHAPE);
        return shape == Shape.CROSS || shape == Shape.T_LEFT || shape == Shape.T_RIGHT;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return this.isValidPositionForPlacement(world, pos);
    }

    private boolean isValidPositionForPlacement(IBlockAccess world, BlockPos pos) {
        IBlockState below = world.getBlockState(pos.down());
        return below.getBlock() instanceof BeltBlock
            && BeltBlock.getSlope(below) == BeltSlope.HORIZONTAL;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getTunnelState(world, pos);
    }

    /** A tunnel cases the bare belt it is stood on. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer,
                                ItemStack stack) {
        if (!world.isRemote && BeltHelper.getSegmentBE(world, pos.down()) instanceof BeltBlockEntity belt
            && belt.casing == CasingType.NONE) {
            belt.setCasingType(this == AllBlocks.ANDESITE_TUNNEL.get() ? CasingType.ANDESITE : CasingType.BRASS);
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        this.refresh(world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (!this.isValidPositionForPlacement(world, pos)) {
            world.destroyBlock(pos, true);
            return;
        }
        this.refresh(world, pos);
    }

    private void refresh(World world, BlockPos pos) {
        IBlockState current = world.getBlockState(pos);
        IBlockState updated = this.getTunnelState(world, pos);
        if (current != updated) {
            // The wrench's closed window is the player's choice, so keep it through a reshape.
            if (hasWindow(current) && hasWindow(updated)) {
                updated = updated.withProperty(SHAPE, current.getValue(SHAPE));
            }
            world.setBlockState(pos, updated, 3);
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof BeltTunnelBlockEntity tunnel) {
            tunnel.updateTunnelConnections();
        }
    }

    private IBlockState getTunnelState(IBlockAccess world, BlockPos pos) {
        IBlockState state = this.getDefaultState();
        IBlockState belt = world.getBlockState(pos.down());
        if (belt.getBlock() instanceof BeltBlock) {
            state = state.withProperty(HORIZONTAL_AXIS,
                belt.getValue(BeltBlock.HORIZONTAL_FACING).getAxis());
        }
        EnumFacing.Axis axis = state.getValue(HORIZONTAL_AXIS);

        EnumFacing left = EnumFacing
            .getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis).rotateY();
        boolean onLeft = hasValidOutput(world, pos.down(), left);
        boolean onRight = hasValidOutput(world, pos.down(), left.getOpposite());
        if (onLeft && onRight) {
            state = state.withProperty(SHAPE, Shape.CROSS);
        } else if (onLeft) {
            state = state.withProperty(SHAPE, Shape.T_LEFT);
        } else if (onRight) {
            state = state.withProperty(SHAPE, Shape.T_RIGHT);
        } else if (canHaveWindow(world, pos, axis)) {
            state = state.withProperty(SHAPE, Shape.WINDOW);
        }
        return state;
    }

    /**
     * A tunnel between two others, or one closed off by an extended funnel, shows its window.
     */
    private static boolean canHaveWindow(IBlockAccess world, BlockPos pos, EnumFacing.Axis axis) {
        EnumFacing forward =
            EnumFacing.getFacingFromAxis(EnumFacing.AxisDirection.POSITIVE, axis);
        IBlockState ahead = world.getBlockState(pos.offset(forward));
        IBlockState behind = world.getBlockState(pos.offset(forward.getOpposite()));

        boolean funnelAhead = isExtendedFunnel(ahead, forward.getOpposite());
        boolean funnelBehind = isExtendedFunnel(behind, forward);
        boolean validAhead = ahead.getBlock() instanceof BeltTunnelBlock || funnelAhead;
        boolean validBehind = behind.getBlock() instanceof BeltTunnelBlock || funnelBehind;
        return validAhead && validBehind && !(funnelAhead && funnelBehind);
    }

    static boolean isExtendedFunnel(IBlockState state, EnumFacing facing) {
        return state.getBlock() instanceof BeltFunnelBlock
            && state.getValue(BeltFunnelBlock.SHAPE) == BeltFunnelBlock.Shape.EXTENDED
            && state.getValue(BeltFunnelBlock.HORIZONTAL_FACING) == facing;
    }

    private static boolean hasValidOutput(IBlockAccess world, BlockPos pos, EnumFacing side) {
        IBlockState state = world.getBlockState(pos.offset(side));
        if (state.getBlock() instanceof BeltBlock) {
            return state.getValue(BeltBlock.HORIZONTAL_FACING).getAxis() == side.getAxis();
        }
        DirectBeltInputBehaviour behaviour =
            BlockEntityBehaviour.get(world, pos.offset(side), DirectBeltInputBehaviour.TYPE);
        return behaviour != null && behaviour.canInsertFromSide(side);
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (!hasWindow(state)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            Shape shape =
                state.getValue(SHAPE) == Shape.CLOSED ? Shape.WINDOW : Shape.CLOSED;
            world.setBlockState(pos, state.withProperty(SHAPE, shape), 2);
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public List<net.minecraft.item.ItemStack> getDrops(IBlockAccess world, BlockPos pos,
                                                                 IBlockState state, int fortune) {
        return java.util.Collections.singletonList(
            new net.minecraft.item.ItemStack(AllBlocks.ANDESITE_TUNNEL.get()));
    }

    public enum Shape implements IStringSerializable {
        STRAIGHT,
        WINDOW,
        CLOSED,
        T_LEFT,
        T_RIGHT,
        CROSS;

        @Override
        public String getName() {
            return this.name().toLowerCase(Locale.ROOT);
        }
    }
}
