/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.bell;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.IStringSerializable;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * 1.12.2 has no bell of its own, so the mounting and the swing live here rather than in vanilla.
 */
public abstract class AbstractBellBlock extends BaseBlock {

    public static final PropertyEnum<Attachment> ATTACHMENT =
        PropertyEnum.create("attachment", Attachment.class);

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0.0D, 0.25D, 0.0D, 1.0D, 1.0D, 1.0D);

    protected AbstractBellBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(ATTACHMENT, Attachment.FLOOR)
            .withProperty(FACING, EnumFacing.NORTH));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ATTACHMENT, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(ATTACHMENT, Attachment.values()[(meta >> 2) & 3]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | state.getValue(ATTACHMENT).ordinal() << 2;
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        Attachment attachment = switch (facing) {
            case UP -> Attachment.FLOOR;
            case DOWN -> Attachment.CEILING;
            default -> world.getBlockState(pos.offset(facing)).isFullBlock()
                ? Attachment.DOUBLE_WALL : Attachment.SINGLE_WALL;
        };
        EnumFacing horizontal = facing.getAxis().isHorizontal()
            ? facing : placer.getHorizontalFacing();
        return this.getDefaultState()
            .withProperty(ATTACHMENT, attachment)
            .withProperty(FACING, horizontal);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell)) {
            return false;
        }
        return bell.ring(world, pos, state.getValue(FACING));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos,
                                net.minecraft.block.Block block, BlockPos from) {
        if (world.isRemote || !world.isBlockPowered(pos)) {
            return;
        }
        if (world.getTileEntity(pos) instanceof AbstractBellBlockEntity bell) {
            bell.ring(world, pos, state.getValue(FACING));
        }
    }

    /** Where the bell hangs, which is what picks its model. */
    public enum Attachment implements IStringSerializable {

        FLOOR, CEILING, SINGLE_WALL, DOUBLE_WALL;

        @Override
        public String getName() {
            return this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }
}
