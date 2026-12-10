/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.processing.burner;

import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The blaze burner. The heat level it shows is the one its blaze is running at, and an empty one
 * takes a blaze rod to light.
 *
 * <p>Create also stores which way the blaze faces and lets it wear goggles, which with five heat
 * levels is twenty blockstates. Prompt keeps the heat only.
 */
public class BlazeBurnerBlock extends BaseBlock {

    public static final PropertyEnum<HeatLevel> HEAT_LEVEL =
        PropertyEnum.create("blaze", HeatLevel.class);

    private static final AxisAlignedBB SHAPE =
        new AxisAlignedBB(1 / 16.0D, 0, 1 / 16.0D, 15 / 16.0D, 12 / 16.0D, 15 / 16.0D);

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
            case FADING: return 10;
            default: return 15;
        }
    }

    /** A blaze rod lights an empty burner, anything that burns feeds a lit one. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (state.getValue(HEAT_LEVEL) == HeatLevel.NONE) {
            if (held.getItem() != Items.BLAZE_ROD) {
                return false;
            }
            if (!world.isRemote) {
                world.setBlockState(pos,
                    state.withProperty(HEAT_LEVEL, HeatLevel.SMOULDERING), 3);
                if (!player.capabilities.isCreativeMode) {
                    held.shrink(1);
                }
            }
            return true;
        }

        TileEntity blockEntity = world.getTileEntity(pos);
        if (!(blockEntity instanceof BlazeBurnerBlockEntity burner)) {
            return false;
        }
        if (held.isEmpty()) {
            if (!world.isRemote) {
                player.sendStatusMessage(new TextComponentString(
                    state.getValue(HEAT_LEVEL).getName() + ", "
                    + burner.getRemainingBurnTime() + " ticks of fuel left"), true);
            }
            return true;
        }
        if (world.isRemote) {
            return true;
        }
        if (!burner.tryFeed(held)) {
            return false;
        }
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        return true;
    }
}
