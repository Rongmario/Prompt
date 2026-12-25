/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.Random;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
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
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F,
                state.getValue(POWERING) ? 0.5F : 0.6F);
            this.change(world, pos, state.cycleProperty(POWERING));
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        this.updateInput(world, pos, state);
    }

    @Override
    protected void updateInput(World world, BlockPos pos, IBlockState state) {
        if (isPoweredAtBack(world, pos, state) != state.getValue(POWERED)) {
            this.schedule(world, pos, state.getValue(POWERED));
        }
    }

    /** One tick later, and a latch letting go runs ahead of one picking up, like a repeater. */
    protected void schedule(World world, BlockPos pos, boolean lettingGo) {
        if (!world.isRemote && !world.isBlockTickPending(pos, this)) {
            world.updateBlockTick(pos, this, 1, lettingGo ? -2 : -1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        boolean powered = isPoweredAtBack(world, pos, state);
        if (!state.getValue(POWERED)) {
            // A pulse that is already over still flips the latch, and gets let go a tick later.
            this.change(world, pos, state.withProperty(POWERED, true).cycleProperty(POWERING));
            if (!powered) {
                world.updateBlockTick(pos, this, 1, -1);
            }
        } else if (!powered) {
            this.change(world, pos, state.withProperty(POWERED, false));
        }
    }

    protected void change(World world, BlockPos pos, IBlockState state) {
        world.setBlockState(pos, state, 2);
        notifyInFront(world, pos, state);
    }
}
