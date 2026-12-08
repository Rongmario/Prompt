/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.contraptions.bearing;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

public class ClockworkBearingBlock extends BearingBlock {

    public ClockworkBearingBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ClockworkBearingBlockEntity();
    }

    /** Same as the mechanical bearing, except sneaking picks which hand reads which part. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
                                    EntityPlayer player, EnumHand hand, EnumFacing facing,
                                    float hitX, float hitY, float hitZ) {
        if (!player.capabilities.allowEdit || !player.getHeldItem(hand).isEmpty()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (!(world.getTileEntity(pos) instanceof ClockworkBearingBlockEntity bearing)) {
            return false;
        }

        if (player.isSneaking()) {
            player.sendStatusMessage(
                new TextComponentString(bearing.cycleOperationMode().description()), true);
            return true;
        }
        if (bearing.isRunning()) {
            bearing.disassemble();
            return true;
        }
        bearing.assembleNextTick = true;
        return true;
    }
}
