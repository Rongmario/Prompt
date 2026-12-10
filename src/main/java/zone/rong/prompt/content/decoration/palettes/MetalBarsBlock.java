/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockPane;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * Bars of one of Create's metals, connecting like vanilla iron bars.
 */
public class MetalBarsBlock extends BlockPane {

    public MetalBarsBlock(BlockProperties properties) {
        super(properties.material(), true);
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
