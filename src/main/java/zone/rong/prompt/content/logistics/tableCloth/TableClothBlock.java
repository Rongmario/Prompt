/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.tableCloth;

import javax.annotation.Nullable;

import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.common.property.IUnlistedProperty;
import net.minecraftforge.common.property.Properties;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.block.IHaveBigOutline;

/** A cloth that shows goods off, or sells them once placed with an order written on it. */
public class TableClothBlock extends BaseBlock implements IWrenchable, IHaveBigOutline {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0, 0, 0, 1, 1 / 16.0D, 1);
    private static final AxisAlignedBB SKIRTED =
        new AxisAlignedBB(-1 / 16.0D, -9 / 16.0D, -1 / 16.0D, 17 / 16.0D, 1 / 16.0D, 17 / 16.0D);

    /** Which horizontal neighbours hide the cloth's side, a bit for each, for the model. */
    public static final IUnlistedProperty<Integer> COVERED =
        new Properties.PropertyAdapter<>(PropertyInteger.create("covered", 0, 15));

    public TableClothBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new ExtendedBlockState(this, new IProperty<?>[0], new IUnlistedProperty<?>[] { COVERED });
    }

    @Override
    public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
        if (!(state instanceof IExtendedBlockState extended)) {
            return state;
        }
        int covered = 0;
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            if (isCovered(world, pos, side)) {
                covered |= 1 << side.getHorizontalIndex();
            }
        }
        return extended.withProperty(COVERED, covered);
    }

    /** Cloths laid side by side do not hang into each other. */
    private static boolean isCovered(IBlockAccess world, BlockPos pos, EnumFacing side) {
        BlockPos next = pos.offset(side);
        IBlockState neighbour = world.getBlockState(next);
        return neighbour.getBlock() instanceof TableClothBlock
            || neighbour.doesSideBlockRendering(world, next, side.getOpposite());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos,
                                        EnumFacing side) {
        if (side.getAxis() != EnumFacing.Axis.Y) {
            return !isCovered(world, pos, side);
        }
        return super.shouldSideBeRendered(state, world, pos, side);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    /** The skirts hang below the block it lies in, and can be aimed at there. */
    @Override
    public @Nullable RayTraceResult collisionRayTrace(IBlockState state, World world, BlockPos pos,
                                                      Vec3d start, Vec3d end) {
        return this.rayTrace(pos, start, end, SKIRTED);
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBox(IBlockState state, World world, BlockPos pos) {
        return SKIRTED.offset(pos);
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
        return new TableClothBlockEntity();
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && placer instanceof EntityPlayer player
            && world.getTileEntity(pos) instanceof TableClothBlockEntity cloth) {
            TableClothBlockItem.load(stack, cloth, player);
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (facing == EnumFacing.DOWN || !player.isAllowEdit()
            || !(world.getTileEntity(pos) instanceof TableClothBlockEntity cloth)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        // A cloth in hand is for laying the next one.
        if (held.getItem() instanceof TableClothBlockItem) {
            return false;
        }
        if ((player.isSneaking() || held.isEmpty()) && !cloth.hasContent()) {
            return false;
        }
        if (!world.isRemote) {
            cloth.use(player, hand);
        }
        return true;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        ItemStack stack = new ItemStack(Item.getItemFromBlock(this));
        if (world.getTileEntity(pos) instanceof TableClothBlockEntity cloth && cloth.isShop()) {
            TableClothBlockItem.program(stack, cloth.getTickerPos(),
                cloth.getWorld().provider.getDimension(), cloth.getOrder(), cloth.getAddress());
        }
        drops.add(stack);
    }

    /** The drop is read off the block entity, so a harvested cloth goes only after dropping. */
    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos,
                                   EntityPlayer player, boolean willHarvest) {
        return willHarvest || super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state,
                             @Nullable TileEntity blockEntity, ItemStack tool) {
        super.harvestBlock(world, player, pos, state, blockEntity, tool);
        world.setBlockToAir(pos);
    }
}
