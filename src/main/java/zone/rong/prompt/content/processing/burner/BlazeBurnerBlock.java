/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing.burner;

import zone.rong.prompt.content.logistics.stockTicker.StockTickerBlock;
import zone.rong.prompt.content.logistics.stockTicker.StockTickerInteractionHandler;
import java.util.Random;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFlintAndSteel;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.items.ItemHandlerHelper;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The blaze burner. The heat level it shows is the one its blaze is running at. An empty one has no
 * blaze, and flint and steel turns it into a {@link LitBlazeBurnerBlock}.
 *
 * <p>Create also stores which way the blaze faces and lets it wear goggles, which with five heat
 * levels is twenty blockstates. Prompt keeps the heat only.
 */
public class BlazeBurnerBlock extends BaseBlock {

    public static final PropertyEnum<HeatLevel> HEAT_LEVEL =
        PropertyEnum.create("blaze", HeatLevel.class);

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(1 / 16.0D, 0, 1 / 16.0D, 15 / 16.0D, 14 / 16.0D, 15 / 16.0D);

    public BlazeBurnerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HEAT_LEVEL, HeatLevel.NONE));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HEAT_LEVEL);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState().withProperty(HEAT_LEVEL, HeatLevel.byIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(HEAT_LEVEL).ordinal();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(HEAT_LEVEL) != HeatLevel.NONE;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return state.getValue(HEAT_LEVEL) == HeatLevel.NONE
            ? null : new BlazeBurnerBlockEntity();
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
    public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (state.getValue(HEAT_LEVEL)) {
            case NONE: return 0;
            case SMOULDERING: return 8;
            default: return 15;
        }
    }

    /** Only the item with a blaze in it places through here. The empty one sets its own state. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(HEAT_LEVEL, HeatLevel.SMOULDERING);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random random, int fortune) {
        return state.getValue(HEAT_LEVEL) == HeatLevel.NONE
            ? AllItems.EMPTY_BLAZE_BURNER.get() : super.getItemDropped(state, random, fortune);
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world,
                                  BlockPos pos, EntityPlayer player) {
        return new ItemStack(this.getItemDropped(state, world.rand, 0));
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return Math.max(0, state.getValue(HEAT_LEVEL).ordinal() - 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (state.getValue(HEAT_LEVEL) != HeatLevel.NONE && random.nextInt(10) == 0) {
            world.playSound(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                SoundEvents.BLOCK_FIRE_AMBIENT, SoundCategory.BLOCKS, 0.5F + random.nextFloat(),
                random.nextFloat() * 0.7F + 0.6F, false);
        }
    }

    /** Flint and steel lights an empty burner, anything that burns feeds one with a blaze in it. */
    /** A burner beside a stock ticker is its keeper, and opens the ordering screen. */
    private boolean talkToKeeper(World world, BlockPos pos, EntityPlayer player) {
        for (EnumFacing side : EnumFacing.HORIZONTALS) {
            BlockPos ticker = pos.offset(side);
            if (world.getBlockState(ticker).getBlock() instanceof StockTickerBlock) {
                if (!world.isRemote) {
                    StockTickerInteractionHandler.open(player, world, ticker);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (state.getValue(HEAT_LEVEL) == HeatLevel.NONE) {
            if (!(held.getItem() instanceof ItemFlintAndSteel)) {
                return false;
            }
            world.playSound(player, pos, SoundEvents.ITEM_FLINTANDSTEEL_USE, SoundCategory.BLOCKS,
                1.0F, world.rand.nextFloat() * 0.4F + 0.8F);
            if (!world.isRemote) {
                held.damageItem(1, player);
                world.setBlockState(pos, AllBlocks.LIT_BLAZE_BURNER.getDefaultState());
            }
            return true;
        }

        if (!(world.getTileEntity(pos) instanceof BlazeBurnerBlockEntity burner)) {
            return false;
        }
        // Goggles are only lent. An empty hand takes them off again, and the item is never used up.
        boolean wear = held.getItem() == AllItems.GOGGLES.get() && !burner.hasGoggles();
        if (wear || held.isEmpty() && burner.hasGoggles()) {
            if (!world.isRemote) {
                burner.setGoggles(wear);
            }
            return true;
        }
        if (!burner.tryFeed(held, !(player instanceof FakePlayer))) {
            return this.talkToKeeper(world, pos, player);
        }
        if (world.isRemote || player.capabilities.isCreativeMode
            || held.getItem() == AllItems.CREATIVE_BLAZE_CAKE.get()) {
            return true;
        }
        ItemStack container = ForgeHooks.getContainerItem(held);
        held.shrink(1);
        if (held.isEmpty()) {
            player.setHeldItem(hand, container);
        } else if (!container.isEmpty()) {
            ItemHandlerHelper.giveItemToPlayer(player, container);
        }
        return true;
    }
}
