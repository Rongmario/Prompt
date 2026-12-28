/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.trains.signal;

import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import net.minecraft.util.EnumActionResult;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.PropertyEnum;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BaseBlock;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.trains.signal.SignalBlockEntity.SignalState;

/**
 * A signal. It holds the light it is showing in its own state, because there is no block entity
 * renderer for the lamp, and powering it forces the signal red.
 */
public class SignalBlock extends BaseBlock implements IWrenchable {

    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyEnum<SignalState> STATE =
        PropertyEnum.create("state", SignalState.class, state -> true);

    public static final PropertyEnum<SignalType> TYPE =
        PropertyEnum.create("type", SignalType.class);

    /** How long a signal stays forced after its redstone goes away. */
    private static final int POWER_OFF_DELAY = 4;

    public SignalBlock(BlockProperties properties) {
        super(properties);
        this.setDefaultState(this.blockState.getBaseState()
            .withProperty(POWERED, false)
            .withProperty(STATE, SignalState.INVALID)
            .withProperty(TYPE, SignalType.ENTRY_SIGNAL));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new SignalBlockEntity();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!player.isSneaking() || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (!world.isRemote && world.getTileEntity(pos) instanceof SignalBlockEntity signal) {
            signal.edgePoint.flipDirection();
        }
        return true;
    }

    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing face, EntityPlayer player) {
        if (world.isRemote || !(world.getTileEntity(pos) instanceof SignalBlockEntity signal)) {
            return EnumActionResult.SUCCESS;
        }
        SignalBoundary boundary = signal.getSignal();
        if (boundary == null) {
            world.setBlockState(pos, state.cycleProperty(TYPE), 3);
        } else {
            boundary.cycleSignalType(pos);
        }
        IWrenchable.playRotateSound(world, pos);
        return EnumActionResult.SUCCESS;
    }

    /** A computer holding the signal decides whether it is forced red. */
    private static boolean isControlled(World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SignalBlockEntity signal && signal.computer.isAttached();
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(POWERED) && !world.isBlockPowered(pos) && !isControlled(world, pos)) {
            world.setBlockState(pos, state.withProperty(POWERED, false), 2);
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        super.neighborChanged(state, world, pos, block, fromPos);
        if (world.isRemote) {
            return;
        }
        boolean powered = world.isBlockPowered(pos);
        if (state.getValue(POWERED) == powered || isControlled(world, pos)) {
            return;
        }
        if (powered) {
            world.setBlockState(pos, state.withProperty(POWERED, true), 2);
        } else {
            world.scheduleUpdate(pos, this, POWER_OFF_DELAY);
        }
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof SignalBlockEntity signal && signal.isRed()
            ? 15 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        SignalState[] states = SignalState.values();
        return this.getDefaultState()
            .withProperty(POWERED, (meta & 1) != 0)
            .withProperty(STATE, states[meta >> 1 & 3])
            .withProperty(TYPE, SignalType.values()[meta >> 3 & 1]);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(POWERED) ? 1 : 0) | state.getValue(STATE).ordinal() << 1
            | state.getValue(TYPE).ordinal() << 3;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, POWERED, STATE, TYPE);
    }
}
