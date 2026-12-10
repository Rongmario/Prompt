/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.logistics.packagePort.postbox;

import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;

/**
 * A postbox, one per dye colour. Packages delivered to its address pile up inside until a player
 * clicks it, and a name tag sets the address it answers to.
 */
public class PostboxBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public static final PropertyBool OPEN = PropertyBool.create("open");

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(2 / 16.0D, 0, 2 / 16.0D, 14 / 16.0D, 1, 14 / 16.0D);

    private final EnumDyeColor color;

    public PostboxBlock(BlockProperties properties, EnumDyeColor color) {
        super(properties);
        this.color = color;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(OPEN, false));
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, OPEN);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(OPEN, (meta & 4) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex() | (state.getValue(OPEN) ? 4 : 0);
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
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PostboxBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, placer == null ? EnumFacing.NORTH
            : placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof PostboxBlockEntity postbox)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName()) {
            if (!world.isRemote) {
                postbox.setAddressFilter(held.getDisplayName());
                player.sendStatusMessage(
                    new TextComponentString("Address set to " + held.getDisplayName()), true);
            }
            return true;
        }
        if (!world.isRemote && !postbox.takePackage(player)) {
            player.sendStatusMessage(new TextComponentString(postbox.addressFilter.isEmpty()
                ? "Empty" : "Empty, addressed to " + postbox.addressFilter), true);
        }
        return true;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            world.setBlockState(pos,
                state.withProperty(FACING, state.getValue(FACING).rotateY()));
        }
        return EnumActionResult.SUCCESS;
    }
}
