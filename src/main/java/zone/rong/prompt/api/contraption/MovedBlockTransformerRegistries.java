/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.api.contraption;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import zone.rong.prompt.content.contraptions.StructureTransform;

/**
 * How other mods' blocks turn with a moved or printed structure, for blocks that cannot implement
 * {@code TransformableBlock} or {@code TransformableBlockEntity}. A registration wins over those.
 */
public final class MovedBlockTransformerRegistries {

    public static final Map<Block, BlockTransformer> BLOCK_TRANSFORMERS = new HashMap<>();
    public static final Map<Class<? extends TileEntity>, BlockEntityTransformer> BLOCK_ENTITY_TRANSFORMERS =
        new HashMap<>();

    @FunctionalInterface
    public interface BlockTransformer {
        IBlockState transform(IBlockState state, StructureTransform transform);
    }

    @FunctionalInterface
    public interface BlockEntityTransformer {
        void transform(TileEntity blockEntity, StructureTransform transform);
    }

    private MovedBlockTransformerRegistries() {}
}
