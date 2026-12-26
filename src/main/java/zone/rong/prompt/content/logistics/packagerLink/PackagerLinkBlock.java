/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagerLink;

import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The stock link. It sticks to a packager and carries the frequency that packager answers on.
 *
 * <p>Create splits the direction into an attachment face and a horizontal facing, which with
 * POWERED and waterlogging is 48 metadata values. One six-way facing and POWERED fits in twelve.
 */
public class PackagerLinkBlock extends BaseBlock {

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public PackagerLinkBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.DOWN)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byIndex(meta & 7))
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(POWERED) ? 8 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PackagerLinkBlockEntity();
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
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        return this.getDefaultState().withProperty(FACING, facing.getOpposite());
    }

    /** The link takes the frequency the item it was placed from carried. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (world.isRemote || !(blockEntity instanceof PackagerLinkBlockEntity link)) {
            return;
        }
        UUID frequency = LogisticallyLinkedBlockItem.getFrequency(stack);
        link.behaviour.placedBy = placer instanceof EntityPlayer ? placer.getUniqueID() : null;
        link.behaviour.setFrequency(frequency == null ? UUID.randomUUID() : frequency);
        link.behaviour.redstonePowerChanged(world.getRedstonePowerFromNeighbors(pos));
    }

    /** Clicking a placed link with another link item copies the frequency onto that item. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof PackagerLinkBlockEntity link)
            || !(held.getItem() instanceof LogisticallyLinkedBlockItem)) {
            return false;
        }
        if (!world.isRemote) {
            LogisticallyLinkedBlockItem.setFrequency(held, link.behaviour.freqId);
            PromptLang.translate("logistically_linked.tuned").sendStatus(player);
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        int power = world.getRedstonePowerFromNeighbors(pos);
        boolean powered = power > 0;
        if (state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        }
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof PackagerLinkBlockEntity link) {
            link.behaviour.redstonePowerChanged(power);
        }
    }
}
