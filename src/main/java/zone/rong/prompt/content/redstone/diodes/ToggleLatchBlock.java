/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.diodes;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The powered toggle latch. Each pulse at its back, or each click, flips the output.
 */
public class ToggleLatchBlock extends AbstractDiodeBlock {

    public static final PropertyBool POWERING = PropertyBool.create("powering");

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    public ToggleLatchBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERING, false)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3))
            .withProperty(POWERING, (meta & 4) != 0)
            .withProperty(POWERED, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex()
            | (state.getValue(POWERING) ? 4 : 0)
            | (state.getValue(POWERED) ? 8 : 0);
    }

    @Override
    protected int getOutputSignal(IBlockAccess world, BlockPos pos, IBlockState state) {
        return state.getValue(POWERING) ? 15 : 0;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.getHeldItem(hand).getItem() == zone.rong.prompt.AllItems.WRENCH.get()
            || player.isSneaking()) {
            return false;
        }
        if (!world.isRemote) {
            world.setBlockState(pos, state.cycleProperty(POWERING), 3);
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F,
                state.getValue(POWERING) ? 0.5F : 0.6F);
        }
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean powered = isPoweredAtBack(world, pos, state);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        IBlockState updated = state.withProperty(POWERED, powered);
        // Only the rising edge flips the output, so releasing the input changes nothing.
        if (powered) {
            updated = updated.cycleProperty(POWERING);
        }
        world.setBlockState(pos, updated, 3);
    }
}
