/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.processing;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.AllBlocks;
import zone.rong.prompt.content.kinetics.belt.BeltBlock;
import zone.rong.prompt.content.kinetics.belt.BeltSlope;
import zone.rong.prompt.content.processing.basin.BasinBlock;

/** Leaves the block of air a machine needs when it is placed on what it works on. */
public class AssemblyOperatorBlockItem extends ItemBlock {

    public AssemblyOperatorBlockItem(Block block) {
        super(block);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (facing == EnumFacing.UP && operatesOn(world, pos)) {
            pos = pos.up(2);
            if (!world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                return EnumActionResult.FAIL;
            }
        }
        return super.onItemUse(player, world, pos, hand, facing, hitX, hitY, hitZ);
    }

    private static boolean operatesOn(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BeltBlock) {
            return BeltBlock.getSlope(state) == BeltSlope.HORIZONTAL;
        }
        return BasinBlock.isBasin(world, pos) || AllBlocks.DEPOT.has(state)
            || AllBlocks.WEIGHTED_EJECTOR.has(state);
    }
}
