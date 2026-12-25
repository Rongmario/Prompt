/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.contraptions.glue;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import zone.rong.prompt.backport.item.BaseItem;
import zone.rong.prompt.backport.item.ItemProperties;

/**
 * Glues a dragged out box of blocks so they move together. The selection is made on the client,
 * which sends its two corners over.
 */
public class SuperGlueItem extends BaseItem {

    private static final int USES = 99;

    public SuperGlueItem(ItemProperties properties) {
        super(properties.stacksTo(1).durability(USES));
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, BlockPos pos, EntityPlayer player) {
        return true;
    }
}
