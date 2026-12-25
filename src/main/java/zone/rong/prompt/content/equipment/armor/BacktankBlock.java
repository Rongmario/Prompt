/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.armor;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.HorizontalKineticBlock;

/**
 * The tank in its placed form. Turning it fills it, and breaking it hands the air back with the
 * item.
 */
public class BacktankBlock extends HorizontalKineticBlock {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(0.1875D, 0.0D, 0.1875D, 0.8125D, 1.0D, 0.8125D);

    private static final AxisAlignedBB BODY =
        new AxisAlignedBB(0.1875D, 0.0D, 0.1875D, 0.8125D, 0.75D, 0.8125D);

    private static final AxisAlignedBB SHAFT =
        new AxisAlignedBB(0.3125D, 0.75D, 0.3125D, 0.6875D, 1.0D, 0.6875D);

    private final boolean netherite;

    public BacktankBlock(BlockProperties properties, boolean netherite) {
        super(properties);
        this.netherite = netherite;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, EnumFacing.byHorizontalIndex(meta & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HORIZONTAL_FACING).getHorizontalIndex();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer,
                                            EnumHand hand) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new BacktankBlockEntity();
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return EnumFacing.Axis.Y;
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos,
                                   IBlockState state, EnumFacing face) {
        return face == EnumFacing.UP;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        if (!world.isRemote && stack.getItem() instanceof BacktankItem
            && world.getTileEntity(pos) instanceof BacktankBlockEntity tank) {
            tank.setItem(stack);
        }
    }

    /** Puts the tank straight on, for a player with a free back and no block to place. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player instanceof FakePlayer || player.isSneaking()
            || player.getHeldItemMainhand().getItem() instanceof ItemBlock
            || !player.getItemStackFromSlot(EntityEquipmentSlot.CHEST).isEmpty()) {
            return false;
        }
        if (!world.isRemote) {
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS,
                0.75F, 1.0F);
            player.setItemStackToSlot(EntityEquipmentSlot.CHEST, this.asItem(world, pos));
            world.destroyBlock(pos, false);
        }
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof BacktankBlockEntity tank
            ? tank.getComparatorOutput() : 0;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return SHAPE;
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos,
                                      AxisAlignedBB mask, List<AxisAlignedBB> boxes,
                                      @Nullable Entity entity, boolean actualState) {
        addCollisionBoxToList(pos, mask, boxes, BODY);
        addCollisionBoxToList(pos, mask, boxes, SHAFT);
    }

    /** The item form, as it was placed but with the air the block holds now. */
    public ItemStack asItem(IBlockAccess world, BlockPos pos) {
        ItemStack stack = new ItemStack(this.netherite ? AllItems.NETHERITE_BACKTANK.get()
            : AllItems.COPPER_BACKTANK.get());
        if (world.getTileEntity(pos) instanceof BacktankBlockEntity tank) {
            if (!tank.getItem().isEmpty()) {
                stack = tank.getItem().copy();
            }
            BacktankUtil.setAir(stack, tank.airLevel);
        }
        return stack;
    }

    /** The wearable item is the one the creative tab lists. */
    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {}

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return this.asItem(world, pos);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos,
                         IBlockState state, int fortune) {
        drops.add(this.asItem(world, pos));
    }

    /** The drop is read off the block entity, so a harvested block goes only after dropping. */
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
