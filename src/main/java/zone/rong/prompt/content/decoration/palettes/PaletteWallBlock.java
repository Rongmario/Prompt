/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.decoration.palettes;

import net.minecraft.block.Block;
import net.minecraft.block.BlockWall;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.text.translation.I18n;
import zone.rong.prompt.backport.block.BlockProperties;

/**
 * A wall of one of Create's stones.
 */
public class PaletteWallBlock extends BlockWall {

    public PaletteWallBlock(BlockProperties properties, Block modelBlock) {
        super(modelBlock);
        this.setSoundType(properties.soundValue());
        properties.applyTo(this);
    }

    /** Vanilla's wall also lists a mossy variant, which no stone of Create's has. */
    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
        items.add(new ItemStack(this));
    }

    /** Vanilla asks for the name of the wall's normal variant. */
    @Override
    public String getLocalizedName() {
        return I18n.translateToLocal(this.getTranslationKey() + ".name");
    }
}
