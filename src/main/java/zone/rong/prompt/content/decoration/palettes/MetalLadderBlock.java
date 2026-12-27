/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLadder;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A ladder of one of Create's metals. It stays on a wall, or hanging from another of itself.
 */
public class MetalLadderBlock extends BlockLadder {

    public MetalLadderBlock(BlockProperties properties) {
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    public boolean isSupported(IBlockAccess world, BlockPos pos, EnumFacing facing) {
        BlockPos wall = pos.offset(facing.getOpposite());
        IBlockState above = world.getBlockState(pos.up());
        return world.getBlockState(wall).getBlockFaceShape(world, wall, facing) == BlockFaceShape.SOLID
            || above.getBlock() == this && above.getValue(FACING) == facing;
    }

    /** Vanilla's would fall as soon as the wall went, hanging or not. */
    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (!this.isSupported(world, pos, state.getValue(FACING))) {
            this.dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
