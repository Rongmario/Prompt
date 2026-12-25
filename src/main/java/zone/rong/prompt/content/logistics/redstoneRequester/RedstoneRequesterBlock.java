/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.redstoneRequester;

import java.util.UUID;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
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
import zone.rong.prompt.content.logistics.packagerLink.LogisticallyLinkedBlockItem;

/**
 * The redstone requester. A pulse sends the order it is holding to its logistics network.
 */
public class RedstoneRequesterBlock extends BaseBlock {

    public static final PropertyEnum<EnumFacing.Axis> AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class,
            axis -> axis != EnumFacing.Axis.Y);

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public RedstoneRequesterBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(AXIS, EnumFacing.Axis.Z)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AXIS, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(AXIS, (meta & 1) == 0 ? EnumFacing.Axis.Z : EnumFacing.Axis.X)
            .withProperty(POWERED, (meta & 2) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(AXIS) == EnumFacing.Axis.X ? 1 : 0)
            | (state.getValue(POWERED) ? 2 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new RedstoneRequesterBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing horizontal = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return this.getDefaultState().withProperty(AXIS, horizontal.getAxis());
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (world.isRemote || !(blockEntity instanceof RedstoneRequesterBlockEntity requester)) {
            return;
        }
        UUID frequency = LogisticallyLinkedBlockItem.getFrequency(stack);
        requester.behaviour.setFrequency(frequency == null ? UUID.randomUUID() : frequency);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) == powered) {
            return;
        }
        world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (powered && blockEntity instanceof RedstoneRequesterBlockEntity requester) {
            requester.triggerRequest();
        }
    }

    /**
     * An item in hand goes onto the order, an empty hand clears it, and sneaking switches between
     * complete and partial orders.
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof RedstoneRequesterBlockEntity requester)) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() instanceof LogisticallyLinkedBlockItem) {
            LogisticallyLinkedBlockItem.setFrequency(held, requester.behaviour.freqId);
            return true;
        }
        if (player.isSneaking()) {
            requester.togglePartialRequests(player);
        } else if (held.isEmpty()) {
            requester.clearOrder(player);
        } else {
            requester.addToOrder(player, held);
        }
        return true;
    }
}
