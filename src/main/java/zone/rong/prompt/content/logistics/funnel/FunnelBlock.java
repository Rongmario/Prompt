/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.funnel;

import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import zone.rong.prompt.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * A funnel stuck to a block face. Extracting, it pulls from the inventory behind it and drops the
 * result in front; collecting, it takes items thrown at its mouth and pushes them in.
 */
public abstract class FunnelBlock extends AbstractFunnelBlock {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool EXTRACTING = PropertyBool.create("extracting");

    private static final AxisAlignedBB FLOOR = new AxisAlignedBB(1 / 16.0, 0, 1 / 16.0,
        15 / 16.0, 8 / 16.0, 15 / 16.0);

    private static final AxisAlignedBB CEILING = new AxisAlignedBB(1 / 16.0, 8 / 16.0, 1 / 16.0,
        15 / 16.0, 1, 15 / 16.0);

    public FunnelBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(EXTRACTING, false));
    }

    /**
     * The belt funnel this funnel turns into when it ends up over a belt.
     */
    public abstract IBlockState getEquivalentBeltFunnel(IBlockState state);

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, EXTRACTING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(EXTRACTING, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(EXTRACTING) ? 8 : 0);
    }

    @Override
    protected EnumFacing getFacing(IBlockState state) {
        return state.getValue(FACING);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        boolean sneaking = placer != null && placer.isSneaking();
        return this.getDefaultState()
            .withProperty(FACING, facing)
            .withProperty(EXTRACTING, !sneaking);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        EnumFacing facing = state.getValue(FACING);
        if (facing == EnumFacing.UP) {
            return FLOOR;
        }
        if (facing == EnumFacing.DOWN) {
            return CEILING;
        }
        // A wall funnel is a slab four pixels deep against the block it is stuck to.
        return new AxisAlignedBB(pos).offset(-pos.getX(), -pos.getY(), -pos.getZ())
            .contract(facing.getXOffset() * 12 / 16.0, 0, facing.getZOffset() * 12 / 16.0);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == AllItems.WRENCH.get()) {
            return false;
        }
        if (facing != state.getValue(FACING) || !this.canInsertIntoFunnel(world, pos, state)) {
            FilteringBehaviour filtering =
                BlockEntityBehaviour.get(world, pos, FilteringBehaviour.TYPE);
            return filtering != null && filtering.isActive()
                && filtering.handleInteraction(player, hand);
        }
        if (held.isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            ItemStack remainder = tryInsert(world, pos, held.copy(), false);
            player.setHeldItem(hand, remainder);
        }
        return true;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos, state.cycleProperty(EXTRACTING));
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || !(entity instanceof EntityItem item)) {
            return;
        }
        if (!this.canInsertIntoFunnel(world, pos, state)) {
            return;
        }
        ItemStack stack = item.getItem();
        if (stack.isEmpty()) {
            return;
        }

        // Only items that reached the funnel's own mouth go in, not ones resting beside it.
        EnumFacing direction = state.getValue(FACING);
        Vec3d mouth = VecHelper.getCenterOf(pos)
            .add(new Vec3d(direction.getDirectionVec()).scale(-0.25));
        Vec3d diff = entity.getPositionVector().subtract(mouth);
        double projected = switch (direction.getAxis()) {
            case X -> diff.x;
            case Y -> diff.y;
            case Z -> diff.z;
        };
        if (projected < 0 == (direction.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE)) {
            return;
        }

        ItemStack remainder = tryInsert(world, pos, stack, false);
        if (remainder.isEmpty()) {
            item.setDead();
        } else if (remainder.getCount() < stack.getCount()) {
            item.setItem(remainder);
        }
    }

    protected boolean canInsertIntoFunnel(World world, BlockPos pos, IBlockState state) {
        return !state.getValue(EXTRACTING) && !world.isBlockPowered(pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote || state.getValue(FACING).getAxis().isVertical()) {
            return;
        }
        // A funnel that ends up above a belt becomes the belt-mounted shape.
        IBlockState equivalent = this.getEquivalentBeltFunnel(state);
        if (BeltFunnelBlock.isOnValidBelt(world, pos)) {
            world.setBlockState(pos, equivalent.withProperty(BeltFunnelBlock.SHAPE,
                BeltFunnelBlock.getShapeForPosition(world, pos, state.getValue(FACING),
                    state.getValue(EXTRACTING))));
        }
    }
}
