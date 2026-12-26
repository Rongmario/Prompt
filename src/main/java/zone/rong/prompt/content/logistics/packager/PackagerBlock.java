/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packager;

import net.minecraft.world.IBlockAccess;
import zone.rong.prompt.content.logistics.packagerLink.PackagerLinkBlock;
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
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.AllSoundEvents;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.logistics.box.PackageItem;

/**
 * The packager. It faces the inventory it packs from, and a redstone pulse sends one box.
 *
 * <p>A stock link stuck to it takes over from redstone, and the network decides what it sends.
 */
public class PackagerBlock extends BaseBlock implements IWrenchable {

    /** Read from the world, since the metadata has no room for it. */
    public static final PropertyBool LINKED = PropertyBool.create("linked");

    public static final PropertyDirection FACING = PropertyDirection.create("facing");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public PackagerBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.UP)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED, LINKED);
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        for (EnumFacing side : EnumFacing.VALUES) {
            if (isLinkAt(world, pos, side)) {
                return state.withProperty(LINKED, true);
            }
        }
        return state.withProperty(LINKED, false);
    }

    /** Whether the block on that side is a stock link stuck to this one. */
    public static boolean isLinkAt(IBlockAccess world, BlockPos pos, EnumFacing side) {
        IBlockState link = world.getBlockState(pos.offset(side));
        return link.getBlock() instanceof PackagerLinkBlock
            && link.getValue(PackagerLinkBlock.FACING) == side.getOpposite();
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
        return new PackagerBlockEntity();
    }

    /** Faces whichever neighbour has an inventory, else away from the player. */
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        EnumFacing preferred = null;
        for (EnumFacing side : EnumFacing.VALUES) {
            TileEntity neighbour = world.getTileEntity(pos.offset(side));
            if (neighbour == null || neighbour instanceof PackagerBlockEntity) {
                continue;
            }
            if (neighbour.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY,
                side.getOpposite())) {
                preferred = side.getOpposite();
                break;
            }
        }
        if (preferred == null) {
            preferred = placer != null && placer.isSneaking() ? facing : facing.getOpposite();
        }
        return this.getDefaultState().withProperty(FACING, preferred)
            .withProperty(POWERED, world.isBlockPowered(pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        boolean powered = world.isBlockPowered(pos);
        if (!world.isRemote && state.getValue(POWERED) != powered) {
            world.setBlockState(pos, state.withProperty(POWERED, powered), 2);
            TileEntity blockEntity = world.getTileEntity(pos);
            if (blockEntity instanceof PackagerBlockEntity packager) {
                packager.onRedstonePowered(powered);
            }
        }

        // This forgets the target inventory until the next tick. Power that arrives through the
        // target itself has to be answered first.
        super.neighborChanged(state, world, pos, block, fromPos);
    }

    /** A box in hand is unpacked, an empty hand takes whatever box is held. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof PackagerBlockEntity packager)
            || packager.isAnimationInProgress()) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);

        if (PackageItem.isPackage(held) && packager.heldBox.isEmpty()) {
            if (!world.isRemote && packager.unwrapBox(held.copy(), true)) {
                packager.unwrapBox(held.copy(), false);
                held.shrink(1);
                AllSoundEvents.DEPOT_PLOP.playOnServer(world, pos);
            }
            return true;
        }

        if (held.isEmpty() && !packager.heldBox.isEmpty()) {
            if (!world.isRemote) {
                player.setHeldItem(hand, packager.heldBox);
                packager.heldBox = ItemStack.EMPTY;
                packager.markDirty();
                packager.sendData();
            }
            return true;
        }

        if (held.isEmpty()) {
            if (!world.isRemote) {
                packager.activate();
            }
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof PackagerBlockEntity packager && !world.isRemote) {
            if (!packager.heldBox.isEmpty()) {
                Block.spawnAsEntity(world, pos, packager.heldBox);
            }
            packager.getQueuedExitingPackages()
                .forEach(entry -> Block.spawnAsEntity(world, pos, entry.stack));
        }
        super.breakBlock(world, pos, state);
    }
}
