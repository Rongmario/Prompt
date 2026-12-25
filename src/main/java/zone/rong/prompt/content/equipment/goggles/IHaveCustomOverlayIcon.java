/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.equipment.goggles;

import net.minecraft.item.ItemStack;

import zone.rong.prompt.AllItems;

public interface IHaveCustomOverlayIcon {

    /** The item drawn beside the overlay. */
    default ItemStack getIcon(boolean sneaking) {
        return AllItems.GOGGLES.asStack();
    }
}
