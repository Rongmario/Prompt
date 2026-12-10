/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.redstone.diodes;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * The powered latch. A signal at the back sets it, one at either side resets it, and it holds
 * whatever it was last told.
 */
public class PoweredLatchBlock extends ToggleLatchBlock {

    public PoweredLatchBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        return false;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block,
                                BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean back = isPoweredAtBack(world, pos, state);
        boolean side = isPoweredOnSides(world, pos, state);
        boolean powering = state.getValue(POWERING);

        // The set input wins while both are held, matching Create.
        boolean shouldPower = back || powering && !side;
        if (shouldPower == powering && back == state.getValue(POWERED)) {
            return;
        }
        world.setBlockState(pos, state.withProperty(POWERED, back)
            .withProperty(POWERING, shouldPower), 3);
    }

    private static boolean isPoweredOnSides(World world, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        for (EnumFacing side : new EnumFacing[] {facing.rotateY(), facing.rotateYCCW()}) {
            if (world.getRedstonePower(pos.offset(side), side) > 0) {
                return true;
            }
        }
        return false;
    }
}
