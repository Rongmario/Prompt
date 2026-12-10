/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * One of Create's trapdoors.
 */
public class MetalTrapDoorBlock extends BlockTrapDoor {

    public MetalTrapDoorBlock(BlockProperties properties) {
        super(properties.material());
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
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
