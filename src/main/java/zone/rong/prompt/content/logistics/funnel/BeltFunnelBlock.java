/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import java.util.function.Supplier;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

/**
 * A funnel sitting on a belt. Its shape says how it meets the belt below, which also decides
 * whether it loads the belt or unloads it.
 */
public class BeltFunnelBlock extends AbstractFunnelBlock {

    public static final PropertyDirection HORIZONTAL_FACING =
        PropertyDirection.create("facing", EnumFacing.Plane.HORIZONTAL);

    public static final PropertyEnum<Shape> SHAPE = PropertyEnum.create("shape", Shape.class);

    private final Supplier<FunnelBlock> parent;

    public BeltFunnelBlock(Supplier<FunnelBlock> parent, BlockProperties properties) {
        super(properties);
        this.parent = parent;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(SHAPE, Shape.RETRACTED));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING, SHAPE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(SHAPE, Shape.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | state.getValue(SHAPE).ordinal() << 2;
    }

    @Override
    protected EnumFacing getFacing(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING);
    }

    public boolean isOfSameType(FunnelBlock other) {
        return this.parent.get() == other;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal = facing.getAxis().isHorizontal() ? facing
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        boolean sneaking = placer != null && placer.isSneaking();
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, horizontal)
            .withProperty(SHAPE, getShapeForPosition(world, pos, horizontal, !sneaking));
    }

    public static Shape getShapeForPosition(IBlockAccess world, BlockPos pos, EnumFacing facing,
                                            boolean extracting) {
        Shape perpendicular = extracting ? Shape.PUSHING : Shape.PULLING;
        IBlockState below = world.getBlockState(pos.down());
        if (!(below.getBlock() instanceof BeltBlock)) {
            return perpendicular;
        }
        EnumFacing movement = below.getValue(BeltBlock.HORIZONTAL_FACING);
        return movement.getAxis() != facing.getAxis() ? perpendicular : Shape.RETRACTED;
    }

    public static boolean isOnValidBelt(IBlockAccess world, BlockPos pos) {
        IBlockState below = world.getBlockState(pos.down());
        if (below.getBlock() instanceof BeltBlock) {
            return BeltBlock.canTransportObjects(below);
        }
        DirectBeltInputBehaviour input =
            BlockEntityBehaviour.get(world, pos.down(), DirectBeltInputBehaviour.TYPE);
        return input != null && input.canSupportBeltFunnels();
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        return new AxisAlignedBB(2 / 16.0, 0, 8 / 16.0, 14 / 16.0, 14 / 16.0, 1)
            .offset(0, 0, -0.5)
            .offset(facing.getXOffset() * 0.5, 0, facing.getZOffset() * 0.5);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(this.parent.get());
    }

    @Override
    public java.util.List<ItemStack> getDrops(IBlockAccess world, BlockPos pos, IBlockState state,
                                              int fortune) {
        return java.util.Collections.singletonList(new ItemStack(this.parent.get()));
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        Shape shape = state.getValue(SHAPE);
        Shape next = switch (shape) {
            case PULLING -> Shape.PUSHING;
            case PUSHING -> Shape.PULLING;
            case EXTENDED -> Shape.RETRACTED;
            case RETRACTED -> this.canExtend(world, pos) ? Shape.EXTENDED : Shape.RETRACTED;
        };
        if (next != shape) {
            world.setBlockState(pos, state.withProperty(SHAPE, next));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        FilteringBehaviour filtering =
            BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
        return filtering != null && filtering.isActive()
            && filtering.handleInteraction(player, hand);
    }

    private boolean canExtend(World world, BlockPos pos) {
        IBlockState belt = world.getBlockState(pos.down());
        return !(belt.getBlock() instanceof BeltBlock)
            || BeltBlock.getSlope(belt) == BeltSlope.HORIZONTAL;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        // Lose the belt and the funnel goes back to being wall mounted.
        if (!isOnValidBelt(world, pos)) {
            IBlockState parentState = this.parent.get().getDefaultState()
                .withProperty(FunnelBlock.FACING, state.getValue(HORIZONTAL_FACING))
                .withProperty(FunnelBlock.EXTRACTING, state.getValue(SHAPE) == Shape.PUSHING);
            world.setBlockState(pos, parentState);
            return;
        }
        Shape updated = getShapeForPosition(world, pos, state.getValue(HORIZONTAL_FACING),
            state.getValue(SHAPE) == Shape.PUSHING);
        Shape current = state.getValue(SHAPE);
        if (updated == current) {
            return;
        }
        // A wrench put the funnel in these two, so a belt change does not undo them.
        if (updated == Shape.PUSHING && current == Shape.PULLING
            || updated == Shape.RETRACTED && current == Shape.EXTENDED) {
            return;
        }
        world.setBlockState(pos, state.withProperty(SHAPE, updated));
    }

    public enum Shape implements IStringSerializable {
        RETRACTED,
        EXTENDED,
        PUSHING,
        PULLING;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
