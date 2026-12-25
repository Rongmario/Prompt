/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.packagePort.frogport;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.items.CapabilityItemHandler;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.utility.PromptLang;

/**
 * The frogport. It has no blockstate of its own, since its facing is a free angle kept in the
 * block entity, the way Create's is.
 */
public class FrogportBlock extends BaseBlock implements IWrenchable {

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(1 / 16.0D, 0, 1 / 16.0D, 15 / 16.0D, 13 / 16.0D, 15 / 16.0D);

    public FrogportBlock(BlockProperties properties) {
        super(properties);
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
        return new FrogportBlockEntity();
    }

    /** The port turns towards whoever placed it and serves the first inventory it can find. */
    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, placer, stack);
        TileEntity blockEntity = world.getTileEntity(pos);
        if (world.isRemote || !(blockEntity instanceof FrogportBlockEntity port)) {
            return;
        }
        if (placer != null) {
            double diffX = pos.getX() + 0.5D - placer.posX;
            double diffZ = pos.getZ() + 0.5D - placer.posZ;
            float yaw = (float) (MathHelper.atan2(diffX, diffZ) * (180.0D / Math.PI));
            port.passiveYaw = Math.round(yaw / 11.25F) * 11.25F;
        }
        for (EnumFacing side : EnumFacing.VALUES) {
            TileEntity neighbour = world.getTileEntity(pos.offset(side));
            if (neighbour != null && neighbour.hasCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side.getOpposite())) {
                port.setTargetSide(side);
                break;
            }
        }
        port.markDirty();
        port.sendData();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof FrogportBlockEntity port)) {
            return false;
        }
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == Items.NAME_TAG && held.hasDisplayName()) {
            if (!world.isRemote) {
                port.setAddressFilter(held.getDisplayName());
                PromptLang.translate("package_port.address_set", held.getDisplayName()).sendStatus(player);
            }
            return true;
        }
        if (!world.isRemote && !port.takePackage(player)) {
            PromptLang.translate(port.addressFilter.isEmpty() ? "package_port.serving"
                : "package_port.serving_address", PromptLang.direction(port.getTargetSide()),
                port.addressFilter).sendStatus(player);
        }
        return true;
    }

    /** A wrench steps which neighbour the port feeds. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (!world.isRemote && blockEntity instanceof FrogportBlockEntity port) {
            EnumFacing next = EnumFacing.byIndex((port.getTargetSide().getIndex() + 1) % 6);
            port.setTargetSide(next);
            PromptLang.translate("package_port.serving", PromptLang.direction(next)).sendStatus(player);
        }
        return EnumActionResult.SUCCESS;
    }
}
