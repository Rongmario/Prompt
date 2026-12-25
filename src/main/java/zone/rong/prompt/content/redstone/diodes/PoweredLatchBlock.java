/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.redstone.diodes;

import java.util.Random;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The powered latch. A signal at the back sets it, one at either side resets it, and it holds
 * whatever it was last told. With both held, the one that arrived last decides.
 */
public class PoweredLatchBlock extends ToggleLatchBlock {

    public PoweredLatchBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PoweredLatchBlockEntity();
    }

    /** A click only turns the latch while the two inputs agree. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        return isPoweredAtBack(world, pos, state) == isPoweredOnSides(world, pos, state)
            && super.onBlockActivated(world, pos, state, player, hand, facing, hitX, hitY, hitZ);
    }

    @Override
    public boolean canConnectRedstone(IBlockState state, IBlockAccess world, BlockPos pos,
                                      EnumFacing side) {
        return side != null && side.getAxis().isHorizontal();
    }

    @Override
    protected void updateInput(World world, BlockPos pos, IBlockState state) {
        if (!(world.getTileEntity(pos) instanceof PoweredLatchBlockEntity latch)) {
            return;
        }
        boolean back = state.getValue(POWERED);
        if (back != isPoweredAtBack(world, pos, state)
            || latch.isPoweredSide() != isPoweredOnSides(world, pos, state)) {
            this.schedule(world, pos, back || latch.isPoweredSide());
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (!(world.getTileEntity(pos) instanceof PoweredLatchBlockEntity latch)) {
            return;
        }
        boolean wasBack = state.getValue(POWERED);
        boolean wasSide = latch.isPoweredSide();
        boolean back = isPoweredAtBack(world, pos, state);
        boolean side = isPoweredOnSides(world, pos, state);
        boolean powering = state.getValue(POWERING);

        if (back != wasBack) {
            powering = back || powering && !wasSide;
        }
        if (side != wasSide) {
            powering = !side && (powering || wasBack);
        }

        latch.setPoweredSide(side);
        IBlockState updated = state.withProperty(POWERED, back).withProperty(POWERING, powering);
        if (updated != state) {
            this.change(world, pos, updated);
        }
    }

    private static boolean isPoweredOnSides(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        return isPoweredFrom(world, pos, facing.rotateY())
            || isPoweredFrom(world, pos, facing.rotateYCCW());
    }
}
