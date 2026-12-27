/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.legacy;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;

public class RefinedRadianceItem extends NoGravMagicalDohickyItem {

    @Override
    public boolean hasEffect(ItemStack stack) {
        return true;
    }

    @Override
    protected void onCreated(EntityItem entity) {
        super.onCreated(entity);
        entity.motionY += 0.25D;
        entity.velocityChanged = true;
    }
}
