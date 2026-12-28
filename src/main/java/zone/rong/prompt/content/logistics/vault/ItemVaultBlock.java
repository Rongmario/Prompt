/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.logistics.vault;

import zone.rong.prompt.backport.block.Surroundings;
import net.minecraft.block.SoundType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumActionResult;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import javax.annotation.Nullable;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.foundation.blockEntity.ConnectivityHandler;

/**
 * The item vault. Its axis says which way a merged vault runs, and LARGE picks the 3x3 texture.
 */
public class ItemVaultBlock extends BaseBlock implements IWrenchable {

    public static final PropertyEnum<EnumFacing.Axis> HORIZONTAL_AXIS =
        PropertyEnum.create("axis", EnumFacing.Axis.class, EnumFacing.Axis.X, EnumFacing.Axis.Z);

    public static final PropertyBool LARGE = PropertyBool.create("large");

    private static final SoundType SILENCED_METAL = new SoundType(0.1F, 1.5F,
        SoundEvents.BLOCK_METAL_BREAK, SoundEvents.BLOCK_METAL_STEP, SoundEvents.BLOCK_METAL_PLACE,
        SoundEvents.BLOCK_METAL_HIT, SoundEvents.BLOCK_METAL_FALL);

    public ItemVaultBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_AXIS, EnumFacing.Axis.X)
            .withProperty(LARGE, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return Surroundings.container(this, HORIZONTAL_AXIS, LARGE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_AXIS,
                (meta & 1) == 0 ? EnumFacing.Axis.X : EnumFacing.Axis.Z)
            .withProperty(LARGE, (meta & 2) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(HORIZONTAL_AXIS) == EnumFacing.Axis.Z ? 1 : 0)
            | (state.getValue(LARGE) ? 2 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ItemVaultBlockEntity();
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing,
                                            float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer, EnumHand hand) {
        // A vault placed against another lines up with it, unless the player is sneaking.
        if (placer == null || !placer.isSneaking()) {
            EnumFacing.Axis neighbour =
                getVaultAxis(world.getBlockState(pos.offset(facing.getOpposite())));
            if (neighbour != null) {
                return this.getDefaultState().withProperty(HORIZONTAL_AXIS, neighbour);
            }
        }
        return this.getDefaultState().withProperty(HORIZONTAL_AXIS,
            placer == null ? EnumFacing.Axis.X
                : placer.getHorizontalFacing().getAxis());
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof ItemVaultBlockEntity vault) {
            vault.queueConnectivityUpdate();
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity blockEntity = world.getTileEntity(pos);
        if (blockEntity instanceof ItemVaultBlockEntity vault) {
            vault.dropContents();
            ConnectivityHandler.splitMulti(vault);
        }
        super.breakBlock(world, pos, state);
    }

    /** Wrenching the top or bottom of a merged vault takes it apart before turning. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (face.getAxis() == EnumFacing.Axis.Y
            && world.getTileEntity(pos) instanceof ItemVaultBlockEntity vault) {
            ConnectivityHandler.splitMulti(vault);
            vault.removeController(true);
            state = world.getBlockState(pos);
        }
        return IWrenchable.super.onWrenched(state, world, pos, face, player);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        TileEntity blockEntity = world.getTileEntity(pos);
        return blockEntity == null ? 0 : ItemHandlerHelper.calcRedstoneFromInventory(
            blockEntity.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null));
    }

    @Override
    public SoundType getSoundType(IBlockState state, World world, BlockPos pos, Entity entity) {
        return entity != null && entity.getEntityData().hasKey(ItemVaultItem.SILENCED)
            ? SILENCED_METAL : super.getSoundType(state, world, pos, entity);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.withProperty(HORIZONTAL_AXIS, rotation.rotate(EnumFacing.getFacingFromAxis(
            EnumFacing.AxisDirection.POSITIVE, state.getValue(HORIZONTAL_AXIS))).getAxis());
    }

    @Nullable
    public static EnumFacing.Axis getVaultAxis(IBlockState state) {
        return state.getBlock() instanceof ItemVaultBlock
            ? state.getValue(HORIZONTAL_AXIS) : null;
    }

    public static boolean isLarge(IBlockState state) {
        return state.getBlock() instanceof ItemVaultBlock && state.getValue(LARGE);
    }

}
