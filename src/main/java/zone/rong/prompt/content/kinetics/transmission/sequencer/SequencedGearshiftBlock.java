/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission.sequencer;

import zone.rong.prompt.foundation.utility.PromptLang;
import net.minecraft.util.EnumActionResult;
import zone.rong.prompt.AllItems;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.kinetics.base.HorizontalAxisKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlock;
import zone.rong.prompt.content.kinetics.base.RotatedPillarKineticBlock;

/**
 * Drives its output shaft through a short program, one step per redstone pulse or timer.
 *
 * <p>The progress light is an unsaved property read back off the block entity. Axis, vertical and
 * six light states would be 24 combinations, and 1.12.2 metadata holds 16, so only the two
 * placement bits are stored.
 */
public class SequencedGearshiftBlock extends HorizontalAxisKineticBlock {

    public static final PropertyBool VERTICAL = PropertyBool.create("vertical");

    public static final PropertyInteger STATE =
        PropertyInteger.create("state", 0, SequencedGearshiftBlockEntity.MAX_INSTRUCTIONS);

    private static final int VERTICAL_BIT = 1 << 1;

    public SequencedGearshiftBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(HORIZONTAL_AXIS, EnumFacing.Axis.Z)
            .withProperty(VERTICAL, false)
            .withProperty(STATE, 0));
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX,
                                            float hitY, float hitZ, int meta, EntityLivingBase placer,
                                            EnumHand hand) {
        EnumFacing.Axis preferred = RotatedPillarKineticBlock.getPreferredAxis(world, pos);
        boolean sneaking = placer != null && placer.isSneaking();
        EnumFacing.Axis axis = preferred != null && !sneaking ? preferred : facing.getAxis();
        return this.withAxis(axis, placer);
    }

    private IBlockState withAxis(EnumFacing.Axis axis, EntityLivingBase placer) {
        IBlockState state = this.getDefaultState().withProperty(VERTICAL, axis.isVertical());
        if (!axis.isVertical()) {
            return state.withProperty(HORIZONTAL_AXIS, axis);
        }
        EnumFacing horizontal = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        return state.withProperty(HORIZONTAL_AXIS, horizontal.getAxis());
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() == AllItems.WRENCH.get()
            || held.getItem() instanceof ItemBlock item && item.getBlock() instanceof KineticBlock
            && this.hasShaftTowards(world, pos, state, facing)) {
            return false;
        }
        if (world.getTileEntity(pos) instanceof SequencedGearshiftBlockEntity gearshift
            && gearshift.computer.isAttached()) {
            if (!world.isRemote) {
                PromptLang.translate("computercraft.attached").sendStatus(player);
            }
        } else if (world.isRemote) {
            SequencedGearshiftScreens.open(player, pos);
        }
        return true;
    }

    /** A wrench on a side the axle does not point to stands it up or lays it down. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos, EnumFacing face,
                                       EntityPlayer player) {
        IBlockState turned = face.getAxis().isHorizontal()
            && state.getValue(HORIZONTAL_AXIS) != face.getAxis() ? state.cycleProperty(VERTICAL) : state;
        KineticBlockEntity.switchToBlockState(world, pos, this.getRotatedBlockState(turned, face));
        return EnumActionResult.SUCCESS;
    }

    /**
     * Scheduled rather than immediate, so the whole redstone update has landed before the sequence
     * reads whether it is powered.
     */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        if (!world.isBlockTickPending(pos, this)) {
            world.scheduleUpdate(pos, this, 1);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!(world.getTileEntity(pos) instanceof SequencedGearshiftBlockEntity gearshift)) {
            return;
        }
        gearshift.onRedstoneUpdate(world.isBlockPowered(pos), gearshift.getDisplayState() != 0);
    }

    @Override
    public boolean shouldCheckWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return false;
    }

    /**
     * Never equivalent, because every step changes what the output does.
     */
    @Override
    public boolean areStatesKineticallyEquivalent(IBlockState oldState, IBlockState newState) {
        return false;
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(VERTICAL) ? EnumFacing.Axis.Y : super.getRotationAxis(state);
    }

    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state, EnumFacing face) {
        if (state.getValue(VERTICAL)) {
            return face.getAxis().isVertical();
        }
        return super.hasShaftTowards(world, pos, state, face);
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SequencedGearshiftBlockEntity gearshift
            ? gearshift.getDisplayState() : 0;
    }

    /**
     * The progress light is not in metadata, so it is resolved here instead.
     */
    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SequencedGearshiftBlockEntity gearshift
            ? state.withProperty(STATE, gearshift.getDisplayState()) : state;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, HORIZONTAL_AXIS, VERTICAL, STATE);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return this.getDefaultState()
            .withProperty(HORIZONTAL_AXIS, (meta & 1) == 0 ? EnumFacing.Axis.Z : EnumFacing.Axis.X)
            .withProperty(VERTICAL, (meta & VERTICAL_BIT) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(HORIZONTAL_AXIS) == EnumFacing.Axis.X ? 1 : 0)
            | (state.getValue(VERTICAL) ? VERTICAL_BIT : 0);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SequencedGearshiftBlockEntity();
    }
}
