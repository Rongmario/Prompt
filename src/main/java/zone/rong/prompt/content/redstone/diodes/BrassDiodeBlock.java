/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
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

    public static final PropertyBool POWERED = PropertyBool.create("powered");

    private final Supplier<BrassDiodeBlockEntity> factory;

    public BrassDiodeBlock(BlockProperties properties, Supplier<BrassDiodeBlockEntity> factory) {
        super(properties);
        this.factory = factory;
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(FACING, EnumFacing.NORTH)
            .withProperty(POWERING, false)
            .withProperty(INVERTED, false)
            .withProperty(POWERED, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERING, INVERTED, POWERED);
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

    /** The input is kept by the block entity, since metadata has no bit left for it. */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(POWERED,
            world.getTileEntity(pos) instanceof BrassDiodeBlockEntity diode && diode.isPowered());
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
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state,
                                EntityLivingBase placer, ItemStack stack) {
        if (isPoweredAtBack(world, pos, state)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    /** The diode sees a change two ticks late, and sees it let go ahead of others picking up. */
    @Override
    protected void updateInput(World world, BlockPos pos, IBlockState state) {
        if (world.getTileEntity(pos) instanceof BrassDiodeBlockEntity diode
            && isPoweredAtBack(world, pos, state) != diode.isPowered()
            && !world.isBlockTickPending(pos, this)) {
            world.updateBlockTick(pos, this, 2, diode.isPowered() ? -2 : -1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!(world.getTileEntity(pos) instanceof BrassDiodeBlockEntity diode)) {
            return;
        }
        boolean powered = isPoweredAtBack(world, pos, state);
        if (!diode.isPowered()) {
            // A pulse that is already over still counts, and gets let go two ticks later.
            diode.setPowered(true);
            if (!powered) {
                world.updateBlockTick(pos, this, 2, -1);
            }
        } else if (!powered) {
            diode.setPowered(false);
        }
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        EnumActionResult result = super.onWrenched(state, world, pos, face, player);
        if (!world.isRemote) {
            this.updateInput(world, pos, world.getBlockState(pos));
        }
        return result;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (player.getHeldItem(hand).getItem() == zone.rong.prompt.AllItems.WRENCH.get()) {
            return false;
        }
        if (player.isSneaking()) {
            return false;
        }
        if (!world.isRemote) {
            this.invert(world, pos);
        }
        return true;
    }

    void invert(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        world.setBlockState(pos, state.cycleProperty(INVERTED), 3);
        world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F,
            state.getValue(INVERTED) ? 0.6F : 0.5F);
    }
}
