/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockPane;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A pane of one of Create's windows. It connects to its neighbours the way vanilla glass panes do.
 */
public class WindowPaneBlock extends BlockPane {

    public WindowPaneBlock(BlockProperties properties) {
        super(properties.material(), false);
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
