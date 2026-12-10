/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.fluids.pump;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;
import zone.rong.prompt.content.equipment.wrench.IWrenchable;
import zone.rong.prompt.content.kinetics.base.DirectionalKineticBlock;
import zone.rong.prompt.content.kinetics.base.KineticBlockEntity;

/**
 * The mechanical pump. It faces the way it pushes fluid, and a wrench turns it around.
 */
public class PumpBlock extends DirectionalKineticBlock implements IWrenchable {

    public PumpBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public EnumFacing.Axis getRotationAxis(IBlockState state) {
        return state.getValue(FACING).getAxis();
    }

    /** The cog turns around the pipe's own axis, so shafts meet it at the pipe's ends. */
    @Override
    public boolean hasShaftTowards(IBlockAccess world, BlockPos pos, IBlockState state,
                                   EnumFacing face) {
        return face.getAxis() == state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new PumpBlockEntity();
    }

    /** A wrench flips which way the pump pushes. */
    @Override
    public EnumActionResult onWrenched(IBlockState state, World world, BlockPos pos,
                                       EnumFacing side, EntityPlayer player) {
        if (!world.isRemote) {
            KineticBlockEntity.switchToBlockState(world, pos,
                state.withProperty(FACING, state.getValue(FACING).getOpposite()));
        }
        return EnumActionResult.SUCCESS;
    }
}
