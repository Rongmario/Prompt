/*
 * Copyright (c) 2026 Claude Fable 5.2 / Opus 5.5/5.6, Rongmario
 * SPDX-License-Identifier: MIT
 */

package zone.rong.prompt.content.legacy;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.util.math.MathHelper;

/** Rises back out of the void as fast as it fell into it. */
public class ShadowSteelItem extends NoGravMagicalDohickyItem {

    @Override
    protected void onCreated(EntityItem entity) {
        super.onCreated(entity);
        entity.motionX = 0;
        entity.motionY = (entity.fallDistance + 3) / 50.0D;
        entity.motionZ = 0;
        entity.velocityChanged = true;
    }

    @Override
    protected float idleParticleChance(EntityItem entity) {
        double rising = MathHelper.clamp(entity.motionY * 20, 5, 20);
        return (float) (MathHelper.clamp(entity.getItem().getCount() - 10, rising, 100) / 64.0D);
    }
}
