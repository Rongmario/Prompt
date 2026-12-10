/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.function.Supplier;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The three brass diodes: the pulse repeater, extender and timer. All three count in their block
 * entity and flip POWERING when the count says so, and a click inverts the output.
 */
public class BrassDiodeBlock extends AbstractDiodeBlock {

    public static final PropertyBool POWERING = PropertyBool.create("powering");

    public static final PropertyBool INVERTED = PropertyBool.create("inverted");

    private final Supplier<BrassDiodeBlockEntity> factory;

    public BrassDiodeBlock(BlockProperties properties, Supplier<BrassDiodeBlockEntity> factory) {
        super(properties);
        this.factory = factory;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERING, false)
            .withProperty(INVERTED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERING, INVERTED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POWERING, (meta & 4) != 0)
            .withProperty(INVERTED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | (state.getValue(POWERING) ? 4 : 0)
            | (state.getValue(INVERTED) ? 8 : 0);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return this.factory.get();
    }

    @Override
    protected int getOutputSignal(IBlockAccess world, BlockPos pos, IBlockState state) {
        return state.getValue(POWERING) ^ state.getValue(INVERTED) ? 15 : 0;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.getHeldItem(hand).getItem() == zone.rong.prompt.AllItems.WRENCH.get()) {
            return false;
        }
        // Sneaking cycles the interval, since there is no value box to scroll.
        if (player.isSneaking()) {
            if (!world.isRemote) {
                TileEntity blockEntity = world.getTileEntity(pos);
                if (blockEntity instanceof BrassDiodeBlockEntity diode) {
                    diode.cycleInterval(player);
                }
            }
            return true;
        }
        if (!world.isRemote) {
            world.setBlockState(pos, state.cycleProperty(INVERTED), 3);
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F,
                state.getValue(INVERTED) ? 0.6F : 0.5F);
        }
        return true;
    }
}
