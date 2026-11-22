/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt;

import net.minecraft.block.SoundType;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.registrate.BlockEntry;
import zone.rong.prompt.content.kinetics.ShaftBlock;

/**
 * Every block Prompt registers. Mirrors Create's own {@code AllBlocks}, which is where the
 * declaration style comes from.
 */
public final class AllBlocks {

    public static final BlockEntry<ShaftBlock> SHAFT = Prompt.REGISTRATE
        .block("shaft", ShaftBlock::new)
        .initialProperties(() -> Blocks.STONE)
        .properties(p -> p.sound(SoundType.METAL)
            .strength(0.8F)
            .noOcclusion()
            .harvestTool("pickaxe", 0))
        .addLayer(() -> BlockRenderLayer.CUTOUT)
        .onRegister(block -> block.setCreativeTab(Prompt.TAB))
        .simpleItem()
        .register();

    private AllBlocks() {}
}
