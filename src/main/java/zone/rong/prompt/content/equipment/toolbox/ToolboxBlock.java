/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.equipment.toolbox;

import javax.annotation.Nullable;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.foundation.item.ItemHelper;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;

/**
 * A box of eight compartments, in sixteen colours. A player can borrow a compartment into a
 * hotbar slot and keep working from a distance.
 */
public class ToolboxBlock extends BaseBlock {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    private static final AxisAlignedBB SHAPE_X =
        new AxisAlignedBB(0.125D, 0.0D, 0.0D, 0.875D, 0.75D, 1.0D);

    private static final AxisAlignedBB SHAPE_Z =
        new AxisAlignedBB(0.0D, 0.0D, 0.125D, 1.0D, 0.75D, 0.875D);

    private final EnumDyeColor color;

    public ToolboxBlock(BlockProperties properties, EnumDyeColor color) {
        super(properties);
        this.color = color;
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
    }

    public EnumDyeColor getColor() {
        return this.color;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState()
            .withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(FACING).getAxis() == EnumFacing.Axis.X ? SHAPE_X : SHAPE_Z;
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

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ToolboxBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!(world.getTileEntity(pos) instanceof ToolboxBlockEntity)) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.TOOLBOX, world, pos.getX(), pos.getY(),
                pos.getZ());
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof ToolboxBlockEntity toolbox) {
            toolbox.unequipTracked();
            ItemHelper.dropContents(world, pos, toolbox.inventory);
        }
        super.breakBlock(world, pos, state);
    }
}
