/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.kinetics.transmission;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Cuts rotation on its far side while powered.
 *
 * <p>Flips the state before tearing the network down, the opposite order to the gearshift. Cutting
 * rotation only needs the far side to lose its source, where reversing it needs the whole
 * downstream tree rebuilt against the new direction.
 */
public class ClutchBlock extends GearshiftBlock {

    public ClutchBlock(BlockProperties properties) {
        super(properties);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (world.isRemote) {
            return;
        }
        boolean previouslyPowered = state.getValue(POWERED);
        if (previouslyPowered == world.isBlockPowered(pos)) {
            return;
        }
        world.setBlockState(pos, state.withProperty(POWERED, !previouslyPowered), 2 | 16);
        this.detachKinetics(world, pos, previouslyPowered);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new ClutchBlockEntity();
    }
}
