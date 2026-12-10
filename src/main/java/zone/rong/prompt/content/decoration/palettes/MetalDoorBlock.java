/*
 * Copyright (c) 2026 Rongmario
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.util.BlockRenderLayer;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * One of Create's doors. It swings like a vanilla door.
 *
 * <p>Create's own doors slide into their frame and fold as they open, drawn by a renderer and a
 * {@code visible} state Prompt has no equivalent of. See {@code docs/divergences.md}.
 */
public class MetalDoorBlock extends BlockDoor {

    public MetalDoorBlock(BlockProperties properties) {
        super(properties.material());
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    @Override
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random random, int fortune) {
        return state.getValue(HALF) == EnumDoorHalf.UPPER ? Items.AIR
            : Item.getItemFromBlock(this);
    }

    private static final class Items {

        static final Item AIR = net.minecraft.init.Items.AIR;

        private Items() {}
    }
}
