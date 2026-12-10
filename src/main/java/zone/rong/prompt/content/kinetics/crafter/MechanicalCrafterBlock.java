/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.kinetics.crafter;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import zone.rong.prompt.foundation.utility.AngleHelper;
import zone.rong.prompt.foundation.utility.Pointing;
import zone.rong.prompt.foundation.utility.VecHelper;

/**
 * The mechanical crafter. Its facing is the side it is worked from, and POINTING says which
 * neighbour it passes its items to.
 */
public class MechanicalCrafterBlock extends HorizontalKineticBlock implements IWrenchable {

    public static final PropertyEnum<Pointing> POINTING =
        PropertyEnum.create("pointing", Pointing.class);

    public MechanicalCrafterBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.NORTH)
            .withProperty(POINTING, Pointing.UP));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING, POINTING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POINTING, Pointing.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex()
            | state.getValue(POINTING).ordinal() << 2;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == this.getRotationAxis(state);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new MechanicalCrafterBlockEntity();
    }

    /** Placed against another crafter it joins that one's facing and points along the face. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        IBlockState placedOn = world.getBlockState(pos.offset(facing.getOpposite()));
        boolean sneaking = placer != null && placer.isSneaking();

        if (placedOn.getBlock() == this && !sneaking) {
            EnumFacing otherFacing = placedOn.getValue(HORIZONTAL_FACING);
            return this.getDefaultState()
                .withProperty(HORIZONTAL_FACING, otherFacing)
                .withProperty(POINTING, pointingFromFacing(facing, otherFacing));
        }

        EnumFacing preferred = getPreferredHorizontalFacing(world, pos);
        EnumFacing blockFacing = preferred != null ? preferred
            : placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing().getOpposite();
        IBlockState state = this.getDefaultState().withProperty(HORIZONTAL_FACING, blockFacing);
        return facing == blockFacing ? state
            : state.withProperty(POINTING, pointingFromFacing(facing, blockFacing));
    }

    public static Pointing pointingFromFacing(EnumFacing pointingFace, EnumFacing blockFacing) {
        boolean positive =
            blockFacing.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE;
        Pointing pointing = pointingFace == EnumFacing.DOWN ? Pointing.UP : Pointing.DOWN;
        if (pointingFace == EnumFacing.EAST) {
            pointing = positive ? Pointing.LEFT : Pointing.RIGHT;
        }
        if (pointingFace == EnumFacing.WEST) {
            pointing = positive ? Pointing.RIGHT : Pointing.LEFT;
        }
        if (pointingFace == EnumFacing.NORTH) {
            pointing = positive ? Pointing.LEFT : Pointing.RIGHT;
        }
        if (pointingFace == EnumFacing.SOUTH) {
            pointing = positive ? Pointing.RIGHT : Pointing.LEFT;
        }
        return pointing;
    }

    /** Which neighbour the crafter hands its grid to. */
    public static EnumFacing getTargetDirection(IBlockState state) {
        if (!(state.getBlock() instanceof MechanicalCrafterBlock)) {
            return EnumFacing.UP;
        }
        EnumFacing facing = state.getValue(HORIZONTAL_FACING);
        Pointing pointing = state.getValue(POINTING);
        Vec3d target = new Vec3d(0, 1, 0);
        target = VecHelper.rotate(target, -pointing.getXRotation(), EnumFacing.Axis.Z);
        target = VecHelper.rotate(target, AngleHelper.horizontalAngle(facing),
            EnumFacing.Axis.Y);
        return EnumFacing.getFacingFromVector((float) target.x, (float) target.y,
            (float) target.z);
    }

    /** A wrench on the working face steps where the crafter points. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (side != state.getValue(HORIZONTAL_FACING)) {
            return EnumActionResult.PASS;
        }
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos, state.cycleProperty(POINTING));
        }
        return EnumActionResult.SUCCESS;
    }

    /** The working face takes an ingredient, or ejects the grid when the chain is running. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof MechanicalCrafterBlockEntity crafter)
            || facing != state.getValue(HORIZONTAL_FACING)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);

        if (!crafter.isIdle()) {
            if (!world.isRemote) {
                crafter.ejectWholeGrid();
            }
            return true;
        }
        if (held.isEmpty()) {
            if (!world.isRemote) {
                ItemStack taken = crafter.getInventory().extractItem(0, 1, false);
                if (!taken.isEmpty()) {
                    ItemHandlerHelper.giveItemToPlayer(player, taken);
                }
            }
            return true;
        }
        if (!world.isRemote) {
            ItemStack inserted = held.copy();
            inserted.setCount(1);
            if (crafter.getInventory().insertItem(0, inserted, false).isEmpty()
                && !player.isCreative()) {
                held.shrink(1);
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!world.isRemote && blockEntity instanceof MechanicalCrafterBlockEntity crafter) {
            crafter.eject();
        }
        super.breakBlock(world, pos, state);
    }
}
