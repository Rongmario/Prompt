/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.stockTicker;

import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import zone.rong.prompt.Prompt;
import zone.rong.prompt.content.logistics.packagerLink.GlobalLogisticsManager;
import zone.rong.prompt.foundation.utility.PromptLang;
import zone.rong.prompt.infrastructure.gui.PromptGuiHandler;
import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.PropertyDirection;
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
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

/**
 * The stock ticker. Clicking it reports what its network holds, and a redstone pulse asks for the
 * filtered item.
 */
public class StockTickerBlock extends BaseBlock implements IWrenchable {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;

    public StockTickerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH));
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
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new StockTickerBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, placer == null ? EnumFacing.NORTH
            : placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (world.isRemote || !(blockEntity instanceof StockTickerBlockEntity ticker)) {
            return;
        }
        UUID frequency = LogisticallyLinkedBlockItem.getFrequency(stack);
        ticker.behaviour.setFrequency(frequency == null ? UUID.randomUUID() : frequency);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof StockTickerBlockEntity ticker) {
            ticker.onRedstonePowerChanged(world.isBlockPowered(pos));
        }
    }

    /** An item in hand sets what to ask for, an empty hand reports what the network holds. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof StockTickerBlockEntity ticker)) {
            return false;
        }
        if (player.getHeldItem(hand).isEmpty()) {
            if (!world.isRemote) {
                this.useEmptyHanded(world, pos, ticker, player);
            }
            return true;
        }
        if (player.getHeldItem(hand).getItem() instanceof LogisticallyLinkedBlockItem) {
            if (!world.isRemote) {
                LogisticallyLinkedBlockItem.tune(player.getHeldItem(hand),
                    ticker.behaviour.freqId, player);
            }
            return true;
        }
        return ticker.getFiltering().handleInteraction(player, hand);
    }

    /** Pays out, then opens the categories of a manned ticker, or else reads out the stock. */
    private void useEmptyHanded(World world, BlockPos pos, StockTickerBlockEntity ticker,
                                EntityPlayer player) {
        if (!GlobalLogisticsManager.mayInteract(ticker.behaviour.freqId, player)) {
            PromptLang.translate("logistically_linked.protected")
                .style(TextFormatting.RED).sendStatus(player);
        } else if (ticker.collectPayments(player)) {
            world.playSound(null, pos, SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS,
                0.2F, 1.0F);
        } else if (ticker.isKeeperPresent() && !player.isSneaking()) {
            player.openGui(Prompt.INSTANCE, PromptGuiHandler.STOCK_KEEPER_CATEGORIES, world,
                pos.getX(), pos.getY(), pos.getZ());
        } else {
            ticker.reportStock(player);
        }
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
